#!/usr/bin/env bash
# Compilacao de verificacao (sem dex/assinatura): aapt2 gera o R.java e o javac compila contra a API 17.
# Pega erro de sintaxe, tipo e uso de API nova (NewApi) sem precisar do r8.jar.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TOOLS="${TOOLS_DIR:-$HOME/tools}"
OUT="$(mktemp -d)"; APP="$ROOT/app/src/main"
mkdir -p "$OUT/gen" "$OUT/classes"
"$TOOLS/aapt2_64" compile --dir "$APP/res" -o "$OUT/res.zip"
"$TOOLS/aapt2_64" link -I "$TOOLS/a17.jar" --manifest "$APP/AndroidManifest.xml" --min-sdk-version 17 --target-sdk-version 17 \
  --java "$OUT/gen" -o "$OUT/base.apk" "$OUT/res.zip" --auto-add-overlay
find "$APP/java" "$OUT/gen" -name '*.java' > "$OUT/src.txt"
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -Xlint:deprecation -bootclasspath "$TOOLS/a17.jar" -d "$OUT/classes" @"$OUT/src.txt" 2>&1 | grep -v '^Picked up' || true
n=$(find "$OUT/classes" -name '*.class' | wc -l); echo "[check] $n classes"
rm -rf "$OUT"
