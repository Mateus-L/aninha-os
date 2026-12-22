#!/usr/bin/env python3
"""Prepara os sons reais de emojis e bichinhos das Bolhas (B5 v2) a partir do BigSoundBank (CC0).

Originais do BigSoundBank e do Freesound, todos CC0 (dominio publico): credito nao e obrigatorio,
mas fica registrado em docs/CREDITOS_SONS.md. Os originais nao vao para o repositorio.

Para cada som: decodifica, recorta o trecho mais forte (janela maxima), fade curto, normaliza
volume (RMS alvo + teto de pico) e grava WAV mono 22 kHz em resources/audio/sons/.
Uso: prepare_sounds.py <dir_com_os_ogg_originais> <dir_saida_wav> [--png dir]
"""
import os
import subprocess
import sys

import numpy as np

SR = 22050

# nome final -> (arquivo de origem, janela max em s, descricao)
# bsb_<id> = BigSoundBank (https://bigsoundbank.com/UPLOAD/ogg/<id>.ogg), CC0
# fs_<id>  = Freesound (https://freesound.org/s/<id>/), CC0 (preview HQ)
# v0.4.2: o responsavel aprovou amor, boing, surpresa e brilho; o resto foi trocado por sons leves e simples.
SOUNDS = {
    "emo_risada":   ("fs_19260.mp3", 1.00, "Freesound 19260 'cute giggles' (martian): risadinha curta"),
    "emo_brilho":   ("bsb_2087.ogg", 1.20, "BigSoundBank 2087 Chimes 'butterfly' #1 (aprovado)"),
    "emo_beijo":    ("fs_444493.mp3", 0.70, "Freesound 444493 'Cartoon Smooch' (Breviceps)"),
    "emo_boing":    ("bsb_2284.ogg", 1.20, "BigSoundBank 2284 Boing Cartoon #8 (aprovado)"),
    "emo_festa":    ("fs_323703.mp3", 0.60, "Freesound 323703 'funny yay' (Reitanna)"),
    "emo_amor":     ("bsb_0178.ogg", 1.30, "BigSoundBank 0178 Kisses #1, 3 beijinhos em sequencia (aprovado)"),
    "emo_surpresa": ("bsb_3534.ogg", 2.10, "BigSoundBank 3534 Surprise Exclamation (aprovado)"),
    "bicho_gato":     ("fs_448084.mp3", 0.80, "Freesound 448084 'Cute Kitten Meow' (Breviceps)"),
    "bicho_cachorro": ("fs_427167.mp3", 0.70, "Freesound 427167 'Perrito Guau Tierno' (Caap)"),
    "bicho_cabra":    ("fs_171152.mp3", 0.80, "Freesound 171152 'sheep 1' (esperar): 'mee' imitado"),
    "bicho_vaca":     ("fs_275154.mp3", 1.70, "Freesound 275154 'Moo.wav' (Bird_man)"),
    "bicho_porco":    ("fs_442906.mp3", 0.90, "Freesound 442906 'Pig Oink' (qubodup)"),
    "bicho_pato":     ("fs_445960.mp3", 0.60, "Freesound 445960 'Cartoon - Duck Quack' (Breviceps)"),
    "bicho_galinha":  ("fs_607245.mp3", 0.98, "Freesound 607245 'Chicken' (D4XX): so os 4 'co-co' iniciais, sem o grito final"),
}


def load(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
                         check=True, capture_output=True).stdout
    return np.frombuffer(raw, dtype=np.float32).copy()


def best_window(x, win_s):
    """Inicio do trecho de win_s segundos com mais energia, comecando logo antes do primeiro ataque dele."""
    n = int(win_s * SR)
    if len(x) <= n:
        return 0, len(x)
    e = np.convolve(x * x, np.ones(512) / 512, mode="same")
    cs = np.concatenate([[0], np.cumsum(e)])
    sums = cs[n:] - cs[:-n]
    start = int(np.argmax(sums))
    # recua ate o silencio antes do ataque (no maximo 120 ms), para nao cortar o comeco do som
    thr = np.max(e[start:start + n]) * 0.02
    back = start
    while back > 0 and start - back < int(0.12 * SR) and e[back] > thr:
        back -= 1
    return back, min(len(x), back + n)


