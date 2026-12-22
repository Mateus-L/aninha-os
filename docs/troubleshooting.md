# Troubleshooting

| Symptom | What to check |
|---|---|
| Home button opens another launcher | Settings → Applications → (other launcher) → Clear defaults, press Home, choose Aninha OS → Always. |
| Update fails with signature error | You built with a different keystore. Use the original `keystore/` (back it up!) or uninstall first (loses data). |
| Opening never shows | It shows on the first home screen of each boot, within ~2 minutes of boot. Force it: `adb shell am start -n br.aninhaos.app/.launcher.HomeActivity --ez abertura true`. |
| Want to see the first-run notice again | `adb shell am start -n br.aninhaos.app/.launcher.HomeActivity --ez boas_vindas true` |
| Video says it does not play | Convert to MP4 (H.264 baseline, AAC) at ≤ 1024×600. See [sd-media](sd-media.md). |
| No voice in games | Check *Music and sounds → Voices* in the parents' area and the volume cap. |
| Forgot the PIN | See [parental controls](parental-controls.md#pin). |
| Logs | `adb logcat -s AninhaOS:*` |

## The screen never turns off

- Android's developer option **"Stay awake" (while charging)** keeps the screen on whenever the tablet is plugged
  in. Turn it off, or over adb: `adb shell settings put global stay_on_while_plugged_in 0`.
- Check the screen timeout: `adb shell settings get system screen_off_timeout` (e.g. `600000` = 10 minutes).
- The video player keeps the screen on only while a video is playing (since 0.10.6).
