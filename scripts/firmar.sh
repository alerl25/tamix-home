#!/usr/bin/env bash
# Construye salida/tamix-home.apk firmada con una clave de verdad, sin escribir la contraseña en ningún sitio.
#
# Con tu propia clave (cualquiera puede crear una, ver README › «Compilar y firmar»):
#   CLAVE=mi-clave.jks CLAVE_PASS=… [CLAVE_ALIAS=…] [CLAVE_PASS_LLAVE=…] bash scripts/firmar.sh
#
# Con una carpeta que tenga keystore.properties (storePassword, keyAlias, keyPassword y, opcional, storeFile)
# y el .jks al lado. Es como se firma la versión oficial (clave de Tamix IPTV, que no está en el repositorio):
#   BAUL=carpeta bash scripts/firmar.sh
# La ruta de la carpeta también se puede dejar en clave-local/baul.txt (fuera de git).
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/entorno.sh

if [ -z "${CLAVE:-}" ]; then
  [ -z "${BAUL:-}" ] && [ -f clave-local/baul.txt ] && BAUL=$(head -1 clave-local/baul.txt | tr -d '\r')
  [ -n "${BAUL:-}" ] || { sed -n '2,10p' "$0"; exit 1; }
  K=$BAUL; [ -f "$K/keystore.properties" ] || K=$BAUL/tamix-iptv-android
  [ -f "$K/keystore.properties" ] || { echo "No hay keystore.properties en $BAUL"; exit 1; }
  p() { grep -E "^$1=" "$K/keystore.properties" | cut -d= -f2- | tr -d '\r'; }
  F=$(p storeFile || true); F=${F##*/}
  [ -n "$F" ] && [ -f "$K/$F" ] || F=$(cd "$K" && ls *.jks *.keystore 2>/dev/null | head -1)
  [ -n "$F" ] || { echo "No hay ningún .jks en $K"; exit 1; }
  CLAVE=$(_win "$K/$F"); CLAVE_PASS=$(p storePassword); CLAVE_ALIAS=$(p keyAlias); CLAVE_PASS_LLAVE=$(p keyPassword)
fi
: "${CLAVE_PASS:?Falta CLAVE_PASS (contraseña del almacén)}"
export CLAVE CLAVE_PASS CLAVE_ALIAS="${CLAVE_ALIAS:-}" CLAVE_PASS_LLAVE="${CLAVE_PASS_LLAVE:-$CLAVE_PASS}"
bash construir.sh
