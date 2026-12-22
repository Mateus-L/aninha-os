# Contributing

Thanks for your interest! This started as one family's project, so please keep changes small and
focused.

- **Run before a PR:** `bash scripts/test.sh` and `TOOLS_DIR=... bash scripts/check_compile.sh`.
- **API 17:** the code must compile against the API 17 stubs (no newer APIs, no AndroidX).
- **No third-party libraries and no new permissions** without discussion first (especially no `INTERNET`).
- **Strings:** every visible text through `L.t("pt", "en")`; voice clips need both `name.ogg` and `name_en.ogg`.
- **Pure logic + tests:** put rules in Android-free classes and add checks to `tests/RunTests.java`.
- **Children's privacy:** screenshots/videos in PRs must not show a child, a real name or personal media.
- **Assets:** only original work or CC0/compatible licences, with the source recorded in `docs/sound-credits.pt-BR.md` or `NOTICE`.
- Tested on a new device? Add it to `docs/compatibility.md` with what worked.

By contributing you agree that your contribution is licensed under Apache-2.0.
