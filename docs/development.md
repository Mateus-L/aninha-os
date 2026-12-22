# Development

No Gradle. The build is `scripts/build.sh` (see [architecture](architecture.md) for why).

## Requirements

- JDK 17+ (`javac`, `jarsigner`, `keytool`) — the code is compiled with `-source 8 -target 8`.
- `TOOLS_DIR` (default `~/tools`) containing:
  - `aapt2_64` — Linux aapt2 (e.g. the prebuilt shipped with Apktool 2.10.0)
  - `a17.jar` — `android.jar` stubs of **API 17**
  - `r8.jar` — D8/R8 from the Android SDK command-line tools or Android Studio
- Python 3 for `scripts/zipalign.py` (pure Python).

## Commands

```bash
bash scripts/test.sh                         # JVM tests of all pure logic (JDK only)
TOOLS_DIR=~/tools bash scripts/check_compile.sh   # aapt2 + javac against API 17, no dex/sign
TOOLS_DIR=~/tools bash scripts/build.sh      # -> build/AninhaOS.apk
ANINHA_PUBLIC=1 TOOLS_DIR=~/tools bash scripts/build.sh   # ignore a private/ family layer if present
```

The first `build.sh` creates `keystore/aninha-release.jks` + `keystore/keystore.properties`.
Both are git-ignored. **Back them up.**

## Code conventions

- Pure logic in `*Logic`/`*Rule`/`*Math` classes without Android imports, covered by `tests/RunTests.java`.
- Every user-visible string goes through `L.t("português", "English")`.
- Every child screen extends `core/KidActivity`.
- No new permissions without an ADR-style note in the PR (the app has no `INTERNET` on purpose).
- No third-party libraries.

## Audio

| What | Script |
|---|---|
| Letters/words/syllables/phrases (pt + en), shipped | ElevenLabs (eleven_v4; voices Yasmin Alves pt-BR, Anna en-US): one batch per language from `scripts/eleven_batch.json`, cut with `scripts/split_batch_voice.py` → `resources/audio/letras{,_en}` |
| Same clips, offline alternative (Apache-2.0) | `scripts/make_letter_voices.py <kokoro_model_dir>` (Kokoro) |
| Background music, xylophone, instruments | `scripts/make_music.py`, `scripts/make_instruments.py` |
| Loudness to −20 LUFS + OGG into `res/raw` | `scripts/audio_to_ogg.py letras letras_en ...` |

Shipped voices: ElevenLabs, free plan (non-commercial, attribution; see NOTICE). Texts are written as
spoken ("Ene, de navio!", "Bó!"), because the model takes no Portuguese phonemes. The offline Kokoro
script uses espeak-ng phonemes through `piper-tts` with manual fixes.

## QA shortcuts (adb only)

Documented at the top of `library/AdminProvider.java` (open a game level, simulate charging, set
bedtime, change language...).
