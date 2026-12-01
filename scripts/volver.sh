#!/usr/bin/env bash
# Vuelta atrás: deja los ajustes como en la foto previa y reactiva lo que desactivó 6-limpiar.sh.
# Con «quitar» de segundo argumento, además desinstala Tamix Home.
source "$(dirname "$0")/comun.sh"
tv sh $VOLVER
# Un tamix-volver.sh de antes de la 0.4.0 no reactiva paquetes: se hace aquí también (no pasa nada si ya están).
bash "$(dirname "$0")/6-limpiar.sh" "$IP" deshacer
[ "${2:-}" = quitar ] && "$ADB" -s "$DE" uninstall $PAQ
echo "Servicios ahora: $(lee secure enabled_accessibility_services)"
echo "Alarmas ahora:   $(lee global alarm_manager_constants)"
