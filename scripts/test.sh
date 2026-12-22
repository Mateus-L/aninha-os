#!/usr/bin/env bash
# Testes de unidade da logica pura (PIN, bloqueio, varredura do SD) na JVM.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
J="$ROOT/app/src/main/java/br/aninhaos/app"
OUT="$(mktemp -d)"
javac -encoding UTF-8 -d "$OUT" "$J/parental/PinHasher.java" "$J/parental/PinLockout.java" \
  "$J/media/MediaScanner.java" "$J/media/Playlist.java" "$J/lock/SessionClock.java" "$J/library/Paging.java" "$J/games/BubbleKinds.java" "$J/games/PathLevels.java" "$J/games/PetLogic.java" "$J/parental/BrightnessMath.java" "$J/lock/BedtimeRule.java" "$J/games/BlockLogic.java" "$J/games/ScribbleMath.java" "$J/games/ToolsLogic.java" "$J/games/CarLogic.java" "$J/core/UsageStats.java" "$J/lock/CleanerRule.java" "$J/lock/BedtimeAnim.java" "$J/lock/RecentsRule.java" "$J/core/L.java" "$J/games/LetterLogic.java" "$J/launcher/Opening.java" "$J/games/MemoryLogic.java" "$ROOT/tests/RunTests.java" 2>&1 | grep -v '^Picked up' || true
java -Droot="$ROOT" -cp "$OUT" RunTests 2>&1 | grep -v '^Picked up'
