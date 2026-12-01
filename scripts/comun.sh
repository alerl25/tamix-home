# Uso interno de los demás scripts. IP del Fire TV: primer argumento.
set -euo pipefail
# En Git Bash de Windows, sin esto se rompen las rutas del aparato (/data/…, /sdcard/…).
export MSYS_NO_PATHCONV=1 MSYS2_ARG_CONV_EXCL='*'
source "$(dirname "${BASH_SOURCE[0]}")/entorno.sh"
IP=${1:?Uso: bash $0 <IP del Fire TV>}
case $IP in *:*|emulator-*) DE=$IP;; *) DE="$IP:5555";; esac
PAQ=com.tamix.home
SERVICIO=com.tamix.home/com.tamix.home.Guardia
VOLVER=/data/local/tmp/tamix-volver.sh
tv() { "$ADB" -s "$DE" shell "$@" </dev/null | tr -d '\r'; }
lee() { local v; v=$(tv settings get "$1" "$2"); [ "$v" = null ] && v=; printf '%s' "$v"; }
case $DE in emulator-*) ;; *) "$ADB" connect "$DE" >/dev/null;; esac
[ "$(tv echo hola)" = hola ] || { echo "No hay conexión con $DE"; exit 1; }
