#!/usr/bin/env python3
"""Converte os WAV de resources/audio para OGG em app/src/main/res/raw com volume NIVELADO.

Por que: sons de fontes diferentes (sintetizados, voz gerada, gravacoes reais) tinham ate 15 dB de
diferenca de volume percebido (flauta -8 LUFS x galinha -23 LUFS). Agora todos saem no mesmo nivel.

Regra (todos os efeitos, notas, instrumentos, avisos e sons das bolhas):
  - volume percebido medido em LUFS (ITU-R BS.1770, pyloudnorm), alvo TARGET_LUFS;
  - pico maximo CEILING_DB (limitador suave com "olhar a frente": sem estalo nem distorcao);
  - musica de fundo: mesmo alvo; o app ainda a toca a 30% (fica bem abaixo dos efeitos e da voz).
Alvo -20 LUFS: confortavel no alto-falante do tablet com o teto de volume de 70% e sem susto.

Tambores (inst_tambor_*): nivelados pelo que o ALTO-FALANTE do tablet toca (LUFS com passa-altas de 400 Hz,
v0.7.0): no LUFS comum o bumbo "empatava" com os outros, mas o alto-falante nao reproduz o grave dele.
Ganho extra limitado a +10 dB; o teto de pico continua -3 dB.

Uso: audio_to_ogg.py [subpastas...]   (padrao: todas: raiz, voz, instrumentos, sons)
"""
import os
import subprocess
import sys
import tempfile

import numpy as np
import pyloudnorm as pyln
import soundfile as sf

TARGET_LUFS = -20.0
CEILING_DB = -3.0
SR = 22050
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# v0.9.0: ANINHA_PRIVATE=1 converte a camada da familia (private/resources/audio -> private/res/raw)
_PRIV = os.environ.get("ANINHA_PRIVATE") == "1"
RAW = os.path.join(ROOT, "private", "res", "raw") if _PRIV else os.path.join(ROOT, "app", "src", "main", "res", "raw")
AUDIO = os.path.join(ROOT, "private", "resources", "audio") if _PRIV else os.path.join(ROOT, "resources", "audio")
METER = pyln.Meter(SR, block_size=0.100)


def load(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
                         check=True, capture_output=True).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(np.float64)


def loudness(x):
    # clipes curtissimos (< 0,4 s): repete para o medidor ter blocos suficientes (o nivel nao muda)
    y = x if len(x) >= int(0.4 * SR) else np.tile(x, int(np.ceil(0.4 * SR / max(1, len(x)))))
    return METER.integrated_loudness(y)


def limit(x, ceiling):
    """Limitador simples: ganho = min(1, teto/|x|), ataque com olhar a frente de 3 ms, soltura de 60 ms."""
    look = int(0.003 * SR)
    need = np.minimum(1.0, ceiling / np.maximum(np.abs(x), 1e-9))
    # o ganho de cada amostra e o menor necessario nos proximos `look` (antecipa o pico)
    pad = np.concatenate([need, np.ones(look)])
    g = np.minimum.reduce([pad[i:i + len(x)] for i in range(look + 1)])
    rel = np.exp(-1.0 / (0.060 * SR))
    out = np.empty_like(g)
    cur = 1.0
    for i, v in enumerate(g):
        cur = v if v < cur else v + (cur - v) * rel
        out[i] = cur
    return x * out


_HP400 = None


def speaker_loudness(x):
    """LUFS como o alto-falante pequeno do tablet reproduz (passa-altas 4a ordem em 400 Hz)."""
    global _HP400
    from scipy.signal import butter, sosfilt
    if _HP400 is None:
        _HP400 = butter(4, 400, "hp", fs=SR, output="sos")
    return loudness(sosfilt(_HP400, x))


def level(x, speaker=False):
    lufs = loudness(x)
    if not np.isfinite(lufs):
        return x, lufs, lufs
    y = x
    for _ in range(4):  # ganho + limitador; repete ate convergir (o limitador baixa um pouco o nivel)
        cur = loudness(y)
        if abs(cur - TARGET_LUFS) < 0.3:
            break
        y = limit(y * 10 ** ((TARGET_LUFS - cur) / 20), 10 ** (CEILING_DB / 20))
    if speaker and np.isfinite(speaker_loudness(y)):
        boost = 0.0
        for _ in range(4):
            gap = TARGET_LUFS - speaker_loudness(y)
            if gap < 0.3 or boost >= 10.0:
                break
            g = min(gap, 10.0 - boost)
            boost += g
            y = limit(y * 10 ** (g / 20), 10 ** (CEILING_DB / 20))
    return y, lufs, loudness(y)


def main():
    subs = sys.argv[1:] or [".", "voz", "instrumentos", "sons"]
    for d in subs:
        folder = os.path.join(AUDIO, d)
        for name in sorted(os.listdir(folder)):
            if not name.endswith(".wav"):
                continue
            x = load(os.path.join(folder, name))
            y, before, after = level(x, speaker=name.startswith("inst_tambor_"))
            with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
                sf.write(tmp.name, y, SR, subtype="PCM_16")
                os.makedirs(RAW, exist_ok=True)
                out = os.path.join(RAW, name[:-4] + ".ogg")
                subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", tmp.name, "-c:a", "libvorbis", "-q:a", "3", out], check=True)
            spk = f"  alto-falante {speaker_loudness(y):6.1f}" if name.startswith("inst_tambor_") else ""
            print(f"{d + '/' + name:36s} {before:6.1f} -> {after:6.1f} LUFS  pico {20 * np.log10(np.abs(y).max() + 1e-9):5.1f} dB{spk}")


if __name__ == "__main__":
    main()
