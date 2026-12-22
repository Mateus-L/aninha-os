#!/usr/bin/env python3
"""Sons do jogo Blocos (v0.6). Todos CC0 do Freesound (previas HQ).

Uso: prepare_block_sounds.py <pasta_com_fs_*.mp3> <saida: resources/audio/sons>
Depois: scripts/audio_to_ogg.py sons
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from prepare_sounds import SR, finish, load, save  # noqa: E402

SHOTS = {
    "bloco_toc":    ("fs_822567.mp3", 0.00, 0.32, "Freesound 822567 'Small Wood Piece Sound' (peca encaixando / bloco pousando)"),
    "bloco_toc2":   ("fs_878238.mp3", 0.00, 0.22, "Freesound 878238 'UI Click Wooden' (pegar a peca)"),
    "bloco_cai":    ("fs_245919.mp3", 0.00, 0.74, "Freesound 245919 'Wooden blocks falling' (derrubar a torre)"),
    "bloco_buzina": ("fs_882290.mp3", 0.00, 1.10, "Freesound 882290 'Clown Horn Honk Honk' (carro e trem)"),
    "bloco_fuu":    ("fs_423799.mp3", 0.55, 1.90, "Freesound 423799 'Little Whoosh 2' (foguete)"),
    "bloco_sino":   ("fs_536554.mp3", 0.00, 0.90, "Freesound 536554 'Bicycle Bell C6' (barco, peixe)"),
}

if __name__ == "__main__":
    src, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    for name, (f, a, b, desc) in SHOTS.items():
        x = load(os.path.join(src, f))
        y = finish(x[int(a * SR):int(b * SR)].copy())
        save(os.path.join(out, name + ".wav"), y)
        print(f"{name:14s} {len(y) / SR:5.2f}s  {desc}")
