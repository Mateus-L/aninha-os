#!/usr/bin/env python3
"""Gera a trilha e os efeitos sonoros do Aninha OS (100% sintetizados, sem amostras de terceiros).

Melodias: "Brilha, brilha, estrelinha" (Ah! vous dirai-je, maman - sec. XVIII) e o inicio da
"Cancao de ninar" de Brahms (1868), ambas em dominio publico. Arranjo, timbres e o arpejo
de abertura sao originais deste projeto.

Uso: make_music.py <dir_saida_wav>   (o build converte para OGG Vorbis)
"""
import sys, wave, numpy as np

SR = 22050
rng = np.random.default_rng(7)


def note_freq(midi):
    return 440.0 * 2 ** ((midi - 69) / 12)


def music_box(midi, dur, vel=1.0):
    """Timbre de caixinha de musica: parciais levemente inarmonicos com decaimento exponencial."""
    n = int(SR * (dur + 1.6))
    t = np.arange(n) / SR
    f = note_freq(midi)
    out = np.zeros(n)
    for mult, amp, tau in ((1.0, 1.0, 1.1), (2.0, 0.38, 0.55), (3.01, 0.16, 0.32), (4.18, 0.08, 0.2), (5.43, 0.04, 0.12)):
        if f * mult > SR / 2.2:
            continue
        out += amp * np.sin(2 * np.pi * f * mult * t) * np.exp(-t / tau)
    att = np.minimum(1.0, t / 0.004)
    return out * att * vel


def soft_pad(midis, dur, vel=0.18):
    """Acorde suave (senoides com ataque lento) para dar colo a melodia."""
    n = int(SR * dur)
    t = np.arange(n) / SR
    out = np.zeros(n)
    for m in midis:
        out += np.sin(2 * np.pi * note_freq(m) * t) + 0.25 * np.sin(2 * np.pi * note_freq(m) * 2 * t)
    env = np.minimum(1.0, t / 0.35) * np.minimum(1.0, (dur - t) / 0.45)
    return out * env * vel / max(1, len(midis))


def place(buf, sig, start_s):
    i = int(start_s * SR)
    j = min(len(buf), i + len(sig))
    buf[i:j] += sig[: j - i]


def echo(x, delay=0.23, fb=0.28, mix=0.35):
    d = int(delay * SR)
    y = x.copy()
    for k in range(1, 5):
        y[d * k:] += x[: len(x) - d * k] * (fb ** k) * mix * 3
    return y


def normalize(x, peak=0.82):
    m = np.max(np.abs(x)) or 1.0
    return x / m * peak


def save(path, x):
    x = np.clip(x, -1, 1)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((x * 32767).astype(np.int16).tobytes())


C, D, E, F, G, A, B = 72, 74, 76, 77, 79, 81, 83
CH = {"C": [48, 55, 64], "F": [53, 57, 65], "G": [55, 59, 62], "Am": [57, 60, 64], "Dm": [50, 57, 65], "Em": [52, 59, 64]}


