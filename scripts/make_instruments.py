#!/usr/bin/env python3
"""Instrumentos do xilofone (B4) e efeitos das bolhas (B5) do Aninha OS.

100% sintetizados aqui (sem amostras de terceiros, sem licenca a conferir).
Instrumentos: 8 sons cada, da esquerda (grave) para a direita (agudo):
  inst_xilo_*   xilofone (barra de madeira)      Do5..Do6
  inst_piano_*  piano                            Do4..Do5 (uma oitava abaixo: mais macio)
  inst_flauta_* flauta doce                      Do5..Do6
  inst_tambor_* bumbo, tom grave, tom medio, tom agudo, caixa, chocalho, palma, triangulo
                (bumbo e tons refeitos na v0.7.0 para o alto-falante do tablet: ver membrane())
  (a caixinha de musica sao os nota_* ja existentes, gerados por make_music.py)
(Os efeitos sinteticos das bolhas foram trocados por sons reais CC0: scripts/prepare_sounds.py.)

Uso: make_instruments.py <dir_saida_wav>
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_music import SR, music_box, note_freq, normalize, place, save, echo  # noqa: E402

rng = np.random.default_rng(11)
SCALE = [0, 2, 4, 5, 7, 9, 11, 12]  # Do Re Mi Fa Sol La Si Do


def t_axis(dur):
    return np.arange(int(SR * dur)) / SR


def fade_out(x, ms=30):
    n = min(len(x), int(SR * ms / 1000))
    x[-n:] *= np.linspace(1, 0, n)
    return x


def lowpass(x, k=6):
    """Media movel simples (filtro passa-baixas barato)."""
    return np.convolve(x, np.ones(k) / k, mode="same")


def xylo(midi, dur=1.0):
    t = t_axis(dur)
    f = note_freq(midi)
    x = np.zeros_like(t)
    for mult, amp, tau in ((1.0, 1.0, 0.32), (3.93, 0.35, 0.09), (9.2, 0.10, 0.03)):
        if f * mult < SR / 2.2:
            x += amp * np.sin(2 * np.pi * f * mult * t) * np.exp(-t / tau)
    click = rng.normal(0, 1, len(t)) * np.exp(-t / 0.004) * 0.25
    x += lowpass(click, 4)
    x *= np.minimum(1, t / 0.002)
    return fade_out(normalize(x, 0.8))


def piano(midi, dur=1.6):
    t = t_axis(dur)
    f0 = note_freq(midi)
    bcoef = 0.0004
    x = np.zeros_like(t)
    for n in range(1, 9):
        fn = n * f0 * np.sqrt(1 + bcoef * n * n)
        if fn > SR / 2.2:
            break
        amp = 1.0 / n ** 1.25
        tau_fast, tau_slow = 0.18 / n ** 0.5, 1.4 / n ** 0.7
        env = 0.55 * np.exp(-t / tau_fast) + 0.45 * np.exp(-t / tau_slow)
        x += amp * np.sin(2 * np.pi * fn * t + rng.uniform(0, 6.28)) * env
    hammer = lowpass(rng.normal(0, 1, len(t)), 8) * np.exp(-t / 0.006) * 0.12
    x = (x + hammer) * np.minimum(1, t / 0.003)
    return fade_out(normalize(x, 0.78), 60)


def flute(midi, dur=1.1):
    t = t_axis(dur)
    f = note_freq(midi)
    vib = 1 + 0.006 * np.sin(2 * np.pi * 5.2 * t) * np.clip((t - 0.18) / 0.2, 0, 1)
    ph = 2 * np.pi * np.cumsum(f * vib) / SR
    x = np.sin(ph) + 0.22 * np.sin(2 * ph) + 0.08 * np.sin(3 * ph)
    breath = lowpass(rng.normal(0, 1, len(t)), 3) * 0.05
    env = np.minimum(1, t / 0.06) * np.clip((dur - t) / 0.25, 0, 1)
    chiff = np.exp(-t / 0.03) * 0.25
    x = (x * (0.85 + 0.15 * np.minimum(1, t / 0.15)) + breath * (1 + 3 * chiff)) * env
    return normalize(x, 0.72)


def membrane(base, dur, decay):
    """Pele de tambor que aparece no alto-falante pequeno do tablet (v0.7.0, item #8 do TODO).

    O alto-falante quase nao toca abaixo de ~400 Hz: o bumbo e os tons antigos (energia em 50-250 Hz) ficavam
    14-31 dB mais baixos que os outros sons, mesmo com o mesmo LUFS. Aqui: fundamental mais fraca, modos
    inarmonicos da membrana circular (1,59 / 2,14 / 2,30 / 2,65 / 3,16...) fortes, saturacao suave (gera
    harmonicos: o ouvido "completa" o grave que falta) e o estalo da baqueta (ruido 1,5-6 kHz por 10 ms).
    """
    from scipy.signal import butter, sosfilt
    r = np.random.default_rng(int(base))  # gerador proprio: nao muda o sorteio dos outros sons
    t = t_axis(dur)
    f = base * (1 + 0.4 * np.exp(-t * 30))
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = 0.35 * np.sin(ph) * np.exp(-t / decay)
    for ratio, amp, dk in ((1.59, .8, .6), (2.14, .75, .5), (2.30, .6, .45), (2.65, .55, .4), (3.16, .45, .35),
                           (3.5, .35, .3), (4.06, .3, .25), (4.6, .25, .2)):
        x += amp * np.sin(ratio * ph) * np.exp(-t / (decay * dk))
    x = np.tanh(6 * x) / np.tanh(6)
    c = sosfilt(butter(2, [1500, 6000], "bp", fs=SR, output="sos"), r.normal(0, 1, len(t)))
    x += 1.2 * c / np.std(c) * np.exp(-t / 0.010)
    return fade_out(normalize(x * np.minimum(1, t / 0.001), 0.8), 40)


def drum(kind):
    if kind == "bumbo":
        return membrane(85, 0.6, 0.20)
    elif kind.startswith("tom"):
        return membrane({"tom_grave": 150, "tom_medio": 205, "tom_agudo": 280}[kind], 0.7, 0.25)
    elif kind == "caixa":
        t = t_axis(0.45)
        tone = np.sin(2 * np.pi * 190 * t) * np.exp(-t / 0.06)
        snare = rng.normal(0, 1, len(t)) * np.exp(-t / 0.12)
        x = 0.6 * tone + 0.6 * (snare - lowpass(snare, 10))
    elif kind == "chocalho":
        t = t_axis(0.35)
        n = rng.normal(0, 1, len(t))
        n = n - lowpass(n, 3)
        env = np.exp(-((t - 0.07) ** 2) / (2 * 0.03 ** 2)) + 0.6 * np.exp(-((t - 0.2) ** 2) / (2 * 0.035 ** 2))
        x = n * env
    elif kind == "palma":
        t = t_axis(0.4)
        n = rng.normal(0, 1, len(t))
        n = n - lowpass(n, 6)
        env = np.zeros_like(t)
        for d in (0.0, 0.011, 0.023):
            env += np.where(t >= d, np.exp(-(t - d) / 0.012), 0)
        env += np.where(t >= 0.03, np.exp(-(t - 0.03) / 0.09), 0) * 0.5
        x = n * env
    elif kind == "triangulo":
        t = t_axis(1.6)
        x = np.zeros_like(t)
        for mult, amp in ((1, 1.0), (2.76, 0.6), (5.4, 0.4), (8.93, 0.25)):
            x += amp * np.sin(2 * np.pi * 1300 * mult * t) * np.exp(-t / (0.9 / mult ** 0.3))
        x *= 0.6
    else:
        raise ValueError(kind)
    return fade_out(normalize(x * np.minimum(1, t / 0.001), 0.8), 40)


DRUMS = ["bumbo", "tom_grave", "tom_medio", "tom_agudo", "caixa", "chocalho", "palma", "triangulo"]


def sfx_brilho():
    buf = np.zeros(int(SR * 1.3))
    for k, m in enumerate([84, 88, 91, 96, 100]):
        place(buf, music_box(m, 0.2, 0.7), k * 0.06)
    return normalize(echo(buf, 0.09, 0.3, 0.3), 0.65)


def sfx_boing():
    t = t_axis(0.7)
    f = 220 + 180 * np.exp(-t * 4) * (1 + 0.6 * np.sin(2 * np.pi * 11 * t) * np.exp(-t * 3))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 0.3) * np.minimum(1, t / 0.005)
    return fade_out(normalize(x, 0.65))


def sfx_apito():
    t = t_axis(0.65)
    f = 500 * 2 ** (2.2 * t / 0.65)
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = (np.sin(ph) + 0.15 * np.sin(2 * ph)) * np.minimum(1, t / 0.04) * np.clip((0.65 - t) / 0.12, 0, 1)
    x += lowpass(rng.normal(0, 1, len(t)), 4) * 0.03
    return normalize(x, 0.55)


def sfx_harpa():
    buf = np.zeros(int(SR * 1.6))
    for k, m in enumerate([60, 64, 67, 72, 76, 79, 84]):
        place(buf, piano(m, 0.9) * 0.7, k * 0.045)
    return fade_out(normalize(buf, 0.65), 80)


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for i, s in enumerate(SCALE):
        save(f"{out}/inst_xilo_{i}.wav", xylo(72 + s))
        save(f"{out}/inst_piano_{i}.wav", piano(60 + s))
        save(f"{out}/inst_flauta_{i}.wav", flute(72 + s))
    only = os.environ.get("SO_TAMBORES")  # ex.: SO_TAMBORES=0,1,2,3 regera so esses
    for i, k in enumerate(DRUMS):
        if only and str(i) not in only.split(","):
            continue
        save(f"{out}/inst_tambor_{i}.wav", drum(k))
    print("ok")
