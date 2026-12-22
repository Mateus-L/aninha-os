# Boot animation and opening

## In-app opening (what Aninha OS does)

Android's own boot animation is part of the system image. Instead, Aninha OS plays an
**animated opening** (sky turning from night to day, letters bouncing with xylophone notes, a cat
jumping, confetti) on the **first home screen after each boot** (detected with
`/proc/sys/kernel/random/boot_id`). It lasts ~7 s; taps during it make sparkles and notes.

QA: `adb shell am start -n br.aninhaos.app/.launcher.HomeActivity --ez abertura true`.

## Replacing the system boot animation (not done)

On the tested Samsung (stock 4.2.2) the boot animation is a proprietary **QMG** file played by
Samsung's `bootanimation` binary; it does not read the standard `bootanimation.zip`.
Replacing it would require root, a system remount and Samsung-specific tools, with a real risk of a
boot loop. This project does **not** do it. On AOSP-based ROMs a standard `bootanimation.zip` in
`/system/media/` is the usual route — untested here.
