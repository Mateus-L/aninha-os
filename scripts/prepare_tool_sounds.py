#!/usr/bin/env python3
"""Sons do jogo Ferramentas (v0.6.5). Todos CC0 do Freesound (previas HQ).

Uso: prepare_tool_sounds.py <pasta_com_fs_*.mp3> <saida: resources/audio/sons>
Depois: scripts/audio_to_ogg.py sons
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from prepare_sounds import SR, finish, load, save  # noqa: E402

SHOTS = {
    "fer_botao":     ("fs_869751.mp3", 6.33, 6.50, "Freesound 869751 'Classic Arcade Button with Cherry Game Switch' (apertar)"),
    "fer_botao_sol": ("fs_869751.mp3", 6.54, 6.75, "Freesound 869751 (soltar o botao)"),
    "fer_luz_liga":  ("fs_257958.mp3", 2.12, 2.30, "Freesound 257958 'Light Switch ON / OFF' (FillSoko)"),
    "fer_luz_desl":  ("fs_257958.mp3", 4.08, 4.26, "Freesound 257958 'Light Switch ON / OFF' (FillSoko)"),
    "fer_plastico1": ("fs_164473.mp3", 6.88, 7.02, "Freesound 164473 'Snapcracklepop (bubble wrap)'"),
    "fer_plastico2": ("fs_164473.mp3", 7.32, 7.46, "Freesound 164473 'Snapcracklepop (bubble wrap)'"),
    "fer_plastico3": ("fs_164473.mp3", 8.13, 8.27, "Freesound 164473 'Snapcracklepop (bubble wrap)'"),
    "fer_campainha": ("fs_442280.mp3", 0.00, 2.60, "Freesound 442280 'DoorBell Shortened' (jwheeler91)"),
    "fer_clique":    ("fs_376195.mp3", 5.78, 5.88, "Freesound 376195 'toy ratchet' (monotraum) - um dente da catraca"),
}
LOOPS = {
    "fer_spinner": ("fs_400685.mp3", 3.00, 2.00, "Freesound 400685 'Fidget spinner1' (supersnd) - loop de 2 s"),
    "fer_ziper":   ("fs_51176.mp3", 0.55, 0.80, "Freesound 51176 'Zipper Unzip 3 (Slow)' (RutgerMuller) - loop de 0,8 s"),
}


def loop(x, start, dur, xf=0.12):
    a, n, k = int(start * SR), int(dur * SR), int(xf * SR)
    seg = x[a:a + n + k].copy()
    seg = seg - np.mean(seg)
    t = np.linspace(0, 1, k)
    out = seg[:n].copy()
    out[:k] = seg[:k] * np.sqrt(t) + seg[n:n + k] * np.sqrt(1 - t)  # emenda: fim entra no comeco
    return out / (np.abs(out).max() + 1e-9) * 0.7


if __name__ == "__main__":
    src, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    for name, (f, a, b, desc) in SHOTS.items():
        x = load(os.path.join(src, f))
        y = finish(x[int(a * SR):int(b * SR)].copy())
        save(os.path.join(out, name + ".wav"), y)
        print(f"{name:14s} {len(y) / SR:5.2f}s  {desc}")
    for name, (f, a, d, desc) in LOOPS.items():
        y = loop(load(os.path.join(src, f)), a, d)
        save(os.path.join(out, name + ".wav"), y)
        print(f"{name:14s} {len(y) / SR:5.2f}s  {desc}")
