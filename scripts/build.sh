#!/usr/bin/env bash
# Aninha OS - build sem Gradle (ADR-010).
# Motivo: o ambiente de build nao alcanca dl.google.com / Maven (AGP indisponivel).
# Ferramentas (TOOLS_DIR):
#   aapt2_64      -> do Apktool v2.10.0 (prebuilt/linux), GitHub iBotPeaches
#   android-17.jar-> stubs da API 17 (Sable/android-platforms). Compilar contra a API 17
#                    e a trava "NewApi": codigo que usa API mais nova nem compila.
#   r8.jar        -> D8 do Android Studio do responsavel (plugins/android/lib)
#   JDK           -> javac, jarsigner, keytool
# Saida: build/AninhaOS.apk (assinado v1 com SHA1: o Android 4.2 nao aceita SHA-256).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TOOLS="${TOOLS_DIR:-$HOME/tools}"
AAPT2="$TOOLS/aapt2_64"
ANDROID_JAR="$TOOLS/a17.jar"
R8="$TOOLS/r8.jar"
KEYSTORE="${AN_KEYSTORE:-$ROOT/keystore/aninha-release.jks}"
KEYPROPS="${AN_KEYPROPS:-$ROOT/keystore/keystore.properties}"
APP="$ROOT/app/src/main"
OUT="$ROOT/build"

for f in "$AAPT2" "$ANDROID_JAR" "$R8"; do [ -f "$f" ] || { echo "[build] falta ferramenta: $f" >&2; exit 2; }; done

# limpa so o que o build gera: build/*.sh sao scripts versionados (up.sh, inst.sh...) e build/shots os prints
mkdir -p "$OUT"
rm -rf "$OUT"/{gen,classes,dex,key,sig} "$OUT"/{AninhaOS.apk,base.apk,classes.jar,jar-sha1.security,javac.err,res.zip,signed.apk,sources.txt,unsigned.apk}
mkdir -p "$OUT"/{gen,classes,dex}

echo "[1/7] aapt2 compile"
"$AAPT2" compile --dir "$APP/res" -o "$OUT/res.zip"
# Camada da familia (v0.9.0): private/res por cima dos recursos publicos (nome da crianca, falas com o nome).
# ANINHA_PUBLIC=1 gera o APK neutro (o mesmo do repositorio publico).
OVERLAY=()
rm -f "$OUT/private.zip"
if [ -d "$ROOT/private/res" ] && [ "${ANINHA_PUBLIC:-0}" != "1" ]; then
  "$AAPT2" compile --dir "$ROOT/private/res" -o "$OUT/private.zip"
  OVERLAY=(-R "$OUT/private.zip")
  echo "      + camada da familia (private/res)"
fi

echo "[2/7] aapt2 link"
"$AAPT2" link -I "$ANDROID_JAR" --manifest "$APP/AndroidManifest.xml" \
  --min-sdk-version 17 --target-sdk-version 17 \
  --java "$OUT/gen" -o "$OUT/base.apk" "$OUT/res.zip" "${OVERLAY[@]}" --auto-add-overlay

echo "[3/7] javac (API 17, Java 8)"
find "$APP/java" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -Xlint:deprecation -Xlint:unchecked \
  -bootclasspath "$ANDROID_JAR" -d "$OUT/classes" @"$OUT/sources.txt" 2>&1 | grep -v '^Picked up' || true
[ -n "$(find "$OUT/classes" -name '*.class' | head -1)" ] || { echo "[build] javac falhou" >&2; exit 3; }
# javac pode ter avisado mas falhado parcialmente: confere de novo com codigo de saida
javac -encoding UTF-8 -source 8 -target 8 -nowarn -Xlint:-options -bootclasspath "$ANDROID_JAR" \
  -d "$OUT/classes" @"$OUT/sources.txt" >/dev/null 2>"$OUT/javac.err" || { grep -v '^Picked up' "$OUT/javac.err" >&2; exit 3; }

echo "[4/7] d8 (min-api 17, release)"
(cd "$OUT/classes" && jar cf "$OUT/classes.jar" .)
java -cp "$R8" com.android.tools.r8.D8 --release --min-api 17 --lib "$ANDROID_JAR" \
  --output "$OUT/dex" "$OUT/classes.jar" 2>&1 | grep -v '^Picked up' || true
[ -f "$OUT/dex/classes.dex" ] || { echo "[build] d8 falhou" >&2; exit 4; }

echo "[5/7] empacotar"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -X "$OUT/unsigned.apk" classes.dex)

