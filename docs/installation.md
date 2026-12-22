# Installation

> Tested only on the device listed in [compatibility](compatibility.md). Keep a way back: you can
> always uninstall with `adb uninstall br.aninhaos.app` or choose another launcher in Android settings.

## 1. Build or get an APK

See [development](development.md). The build creates `build/AninhaOS.apk` signed with **your** key
(created on the first build in `keystore/`). **Back up that keystore**: without it, updates require
uninstalling, which deletes progress, PIN and photos.

## 2. Install

```bash
adb install -r build/AninhaOS.apk
```

## 3. Make it the Home app

Press the tablet's Home button and choose **Aninha OS → Always**.
To undo: Android Settings → Applications → Aninha OS → *Clear defaults*.

## 4. First run

1. An animated opening plays once per boot.
2. A notice (Portuguese + English) shows how to open the parents' area: **hold the lock in the
   top-left corner for 2 seconds**.
3. Create a 4-digit PIN (avoid 1234/0000), pick the language, then configure games, screen time and bedtime.

## Optional: SD card videos

Create an `Aninha` folder on the SD card with sub-folders (each becomes a category). Use MP4/H.264 at
the tablet's resolution: see [sd-media](sd-media.md).

## Optional: games from the adb admin port

From an authorised computer (USB debugging with RSA confirmation):

```bash
adb shell content insert --uri content://br.aninhaos.app.admin/jogos --bind pkg:s:com.example.game
adb shell content update --uri content://br.aninhaos.app.admin/tempo --bind limite_min:i:30
adb shell content update --uri content://br.aninhaos.app.admin/tempo --bind idioma:s:en
```

Only the adb shell (or root) can call this port. Full list of keys: comment at the top of
`library/AdminProvider.java`.

## Not covered (on purpose)

Hiding the Android status bar, disabling system apps or flashing ROMs are device-specific and can
brick a tablet. They are **not** part of this project's instructions.
