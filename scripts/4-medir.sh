#!/usr/bin/env bash
# Mide Tamix Home en el aparato: arranque, memoria, fotogramas y lo que tarda cada fondo.
# No cambia ningún ajuste. Uso: bash scripts/4-medir.sh <IP del Fire TV | emulator-5554>
source "$(dirname "$0")/comun.sh"
tecla() { tv input keyevent "KEYCODE_$1"; sleep "${2:-0.6}"; }
# «force-stop» (arranque en frío) hace que Android apague el servicio del botón Inicio: si estaba activo,
# se vuelve a activar al salir, también si la medida falla.
case $(lee secure enabled_accessibility_services) in
  *"$PAQ/"*) trap 'echo "== Botón Inicio: se vuelve a activar =="; bash "$RAIZ/scripts/3-tomar-inicio.sh" "$IP"' EXIT ;;
esac
tv am force-stop $PAQ
tv logcat -c
echo "== Arranque en frío =="
tv am start -W -n $PAQ/.Inicio -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER | grep -E "TotalTime|WaitTime"
sleep 6
echo "== Memoria en reposo (KB) =="
tv dumpsys meminfo $PAQ | grep -E "TOTAL PSS|Graphics:|Native Heap:|Java Heap:" || true
tv dumpsys gfxinfo $PAQ reset >/dev/null
echo "== Recorrido: secciones, apps, ajustes =="
for v in 1 2; do
  for k in DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT DPAD_LEFT DPAD_LEFT DPAD_LEFT; do tecla $k 0.9; done
done
tecla DPAD_DOWN; for k in DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT DPAD_RIGHT DPAD_LEFT DPAD_LEFT; do tecla $k; done
tecla DPAD_UP; tecla DPAD_UP; tecla DPAD_RIGHT; tecla DPAD_RIGHT; tecla DPAD_RIGHT; tecla DPAD_CENTER 1.2
for k in DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_UP; do tecla $k 0.4; done
tecla BACK 0.8; tecla BACK 0.8
echo "== Fotogramas =="
tv dumpsys gfxinfo $PAQ | grep -E "Total frames|Janky frames:|50th percentile|90th percentile|95th percentile|99th percentile|Slow UI thread|Slow bitmap uploads|Slow issue draw|gpu percentile|Frame deadline missed:" || true
echo "== Memoria tras el recorrido (KB) =="
tv dumpsys meminfo $PAQ | grep -E "TOTAL PSS|Graphics:|Native Heap:|Java Heap:" || true
echo "== Carga de cada fondo =="
tv logcat -d -s TamixHome:D | grep " fondo " | awk '{print $(NF-2), $(NF-1), "ms"}' || true
echo "== Fallos =="
tv logcat -d -s AndroidRuntime:E | tail -5
