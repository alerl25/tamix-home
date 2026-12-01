#!/usr/bin/env bash
# El botón Inicio pasa a abrir Tamix Home. Conserva los servicios de accesibilidad que haya.
source "$(dirname "$0")/comun.sh"
[ "$(tv "[ -f $VOLVER ] && echo si || echo no")" = si ] || { echo "Antes: bash scripts/1-foto-previa.sh $IP"; exit 1; }
# Alarma inmediata. Es un ajuste GLOBAL: vale para las alarmas de todas las apps. Se conserva lo demás que lleve.
M=$(lee global alarm_manager_constants); R=
IFS=,; for x in $M; do case $x in min_futurity=*) ;; *) R="${R:+$R,}$x";; esac; done; unset IFS
tv settings put global alarm_manager_constants "${R:+$R,}min_futurity=0"
# Sin nuestro servicio primero, para que el sistema lo vuelva a enlazar si estaba muerto.
S=$(lee secure enabled_accessibility_services); N=
IFS=:; for x in $S; do case $x in $PAQ/*) ;; *) N="${N:+$N:}$x";; esac; done; unset IFS
if [ -n "$N" ]; then tv settings put secure enabled_accessibility_services "$N"; else tv settings delete secure enabled_accessibility_services; fi
sleep 1
tv settings put secure enabled_accessibility_services "${N:+$N:}$SERVICIO"
tv settings put secure accessibility_enabled 1
for i in $(seq 1 15); do
  if tv dumpsys accessibility | grep -q "Tamix Home (bot"; then
    echo "Servicio enlazado. Prueba el botón Inicio con el mando físico."; exit 0
  fi
  sleep 1
done
echo "El Fire TV no ha enlazado el servicio: lo dejo todo como estaba."
tv sh $VOLVER
exit 1
