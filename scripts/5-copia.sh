#!/usr/bin/env bash
# Copia de los ajustes de Tamix Home (orden y apps ocultas, ciudad, fondo, nombre…) en el PC.
#   bash scripts/5-copia.sh <IP> guardar   [fichero]
#   bash scripts/5-copia.sh <IP> restaurar [fichero]
# Sirve antes de desinstalar y para pasar los ajustes a otro Fire TV.
source "$(dirname "$0")/comun.sh"
F=${3:-$RAIZ/salida/copias/ajustes-tamix-home.json}
URI=content://com.tamix.home.copia/ajustes
case ${2:-} in
  guardar)
    mkdir -p "$(dirname "$F")"
    "$ADB" -s "$DE" shell content read --uri $URI </dev/null > "$F.tmp"
    grep -q '"tamixHome"' "$F.tmp" || { echo "El aparato no ha devuelto una copia válida:"; head -c 300 "$F.tmp"; rm -f "$F.tmp"; exit 1; }
    mv "$F.tmp" "$F"; echo "Copia en $F"
    ;;
  restaurar)
    [ -f "$F" ] || { echo "No está $F"; exit 1; }
    grep -q '"tamixHome"' "$F" || { echo "$F no es una copia de Tamix Home"; exit 1; }
    "$ADB" -s "$DE" shell content write --uri $URI < "$F"
    echo "Ajustes restaurados desde $F"
    ;;
  *) echo "Uso: bash $0 <IP> guardar|restaurar [fichero]"; exit 1;;
esac
