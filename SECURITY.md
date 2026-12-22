# Security policy

## Scope

Aninha OS runs on children's tablets. Relevant issues include: ways for a child to leave the
child shell without the PIN through the app itself, PIN storage/verification flaws, the adb admin
port (`AdminProvider`) accepting calls from anything other than adb shell/root, data leaving the
device, and crashes that leave the tablet unusable.

Out of scope: Android platform limits documented in [parental controls](docs/parental-controls.md)
(status bar, safe mode, recovery, third-party games).

## Reporting

Please **do not open a public issue** for a vulnerability. Use GitHub's *Report a vulnerability*
(private security advisory) on this repository. Include device, Android version, app version and
steps. This is a personal project: expect a best-effort response, usually within a couple of weeks.

## Design notes

- No `INTERNET` permission.
- PIN: PBKDF2WithHmacSHA1, 16-byte random salt, device-calibrated iterations, constant-time compare,
  progressive lockout.
- Parent screens use `FLAG_SECURE`.
- The exported `AdminProvider` checks `Binder.getCallingUid()` ∈ {2000 (shell), 0 (root)} on every call.
- Signing keys are never committed (`keystore/` is git-ignored).
