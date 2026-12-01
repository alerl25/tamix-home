#!/usr/bin/env bash
# Mando simulado, para probar y sacar capturas (salida/capturas).
#   bash scripts/mando.sh <IP|emulator-5554> <orden>...
#   abrir · k:TECLA[:espera] (DPAD_UP, DPAD_CENTER, BACK…) · t:texto · s:segundos · c:nombre (captura)
# Partir siempre de un estado conocido (abrir + BACK varias veces). Emulador: arrancarlo con -no-window y,
# en imágenes de Google, «settings put global package_verifier_enable 0» y «verifier_verify_adb_installs 0».
source "$(dirname "$0")/comun.sh"
shift
SAL="$RAIZ/salida/capturas"; mkdir -p "$SAL"
for o in "$@"; do
  case $o in
    abrir) tv am start -n $PAQ/.Inicio -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER >/dev/null; sleep 4;;
    k:*) IFS=: read -r _ t e <<< "$o"; tv input keyevent "KEYCODE_$t"; sleep "${e:-0.7}";;
    t:*) tv input text "${o#t:}"; sleep 0.8;;
    s:*) sleep "${o#s:}";;
    c:*) "$ADB" -s "$DE" exec-out screencap -p </dev/null > "$SAL/${o#c:}.png"; echo "$SAL/${o#c:}.png";;
    *) echo "No entiendo: $o"; exit 1;;
  esac
done
tv logcat -d -s AndroidRuntime:E | tail -6
