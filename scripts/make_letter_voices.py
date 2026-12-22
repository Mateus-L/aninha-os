#!/usr/bin/env python3
"""Gera as falas do jogo "Letras" (v0.8.0) com a mesma voz dos avisos (Kokoro-82M, voz pf_dora, pt-BR, offline).

Decisao (14/12): a familia pediu um jogo de alfabetizacao; sem voz nao ha como apresentar o nome das letras,
os sons e as silabas para uma crianca que nao le. A familia pode trocar QUALQUER fala pela propria voz:
gravar Android/data/br.aninhaos.app/files/sons/<nome>.ogg no tablet (tem prioridade - ver core/Voice).

v0.8.3 (familia: "algumas letras e vogais com som bem estranho"): o leitor de fonemas que vem com o kokoro-onnx
troca sons do portugues por sons de outras linguas ("Ene" -> "eny", com o "u" frances; o "a" final -> "ae" do
ingles "cat"; "lh" -> "lj"). Agora TODO texto passa pelo espeak-ng do piper-tts (pt-br, fonemas corretos do
Brasil: e final -> I, a final -> 6 (ɐ), lh -> ʎ, nh -> ɲ, l final -> w, r forte -> x) e vai como fonemas para o
Kokoro. Sem o efeito de tom (asetrate/atempo), que deixava as falas curtas "metalicas".
Letras e silabas isoladas: fonemas escritos a mao, tonicos. Pronuncia do Brasil: nome das letras como na escola.
pip install kokoro-onnx piper-tts soundfile

v0.9.0 (idioma e projeto publico):
  - publico (neutro, serve para qualquer familia) -> resources/audio/letras (pt) e resources/audio/letras_en (en,
    arquivos "<nome>_en"; voz af_heart do Kokoro, ingles americano). Tambem os avisos de tempo (voz_*), que antes
    vinham do make_voice.py com o efeito de tom.
  - familia (nome da crianca) -> private/resources/audio/letras (fica so no repositorio da familia).

Uso: make_letter_voices.py <dir_modelo> [nomes...]
     depois: scripts/audio_to_ogg.py letras letras_en ; ANINHA_PRIVATE=1 scripts/audio_to_ogg.py letras
"""
import os
import subprocess
import sys

import numpy as np
import soundfile as sf

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "resources", "audio", "letras")
OUT_EN = os.path.join(ROOT, "resources", "audio", "letras_en")
OUT_PRIV = os.path.join(ROOT, "private", "resources", "audio", "letras")
VOICE = "pf_dora"
VOICE_EN = "af_heart"
SPEED = 0.88          # frases
SPEED_SHORT = 0.80    # letras e silabas sozinhas: um pouco mais devagar e claras
SR_OUT = 22050

# Letras: arquivo -> (fonemas do nome da letra, palavra-chave)
LETTERS = {
    "a": ("ˈa", "abelha"), "n": ("ˈẽnɪ", "navio"), "s": ("ˈɛsɪ", "sol"), "o": ("ˈɔ", "ovo"),
    "f": ("ˈɛfɪ", "flor"), "i": ("ˈi", "ilha"), "e": ("ˈɛ", "estrela"), "u": ("ˈu", "uva"),
    "b": ("bˈe", "bola"), "c": ("sˈe", "casa"), "d": ("dˈe", "dado"), "g": ("ʒˈe", "gato"),
    "l": ("ˈɛlɪ", "lua"), "m": ("ˈẽmɪ", "maçã"), "p": ("pˈe", "pato"), "v": ("vˈe", "vaca"),
}
WORDS = ["abelha", "navio", "sol", "ovo", "flor", "ilha", "estrela", "uva", "bola", "casa", "dado", "gato", "lua",
         "maçã", "pato", "vaca", "banana", "peixe"]
ASCII = {"maçã": "maca"}
# Silabas (fonemas, tonicas para soarem claras sozinhas)
SYLL = {
    "bo": "bˈɔ", "la": "lˈa", "ga": "ɡˈa", "to": "tˈo", "pa": "pˈa", "ca": "kˈa", "sa": "zˈa", "lu": "lˈu",
    "a": "ˈa", "u": "ˈu", "va": "vˈa", "o": "ˈo", "vo": "vˈo", "be": "bˈe", "lha": "ʎˈa", "ma": "mˈa",
    "ca2": "sˈɐ̃", "ba": "bˈa", "na": "nˈa", "pei": "pˈeɪ", "xe": "ʃˈi", "da": "dˈa", "do": "dˈo",
}
# Palavras da familia (universais): lidas em silabas e depois inteiras
NAMES = {
    "nome_mamae": ("ph", "mˈa, mˈɐ̃j. mamˈɐ̃j!"),
    "nome_papai": ("ph", "pˈa, pˈaj. papˈaj!"),
    "nome_vovoa": ("ph", "vˈo, vˈɔ. vovˈɔ!"),
    "nome_vovoo": ("ph", "vˈo, vˈo. vovˈo!"),
    "nome_bebe": ("ph", "bˈe, bˈe. bebˈe!"),
}
PHRASES = {
    "fala_parabens1": "Muito bem!",
    "fala_parabens2": "Isso mesmo!",
    "fala_parabens3": "Parabéns! Que legal!",
    "fala_parabens4": "Uhuu! Você conseguiu!",
    "fala_letras": "Vamos conhecer as letras?",
    "fala_nome": "Vamos montar as palavras?",
    "fala_baloes": "Vamos estourar os balões?",
    # avisos do tempo de uso (LockService)
    "voz_10min": "Ei! Faltam dez minutinhos para a hora de descansar.",
    "voz_5min": "Faltam só cinco minutinhos! Vamos terminando a brincadeira?",
    "voz_descansar": "Hora de descansar! Você brincou muito bem. Até daqui a pouco!",
}

