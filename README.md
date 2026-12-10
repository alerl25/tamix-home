# Tamix Home

Pantalla de inicio para **Fire TV** (pensada para el Fire TV Stick 4K Plus, modelo AFTMA08C15, Fire OS 8, Android 11). Java puro, sin librerías ni Gradle. Lleva a las cuatro secciones de **Tamix IPTV** (Películas, Series, Televisión, Deportes), muestra tus apps, el tiempo y un fondo de color, y hace que el botón Inicio del mando abra esto en lugar del inicio de Amazon.

No quita el inicio de Amazon (sin root no se puede, ni conviene): lo **tapa**, y sigue ahí como red de seguridad. Todo se deshace con un comando.

> **Estado (1 de diciembre de 2026):** probado en un Fire TV Stick 4K Plus (AFTMA08C15, Fire OS 8.1.8.6) con órdenes por ADB: instalación, botón Inicio, reinicio, limpieza por lotes y actualización de Tamix Home desde su propio aviso. Lo que falta, en [Sin comprobar](#sin-comprobar).
>
> **La tienda:** en Fire OS 8 se explora dentro del inicio de Amazon. Al abrirla desde Tamix Home, el botón Inicio se pausa para dejarla ver y vuelve a Tamix Home al pulsarlo.

![Inicio de día](docs/1-inicio-de-dia.jpg)

| | |
|---|---|
| ![De noche](docs/5-inicio-de-noche.jpg) | ![Aviso de versión nueva de Tamix IPTV](docs/2-aviso-actualizacion.jpg) |
| ![Instalar Tamix IPTV si no está](docs/11-instalar-tamix-iptv.jpg) | ![Foto del día](docs/8-foto-del-dia.jpg) |

Más capturas en [`docs/`](docs). Las capturas son de antes del diseño de cristal del 10-dic-2026 (fondos de foto) y están por rehacer.

---

## Índice

1. [Qué hace](#qué-hace)
2. [Tamix IPTV: siempre la última](#tamix-iptv-siempre-la-última)
3. [Requisitos](#requisitos)
4. [Preparar el Fire TV y el PC](#preparar-el-fire-tv-y-el-pc)
5. [Instalar paso a paso](#instalar-paso-a-paso)
6. [Vuelta atrás](#vuelta-atrás)
7. [Limpieza del Fire TV (opcional)](#limpieza-del-fire-tv-opcional)
8. [Qué probar con el mando](#qué-probar-con-el-mando)
9. [Compilar y firmar](#compilar-y-firmar)
10. [Red y privacidad](#red-y-privacidad)
11. [Rendimiento: lo medido](#rendimiento-lo-medido)
12. [Cómo está hecho](#cómo-está-hecho)
13. [Límites conocidos](#límites-conocidos)
14. [Sin comprobar](#sin-comprobar)
15. [Licencias](#licencias)

---

## Qué hace

- **Cuatro tarjetas de Tamix IPTV**: Películas, Series, Televisión y Deportes. Cada una abre su sección de Tamix directamente (enlace `tamix://`); si la versión de Tamix no entiende el enlace, abre Tamix sin más.
- **Fila de apps**: Downloader, YouTube y Prime Video primero; el resto por uso. Mantener OK (o Menú) sobre una app: abrir, moverla, ocultarla de la fila o ver su información. Al final, «Más apps» con todo lo instalado.
- **«Para seguir viendo»**: lo que dejaste a medias en Tamix (carátula y barra de progreso). Solo aparece si Tamix entrega esos datos y si Tamix Home está firmada con la misma clave que Tamix (ver `CONTRATO-TAMIX.md`).
- **Botón Inicio del mando**: tras el paso 3 de la instalación, Inicio abre Tamix Home. Lo hace un servicio de accesibilidad mínimo que **no lee el contenido de la pantalla** (`canRetrieveWindowContent=false`): solo nota que se ha abierto la pantalla de inicio de Amazon y pone Tamix Home encima.
- **Tiempo** bajo el reloj (Open-Meteo): temperatura, estado, ciudad, mínima y máxima. Ajustes › Tiempo: lista de capitales de provincia, escribir otra población, «Detectar por la conexión» o no enseñarlo.
- **Día y noche automático**: de día fondos más claros, de noche más oscuros y la pantalla un 20 % más apagada. Manda la puesta de sol de la ciudad elegida; sin ese dato, la hora (noche de 20 a 7).
- **Fondos**: 8 campos de color generados (`FONDOS.md`, `tools/fondos.py`), sin fotos de stock, o la **foto del día** de Wikimedia Commons, con autor y licencia en pantalla.
- **Diseño**: cristal líquido sin desenfoque en vivo (tinte translúcido, brillo arriba, borde iluminado), tres colores (tinta/grafito, blanco translúcido y el rojo de Tamix como único acento), un solo radio de esquina (24 px) y márgenes de 96 px. El foco es blanco: escala, halo y aro, nunca rojo.
- **Versión nueva de Tamix IPTV y de Tamix Home**: aviso y botón para instalarla (apartado siguiente).
- **Memoria**: Fire OS deja cargados en segundo plano Prime Video y las apps que abres (unos 100 MB cada una). Una app no puede cerrar a otra en Fire OS, así que se hace por ADB: `bash scripts/7-liberar.sh <IP>` (ver [Memoria](#memoria)).
- **Memoria libre** en Ajustes; si al abrir quedan menos de 150 MB, lo avisa una vez.
- **La primera vez** pregunta el nombre (para el saludo) y la ciudad del tiempo. Atrás lo salta.
- **Copia de los ajustes** al PC y de vuelta (o a otro Fire TV) con `scripts/5-copia.sh`.
- **Guarda contra fallos**: si se cierra sola 3 veces en 5 minutos, se aparta 1 hora y el botón Inicio vuelve a ser de Amazon.

Todo se maneja con la cruceta, OK y Atrás. Atrás nunca sale: vuelve a Películas. Inicio siempre vuelve aquí.

## Tamix IPTV: siempre la última

Tamix Home **no lleva dentro** la APK de Tamix IPTV (son unos 20 MB y se quedaría vieja). En su lugar mira la última versión publicada en el repositorio público [`alerl25/tamix-iptv-releases`](https://github.com/alerl25/tamix-iptv-releases/releases/latest) y:

- **Si Tamix IPTV no está instalada**: arriba aparece «Instalar Tamix IPTV» y un aviso. Pulsar cualquiera de las cuatro tarjetas de Tamix también ofrece instalarla.
- **Si está instalada pero hay una versión nueva**: aparece «Actualizar Tamix IPTV». «No avisarme de esta versión» lo calla hasta la siguiente.

Al pulsar «Descargar e instalar» baja el `Tamix-IPTV-<versión>-Android.apk` de la última versión, comprueba que es Tamix IPTV (`com.tamix.iptv`) y que lleva **la firma correcta**, y abre el instalador del sistema, que pide confirmar. Firma correcta: la de la Tamix instalada, si la hay; si no, la del certificado oficial de Tamix (huella SHA-256 `f786c18b…d5e2`, fijada en `logica/Version.java`) o la de quien firmó Tamix Home. Actualizando no se pierden listas ni ajustes. Consulta GitHub como mucho cada 5 minutos (dos peticiones sin cuerpo).

**Tamix Home también se avisa a sí misma** (desde la 0.5.0): cuando hay una release nueva en este repositorio (se mira cada 5 minutos mientras se ve el inicio), aparece «Actualizar Tamix Home», con las mismas comprobaciones (paquete `com.tamix.home` y la firma de la instalada) y la confirmación del sistema. Si hay novedad de las dos, primero se ofrece la de Tamix IPTV. Al instalarse, Tamix Home se cierra un momento; si no vuelve sola, se pulsa Inicio. Para publicar una versión: etiqueta `vX.Y.Z`, marcada Latest y con `Tamix-Home-X.Y.Z.apk` (versionCode mayor que el anterior). Las versiones hasta la 0.4.1 no llevan este aviso: se actualizan una vez con `2-instalar.sh`.

No depende de un número de versión concreto: siempre coge la última publicada. **Tamix IPTV se actualizará en breve a una versión nueva**; cuando se publique, Tamix Home la ofrecerá sola.

## Requisitos

- Un **Fire TV** con Fire OS 8 (Android 11 o superior; la APK no instala en Fire OS 7). Diseñado para el Stick 4K Plus con Fire OS 8.1; probado solo en emulador.
- Un **PC** (Windows con Git Bash, Linux o macOS) en **la misma wifi** que el Fire TV.
- **adb** (Android Platform Tools). Para compilar, además el SDK de Android y un JDK 17 o 21 (ver [Compilar y firmar](#compilar-y-firmar)); para solo instalar, basta con adb y `curl`.
- En Windows, **Git Bash** (viene con [Git para Windows](https://git-scm.com/download/win)): los guiones son de bash.

### Conseguir adb

- **Windows**: descarga «SDK Platform-Tools for Windows» de <https://developer.android.com/tools/releases/platform-tools>, descomprime y añade la carpeta `platform-tools` al PATH (o usa `ADB=C:/ruta/platform-tools/adb.exe` delante de cada guion).
- **macOS**: `brew install android-platform-tools`.
- **Linux**: `sudo apt install adb` (Debian/Ubuntu) o el paquete equivalente.

Comprueba con `adb version`.

## Preparar el Fire TV y el PC

1. **Activar las opciones de desarrollador**: Ajustes › Mi Fire TV › Acerca de › pulsa **7 veces** sobre el nombre del aparato (o «Compilación») hasta que diga que ya eres desarrollador.
2. Ajustes › Mi Fire TV › **Opciones para desarrolladores** › **Depuración ADB: Activada**. Si aparece, **Apps de origen desconocido** también activado.
3. **IP del Fire TV**: Ajustes › Mi Fire TV › Acerca de › Red. Apúntala (p. ej. `192.168.1.50`). En los comandos de abajo, `<IP>` es esa dirección.
4. Clona este repositorio en el PC y entra en la carpeta:
   ```
   git clone https://github.com/alerl25/tamix-home.git
   cd tamix-home
   ```
5. La primera conexión pide permiso **en la pantalla de la tele** («¿Permitir la depuración USB?»): marca «Permitir siempre desde este ordenador» y Aceptar. Puedes provocarla ya con `adb connect <IP>:5555`.

## Instalar paso a paso

Cada paso es un guion de `scripts/`. Ninguno borra nada y todos se pueden repetir.

```
bash scripts/1-foto-previa.sh <IP>     # 1. copia del estado y guion de vuelta atrás; NO cambia nada
bash scripts/2-instalar.sh <IP>        # 2. instala y abre Tamix Home como una app más
bash scripts/4-medir.sh <IP>           #    (opcional) números del aparato: arranque, memoria, fotogramas
bash scripts/3-tomar-inicio.sh <IP>    # 3. el botón Inicio abre Tamix Home (solo cuando te guste)
```

**1. Foto previa** (`1-foto-previa.sh`): guarda en el PC (`salida/copias/antes-tamix-home-<fecha>/`) la lista de paquetes, los desactivados, todos los ajustes (`settings list secure/global/system`), las propiedades y el estado de accesibilidad. Genera `tamix-volver.sh` **con los valores de antes dentro** y lo sube al aparato (`/data/local/tmp/tamix-volver.sh`). Si ya había uno de una vez anterior, lo conserva (es el que tiene los valores originales).

**2. Instalar** (`2-instalar.sh`): instala la APK y la abre. **El botón Inicio sigue siendo de Amazon.** Qué APK usa: la de `APK=ruta`, si la das; si no, la que hayas compilado en `salida/`; si no hay ninguna, **descarga la última publicada** de las [releases de este repositorio](https://github.com/alerl25/tamix-home/releases/latest) (`Tamix-Home-<versión>.apk`, la única APK de cada release, firmada con la clave oficial). Además concede a Tamix Home «instalar apps desconocidas» (`appops`), para que el botón de instalar o actualizar Tamix IPTV no tenga que pedirlo; se quita al desinstalar. Si dice `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, ya hay una Tamix Home firmada con otra clave: guarda los ajustes (`bash scripts/5-copia.sh <IP> guardar`), desinstálala (`adb -s <IP>:5555 uninstall com.tamix.home`) y repite.

**3. Tomar Inicio** (`3-tomar-inicio.sh`): cambia **dos ajustes** del aparato:
- añade el servicio de Tamix Home a `enabled_accessibility_services`, **conservando los que haya** (p. ej. Mouse Toggle), y pone `accessibility_enabled=1`;
- pone `min_futurity=0` en `alarm_manager_constants` (conservando lo demás que lleve). Es un ajuste **global**: afecta a las alarmas de todas las apps (permite que una alarma salte en el acto). Sin él, al pulsar Inicio se vería unos 5 segundos el inicio de Amazon.

Espera hasta 15 s a que el sistema enlace el servicio; si no lo hace, **deshace solo** los cambios y lo dice.

Otros guiones:

| Guion | Qué hace |
|---|---|
| `scripts/4-medir.sh <IP>` | Arranque en frío, memoria, fotogramas (percentiles, GPU) y lo que tarda cada fondo, con un recorrido fijo de teclas. No cambia ajustes |
| `scripts/5-copia.sh <IP> guardar\|restaurar [fichero]` | Copia de los ajustes de Tamix Home (orden y apps ocultas, ciudad, fondo, nombre…) en el PC, y de vuelta; también sirve para otro Fire TV |
| `scripts/6-limpiar.sh <IP> …` | Limpieza opcional del aparato (apartado [Limpieza](#limpieza-del-fire-tv-opcional)) |
| `scripts/7-liberar.sh <IP>` | Cierra Prime Video y las apps que has abierto y siguen cargadas en segundo plano (no cambia ajustes) |
| `scripts/mando.sh <IP> <órdenes>` | Mando simulado y capturas a `salida/capturas` (para pruebas) |
| `scripts/volver.sh <IP> [quitar]` | Vuelta atrás completa |

En lugar de la IP vale el nombre de un emulador (`emulator-5554`).

## Vuelta atrás

- **Todo, con un comando**, desde el PC:
  ```
  bash scripts/volver.sh <IP>            # ajustes como antes + reactiva lo que desactivó 6-limpiar.sh
  bash scripts/volver.sh <IP> quitar     # lo mismo y además desinstala Tamix Home
  ```
  Equivale a `adb -s <IP>:5555 shell sh /data/local/tmp/tamix-volver.sh` más `bash scripts/6-limpiar.sh <IP> deshacer`. Quita **solo** el servicio de Tamix Home de la lista de accesibilidad (los que se hayan añadido después se quedan), devuelve `alarm_manager_constants` a su valor de la foto previa, reactiva los paquetes y abre el inicio de Amazon.
- **Sin PC**: Tamix Home › Ajustes › «Dejar de usar Tamix Home»; o mantener Inicio › Ajustes › Aplicaciones › Tamix Home › Desinstalar. Desinstalar sin más devuelve el botón Inicio a Amazon, pero deja `min_futurity=0` (inofensivo; `volver.sh` lo devuelve).
- **Automática**: 3 fallos en 5 minutos → Tamix Home se aparta 1 hora.
- **Antes de desinstalar**, si quieres conservar tus ajustes: `bash scripts/5-copia.sh <IP> guardar`.

## Limpieza del Fire TV (opcional)

Además de la pantalla de inicio, el repositorio trae la limpieza del aparato **en guiones reproducibles y con vuelta atrás**. Es opcional y conviene hacerla **después** de llevar unos días con Tamix Home funcionando.

### Qué se le hace al aparato, paso a paso

| Paso | Qué cambia en el Fire TV | Por qué | Cómo se deshace |
|---|---|---|---|
| `1-foto-previa.sh` | Nada. Solo sube `/data/local/tmp/tamix-volver.sh` | Tener el estado de antes y un guion que lo devuelva **antes** de tocar nada | Borrar ese fichero (`adb shell rm /data/local/tmp/tamix-volver.sh`) |
| `2-instalar.sh` | Instala `com.tamix.home` y le concede «instalar apps desconocidas» | Poder verla sin tocar el botón Inicio; actualizar Tamix IPTV sin pedir permiso cada vez | `adb uninstall com.tamix.home` |
| `3-tomar-inicio.sh` | Dos ajustes: accesibilidad y `min_futurity=0` (ver arriba) | Que Inicio abra Tamix Home al instante | `volver.sh` |
| `6-limpiar.sh <IP> lote 1..4` | Desactiva (`pm disable-user --user 0`, **no desinstala**) hasta 8 paquetes de Amazon por lote | Quitar publicidad, rastreo y telemetría | `6-limpiar.sh <IP> deshacer` (o `volver.sh`) |
| Tamix Home › Ajustes › Memoria libre | Nada: solo informa | Saber cuánta memoria queda (Tamix IPTV usa mucha con listas grandes) | — |

### Uso de `6-limpiar.sh`

```
bash scripts/6-limpiar.sh <IP> ver           # qué paquete hay en cada lote y su estado; no cambia nada
bash scripts/6-limpiar.sh <IP> lote 1        # desactiva el lote 1 (luego 2, 3 y 4, de uno en uno)
bash scripts/6-limpiar.sh <IP> deshacer      # reactiva todo lo que desactivó este guion
bash scripts/6-limpiar.sh <IP> memoria       # memoria total y disponible del aparato
```

- Exige haber hecho antes la foto previa.
- Cada paquete se apunta en un registro **antes** de desactivarlo, en el aparato (`/data/local/tmp/tamix-off.txt`) y en el PC (`salida/copias/`). Solo toca paquetes que estén instalados y activos; los que ya desactivaste tú a mano no se apuntan y `deshacer` no los reactiva.
- Lleva una lista de **NUNCA** (inicio de Amazon, actualizaciones del sistema, Ajustes, mando y Bluetooth, emparejado con la app del móvil, tienda, teclado, WebView —Tamix la usa—, DRM, red, Downloader, YouTube, Tamix): aunque alguien los añada a un lote, el guion se niega.
- Los lotes se pueden sustituir con `LISTA_1="paq1 paq2…"` (hasta `LISTA_4`).

**Después de cada lote**, comprueba a mano: el inicio de Amazon pinta (Tamix Home › Ajustes › «Dejar de usar Tamix Home» › «Pausar»; luego Botón Inicio para volver), Ajustes del Fire TV abre, la tienda, Prime Video, YouTube, Downloader, el mando y la app Fire TV del móvil. **Al primer fallo: `deshacer`.**

### Qué desactiva cada lote

Paquetes en los que coinciden varias listas públicas ([FireFrame](https://github.com/dyascj/FireFrame), [dumbtv](https://github.com/humblemuzzu/dumbtv), [cleanyourtv](https://github.com/Gathin23/cleanyourtv)), reversibles y sin función conocida para Tamix. Todos `com.amazon.…`:

| Lote | Paquetes | Qué son |
|---|---|---|
| 1 | `tv.acr`, `hybridadidservice`, `kso.blackbird`, `sneakpeek`, `shoptv.client`, `shoptv.firetv.client`, `privacypassservice`, `wifilocker` | Reconocimiento de lo que se ve, identificador publicitario, pujas de anuncios, avances, compras, testigos de anuncios, subida de claves de wifi a Amazon |
| 2 | `ceviche`, `dp.logger`, `perfc`, `perfcollection`, `wirelessmetrics.service`, `tv.developer.dataservice`, `client.metrics.api`, `device.telemetry.emitter` | Telemetría y métricas |
| 3 | `neo.minerva.logcat`, `tmm.tutorial`, `tv.releasenotes`, `gamehub`, `minitv.android.app` | Registro, tutorial, novedades, juegos y miniTV |
| 4 | `dummy.alarmclock`, `dummy.calendar`, `dummy.contacts`, `dummy.gallery`, `dummy.music` | Apps vacías |

Fuera a propósito (dudosos o peligrosos): `imp`, `media.recommendations`, `systemnotices`, `tv.earlyaccess` (en otro modelo, juntos, **dejaron en negro el inicio de Amazon**), `tigris` (parte de la tienda según una lista), `logan` (accesibilidad según otra), `storm.lightning.tutorial` (parece un tutorial pero lleva el PIN para emparejar la app Fire TV del móvil), `device.messaging` (un Fire TV no arrancó sin él), `vizzini`, Alexa, salvapantallas, enviar desde el móvil y guía de TV.

### Qué se gana (y qué no)

- **Desactivar paquetes no da memoria.** FireFrame lo midió en este mismo modelo con 30-36 paquetes (dato suyo, no comprobado aquí). Se limpia por **publicidad y rastreo**, no por velocidad.
- Lo que sí da memoria, según esas mismas medidas de terceros: **reiniciar** el Fire TV (~200 MB) y **parar las apps que arrancan solas** (120-180 MB, pero vuelven en cuanto se abren). No está automatizado.
- Para tener números propios: `bash scripts/6-limpiar.sh <IP> memoria` y `bash scripts/4-medir.sh <IP>` antes y después.

### Riesgos

- **Ningún paquete de estas listas se ha desactivado aún en un Fire TV por este proyecto**: las listas salen de los tres repositorios citados (que dicen haberlas probado en este modelo con Fire OS 8.1.8.5).
- **Antes de una actualización de Fire OS, deshaz la limpieza** (`6-limpiar.sh <IP> deshacer`): un Fire TV con 50 paquetes desactivados se quedó sin Ajustes ni apps al actualizarse, y reactivarlos lo arregló (caso de cleanyourtv).
- La tienda o una actualización pueden reactivar paquetes por su cuenta; `ver` lo muestra.
- **No** se bajan las animaciones del sistema (en Fire OS 8, bajarlas a 0,5 rompe el menú lateral de Amazon) ni se bloquean actualizaciones, DNS o VPN.
- **ADB por red** queda abierto a tu red de casa (con autorización por PC). Cuando termines, apágalo en Opciones para desarrolladores; se vuelve a activar igual.

## Memoria

Fire OS **precarga Prime Video** y, tras usarla, deja cargada en segundo plano cada app que abres; el Stick 4K Plus tiene 1,7 GB y Tamix IPTV (su web va en un WebView de unos 280 MB) lo nota. Android las cierra solo cuando falta memoria, pero no antes.

- **Una app no puede cerrar a otra en Fire OS:** `killBackgroundProcesses` responde «Invalid packageName» aunque se tengan `KILL_BACKGROUND_PROCESSES` y `QUERY_ALL_PACKAGES` (probado en un Stick 4K Plus, Fire OS 8.1.8.6; la versión 0.5.2 lo intentó y no cerraba nada). Restringir el segundo plano con `appops` tampoco las saca de memoria.
- **Lo que sí funciona** es `adb shell am kill <paquete>`, que cierra el proceso si ya está en segundo plano: `bash scripts/7-liberar.sh <IP>` lo hace con Prime Video y con las apps que instalaste, y enseña la memoria libre antes y después. Prime Video no vuelve solo al pulsar Inicio: se queda cargado porque lo abriste.

## Qué probar con el mando

Con el mando físico (las teclas simuladas por ADB engañan):

1. Solo cruceta, OK y Atrás. La primera vez pregunta nombre y ciudad; el teclado en pantalla se confirma con su ✓ y Atrás lo salta.
2. Las cuatro tarjetas abren su sección de Tamix. Fila de apps, OK largo (mover, ocultar), «Más apps», Buscar, Cambiar fondo, Ajustes.
3. Fondos: al pasar de una sección a otra, sin tirones.
4. **Sin Tamix IPTV instalada**: «Instalar Tamix IPTV» y las tarjetas ofrecen instalarla; descarga, pide confirmar e instala. **Con una versión vieja**: «Actualizar Tamix IPTV», instala encima y conserva las listas.
5. Tiempo bajo el reloj; Ajustes › Tiempo; Ajustes › Día y noche.
6. Cambiar fondo › «Foto del día»: a los pocos segundos un paisaje con su autor abajo a la derecha.
7. Ajustes › Memoria libre. Copia de ajustes: `bash scripts/5-copia.sh <IP> guardar` y `restaurar`.
8. Después de tomar Inicio: 20 pulsaciones sueltas de Inicio, 10 dobles rápidas, 5 largas, reposo de 1 min, 10 min y una noche, reinicio, Inicio durante un vídeo de Prime Video en HDR y de Tamix, Ajustes y Atrás, tienda, Alexa, y la app Fire TV del móvil como mando.

## Compilar y firmar

Hace falta el **SDK de Android** (build-tools y una plataforma; lo más fácil es instalar [Android Studio](https://developer.android.com/studio) o las [command-line tools](https://developer.android.com/studio#command-tools) y `sdkmanager "build-tools;35.0.0" "platforms;android-35"`) y un **JDK 17 o 21**. `scripts/entorno.sh` encuentra el SDK en `SDK=…`, `ANDROID_SDK_ROOT`, `ANDROID_HOME` o la carpeta por defecto de Android Studio en Windows, Linux y macOS.

```
bash construir.sh            # pruebas de lógica + salida/tamix-home-debug.apk (clave de depuración)
bash construir.sh pruebas    # solo las pruebas (sin SDK: basta el JDK)
```

La clave de depuración se crea sola en `clave-local/` (fuera de git). La APK de depuración funciona, pero «Para seguir viendo» no (ver abajo).

### Con tu propia clave

```
keytool -genkeypair -keystore mi-clave.jks -alias tamixhome -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Mi Tamix Home"
CLAVE=mi-clave.jks CLAVE_PASS='tu-contraseña' CLAVE_ALIAS=tamixhome bash scripts/firmar.sh
# → salida/tamix-home.apk ; se instala con: APK=salida/tamix-home.apk bash scripts/2-instalar.sh <IP>
```

Las contraseñas van siempre por variable de entorno, nunca en el repositorio. También vale `BAUL=carpeta` con un `keystore.properties` (`storePassword`, `keyAlias`, `keyPassword`, opcional `storeFile`) y el `.jks` al lado; la ruta de esa carpeta se puede dejar en `clave-local/baul.txt`.

**Diferencias con tu propia clave**:
- «Para seguir viendo» usa un permiso de firma: solo funciona si Tamix Home y Tamix IPTV están firmadas con **la misma clave**. Con la tuya, esa fila no aparece.
- Instalar y actualizar Tamix IPTV **sí** funciona: se comprueba contra la huella del certificado oficial de Tamix.
- Cambiar de clave obliga a desinstalar la Tamix Home anterior (guarda antes los ajustes con `5-copia.sh`).

La versión oficial (la de las releases) se firma con la clave de Tamix IPTV, que no está en el repositorio. Certificado: `CN=Tamix IPTV, O=Tamix IPTV, C=ES`, SHA-256 `f786c18b1b44cf8f8cfc75fac815e13aa4c114480f02b40eaca904311058d5e2`. Comprobar una APK: `apksigner verify --print-certs Tamix-Home-<versión>.apk`.

### Fondos

`python tools/fondos.py` genera los campos de color con el velo ya pintado y los deja en `app/assets/` (necesita Pillow y numpy; mismo resultado en cada pasada). `--hoja ruta.jpg` saca además una hoja de contacto. Detalle y decisión en `FONDOS.md`.

## Red y privacidad

**Permisos: Internet e instalar paquetes.** Toda la red pasa por `Red.java`: solo HTTPS, solo con la pantalla delante y solo a estos sitios:

| Para qué | Sitio | Cuándo | Qué se envía |
|---|---|---|---|
| Versión de Tamix IPTV y de Tamix Home | `github.com` (`alerl25/tamix-iptv-releases` y `alerl25/tamix-home`) | cada 5 min como mucho; la descarga, solo si se pide | nada |
| Tiempo | `api.open-meteo.com` | cada 30 min | las coordenadas de la ciudad elegida |
| Buscar o detectar la ciudad | `geocoding-api.open-meteo.com`, `ipwho.is` | solo al pedirlo en Ajustes › Tiempo | el nombre escrito; `ipwho.is` ve la IP, como cualquier web |
| Foto del día | `commons.wikimedia.org` | una búsqueda y una descarga al día, solo con ese fondo | nada |

No lee la pantalla ni el uso de otras apps. Datos del tiempo de [Open-Meteo.com](https://open-meteo.com) (CC BY 4.0): **gratis solo para uso no comercial**; si Tamix Home se vende, hace falta su plan de pago.

## Rendimiento: lo medido

Todo en el **emulador de Android TV 14 con la GPU del PC** (no en un Fire TV), con `scripts/4-medir.sh` y la vista de sobredibujado de Android (`adb shell setprop debug.hwui.overdraw show`).

**0.4.0 — menos capas pintadas por fotograma.** La ventana y la raíz pintaban cada una un negro de pantalla completa debajo de la foto, que lo tapa entero. Ahora el negro solo está mientras no hay foto. Como el fondo se mueve despacio sin parar (efecto «paseo»), la pantalla se repinta en cada fotograma, así que son dos pasadas de 1920×1080 menos, 60 veces por segundo:

| | 0.3.1 | 0.4.0 |
|---|---|---|
| Píxeles pintados 4 veces o más (inicio, en reposo) | 94 % | 43 % |
| Capas medias por píxel (aprox.) | 3,98 | 2,85 |

Fotogramas: en el emulador, la misma 0.3.1 dio entre un 1,5 % y un 26 % de fotogramas lentos según la carga del PC, así que la diferencia entre versiones queda dentro del ruido; no se puede afirmar que se note más fluida hasta medir en el aparato. En los Fire TV, con GPU modestas, pintar menos píxeles es justo lo que cuenta. Se probaron y descartaron (no movían ningún número): quitar la capa de debajo del cristal tras el fundido, sombras con menos margen y bajar la opacidad del texto por color en vez de por vista.

**0.2.0** (en el mismo emulador, sin GPU): con el velo ya pintado en los ficheros y la foto decodificada directa a memoria de vídeo, cada fondo pasó de ~200 ms a ~90 ms; memoria nativa 48 → 30-40 MB; memoria total tras navegar 57 → 40 MB.

En el aparato: `bash scripts/4-medir.sh <IP>` (y `adb logcat -s TamixHome` para lo que tarda cada fondo).

## Cómo está hecho

Compilación sin Gradle (`construir.sh`: `aapt2`, `javac`, `d8`, `zipalign`, `apksigner`), al estilo de FireFrame y dumbtv. Android mínimo 11 (API 30).

| Pieza | Qué hace |
|---|---|
| `Inicio` | Única pantalla: foco propio (`logica/Foco`), páginas y teclas |
| `Fondo`, `Cristal`, `Pintor` | Fondo con el velo ya pintado (`tools/fondos.py`), decodificado directo a memoria de vídeo; el cristal es una copia a 1/8 desenfocada con tinte, brillo y borde estáticos |
| `Novedad`, `Pildora`, `logica/Version` | Instalar o actualizar Tamix IPTV y actualizar Tamix Home: qué ofrecer, descarga, firma, instalador |
| `Red` | Única puerta a Internet: HTTPS y lista cerrada de sitios |
| `Tiempo`, `logica/Clima`, `logica/Ciudades` | Tiempo de Open-Meteo, textos y capitales |
| `FotoDia`, `logica/FotoLibre` | Foto del día y su crédito |
| `CopiaProvider` | Copia y restauración de ajustes por ADB (solo usuario `shell`) |
| `Tarjeta`, `Boton` | Crecen y se iluminan; solo escala y transparencia por hardware |
| `Cajon`, `Panel`, `Ajustes` | Más apps, fondos, ajustes |
| `Guardia` (proceso `:guardia`) | Botón Inicio; `canRetrieveWindowContent=false`, sin imágenes |
| `EstadoProvider`, `Estado` | Órdenes entre procesos (no exportado) y guarda contra fallos |
| `SeguirProvider` | Buzón de «Para seguir viendo», permiso de firma (`CONTRATO-TAMIX.md`) |

Pruebas de lógica (204, sin librerías): `pruebas/com/tamix/home/logica/Pruebas.java`, se ejecutan con `bash construir.sh pruebas`.

## Límites conocidos

- Con cualquier servicio de accesibilidad activo, la pantalla «Estado de la red» de Amazon sale sin foco: Tamix Home › Ajustes › Botón Inicio › «Pausar: Inicio abre Amazon», o «Dejar de usar Tamix Home».
- Si falta memoria, Android puede matar el servicio del botón Inicio y Fire OS 8 no siempre lo vuelve a enlazar: repetir el paso 3 o reiniciar.
- No puede enseñar lo que YouTube o Prime Video dejan a medias: Android solo deja leer esas filas a apps del sistema (comprobado en el emulador).
- Buscar busca solo entre las apps instaladas: no hay forma pública conocida de abrir el buscador de Fire TV.
- En un Android TV de Google, Play Protect retiene la instalación de Tamix IPTV («Instalar de todas formas»). Fire TV no lleva Play Protect.

## Sin comprobar

Probado en un Fire TV real el 1-dic-2026 (con pulsaciones simuladas por ADB): instalación, botón Inicio desde varias apps y en ráfaga, arranque en Tamix Home tras reiniciar, los 4 lotes de `6-limpiar.sh` (y otros paquetes con el mismo guion), y la actualización de Tamix Home desde su aviso (descarga, firma, instalador del sistema e instalación).

Pendiente:
- El botón Inicio **con el mando físico**, y el reposo largo.
- La actualización de Tamix IPTV desde el aviso en el aparato (usa el mismo código que la de Tamix Home).
- El teclado de Fire OS con la cruceta en los tres sitios donde sale.
- Que la limpieza aguante una actualización de Fire OS (deshacer antes).

## Licencias

- Código de terceros (MIT, adaptado de dumbtv y FireFrame): `THIRD_PARTY.md`.
- Fondos: generados por el propio repositorio, sin imágenes de terceros (`FONDOS.md`). La foto del día muestra en pantalla su autor y licencia.
- Datos del tiempo: Open-Meteo, CC BY 4.0, uso no comercial.
- Contrato de datos con Tamix IPTV para «Para seguir viendo»: `CONTRATO-TAMIX.md`.
