#!/usr/bin/env python3
"""Sons do jogo da gatinha (v0.5). Todos CC0 do Freesound (previas HQ), recortados aqui.

Uso: prepare_pet_sounds.py <pasta_com_fs_*.mp3> <saida: resources/audio/sons>
Depois: scripts/audio_to_ogg.py sons   (nivela tudo em -20 LUFS, teto -3 dB)

- Efeitos curtos: recorte (inicio, fim) + fade curto (prepare_sounds.finish).
- Loops (ronronar, chuveiro): recorte + emenda com crossfade, SEM fade nas pontas, para o
  SoundPool repetir sem clique.
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from prepare_sounds import SR, finish, load, save  # noqa: E402

# nome -> (arquivo, inicio_s, fim_s, descricao)
SHOTS = {
    "pet_miau1":    ("fs_686775.mp3", 0.12, 0.70, "Freesound 686775 'meow-1' (miado curto e limpo)"),
    "pet_miau2":    ("fs_196251.mp3", 0.42, 1.08, "Freesound 196251 'Kitten Meowing' (1o miado)"),
    "pet_miau3":    ("fs_196251.mp3", 1.44, 2.12, "Freesound 196251 'Kitten Meowing' (2o miado)"),
    "pet_miau4":    ("fs_440697.mp3", 0.00, 0.76, "Freesound 440697 'Kitten miaowing' (miadinho agudo)"),
    "pet_miau5":    ("fs_385892.mp3", 0.00, 0.60, "Freesound 385892 'cat-meow1'"),
    "pet_bocejo":   ("fs_854551.mp3", 0.00, 1.40, "Freesound 854551 'Yawning Kitty'"),
    "pet_crocante": ("fs_496279.mp3", 0.60, 1.68, "Freesound 496279 'Cat, eating granules' (racao crocante)"),
    "pet_nham":     ("fs_816237.mp3", 0.00, 0.40, "Freesound 816237 'Crunch'"),
    "pet_mastiga":  ("fs_816236.mp3", 0.00, 0.20, "Freesound 816236 'Chew Sound'"),
    "pet_esfrega":  ("fs_361214.mp3", 0.00, 0.55, "Freesound 361214 'hand scrub soap squishy' (sabonete)"),
    "pet_plim":     ("fs_878245.mp3", 0.00, 0.24, "Freesound 878245 'UI Bubble Pop' (espuma nascendo)"),
    "pet_pop":      ("fs_882269.mp3", 0.00, 0.56, "Freesound 882269 'Cartoon Bubble Pop'"),
    "pet_pinga":    ("fs_841834.mp3", 0.00, 0.41, "Freesound 841834 'Small Puddle Splash'"),
    "pet_sacode":   ("fs_559961.mp3", 0.45, 1.46, "Freesound 559961 'Dog Shaking Off Water'"),
    "pet_bola":     ("fs_878410.mp3", 0.00, 0.50, "Freesound 878410 'Balloon hit' (quique macio)"),
}
LOOPS = {
    "pet_ronrom":   ("fs_848680.mp3", 0.00, 1.70, 0.25, "Freesound 848680 'Noisy Cat Purring Loop'"),
    "pet_chuveiro": ("fs_384411.mp3", 0.30, 2.70, 0.40, "Freesound 384411 'Shower water running'"),
}


def loop(x, xf_s):
    """Emenda o fim no comeco com crossfade de potencia constante: x[-n:] some enquanto x[:n] entra."""
    n = int(xf_s * SR)
    x = x - np.mean(x)
    t = np.linspace(0, np.pi / 2, n)
    head, body, tail = x[:n], x[n:-n], x[-n:]
    mixed = tail * np.cos(t) + head * np.sin(t)
    return np.concatenate([body, mixed])


if __name__ == "__main__":
    src, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    for name, (f, a, b, desc) in SHOTS.items():
        x = load(os.path.join(src, f))
        y = finish(x[int(a * SR):int(b * SR)].copy())
        save(os.path.join(out, name + ".wav"), y)
        print(f"{name:14s} {len(y) / SR:5.2f}s  {desc}")
    for name, (f, a, b, xf, desc) in LOOPS.items():
        x = load(os.path.join(src, f))[int(a * SR):int(b * SR)].copy()
        y = loop(x, xf)
        y = y / (np.abs(y).max() or 1) * 0.7
        save(os.path.join(out, name + ".wav"), y)
        print(f"{name:14s} {len(y) / SR:5.2f}s  (loop) {desc}")