# ---- Ingles (en-us). Letras e silabas: fonemas a mao (o leitor le "A" como o artigo "uh"). ----
LETTERS_EN = {
    "a": "ˈeɪ", "b": "bˈiː", "c": "sˈiː", "d": "dˈiː", "e": "ˈiː", "f": "ˈɛf", "g": "dʒˈiː", "h": "ˈeɪtʃ",
    "i": "ˈaɪ", "j": "dʒˈeɪ", "k": "kˈeɪ", "l": "ˈɛl", "m": "ˈɛm", "n": "ˈɛn", "o": "ˈoʊ", "p": "pˈiː",
    "q": "kjˈuː", "r": "ˈɑːɹ", "s": "ˈɛs", "t": "tˈiː", "u": "jˈuː", "v": "vˈiː", "w": "dˈʌbəljuː",
    "x": "ˈɛks", "y": "wˈaɪ", "z": "zˈiː",
}
# letra -> palavra-chave (mesmas figuras do portugues; ver LetterLogic.LETTERS_EN)
KEYWORD_EN = {"a": "apple", "e": "egg", "i": "island", "m": "moon", "b": "ball", "d": "duck", "c": "cat",
              "s": "sun", "f": "fish", "g": "grapes", "h": "house"}
# arquivo da figura (nome em portugues, igual nos dois idiomas) -> palavra em ingles
WORDS_EN = {"abelha": "bee", "navio": "ship", "sol": "sun", "ovo": "egg", "flor": "flower", "ilha": "island",
            "estrela": "star", "uva": "grapes", "bola": "ball", "casa": "house", "dado": "dice", "gato": "cat",
            "lua": "moon", "maca": "apple", "pato": "duck", "vaca": "cow", "banana": "banana", "peixe": "fish",
            "kitty": "kitty", "ducky": "ducky", "bumblebee": "bumblebee"}
SYLL_EN = {"ap": "ˈæp", "ple": "pˈəl", "ba": "bˈɑː", "na": "nˈɑː", "kit": "kˈɪt", "ty": "tˈiː", "flow": "flˈaʊ",
           "er": "ˈɚ", "duck": "dˈʌk", "y": "ˈiː", "is": "ˈaɪ", "land": "lˈænd", "bum": "bˈʌm", "ble": "bˈəl",
           "bee": "bˈiː"}
NAMES_EN = {"nome_mom": ("ph", "mˈɑːm!"), "nome_dad": ("ph", "dˈæd!"), "nome_baby": ("ph", "bˈeɪ, bˈiː. bˈeɪbi!")}
PHRASES_EN = {
    "fala_parabens1": "Great job!",
    "fala_parabens2": "That's right!",
    "fala_parabens3": "Well done!",
    "fala_parabens4": "Woo hoo! You did it!",
    "fala_letras": "Let's meet the letters!",
    "fala_nome": "Let's build the words!",
    "fala_baloes": "Let's pop the balloons!",
    "voz_10min": "Hey! Ten more minutes until rest time.",
    "voz_5min": "Just five more minutes! Let's start wrapping up the game.",
    "voz_descansar": "Time to rest! You played so well. See you soon!",
}

# ---- Camada da familia (private/): falas com o nome da crianca. Ficam em private/voices.py (fora do publico),
# no formato PRIVATE = {"nome_lia": ("ph", "<fonemas>", "pt"), "nome_lia_en": (...,"en"), "fala_parabens3": ("txt", "Parabéns, Lia!", "pt")}
# ("ph+" = fonemas | texto em ingles). Os nomes de arquivo iguais aos publicos substituem os publicos no APK.
PRIVATE = {}
_pv = os.path.join(ROOT, "private", "voices.py")
if os.path.isfile(_pv):
    _ns = {}
    exec(open(_pv, encoding="utf-8").read(), _ns)
    PRIVATE = _ns.get("PRIVATE", {})


_ESPEAK = None


