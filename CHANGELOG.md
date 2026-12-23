# Changelog

Versions follow the app's `versionName`. Only the public-relevant summary is listed.

## 0.10.8
- Demo media in `docs/media`: 45-second video with sound and a 15-second GIF.
- Demo video: the home-screen caption now says "big buttons, each with an icon and a name" (the tiles do have
  short labels). Captions as WebVTT in Portuguese and English, also on the project page.
- README rewritten (English main, Portuguese) with a step-by-step guide and a `CLAUDE.md` for coding assistants.

## 0.10.6
- Video player keeps the screen on only while a video is playing (paused or finished, the normal screen
  timeout applies). Tip in troubleshooting: Android's "Stay awake while charging" keeps the screen on forever.

## 0.10.5
- Video player: every video starts from the beginning (no "resume where you left off" between openings).
- Boot opening: waits on a calm starry-night screen until the system has finished loading (boot done, window
  focused, smooth frames, idle CPU; 90 s cap), then plays the full animation. The animation clock no longer
  races ahead when frames stall, so sound and picture stay together.
- Memory game: the board grows only after 3 completed games at each size.

## 0.10.4
- Sounds corner: the N scene ("nã-não" / "no-no") no longer draws a hand; the face shakes its head.

## 0.10.2
- Letters and Sounds corners in alphabetical order (A, B, C…). Zebra drawing with outlines.

## 0.10.1
- Letters corner with the whole alphabet: pt adds H hipopótamo, J jacaré, K kiwi, Q queijo, R rato,
  T tartaruga, W waffle, X xícara, Y yakisoba, Z zebra; en adds J jellyfish, K kiwi, L lemon, N nest, O owl,
  P plane, Q queen, R rainbow, T turtle, U umbrella, V van, W waffle, X xylophone, Y yo-yo, Z zebra
  (20 new drawings, 57 new voice clips).

## 0.10.0
- Letters game: new 4th corner **Sounds**: each letter with an everyday sound that starts with (or is) its
  sound, plus an animated scene (pt: 19 letters; en: 13 consonants). Tapping a letter says its
  name and then its sound, also in the Letters corner. Own list and drawings (general onomatopoeia idea,
  as in synthetic-phonics programs); voices from ElevenLabs. `scripts/split_sons.py` cuts the batch by voice
  segments (sounds like "Ssss" have no vowel to time).
- Portuguese A now pictures an airplane ("A, de avião"); the bee moved to Z ("zzz").

## 0.9.2
- All voice clips (pt + en) regenerated with ElevenLabs (eleven_v4): Yasmin Alves (pt-BR) and
  Anna (en-US). Attribution and license notes in NOTICE.

## 0.9.0
- Portuguese (default) / English, chosen in the parents' area; date, clock, voices and the Letters
  game follow the language.
- Bilingual first-run notice showing how to open the parents' area.
- Neutral public content; optional family layer (`private/`) for the child's name and words.
- English voice clips (Kokoro `af_heart`); Portuguese clips regenerated with corrected phonemes.

## 0.8.x
- Letters game (letters + pictures, words, syllable balloons) with instant reset button.
- Animated opening on the first home screen after boot.

## 0.7.x
- Blocks (shape matching, 36 figures), Toys, Car, playlist player, weekly usage summary, bedtime screen.

## Earlier
- Launcher, lock screen, PIN + parents' area, screen time with warnings, SD media, Bubbles, Memory,
  Paint, Xylophone, Path, Kitty.
