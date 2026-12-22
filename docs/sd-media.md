# Videos, cartoons and photos from the SD card

Aninha OS reads the **`Aninha`** folder on the SD card and shows it in *Photos & videos*.

## Card

- microSDHC up to 32 GB, class 10 / U1 (older tablets may not read SDXC).
- Format it **in the tablet** (FAT32). FAT32 limits each file to 4 GB.

## Layout

```
Aninha/
├── Cartoons/
│   ├── Show A/
│   │   ├── 01_episode.mp4
│   │   └── 02_episode.mp4
│   └── 01_other.mp4
├── Movies/
└── Photos/
```

- Each sub-folder of `Aninha` is a category button. Deeper folders join their category (up to 4 levels).
- Start names with numbers (`01_`, `02_`, ... `10_`) for natural order; the number is hidden in the title.
- `_` and `-` become spaces in titles. Avoid emoji (Android 4.2 shows boxes).
- A `.nomedia` file hides a folder. Safety limit: 3,000 files.
- Playing a video turns its category into a queue (next one starts after a short green arrow).

## Video format

Android 4.2 decodes **H.264, MPEG-4, H.263, VP8** — not AV1 (today's YouTube downloads), not HEVC,
and not AC3/EAC3 audio.

| Item | Use |
|---|---|
| Container | MP4 |
| Video | H.264 Baseline/Main, 854×480 (or up to 1280×720) |
| Audio | AAC stereo |

```bash
ffmpeg -i input.mkv -vf "scale=-2:480" -c:v libx264 -profile:v main -level 3.1 -preset slow -crf 23 \
       -pix_fmt yuv420p -c:a aac -b:a 128k -ac 2 -movflags +faststart output.mp4
```

Roughly 400–600 MB per hour at 480p. HandBrake preset *Fast 480p30* also works.

## Photos

JPG, PNG, GIF, BMP, WEBP; large photos are downscaled when shown. The SD card is read-only for the app.