def trim_tail(x, rel=0.012):
    env = np.abs(x)
    idx = np.where(env > env.max() * rel)[0]
    if len(idx) == 0:
        return x
    a = max(0, idx[0] - int(0.01 * SR))
    b = min(len(x), idx[-1] + int(0.06 * SR))
    return x[a:b]


def finish(x):
    x = x - np.mean(x)
    x = trim_tail(x)
    fi, fo = int(0.008 * SR), min(int(0.08 * SR), len(x) // 4)
    x[:fi] *= np.linspace(0, 1, fi)
    x[-fo:] *= np.linspace(1, 0, fo)
    # volume parecido entre os sons: RMS do trecho ativo ~ -17 dBFS, pico maximo -1 dBFS
    active = x[np.abs(x) > np.abs(x).max() * 0.05]
    rms = np.sqrt(np.mean(active ** 2)) if len(active) else 1e-3
    x = x * (10 ** (-17 / 20) / rms)
    peak = np.abs(x).max()
    if peak > 0.89:
        x = x * (0.89 / peak)
    return x


def hits(x, max_hits, min_gap=0.25):
    """Recorta os N estalos mais fortes (beijinhos) para montar sequencias."""
    e = np.convolve(np.abs(x), np.ones(64) / 64, mode="same")
    order = np.argsort(e)[::-1]
    picks = []
    for i in order:
        if all(abs(i - j) > min_gap * SR for j in picks):
            picks.append(i)
        if len(picks) == max_hits:
            break
    out = []
    for c in sorted(picks):
        a, b = max(0, c - int(0.05 * SR)), min(len(x), c + int(0.12 * SR))
        out.append(x[a:b])
    return out


def compose(name, src):
    """Sons montados a partir de mais de um trecho (cada um CC0, BigSoundBank)."""
    if name == "bicho_galinha":
        return load(os.path.join(src, "fs_607245.mp3"))[: int(0.98 * SR)].copy()
    if name == "emo_amor":
        parts = hits(load(os.path.join(src, "bsb_0178.ogg")), 3)
        gap = np.zeros(int(0.09 * SR))
        seq = []
        for k, p in enumerate(parts):
            seq += [p / (np.abs(p).max() or 1) * (0.8 + 0.1 * k), gap]
        return np.concatenate(seq)
    return None


def save(path, x):
    import wave
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype(np.int16).tobytes())


if __name__ == "__main__":
    src, out = sys.argv[1], sys.argv[2]
    png = sys.argv[sys.argv.index("--png") + 1] if "--png" in sys.argv else None
    os.makedirs(out, exist_ok=True)
    for name, (sid, win, desc) in SOUNDS.items():
        x = load(os.path.join(src, sid))
        c = compose(name, src)
        if c is not None:
            a, b = 0, len(x)
            y = finish(c)
        else:
            a, b = best_window(x, win)
            y = finish(x[a:b].copy())
        save(os.path.join(out, name + ".wav"), y)
        print(f"{name:16s} {sid}  {len(x)/SR:5.2f}s -> {len(y)/SR:4.2f}s  (recorte {a/SR:.2f}-{b/SR:.2f})  {desc}")
        if png:
            import matplotlib
            matplotlib.use("Agg")
            import matplotlib.pyplot as plt
            fig, ax = plt.subplots(2, 1, figsize=(6, 3))
            t = np.arange(len(x)) / SR
            ax[0].plot(t, x, lw=0.3); ax[0].axvspan(a / SR, b / SR, color="orange", alpha=0.3); ax[0].set_title(f"{name} ({sid})", fontsize=8)
            ax[1].specgram(y, Fs=SR, NFFT=512, noverlap=384, cmap="magma"); ax[1].set_ylim(0, 8000)
            for a_ in ax: a_.tick_params(labelsize=6)
            fig.tight_layout(); fig.savefig(os.path.join(png, name + ".png"), dpi=70); plt.close(fig)