def br(text):
    """Texto -> fonemas do portugues do Brasil (espeak-ng do piper-tts), ajustados ao vocabulario do Kokoro."""
    global _ESPEAK
    if _ESPEAK is None:
        from piper_tts.phonemize_espeak import EspeakPhonemizer
        _ESPEAK = EspeakPhonemizer()
    ph = " ".join("".join(s) for s in _ESPEAK.phonemize("pt-br", text))
    ph = ph.replace("dʒj", "dʒɪ").replace("tʃj", "tʃɪ").replace("ei", "eɪ")
    # sem a semivogal "ʲ" que o espeak poe em "navio" (soa "navi-io") e sem acento secundario "ˌ" nas palavras
    # curtas (dava um "A-BE-lha" com duas silabas fortes)
    return ph.replace("ʲ", "").replace("ˌ", "")


_KOKORO = None


def en(text):
    """Texto -> fonemas do ingles americano (o leitor do kokoro-onnx, que e o certo para o ingles)."""
    return _KOKORO.tokenizer.phonemize(text, "en-us")


def table():
    """nome -> (tipo, fonemas, idioma, pasta)."""
    t = {}
    for k, (ph, word) in LETTERS.items():
        t["letra_" + k] = ("short", ph + "!", "pt", OUT)
        t["letra_" + k + "_de"] = ("ph", ph + ", " + br("de " + word + "!"), "pt", OUT)
    for w in WORDS:
        t["palavra_" + ASCII.get(w, w)] = ("ph", br(w.capitalize() + "!"), "pt", OUT)
    for k, ph in SYLL.items():
        t["silaba_" + k] = ("short", ph + "!", "pt", OUT)
    for k, (kind, ph) in NAMES.items():
        t[k] = (kind, ph, "pt", OUT)
    for k, v in PHRASES.items():
        t[k] = ("ph", br(v), "pt", OUT)
    # ingles: mesmos nomes de arquivo + "_en"
    for k, ph in LETTERS_EN.items():
        t["letra_" + k + "_en"] = ("short", ph + "!", "en", OUT_EN)
        if k in KEYWORD_EN:
            t["letra_" + k + "_de_en"] = ("ph", ph + ", " + en("is for " + KEYWORD_EN[k] + "!"), "en", OUT_EN)
    for k, w in WORDS_EN.items():
        t["palavra_" + k + "_en"] = ("ph", en(w.capitalize() + "!"), "en", OUT_EN)
    for k, ph in SYLL_EN.items():
        t["silaba_" + k + "_en"] = ("short", ph + "!", "en", OUT_EN)
    for k, (kind, ph) in NAMES_EN.items():
        t[k + "_en"] = (kind, ph, "en", OUT_EN)
    for k, v in PHRASES_EN.items():
        t[k + "_en"] = ("ph", en(v), "en", OUT_EN)
    for k, (kind, val, lang) in PRIVATE.items():
        if kind == "txt":
            val = br(val) if lang == "pt" else en(val)
        elif kind == "ph+":
            a, b = val.split("|")
            val = a + en(b)
        t["private/" + k] = ("ph", val, lang, OUT_PRIV)  # mesmo nome de arquivo do publico, outra pasta
    return t


def trim(x, sr, thr=0.008, pad=0.08):
    idx = np.where(np.abs(x) > thr)[0]
    if len(idx) == 0:
        return x
    return x[max(0, idx[0] - int(pad * sr)):min(len(x), idx[-1] + int(pad * sr))]


def main():
    model_dir = sys.argv[1]
    only = set(sys.argv[2:])
    os.makedirs(OUT, exist_ok=True)
    from kokoro_onnx import Kokoro
    global _KOKORO
    k = _KOKORO = Kokoro(os.path.join(model_dir, "kokoro-v1.0.onnx"), os.path.join(model_dir, "voices-v1.0.bin"))
    vocab = set(k.tokenizer.vocab.keys()) if hasattr(k, "tokenizer") else None
    import unicodedata
    for d in (OUT_EN, OUT_PRIV):
        os.makedirs(d, exist_ok=True)
    for key, (kind, val, lang, out) in table().items():
        if only and key not in only:
            continue
        name = key.split("/")[-1]
        val = unicodedata.normalize("NFD", val)  # "ẽ" -> "e" + til combinante (o Kokoro so tem o til solto)
        if vocab:
            lost = set(c for c in val if c not in vocab)
            if lost:
                print(f"  aviso {name}: fonemas fora do vocabulario {lost}")
        samples, sr = k.create(val, voice=VOICE if lang == "pt" else VOICE_EN, speed=SPEED_SHORT if kind == "short" else SPEED,
                               lang="pt-br" if lang == "pt" else "en-us", is_phonemes=True)
        x = trim(np.asarray(samples, dtype=np.float32), sr)
        x = x / (np.max(np.abs(x)) or 1.0) * 0.89
        raw = os.path.join(out, name + ".raw.wav")
        sf.write(raw, x, sr)
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", raw, "-ac", "1", "-ar", str(SR_OUT),
                        os.path.join(out, name + ".wav")], check=True)
        os.remove(raw)
        print(f"{name:22s} {len(x) / sr:4.2f}s  {val}")


if __name__ == "__main__":
    main()
