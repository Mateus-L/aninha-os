# Aninha OS

**A gentle, offline "operating system" for toddlers, built on top of an old Android tablet.**
Big friendly buttons, small games made for 2–4 year-olds, early-literacy activities with real voices,
bedtime and screen-time limits, and a parents' area behind a PIN. No ads, no accounts, no internet
permission.

[Português (Brasil)](README.pt-BR.md)

![Aninha OS in 15 seconds](docs/media/aninha-os-demo.gif)

▶️ **[45-second video with sound](docs/media/aninha-os-45s.mp4)** — recorded on the real tablet.
🌐 **Project page:** [mateus-l.github.io/aninha-os](https://mateus-l.github.io/aninha-os/)

> **Status: personal project, shared as-is, free and non-profit.** It was built by a father for his
> daughter and tested daily on **one** device: Samsung Galaxy Tab 3 Lite (SM-T111M), stock
> **Android 4.2.2 (API 17)**. Other devices are untested. Read [compatibility](docs/compatibility.md)
> before installing.

---

## Contents

- [What it does](#what-it-does)
- [How it works (in one minute)](#how-it-works-in-one-minute)
- [Step by step: put Aninha OS on your tablet](#step-by-step-put-aninha-os-on-your-tablet)
- [Doing it with Claude (recommended)](#doing-it-with-claude-recommended)
- [Personalising for your family](#personalising-for-your-family)
- [Updating, backing up and removing](#updating-backing-up-and-removing)
- [Privacy and safety](#privacy-and-safety)
- [Documentation](#documentation)
- [License and credits](#license-and-credits)

## What it does

| | |
|---|---|
| **Home** | Replaces the Android home screen. Three big tiles: Games, Bedtime, Photos & videos. Each tile has an icon and a name. |
| **Opening** | After each boot, a calm starry sky waits until the tablet has finished loading, then the animated opening plays in full (sun, letters, kitty, balloons). |
| **Games (built in)** | Bubbles, Memory (gets harder only after 3 wins at each size), Paint, Xylophone, Path, Kitty (virtual pet: feed, bath, sleep), Blocks (shape puzzles), Toys (fidget panel), Car, **Letters**. All drawn in code, all offline. |
| **Letters (early literacy)** | Four corners: **Letters** (the whole alphabet A–Z, a picture for each letter: "A, de avião!" / "A is for apple!"), **My name** (family words), **Balloons** (pop syllables to build a word) and **Sounds** (the *sound* of each letter with a scene that makes it: Z = the bee's "zzz", V = the fan's "vvv"). Tapping a letter says its name **and** its sound. |
| **Your games** | Parents can show up to 20 installed apps on the Games screen. |
| **Photos & videos** | Plays cartoons/videos from an `Aninha` folder on the SD card ([guide](docs/sd-media.md)). Every video starts from the beginning. |
| **Screen time** | Session limit with friendly voice warnings at 10 and 5 minutes, then a rest screen until a parent enters the PIN. The screen turns off after the tablet's normal timeout. |
| **Bedtime** | During the configured window only a calm sleepy-kitty screen is available. |
| **Parents' area** | Hold the lock in the top-left corner for 2 s → PIN → language, games, time limits, bedtime, Wi-Fi, volume cap, brightness, weekly usage summary, activity log. |
| **Languages** | Portuguese (default) and English, chosen in the parents' area. A bilingual first-run notice explains how to get there. |

Honest limits are listed in [parental controls](docs/parental-controls.md): this is a child-friendly
shell, **not** a security product.

## How it works (in one minute)

- **One Android app** (`br.aninhaos.app`) that you set as the tablet's *Home* app. It is not a ROM:
  nothing in Android is replaced, and you can always go back.
- **Java, no libraries, no Gradle.** A small shell script compiles against Android 4.2 (API 17) and
  produces a signed APK. The whole UI (icons, games, illustrations) is drawn with `Canvas` in code.
- **Sounds and voices are files in the APK** (`res/raw/*.ogg`): CC0 sound effects, music and
  instruments synthesised by the project's scripts, and voice clips generated with ElevenLabs.
- **No internet permission.** Usage data never leaves the device.
- Pure logic (rules for games, time limits, literacy content) lives in Android-free classes covered
  by ~270 JVM tests (`bash scripts/test.sh`).

More in [architecture](docs/architecture.md).

## Step by step: put Aninha OS on your tablet

Time: about one hour the first time. You need an Android tablet (4.2–4.4 is what it was designed
for), its USB cable and a computer with **Linux, macOS or Windows with WSL** (the build tools used
here are Linux binaries).

### 1. Prepare the tablet

1. Charge it and, if possible, reset it to factory settings (a clean start avoids surprises).
2. Enable **Developer options**: *Settings → About device* → tap **Build number** 7 times.
3. In *Developer options*, turn on **USB debugging**. Leave **Stay awake** *off* (otherwise the
   screen never turns off while charging).
4. Connect it to the computer and accept the **"Allow USB debugging?"** prompt on the tablet.

### 2. Prepare the computer

1. Install **JDK 17+** (`javac`, `jarsigner`, `keytool`), **Python 3** and **git**.
2. Install the [Android SDK command-line tools](https://developer.android.com/studio#command-line-tools-only),
   then:
   ```bash
   sdkmanager "platform-tools" "platforms;android-17" "build-tools;34.0.0"
   ```
3. Put the three build tools in one folder (`~/tools` by default):
   ```bash
   mkdir -p ~/tools
   cp "$ANDROID_HOME/build-tools/34.0.0/aapt2"            ~/tools/aapt2_64
   cp "$ANDROID_HOME/platforms/android-17/android.jar"    ~/tools/a17.jar
   cp "$ANDROID_HOME/build-tools/34.0.0/lib/d8.jar"       ~/tools/r8.jar
   ```
4. Check that the tablet is visible: `adb devices` must list it as `device`.

### 3. Get the code and build

```bash
git clone https://github.com/Mateus-L/aninha-os.git && cd aninha-os
bash scripts/test.sh                              # pure-logic tests, needs only the JDK
TOOLS_DIR=~/tools bash scripts/check_compile.sh   # fast compile check against API 17
TOOLS_DIR=~/tools bash scripts/build.sh           # -> build/AninhaOS.apk
```

The first build creates **your** signing key in `keystore/` (git-ignored). **Back it up now**:
without it, future updates require uninstalling, which erases progress and the PIN.

### 4. Install and make it the Home app

```bash
adb install -r build/AninhaOS.apk
```

Press the tablet's Home button and choose **Aninha OS → Always**.

### 5. First run

1. The opening plays (on later boots it waits for the tablet to finish loading).
2. A notice in Portuguese and English shows how to open the parents' area: **hold the lock in the
   top-left corner for 2 seconds**.
3. Create a 4-digit PIN (avoid 1234/0000), choose the language, then set games, screen time and bedtime.

### 6. Optional extras

- **Cartoons on the SD card:** an `Aninha` folder with one sub-folder per category, MP4/H.264
  ([sd-media](docs/sd-media.md)).
- **Show installed games:** in the parents' area, or from the computer:
  `adb shell content insert --uri content://br.aninhaos.app.admin/jogos --bind pkg:s:com.example.game`
  (more adb keys in [installation](docs/installation.md)).
- **Remove distractions:** turn off Bluetooth, location and mobile data; keep Wi-Fi only if you need it.
  Hiding the Android status bar, removing system apps or flashing ROMs are device-specific and can
  brick a tablet: they are **not** part of these instructions.

## Doing it with Claude (recommended)

This project was designed, coded, tested and documented together with
[Claude](https://claude.ai) (Anthropic's AI assistant), working in a terminal with the tablet
connected over USB. That is also the easiest way to adapt it to **your** tablet: Claude can read
these docs and the code, run `adb` and the build, read the errors, and change the code for your
screen size or Android version — while you stay in charge of every decision.

Suggested setup: open a terminal **in the repository folder** with the tablet connected, start
[Claude Code](https://code.claude.com/docs/en/overview) (`claude`) and ask, one step at a time. The repository has a
[`CLAUDE.md`](CLAUDE.md) with the project's commands and rules, which Claude Code reads automatically:

```text
1. "Read README.md and docs/. My tablet is <model, Android version>. Is it compatible?
    What could break? Don't change anything yet."
2. "Check my computer: JDK, Python, adb, and the three files in ~/tools. Tell me what is missing
    and how to install it."
3. "Run the tests and build the APK. If something fails, explain why before fixing it."
4. "Install it on the tablet (adb devices shows it) and tell me how to make it the Home app."
5. "Help me add my child's name in a private layer (docs/customization.md). Keep it out of git."
6. "The layout looks wrong on my 10-inch tablet: take a screenshot with adb and propose a fix."
```

Good habits (with any assistant):

- **Ask for a plan first**, then approve each step. Read commands that touch the device before they run.
- **Back up** `keystore/` and anything on the tablet you care about before big changes.
- **Never share** your PIN, keystore passwords or API keys in a chat.
- Keep anything with your child's name, photos or voice **out of git** (the `private/` layer is
  ignored on purpose) and never publish footage that shows a child.
- Be extra careful with anything that needs root, recovery mode or flashing: ask for the risks and a
  way back *before* doing it.

## Personalising for your family

The public build is neutral (no child name, "Parents' area", universal words such as MAMÃE/PAPAI,
MOM/DAD). A private layer adds your child's name, custom words for the Letters game, your own voice
clips and a custom name for the parents' area. It is merged at build time and never needs to be
published: [customization](docs/customization.md). `ANINHA_PUBLIC=1` builds without it.

## Updating, backing up and removing

- **Update:** pull the new code, build again with the **same** `keystore/`, then `adb install -r build/AninhaOS.apk`.
  Progress, PIN and settings are kept.
- **Back up:** `keystore/` (signing key) and, if you use it, `private/`.
- **Remove:** Android Settings → Applications → Aninha OS → *Clear defaults* (to pick another Home), or
  `adb uninstall br.aninhaos.app` (erases its data).

## Privacy and safety

- No `INTERNET` permission: the app cannot send anything anywhere.
- Usage statistics (screen-on minutes per day) stay on the device and are deleted after 8 weeks.
- The adb "admin port" only answers the adb shell (USB debugging with RSA confirmation) or root.
- The camera screen is not linked from the home screen; if you enable it, photos stay in the app's
  private storage.
- The app has no screen recording or screenshot feature. The demo videos in this repository never
  show a child.
- See [SECURITY.md](SECURITY.md) to report a problem.

### Permissions and why

| Permission | Why |
|---|---|
| `CAMERA`, `WRITE_EXTERNAL_STORAGE` (≤ API 18) | Optional camera screen, off the home screen; photos stay in the app's own folder. |
| `READ_EXTERNAL_STORAGE` | Cartoons and photos from the `Aninha` folder on the SD card. |
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE` | Wi-Fi switch in the parents' area (turns itself off after 30 min). |
| `DISABLE_KEYGUARD`, `RECEIVE_BOOT_COMPLETED` | Child-friendly lock screen and starting after a reboot (only without an Android password). |
| `SYSTEM_ALERT_WINDOW` | The friendly "a few minutes left" bubble over installed games. |
| `WRITE_SETTINGS` | Screen brightness in the parents' area. |
| `WAKE_LOCK` | Bedtime music keeps playing with the screen off (CPU only). |
| `GET_TASKS`, `REORDER_TASKS` | Weekly summary (which screen is in front) and bringing the child back from the recent-apps list. |
| `KILL_BACKGROUND_PROCESSES` | Closing games left open in the background (never the one in use). |

No `INTERNET`, no accounts, no analytics, no screen recording or screenshots.

## Documentation

- [Architecture](docs/architecture.md) · [Development](docs/development.md) (build, audio, tests)
- [Installation](docs/installation.md) · [Compatibility](docs/compatibility.md) · [Troubleshooting](docs/troubleshooting.md)
- [Parental controls and their limits](docs/parental-controls.md) · [SD-card videos](docs/sd-media.md)
- [Customization](docs/customization.md) · [Boot animation](docs/boot-animation.md)
- [Early-literacy design notes](docs/early-literacy.md) · [Sound credits (pt-BR)](docs/sound-credits.pt-BR.md)
- [Contributing](CONTRIBUTING.md) · [Changelog](CHANGELOG.md)

## License and credits

- **Code:** [Apache-2.0](LICENSE).
- **Sound effects:** CC0 (Freesound, BigSoundBank) — list in [sound credits](docs/sound-credits.pt-BR.md).
- **Music and instruments:** synthesised by the project's own scripts (public-domain melodies or
  original compositions), same license as the code.
- **Voices: generated with [ElevenLabs](https://elevenlabs.io)** (free plan: non-commercial use,
  attribution required — the clips are **not** under Apache-2.0). For commercial use, replace them,
  e.g. with `scripts/make_letter_voices.py` (offline Kokoro voices) or your own recordings. See [NOTICE](NOTICE).
- Created by [Mateus Leal](https://github.com/Mateus-L), built with the help of [Claude](https://claude.ai) by Anthropic.
