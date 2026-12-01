#!/usr/bin/env bash
# Guarda el estado del Fire TV y sube el guion de vuelta atrás. No instala ni cambia ningún ajuste.
source "$(dirname "$0")/comun.sh"
# La copia se queda en el PC (salida/copias, fuera de git) o donde diga COPIAS=carpeta.
D=${COPIAS:-$RAIZ/salida/copias}/antes-tamix-home-$(date +%Y%m%d-%H%M%S); mkdir -p "$D"
tv getprop > "$D/getprop.txt"
tv pm list packages -f > "$D/paquetes.txt"
tv pm list packages -d > "$D/desactivados.txt"
tv settings list secure > "$D/secure.txt"
tv settings list global > "$D/global.txt"
tv settings list system > "$D/system.txt"
tv dumpsys accessibility > "$D/accesibilidad.txt"
if [ "$(tv "[ -f $VOLVER ] && echo si || echo no")" = si ]; then
  echo "Ya hay un $VOLVER de antes: se conserva (lleva los valores originales)."
else
  S=$(lee secure enabled_accessibility_services); A=$(lee secure accessibility_enabled); M=$(lee global alarm_manager_constants)
  for v in "$S" "$A" "$M"; do case $v in *[\"\$\`\\]*) echo "Valor raro en los ajustes, paro: $v"; exit 1;; esac; done
  cat > "$D/tamix-volver.sh" <<E
# Devuelve el Fire TV a como estaba antes de Tamix Home ($(date +%F)). Vacío = borrar el ajuste.
pon() { if [ -n "\$3" ]; then settings put "\$1" "\$2" "\$3"; else settings delete "\$1" "\$2"; fi; }
# Quita solo nuestro servicio: los que se hayan añadido después se conservan.
ACT=\$(settings get secure enabled_accessibility_services); [ "\$ACT" = null ] && ACT=
NUE=; IFS=:
for s in \$ACT; do case \$s in com.tamix.home/*) ;; *) NUE="\${NUE:+\$NUE:}\$s";; esac; done
unset IFS
pon secure enabled_accessibility_services "\$NUE"
[ -z "\$NUE" ] && pon secure accessibility_enabled "$A"
pon global alarm_manager_constants "$M"
# Paquetes que desactivó scripts/6-limpiar.sh: se reactivan.
if [ -f /data/local/tmp/tamix-off.txt ]; then
  while read p; do [ -n "\$p" ] && pm enable --user 0 "\$p" </dev/null; done < /data/local/tmp/tamix-off.txt
  rm -f /data/local/tmp/tamix-off.txt
fi
am force-stop com.tamix.home
am start -a android.intent.action.MAIN -c android.intent.category.HOME
# Servicios que había al hacer la foto: $S
E
  "$ADB" -s "$DE" push "$(_win "$D/tamix-volver.sh")" "$VOLVER"
fi
echo "Foto en $D"
