#!/usr/bin/env bash
# Instala y abre Tamix Home como una app más. NO toma el botón Inicio.
source "$(dirname "$0")/comun.sh"
[ "$(tv "[ -f $VOLVER ] && echo si || echo no")" = si ] || { echo "Antes: bash scripts/1-foto-previa.sh $IP"; exit 1; }
# Qué APK: la que diga APK=…; si no, la compilada en este PC (firmada o de depuración); si no hay ninguna,
# se descarga la última publicada en GitHub (firmada con la clave de Tamix).
if [ -z "${APK:-}" ]; then
  for f in "$RAIZ/salida/tamix-home.apk" "$RAIZ/salida/tamix-home-debug.apk"; do [ -f "$f" ] && { APK=$f; break; }; done
fi
if [ -z "${APK:-}" ]; then
  APK="$RAIZ/salida/Tamix-Home.apk"; mkdir -p "$RAIZ/salida"
  echo "Descargando la última Tamix Home publicada…"
  curl -fL --retry 2 -o "$APK" https://github.com/alerl25/tamix-home/releases/latest/download/Tamix-Home.apk
fi
echo "Instalando $APK"
"$ADB" -s "$DE" install -r "$(_win "$APK")" || {
  echo "Si dice INSTALL_FAILED_UPDATE_INCOMPATIBLE, hay una Tamix Home firmada con otra clave: guarda los ajustes"
  echo "(bash scripts/5-copia.sh $IP guardar), desinstálala (adb -s $DE uninstall $PAQ) y repite."; exit 1; }
# Para que «Actualizar Tamix IPTV» no tenga que pedir el permiso de instalar. Se quita al desinstalar.
tv appops set $PAQ REQUEST_INSTALL_PACKAGES allow || true
tv am start -n $PAQ/.Inicio -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER
echo "Memoria tras 10 s:"; sleep 10
tv dumpsys meminfo $PAQ | grep -E "TOTAL PSS|TOTAL:|Graphics|Native Heap|Dalvik Heap" || true
