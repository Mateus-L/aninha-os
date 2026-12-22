#!/usr/bin/env python3
"""
Corta uma gravação em lote (todas as falas numa só geração, separadas por [long pause]) em uma fala por arquivo.

Uso: split_batch_voice.py <lote.mp3> <lote.json> <lang> <pasta_publica> <pasta_privada> [--dry-run]
  lote.json: {"<lang>": {"clips": [...nomes na ordem...], "texts": [...]}}; nomes "private/x" vão para a pasta privada.

Como acha os cortes (o [long pause] do eleven_v4 não deixa pausas muito maiores que as de vírgula/ponto):
  1. ffmpeg silencedetect divide o áudio em trechos de voz;
  2. programação dinâmica escolhe quais pausas são fronteiras entre falas, minimizando
     (a) a diferença entre a duração de cada fala e a esperada pelo texto (sílabas + pausas de pontuação) e
     (b) a diferença entre as pausas internas encontradas e as esperadas pela pontuação (",", ".", "!" no meio);
     pausas mais longas ganham preferência como fronteira.
  3. confere: nenhuma fala fora de 0,4x–2,8x da duração esperada; senão para sem gravar.
"""
import json
import math
import os
import re
import subprocess
import sys

VOWELS = "aeiouáéíóúâêôãõàAEIOUÁÉÍÓÚÂÊÔÃÕyY"


def analyse(path, noise="-38dB", d=0.12):
    p = subprocess.run(["ffmpeg", "-hide_banner", "-i", path, "-af", "silencedetect=noise=%s:d=%s" % (noise, d),
                        "-f", "null", "-"], capture_output=True, text=True)
    sil, start = [], None
    for line in p.stderr.splitlines():
        m = re.search(r"silence_start: (-?[0-9.]+)", line)
        if m:
            start = max(0.0, float(m.group(1)))
        m = re.search(r"silence_end: ([0-9.]+)", line)
        if m and start is not None:
            sil.append((start, float(m.group(1))))
            start = None
    h, mi, s = re.search(r"Duration: (\d+):(\d+):([0-9.]+)", p.stderr).groups()
    dur = int(h) * 3600 + int(mi) * 60 + float(s)
    if start is not None:
        sil.append((start, dur))
    # trechos de voz entre os silêncios
    chunks, t = [], 0.0
    for s0, s1 in sil:
        if s0 - t > 0.03:
            chunks.append([t, s0])
        t = s1
    if dur - t > 0.03:
        chunks.append([t, dur])
    return chunks, dur


def expect(text):
    words = re.findall(r"[\w'-]+", text)
    syl = sum(max(1, len(re.findall("[%s]+" % VOWELS, w))) for w in words)
    inner = len(re.findall(r"[,.!?;](?=\s+\S)", text.strip()))
    return syl, inner


def main(a):
    mp3, js, lang, pub, priv = a[:5]
    dry = "--dry-run" in a
    spec = json.load(open(js, encoding="utf-8"))[lang]
    clips, texts = spec["clips"], spec["texts"]
    n = len(clips)
    chunks, dur = analyse(mp3)
    m = len(chunks)
    if m < n:
        sys.exit("só %d trechos de voz para %d falas" % (m, n))
    syl, inner = zip(*(expect(t) for t in texts))
    voiced = sum(c[1] - c[0] for c in chunks)
    gaps_inner_total = 0.25 * sum(inner)
    rate = (voiced + gaps_inner_total) / sum(syl)       # segundos por sílaba (inclui pausas internas)
    exp_d = [rate * s + 0.25 * k for s, k in zip(syl, inner)]
    gap = [chunks[i + 1][0] - chunks[i][1] for i in range(m - 1)]
    mg = sum(gap) / len(gap)
    INF = float("inf")

    def cost(j, a0, b0):  # fala j ocupa os trechos a0..b0 (inclusive)
        d = chunks[b0][1] - chunks[a0][0]
        c = 4.0 * math.log(d / exp_d[j]) ** 2
        c += 1.5 * ((b0 - a0) - inner[j]) ** 2
        c += sum(gap[i] / mg for i in range(a0, b0)) * 0.6   # pausa longa dentro da fala custa
        return c

    best = [[INF] * (n + 1) for _ in range(m + 1)]
    back = [[-1] * (n + 1) for _ in range(m + 1)]
    best[0][0] = 0.0
    maxspan = 8
    for k in range(1, n + 1):
        for i in range(k, m + 1):        # i trechos usados até a fala k
            for a0 in range(max(k - 1, i - maxspan), i):
                prev = best[a0][k - 1]
                if prev == INF:
                    continue
                v = prev + cost(k - 1, a0, i - 1)
                if v < best[i][k]:
                    best[i][k], back[i][k] = v, a0
    if best[m][n] == INF:
        sys.exit("não achei um corte possível")
    segs, i = [], m
    for k in range(n, 0, -1):
        a0 = back[i][k]
        segs.append((a0, i - 1))
        i = a0
    segs.reverse()
    bad = []
    rows = []
    for j, (a0, b0) in enumerate(segs):
        s, e = chunks[a0][0], chunks[b0][1]
        r = (e - s) / exp_d[j]
        rows.append((clips[j], s, e - s, r, b0 - a0, inner[j], texts[j]))
        if not 0.4 <= r <= 2.8:
            bad.append(clips[j])
    for row in rows:
        print("  %-24s %7.2f %5.2fs x%.2f pausas %d/%d  %s" % row)
    print("%s: %d falas em %.1f s, %d trechos; custo %.1f; fora da faixa: %s" % (lang, n, dur, m, best[m][n], bad or "nenhuma"))
    if bad:
        sys.exit("cortes duvidosos: nada gravado")
    if dry:
        return
    for d in (pub, priv):
        os.makedirs(d, exist_ok=True)
    for j, (a0, b0) in enumerate(segs):
        k = clips[j]
        s = chunks[a0][0]
        e = chunks[b0][1]
        lo = chunks[a0 - 1][1] if a0 > 0 else 0.0
        hi = chunks[b0 + 1][0] if b0 + 1 < m else dur
        s0 = max(lo + (s - lo) * 0.5, s - 0.06)
        e0 = min(e + (hi - e) * 0.5, e + 0.10)
        out = os.path.join(priv if k.startswith("private/") else pub, k.split("/")[-1] + ".wav")
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-ss", "%.3f" % s0, "-to", "%.3f" % e0, "-i", mp3,
                        "-ac", "1", "-ar", "44100", "-af", "afade=t=in:d=0.015,areverse,afade=t=in:d=0.03,areverse,"
                        "apad=pad_dur=0.12", out], check=True)
    print("ok: %d arquivos" % n)


if __name__ == "__main__":
    main(sys.argv[1:])