def trilha():
    beat = 60 / 84.0  # 84 bpm, calmo
    events, pads = [], []
    tpos = 0.0

    # 1) Abertura original: arpejo C - Am - F - G
    for ch in ("C", "Am", "F", "G"):
        notes = CH[ch]
        seq = [notes[0] + 24, notes[1] + 24, notes[2] + 12, notes[1] + 24]
        for k, m in enumerate(seq):
            events.append((tpos + k * beat * 0.5, m, beat * 0.5, 0.55))
        pads.append((tpos, ch, beat * 2))
        tpos += beat * 2

    # 2) "Brilha, brilha, estrelinha"
    tw = [(C, 1), (C, 1), (G, 1), (G, 1), (A, 1), (A, 1), (G, 2),
          (F, 1), (F, 1), (E, 1), (E, 1), (D, 1), (D, 1), (C, 2),
          (G, 1), (G, 1), (F, 1), (F, 1), (E, 1), (E, 1), (D, 2),
          (G, 1), (G, 1), (F, 1), (F, 1), (E, 1), (E, 1), (D, 2),
          (C, 1), (C, 1), (G, 1), (G, 1), (A, 1), (A, 1), (G, 2),
          (F, 1), (F, 1), (E, 1), (E, 1), (D, 1), (D, 1), (C, 2)]
    harm = ["C", "C", "F", "C", "F", "C", "G", "C", "C", "F", "C", "G", "C", "F", "C", "G", "C", "F", "C", "G", "C", "C", "F", "C", "F", "C", "G", "C"]
    start = tpos
    for m, d in tw:
        events.append((tpos, m, d * beat, 0.9))
        tpos += d * beat
    for k, ch in enumerate(harm):
        pads.append((start + k * 2 * beat, ch, 2 * beat))

    # 3) Ponte original curta (oitava acima, mais leve)
    for ch, mel in (("F", [A, C + 12, A, F]), ("G", [B, D + 12, B, G]), ("Em", [G, B, G, E]), ("Am", [A, C + 12, E + 12, C + 12])):
        for k, m in enumerate(mel):
            events.append((tpos + k * beat * 0.5, m, beat * 0.5, 0.5))
        pads.append((tpos, ch, beat * 2))
        tpos += beat * 2

    # 4) Inicio da "Cancao de ninar" de Brahms (3/4), mais lento
    bb = beat * 1.1
    br = [(E, 0.5), (E, 0.5), (G, 2), (E, 0.5), (E, 0.5), (G, 2), (E, 0.5), (G, 0.5), (C + 12, 1), (B, 1.5), (A, 0.5), (A, 1), (G, 1),
          (D, 0.5), (E, 0.5), (F, 1), (D, 1), (D, 0.5), (E, 0.5), (F, 2), (D, 0.5), (F, 0.5), (B, 0.5), (A, 0.5), (G, 1), (B, 1), (C + 12, 3)]
    bstart = tpos
    for m, d in br:
        events.append((tpos, m, d * bb, 0.85))
        tpos += d * bb
    span = tpos - bstart
    for k, ch in enumerate(["C", "C", "C", "F", "C", "G", "G", "G", "C"]):
        pads.append((bstart + k * span / 9, ch, span / 9))
    tpos += beat * 2  # respiro antes de repetir

    total = tpos + 2.0
    buf = np.zeros(int(SR * total))
    for t0, m, d, v in events:
        place(buf, music_box(m, d, v), t0)
    padbuf = np.zeros_like(buf)
    for t0, ch, d in pads:
        place(padbuf, soft_pad(CH[ch], d), t0)
    mix = echo(buf) * 0.8 + padbuf
    # fade de 1,5 s no fim para o loop nao "estalar"
    n = len(mix)
    fade = int(1.5 * SR)
    mix[n - fade:] *= np.linspace(1, 0, fade)
    mix[: int(0.05 * SR)] *= np.linspace(0, 1, int(0.05 * SR))
    return normalize(mix, 0.7)


def sfx_tap():
    return normalize(echo(music_box(C + 12, 0.2, 0.8) + music_box(G + 12, 0.2, 0.5), 0.08, 0.2, 0.2)[: int(0.6 * SR)], 0.6)


def sfx_pop():
    n = int(0.18 * SR)
    t = np.arange(n) / SR
    f = 900 * np.exp(-t * 18) + 300
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 28)
    x += rng.normal(0, 0.15, n) * np.exp(-t * 80)
    return normalize(x, 0.6)


def sfx_win():
    buf = np.zeros(int(SR * 2.2))
    for k, m in enumerate([C, E, G, C + 12, E + 12, G + 12]):
        place(buf, music_box(m, 0.3, 0.9), k * 0.11)
    place(buf, soft_pad([C + 12, E + 12, G + 12], 1.4, 0.3), 0.66)
    return normalize(echo(buf, 0.12, 0.25, 0.3), 0.7)


def sfx_flip():
    return normalize(music_box(A + 12, 0.1, 0.6)[: int(0.35 * SR)], 0.45)


if __name__ == "__main__":
    out = sys.argv[1]
    save(f"{out}/musica_fundo.wav", trilha())
    save(f"{out}/som_toque.wav", sfx_tap())
    save(f"{out}/som_bolha.wav", sfx_pop())
    save(f"{out}/som_vitoria.wav", sfx_win())
    save(f"{out}/som_virar.wav", sfx_flip())
    # 8 notas do xilofone (C5..C6) para o joguinho de musica
    for i, m in enumerate([C, D, E, F, G, A, B, C + 12]):
        save(f"{out}/nota_{i}.wav", normalize(echo(music_box(m, 0.4, 1.0), 0.09, 0.2, 0.2)[: int(1.4 * SR)], 0.75))
    print("ok")
