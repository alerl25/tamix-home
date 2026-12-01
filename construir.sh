#!/usr/bin/env bash
# Construye salida/tamix-home-debug.apk sin Gradle y pasa las pruebas JVM.
#   bash construir.sh            pruebas + APK
#   bash construir.sh pruebas    solo pruebas
# Compilación sin Gradle al estilo de FireFrame y dumbtv (MIT). Ver THIRD_PARTY.md.
set -euo pipefail
source "$(dirname "$0")/scripts/entorno.sh"
cd "$RAIZ"
VERSION_CODE=10; VERSION_NAME=0.5.3
[ -z "${CON_CANDADO:-}" ] && tomar_candado
S=salida; rm -rf $S/clases $S/pruebas $S/gen $S/dex; mkdir -p $S/clases $S/pruebas $S/gen $S/dex

# -Xmx bajo: el PC tiene 8 GB
javac -J-Xmx256m -encoding UTF-8 -Xlint:all,-deprecation -d $S/pruebas app/src/com/tamix/home/logica/*.java pruebas/com/tamix/home/logica/*.java
java -Xmx128m -Dstdout.encoding=UTF-8 -cp $S/pruebas com.tamix.home.logica.Pruebas
[ "${1:-}" = pruebas ] && exit 0
necesito_sdk

"$BT/aapt2$EXE" compile --dir app/res -o $S/res.zip
"$BT/aapt2$EXE" link -I "$JAR" --manifest app/AndroidManifest.xml -A app/assets -0 jpg $S/res.zip \
  --min-sdk-version 30 --target-sdk-version 30 --version-code $VERSION_CODE --version-name $VERSION_NAME \
  --java $S/gen -o $S/base.apk
find app/src $S/gen -name '*.java' > $S/fuentes.txt
javac -J-Xmx384m --release 11 -Xlint:all,-options,-deprecation,-serial -encoding UTF-8 -classpath "$JAR" -d $S/clases @$S/fuentes.txt
find $S/clases -name '*.class' > $S/clases.txt
java -Xmx512m -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 \
  --release --min-api 30 --lib "$JAR" --output $S/dex @$S/clases.txt
if unzip -l $S/base.apk | grep -qF "$(printf '%b' '\134')"; then echo 'aapt2 ha metido rutas con barra invertida'; exit 1; fi
cp $S/base.apk $S/sin-firmar.apk
(cd $S/dex && jar uf ../sin-firmar.apk classes.dex)
"$BT/zipalign$EXE" -f -p 4 $S/sin-firmar.apk $S/alineada.apk

# Sin variables: clave de depuración solo local (en .gitignore). Para «Para seguir viendo» hay que firmar
# con la clave de Tamix, siempre por variables de entorno, nunca en el repositorio ni en la línea de órdenes:
#   CLAVE=ruta.jks  CLAVE_PASS=...  [CLAVE_ALIAS=...]  [CLAVE_PASS_LLAVE=... si no es la misma]
APK=$S/tamix-home-debug.apk
if [ -n "${CLAVE:-}" ]; then
  KS=$CLAVE; APK=$S/tamix-home.apk
  [ -f "$KS" ] || { echo "No está la clave: $KS"; exit 1; }
  : "${CLAVE_PASS:?Falta CLAVE_PASS}"
  export CLAVE_PASS CLAVE_PASS_LLAVE="${CLAVE_PASS_LLAVE:-$CLAVE_PASS}"
else
  KS=clave-local/depuracion.jks
  export CLAVE_PASS=tamix-depuracion CLAVE_PASS_LLAVE=tamix-depuracion; CLAVE_ALIAS=depuracion
fi
if [ ! -f "$KS" ]; then # solo puede faltar la de depuración
  mkdir -p clave-local
  keytool -genkeypair -keystore "$KS" -storepass tamix-depuracion -keypass tamix-depuracion -alias depuracion \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Tamix Home depuracion" 2>/dev/null
fi
java -Xmx256m -jar "$BT/lib/apksigner.jar" sign --ks "$KS" \
  --ks-pass env:CLAVE_PASS --key-pass env:CLAVE_PASS_LLAVE ${CLAVE_ALIAS:+--ks-key-alias "$CLAVE_ALIAS"} --out $APK $S/alineada.apk
java -Xmx256m -jar "$BT/lib/apksigner.jar" verify -v --print-certs $APK | grep -E "^Verifies|using v[23] |certificate DN|SHA-256 digest"
"$BT/aapt2$EXE" dump permissions $APK
ls -l $APK
