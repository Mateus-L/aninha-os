# Parental controls — and their limits

Aninha OS is a **child-friendly shell**, designed for a toddler who cannot read. It is not a
security product and does not try to stop a determined older child or adult.

## What it does

- **Home replacement**: the child lands on Aninha OS after boot and after leaving any game.
- **Allowed games only** in the Games screen (chosen by a parent).
- **Screen time**: per-session limit; warnings at 10 and 5 minutes (bubble + voice); then a rest
  screen until a parent enters the PIN. The clock keeps running with the screen off or the tablet
  powered off.
- **Bedtime**: inside the configured window every child screen is replaced by the bedtime screen.
  Parents can release just tonight.
- **Volume cap** inside Aninha OS screens, **brightness** for the whole tablet (minimum 10%).
- **Background cleaning**: closes games left running in the background.
- **Usage summary**: minutes per day for 7 days, most-used screens, time of day. Kept 8 weeks, on device only.
- **Activity log**: last 30 events (games added/removed, PIN changes, releases...).

## PIN

PBKDF2 with a per-device salt and calibrated iterations; progressive lockout after 4 wrong attempts
(30 s, doubling, up to 15 min). Forgot it? With an authorised computer:
`adb shell content delete --uri content://br.aninhaos.app.admin/pin` clears **only** the PIN.
Do not use `pm clear` (it also deletes progress and photos).

## Known limits

- The Android **status bar / notification shade** stays reachable on stock Android 4.2. Settings can
  be opened from there. Hiding it needs device-specific changes that are outside this project.
- **Inside third-party games** Android does not allow limiting volume, and a game may open its own
  web views, stores or ads. Choose games carefully; prefer offline games without ads or purchases.
- **Safe mode**, factory reset, recovery and USB debugging are outside the app's control.
- The screen-time limit trusts the device clock.
- Anyone with an authorised adb computer has full control of the tablet (the admin port does not add
  to that).
