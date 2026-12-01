#!/usr/bin/env bash
# Limpieza del Fire TV por lotes: desactiva (NO desinstala) paquetes de Amazon de publicidad, rastreo y telemetría.
# Cada paquete se apunta en un registro ANTES de tocarlo, en el aparato y en el PC, y se puede reactivar.
#
#   bash scripts/6-limpiar.sh <IP> ver              qué hay en cada lote y en qué estado (no cambia nada)
#   bash scripts/6-limpiar.sh <IP> lote <1-4>       desactiva un lote (como mucho 8 paquetes)
#   bash scripts/6-limpiar.sh <IP> deshacer         reactiva todo lo que este guion desactivó
#   bash scripts/6-limpiar.sh <IP> memoria          memoria disponible del aparato (no cambia nada)
#
# Después de cada lote, comprobar a mano: el inicio de Amazon pinta, Ajustes abre, la tienda, Prime Video,
# YouTube, Downloader, el mando y la app Fire TV del móvil. Al primer fallo: «deshacer».
# Antes de una actualización de Fire OS: «deshacer» (un aparato con paquetes desactivados se quedó sin Ajustes).
# No ahorra memoria (FireFrame lo midió en este modelo): se limpia por publicidad y rastreo. Detalle en el README.
source "$(dirname "$0")/comun.sh"
REG=/data/local/tmp/tamix-off.txt
LOCAL="$RAIZ/salida/copias/tamix-off-${DE//[:.]/_}.txt"

# Lista «segura»: coinciden varias listas públicas (FireFrame, dumbtv, cleanyourtv), es reversible y no tiene
# función conocida para Tamix. Ninguno probado aún en un Fire TV por este proyecto. Se puede sustituir con
# LISTA_1..LISTA_4 por entorno (paquetes separados por espacios).
L1=${LISTA_1:-"com.amazon.tv.acr com.amazon.hybridadidservice com.amazon.kso.blackbird com.amazon.sneakpeek com.amazon.shoptv.client com.amazon.shoptv.firetv.client com.amazon.privacypassservice com.amazon.wifilocker"}
L2=${LISTA_2:-"com.amazon.ceviche com.amazon.dp.logger com.amazon.perfc com.amazon.perfcollection com.amazon.wirelessmetrics.service com.amazon.tv.developer.dataservice com.amazon.client.metrics.api com.amazon.device.telemetry.emitter"}
L3=${LISTA_3:-"com.amazon.neo.minerva.logcat com.amazon.tmm.tutorial com.amazon.tv.releasenotes com.amazon.gamehub com.amazon.minitv.android.app"}
L4=${LISTA_4:-"com.amazon.dummy.alarmclock com.amazon.dummy.calendar com.amazon.dummy.contacts com.amazon.dummy.gallery com.amazon.dummy.music"}

# Nunca, aunque alguien lo meta en una lista: inicio, actualizaciones, ajustes, mando, emparejado, tienda,
# teclado, WebView (Tamix la usa), DRM, red, y lo que se sabe que rompe el inicio o el arranque.
nunca() {
  case $1 in
    com.amazon.tv.launcher|com.amazon.firehomestarter|com.amazon.device.software.ota*|com.amazon.tv.forcedotaupdater*) return 0;;
    com.amazon.tv.settings*|com.android.settings|com.android.systemui|*packageinstaller*|*permissioncontroller*) return 0;;
    com.amazon.fireinputdevices|com.amazon.autopairservice|com.amazon.device.bluetooth*|com.amazon.tv.keypolicymanager) return 0;;
    com.amazon.tv.devicecontrol*|com.amazon.tv.routing|com.amazon.tv.inputpreference*|com.amazon.tv.arc*) return 0;;
    com.amazon.storm.lightning.tutorial|com.amazon.tv.turnstile|com.amazon.whisperjoin*|com.amazon.whisperlink*) return 0;;
    com.amazon.device.messaging|com.amazon.vizzini|com.amazon.imp|com.amazon.venezia|com.amazon.tv.ime*) return 0;;
    *webview*|com.amazon.tv.oobe*|com.amazon.tcomm*|com.amazon.tv.consents|com.amazon.ssm*|*drm*|*widevine*|*playready*) return 0;;
    *networkstack*|*wifi*|*dhcp*|com.tamix.*|com.esaba.downloader|com.amazon.firebat|com.amazon.firetv.youtube) return 0;;
  esac
  return 1
}
# wifilocker solo sube las claves de wifi a Amazon; el filtro *wifi* lo bloquearía, así que va por nombre exacto.
permitido() { [ "$1" = com.amazon.wifilocker ] || ! nunca "$1"; }

lote() { case $1 in 1) echo "$L1";; 2) echo "$L2";; 3) echo "$L3";; 4) echo "$L4";; *) return 1;; esac; }
estado() {  # instalado+activo | desactivado | no está
  local p=$1
  if ! grep -qx "package:$p" <<< "$TODOS"; then echo "no está"
  elif grep -qx "package:$p" <<< "$OFF"; then echo "desactivado"
  else echo "activo"; fi
}
leer_estado() { TODOS=$(tv pm list packages); OFF=$(tv pm list packages -d); }

case ${2:-} in
  ver)
    leer_estado
    for n in 1 2 3 4; do
      echo "== Lote $n"
      for p in $(lote $n); do printf '  %-45s %s\n' "$p" "$(estado "$p")"; done
    done
    echo "== Registro en el aparato ($REG)"; tv "cat $REG 2>/dev/null" || true
    ;;
  lote)
    L=$(lote "${3:-}") || { echo "Lote 1, 2, 3 o 4"; exit 1; }
    [ "$(tv "[ -f $VOLVER ] && echo si || echo no")" = si ] || { echo "Antes: bash scripts/1-foto-previa.sh $IP"; exit 1; }
    leer_estado; mkdir -p "$(dirname "$LOCAL")"
    for p in $L; do
      permitido "$p" || { echo "  $p: está en la lista de NUNCA, no lo toco"; continue; }
      e=$(estado "$p")
      [ "$e" = activo ] || { echo "  $p: $e, nada que hacer"; continue; }
      # Primero al registro (aparato y PC), luego se desactiva: si algo se corta, el registro ya lo tiene.
      tv "echo $p >> $REG"; echo "$p" >> "$LOCAL"
      r=$(tv pm disable-user --user 0 "$p" 2>&1 || true)
      case $r in *disabled-user*) echo "  $p: desactivado";; *) echo "  $p: el aparato no lo deja ($r)";; esac
    done
    echo "Comprueba ahora el inicio de Amazon, Ajustes, la tienda, Prime Video, YouTube, el mando y la app del móvil."
    echo "Si algo falla: bash scripts/6-limpiar.sh $IP deshacer"
    ;;
  deshacer)
    L=$(tv "cat $REG 2>/dev/null" || true)
    [ -z "$L" ] && [ -f "$LOCAL" ] && L=$(cat "$LOCAL")
    [ -n "$L" ] || { echo "No hay nada que deshacer"; exit 0; }
    for p in $(printf '%s\n' $L | sort -u); do
      r=$(tv pm enable --user 0 "$p" 2>&1 || true)
      echo "  $p: ${r:-reactivado}"
    done
    tv "rm -f $REG"; rm -f "$LOCAL"
    ;;
  memoria)
    tv cat /proc/meminfo | grep -E "MemTotal|MemAvailable"
    ;;
  *) sed -n '2,13p' "$0"; exit 1;;
esac