echo "[6/7] assinar (v1, SHA1)"
if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  PASS="$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$PASS" -keypass "$PASS" -alias aninha \
    -keyalg RSA -keysize 2048 -sigalg SHA256withRSA -validity 36500 -dname "CN=Aninha OS, O=Familia, C=BR" 2>&1 | grep -v '^Picked up' || true
  printf 'storePassword=%s\nkeyAlias=aninha\n' "$PASS" > "$KEYPROPS"
  chmod 600 "$KEYSTORE" "$KEYPROPS"
  echo "[build] keystore novo criado em $KEYSTORE (guarde: sem ele, atualizacoes exigem desinstalar e perdem dados)"
fi
PASS="$(grep '^storePassword=' "$KEYPROPS" | cut -d= -f2-)"
# O JDK moderno desativa SHA1 em JARs; o Android 4.2 (API 17) SO aceita SHA1 (SHA-256 veio na API 18).
# Override restrito a este processo do jarsigner - nao altera o JDK.
printf 'jdk.jar.disabledAlgorithms=MD2, MD5, RSA keySize < 1024\njdk.security.legacyAlgorithms=\n' > "$OUT/jar-sha1.security"
JSEC="-J-Djava.security.properties=$OUT/jar-sha1.security"
jarsigner $JSEC -keystore "$KEYSTORE" -storepass "$PASS" -digestalg SHA1 -sigalg SHA1withRSA \
  -signedjar "$OUT/signed.apk" "$OUT/unsigned.apk" aninha 2>&1 | grep -v -e '^Picked up' -e 'Warning' -e 'certificate' -e 'POSIX' -e 'timestamp' -e 'security risk' -e '^$' || true
# O jarsigner moderno grava o algoritmo como "sha1WithRSAEncryption" e inclui atributos assinados;
# o verificador do Android 4.2 so entende "rsaEncryption" -> INSTALL_PARSE_FAILED_NO_CERTIFICATES.
# Refaz o bloco PKCS#7 como o signapk do AOSP: OpenSSL, SHA1, sem atributos, assinatura destacada.
KEYDIR="$OUT/key"; mkdir -p "$KEYDIR"; chmod 700 "$KEYDIR"
keytool -importkeystore -srckeystore "$KEYSTORE" -srcstorepass "$PASS" -srcalias aninha \
  -destkeystore "$KEYDIR/k.p12" -deststoretype PKCS12 -deststorepass "$PASS" -noprompt 2>&1 | grep -v -e '^Picked up' -e 'Importing' || true
openssl pkcs12 -in "$KEYDIR/k.p12" -passin pass:"$PASS" -nocerts -nodes -out "$KEYDIR/key.pem" 2>/dev/null
openssl pkcs12 -in "$KEYDIR/k.p12" -passin pass:"$PASS" -clcerts -nokeys -out "$KEYDIR/cert.pem" 2>/dev/null
SIGDIR="$OUT/sig"; mkdir -p "$SIGDIR"
(cd "$SIGDIR" && unzip -q -o "$OUT/signed.apk" 'META-INF/*')
SF="$(ls "$SIGDIR"/META-INF/*.SF)"; BLOCK="${SF%.SF}.RSA"
openssl smime -sign -binary -noattr -md sha1 -outform DER -signer "$KEYDIR/cert.pem" -inkey "$KEYDIR/key.pem" \
  -in "$SF" -out "$BLOCK"
rm -f "$KEYDIR/key.pem" "$KEYDIR/cert.pem" "$KEYDIR/k.p12"   # chave em claro so existe durante o build
(cd "$SIGDIR" && zip -q "$OUT/signed.apk" "META-INF/$(basename "$BLOCK")")
openssl pkcs7 -inform DER -in "$BLOCK" -print 2>/dev/null | grep -A1 digest_enc_alg | grep -q 'rsaEncryption (1.2.840.113549.1.1.1)' \
  || { echo "[build] bloco PKCS#7 sem rsaEncryption" >&2; exit 5; }
jarsigner $JSEC -verify "$OUT/signed.apk" 2>&1 | grep -q 'jar verified' || { echo "[build] assinatura invalida" >&2; exit 5; }

echo "[7/7] zipalign (4 bytes)"
python3 "$ROOT/scripts/zipalign.py" "$OUT/signed.apk" "$OUT/AninhaOS.apk"
jarsigner $JSEC -verify "$OUT/AninhaOS.apk" 2>&1 | grep -q 'jar verified' || { echo "[build] assinatura quebrou no zipalign" >&2; exit 6; }

ls -la "$OUT/AninhaOS.apk"
sha256sum "$OUT/AninhaOS.apk"
