# Localiza el SDK de Android, adb y Java en el PC en que se ejecute. Lo cargan construir.sh y
# scripts/comun.sh. Todo se puede fijar por variable de entorno (SDK, BT, JAR, ADB).
RAIZ=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)

# En Git Bash de Windows, rutas tipo C:/…; en Linux y macOS, tal cual.
_win() { cygpath -m "$1" 2>/dev/null || printf '%s' "$1"; }

if [ -z "${SDK:-}" ]; then
  for d in "${ANDROID_SDK_ROOT:-}" "${ANDROID_HOME:-}" \
           "${LOCALAPPDATA:-}/Android/Sdk" "$HOME/AppData/Local/Android/Sdk" "$HOME/Android/Sdk" "$HOME/Library/Android/sdk"; do
    [ -n "$d" ] && [ -d "$d/build-tools" ] && { SDK=$d; break; }
  done
fi
EXE=
if [ -n "${SDK:-}" ]; then
  SDK=$(_win "$SDK")
  BT=${BT:-$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)}
  JAR=${JAR:-$(ls "$SDK"/platforms/*/android.jar 2>/dev/null | sort -V | tail -1)}
  [ -f "$BT/aapt2.exe" ] && EXE=.exe
fi

# adb: el del SDK si lo hay; si no, el del PATH (platform-tools sueltas valen).
if [ -z "${ADB:-}" ]; then
  for a in "${SDK:-/nada}/platform-tools/adb.exe" "${SDK:-/nada}/platform-tools/adb"; do
    [ -f "$a" ] && { ADB=$(_win "$a"); break; }
  done
fi
ADB=${ADB:-adb}

# Para compilar hace falta el SDK; para instalar en el Fire TV basta con adb.
necesito_sdk() {
  [ -n "${SDK:-}" ] && [ -n "${BT:-}" ] && [ -n "${JAR:-}" ] && return 0
  echo "No encuentro el SDK de Android (build-tools y platforms). Indícalo con SDK=ruta o ANDROID_SDK_ROOT."
  exit 1
}

# Un solo trabajo pesado a la vez (los PC con poca memoria lo agradecen).
CANDADO=${CANDADO:-$RAIZ/salida/.candado}
tomar_candado() {
  local n=0
  mkdir -p "$(dirname "$CANDADO")"
  until mkdir "$CANDADO" 2>/dev/null; do
    sleep 1; n=$((n+1))
    [ -n "$(find "$CANDADO" -maxdepth 0 -mmin +15 2>/dev/null)" ] && rmdir "$CANDADO" || true
    [ $n -gt 800 ] && { echo "otra compilación sigue en marcha"; exit 9; }
  done
  trap 'rmdir "$CANDADO" 2>/dev/null || true' EXIT; trap 'exit 130' INT TERM HUP
}
