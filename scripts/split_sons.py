#!/usr/bin/env python3
"""
Corta um lote do ElevenLabs em falas usando os TRECHOS de voz (v0.10.0, sons das letras).

Por que nao o split_batch_voice.py: ele estima a duracao pelas silabas, e "Ssssss!" ou "Mmmm!" nao tem vogal
(a programacao dinamica errou o alinhamento a partir do U). Aqui cada fala diz quantos trechos de voz tem
("units" no json: "A letra S faz... Ssss!" = 2 trechos) e o corte so e gravado se o numero de trechos achados
no audio bater EXATAMENTE com o esperado.

Uso: split_sons.py <lote.mp3> <lote.json> <chave> <pasta_saida> [--sufixo _en] [--dry-run]
"""
import json
import os
import subprocess
import sys
import tempfile

import numpy as np
import soundfile as sf


def segments(path, floor_db=-55.0, gap=0.24, hop=0.02):
    with tempfile.TemporaryDirectory() as td:
        wav = os.path.join(td, "a.wav")
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-ac", "1", "-ar", "22050", wav], check=True)
        x, sr = sf.read(wav)
    f = int(hop * sr)
    n = len(x) // f
    rms = np.array([20 * np.log10(np.sqrt(np.mean(x[i * f:(i + 1) * f] ** 2)) + 1e-9) for i in range(n)])
    on = rms > floor_db
    g = int(round(gap / hop))
    segs, i = [], 0
    while i < n:
        if on[i]:
            j = i
            while j < n and (on[j] or on[j:j + g].any()):
                j += 1
            segs.append((i * hop, j * hop))
            i = j
        else:
            i += 1
    return segs, len(x) / sr


def main(a):
    dry = "--dry-run" in a
    sfx = a[a.index("--sufixo") + 1] if "--sufixo" in a else ""
    a = [v for v in a if v not in ("--dry-run", "--sufixo", sfx)]
    mp3, js, key, out = a[:4]
    spec = json.load(open(js, encoding="utf-8"))[key]
    clips, units, texts = spec["clips"], spec["units"], spec["texts"]
    segs, dur = segments(mp3)
    if len(segs) != sum(units):
        for s in segs:
            print("  trecho %.2f-%.2f" % s)
        sys.exit("ERRO: %d trechos no audio, esperados %d (nada gravado)" % (len(segs), sum(units)))
    k = 0
    if not dry:
        os.makedirs(out, exist_ok=True)
    for c, u, t in zip(clips, units, texts):
        s, e = segs[k][0], segs[k + u - 1][1]
        lo = segs[k - 1][1] if k > 0 else 0.0
        hi = segs[k + u][0] if k + u < len(segs) else dur
        s0, e0 = max(lo + (s - lo) * 0.5, s - 0.06), min(e + (hi - e) * 0.5, e + 0.10)
        print("  %-16s %7.2f %5.2fs  %s" % (c + sfx, s0, e0 - s0, t))
        if not dry:
            subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-ss", "%.3f" % s0, "-to", "%.3f" % e0, "-i", mp3,
                            "-ac", "1", "-ar", "44100", "-af", "afade=t=in:d=0.015,areverse,afade=t=in:d=0.03,areverse,"
                            "apad=pad_dur=0.12", os.path.join(out, c + sfx + ".wav")], check=True)
        k += u
    print("ok: %d falas%s" % (len(clips), " (dry-run)" if dry else ""))


if __name__ == "__main__":
    main(sys.argv[1:])
