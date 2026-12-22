# Aninha OS — notes for Claude (and other coding assistants)

Child-friendly Android home screen for old tablets. Java 8 source, API 17, **no Gradle, no libraries,
no INTERNET permission**. Read `README.md` and `docs/` first.

## Commands

```bash
bash scripts/test.sh                               # JVM tests of the pure logic (JDK only) — run after every change
TOOLS_DIR=~/tools bash scripts/check_compile.sh    # aapt2 + javac against API 17 (fast)
TOOLS_DIR=~/tools bash scripts/build.sh            # signed APK -> build/AninhaOS.apk
adb install -r build/AninhaOS.apk                  # install/update (same keystore keeps the data)
```

`~/tools` needs `aapt2_64`, `a17.jar` (android.jar API 17) and `r8.jar` (d8.jar from build-tools); see README step 2.

## Code rules

- Pure logic goes in `*Logic` / `*Rule` / `*Math` classes with no Android imports, with tests in `tests/RunTests.java`.
- Every visible string: `L.t("português", "English")`. Every child screen extends `core/KidActivity`.
- Drawings are code (`Canvas`), no image assets; avoid `canvas.scale`/`clipPath` on Android 4.2.
- No new permissions, no network, no third-party libraries without the user's explicit decision.
- Sounds/voices are `res/raw/*.ogg`, levelled with `scripts/audio_to_ogg.py`.

## Safety rules when working on a real tablet

- Explain the plan and ask before anything that changes the device: installing, settings, deleting files.
- Never `adb reboot recovery`, never flash, never remove system apps, never use root unless the user asks
  and understands the risk and the way back.
- Never type or store the parents' PIN, keystore passwords or API keys. Do not commit `keystore/` or `private/`.
- Never record, save or publish anything that shows a child (photos, camera, videos from the SD card).
- Do not add screen recording, screenshots, analytics or any way for data to leave the device.
- Drawings must never allow an offensive reading (e.g. a hand with a single raised finger).
