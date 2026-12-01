#!/usr/bin/env bash
# Cierra los procesos de Prime Video y de las apps que instalaste que han quedado cargados en segundo plano.
# No cambia ningún ajuste ni desinstala nada: la próxima vez que abras la app arranca de cero (algo más despacio).
#   bash scripts/7-liberar.sh <IP>          Prime Video y las apps instaladas por ti, salvo Tamix
#   LISTA="paq1 paq2" bash scripts/7-liberar.sh <IP>   solo esas
# Es por ADB porque Fire OS no deja a una app cerrar a otras («Invalid packageName», comprobado en un Stick 4K Plus
# con Fire OS 8.1). «am kill» solo cierra lo que ya está en segundo plano: nunca lo que se está viendo.
source "$(dirname "$0")/comun.sh"
libre() { tv grep MemAvailable /proc/meminfo | tr -s ' ' | cut -d' ' -f2; }
if [ -n "${LISTA:-}" ]; then L=$LISTA
else
  L="com.amazon.firebat $(tv pm list packages -3 | cut -d: -f2 | grep -v -E '^(com\.tamix\.|com\.amazon\.)' | tr '\n' ' ')"
fi
ANTES=$(libre)
for p in $L; do
  case $p in com.tamix.iptv|com.tamix.home) continue;; esac
  pid=$(tv pidof "$p" || true)
  [ -n "$pid" ] || continue
  tv am kill "$p"; sleep 1
  if [ -z "$(tv pidof "$p" || true)" ]; then echo "  cerrada: $p"; else echo "  sigue (en uso o protegida): $p"; fi
done
sleep 2
echo "Memoria libre: $((ANTES/1024)) MB → $(( $(libre)/1024 )) MB"
