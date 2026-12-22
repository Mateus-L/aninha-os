# Customization (family layer)

The public build is neutral: greetings without a name, "Parents' area", and the Letters game uses
universal words (MAMÃE, PAPAI, VOVÓ, VOVÔ, BEBÊ / MOM, DAD, BABY); letters are in alphabetical order (A–Z).

Research on early literacy suggests starting with the **child's own name**. You can add it in a
private layer that is merged at build time and never needs to be published:

```
private/
├── res/raw/
│   ├── familia.properties
│   ├── nome_lia.ogg          # "Li, a. Lia!"  (pt)
│   ├── nome_lia_en.ogg       # same, English voice (optional)
│   ├── fala_parabens3.ogg    # optional: "Parabéns, Lia!" replaces the neutral clip
│   └── voz_10min.ogg         # optional: "Ei, Lia! ..." replaces the neutral warning
└── voices.py                 # optional: definitions for scripts/make_letter_voices.py
```

`familia.properties` (UTF-8):

```properties
crianca=Lia
area_pais.pt=Área da mamãe Bia
area_pais.en=Mommy Bia's area
palavras.pt=LIA:nome_lia
palavras.en=LIA:nome_lia
# optional: put the letters of the name first (default: A, B, C ... Z)
# letras.pt=LIAEOUBCDFGMNPSV
```

| Key | Effect |
|---|---|
| `crianca` | Name in greetings ("Bom dia, Lia!") and in the parents' area texts. |
| `area_pais.pt/.en` | Title of the parents' area. |
| `palavras.pt/.en` | `WORD:clip` list shown first in the *Words* mode (with a star). In English the clip `<clip>_en` is played. Letters must exist in that language's letter set. |
| `letras.pt/.en` | Optional letter order for the Letters mode (default alphabetical). Unknown letters are ignored; missing ones are appended in alphabetical order. |

Any file in `private/res` with the same name as a public resource **replaces** it in the APK
(aapt2 overlay). Build with `ANINHA_PUBLIC=1` to ignore the layer.

`private/` is in `.gitignore` of the public repository. If you keep your own fork, keep it private
or keep `private/` out of it.

## Generating voice clips

Add entries to `private/voices.py`:

```python
PRIVATE = {
    "nome_lia": ("ph", "lˈi, ˈa. lˈiɐ!", "pt"),     # IPA phonemes (espeak-ng style)
    "nome_lia_en": ("ph", "lˈiː, ˈɑː. lˈiːə!", "en"),
    "fala_parabens3": ("txt", "Parabéns, Lia!", "pt"),
}
```

then `python3 scripts/make_letter_voices.py <kokoro_dir> private/nome_lia ...` and
`ANINHA_PRIVATE=1 python3 scripts/audio_to_ogg.py letras`. Recording a parent's own voice
(OGG, mono) works too and is even better for the child.
