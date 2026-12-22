# Architecture

Aninha OS is a single Android app (`br.aninhaos.app`, min/target SDK 17) with **no third-party
libraries**. Everything — icons, illustrations, games, animations — is drawn with `Canvas` in Java.

```
app/src/main/java/br/aninhaos/app/
├── launcher/   HomeActivity (HOME intent), Opening/OpeningView (boot opening), WelcomeView (first-run notice)
├── library/    GamesActivity (built-in + allowed games), GamePolicy, Paging, AdminProvider (adb-only admin port)
├── games/      one Activity + one pure *Logic class per game (Letters, Blocks, Pet, Car, Path, ...)
├── lock/       LockService (foreground service), LockActivity, ScreenTime/SessionClock, Bedtime*, TimeUp*,
│               UsageSampler, BackgroundCleaner, BootReceiver
├── parental/   PinActivity, PinHasher (PBKDF2), PinLockout, ParentalActivity, AppPickerActivity, WeekChart
├── media/      MediaActivity, MediaScanner/MediaStorage (SD folder), PlayerActivity, ViewerActivity
├── camera/     CameraActivity (not linked from Home in this version)
└── core/       KidActivity (base of child screens), L (pt/en strings), Family (optional family layer),
                Prefs, Db (SQLite: games, audit log, usage), Sound, Voice, Theme, Icons, Widgets
```

## Key decisions

| Topic | Decision | Why |
|---|---|---|
| Build | Plain shell script (`scripts/build.sh`): aapt2 → javac (`-source 8`, bootclasspath API 17) → D8 → zipalign → v1 signing | Gradle/AGP were not reachable in the original build environment; also keeps the build tiny and auditable. |
| Signing | v1 (JAR) with SHA1withRSA | Android 4.2 does not accept SHA-256 v1 signatures. |
| API level | Compile against the API 17 stub jar | Any newer API simply does not compile ("NewApi" by construction). |
| Testing | `tests/RunTests.java`: plain JVM tests for every pure logic class (no Android needed) | Fast, runs anywhere with a JDK. |
| Network | No `INTERNET` permission | Privacy by construction. The parents' area can turn Wi‑Fi on for 30 minutes (for other apps or updates); it turns itself off. |
| PIN | PBKDF2WithHmacSHA1, 16-byte salt, iterations calibrated on device (~400 ms), constant-time compare, progressive lockout (4 free attempts, then 30 s doubling up to 15 min) | SHA-256 PBKDF2 needs API 26. |
| Admin port | `AdminProvider` exported but every call requires the caller UID to be the adb shell (2000) or root (0) | Lets a parent with an authorised computer manage games/time without the UI; no installed app can use it. |
| Child screens | All extend `KidActivity`: fullscreen, volume cap, bedtime/screen-time checks on resume, language reload | One place for the rules. |
| Time limits | `ScreenTime` counts wall-clock time of the session, also with the screen off or the tablet powered off | A reboot must not reset the limit. |
| i18n | `L.t(pt, en)` inline pairs; voice clips use the same name with `_en` suffix | No resource qualifiers needed; the language is an in-app setting, independent of the system locale. |
| Family layer | Optional `private/res` overlay (aapt2 `-R`) with `familia.properties` + voice clips | The public repo stays neutral; a family keeps its child's name out of git history it publishes. |

## Child flow

```
boot → BootReceiver → LockService → LockActivity ("drag the star") → HomeActivity
HomeActivity → Games | Bedtime | Photos & videos
lock icon (hold 2 s) → PinActivity → ParentalActivity
LockService tick → warnings at 10/5 min → TimeUpActivity (PIN releases a new session)
bedtime window → BedtimeActivity over every child screen
```

## Data

- `SharedPreferences`: settings, game progress, language, first-run flag.
- SQLite (`Db`): allowed games, audit log (last events shown in the parents' area), daily usage (8 weeks).
- Nothing leaves the device.
