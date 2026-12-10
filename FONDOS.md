# Fondos incluidos

**Campos de color generados, sin fotografías ni imágenes de terceros** (decisión del 10-dic-2026).

Palabras de Alejandro, 10-dic-2026: «https://liquidglass.onemorethink.dev esta estética es fenomenal tanto para la aplicación de tamix home como para la aplicación de tamix iptv, analízalo y aplica todo lo que puedas» y «el diseño de tamix home es que da mucho que desear, con fotos muy malas de fondo de pantalla, horribles y un diseño poco profesional».

Esto **revoca la decisión del 30-nov-2026** («solo fotografías reales», fuera las ilustradas o generadas con IA). Los nuevos fondos no son fotos, ni ilustraciones, ni imágenes de IA: son degradados suaves calculados por un guion, sin derechos de nadie.

- `tools/fondos.py` los genera (Pillow y numpy) en `app/assets/<id>.jpg`, 1920x1080, con el velo ya pintado (arriba para la hora, a la izquierda para el título, abajo para la fila de apps) y ruido de ±1,25 niveles para que el degradado no haga escalones. Semilla fija: cada pasada da los mismos ficheros. `--hoja ruta.jpg` saca una hoja de contacto.
- Sin subcarpeta en `app/assets/`: aapt2 en Windows la guarda con barra invertida y Android no la encuentra.
- Paleta de **tres colores** (regla del 10-dic-2026): la familia tinta/grafito del fondo, el blanco translúcido del cristal (lo pinta el código) y el rojo de Tamix (`#DC0A06`) como único acento, aquí apagado en Brasa y Ascua. Nunca azul.

| id | De | Uso |
|---|---|---|
| tinta | noche | Deportes, «Más apps», fondo de reserva |
| humo | noche | Series |
| eclipse | noche | Televisión, Prime Video |
| brasa | noche | Películas, Tamix IPTV, YouTube, aviso de versión |
| grafito | día | Deportes, «Más apps», fondo de reserva |
| niebla | día | Series |
| alba | día | Televisión, Prime Video |
| ascua | día | Películas, Tamix IPTV, YouTube, aviso de versión |

Tamaño: 8 ficheros, unos 415 KB en total (las 24 fotos ocupaban 8,5 MB en la APK y otros 8,7 MB de originales en `fondos/`).

Para añadir uno: darlo de alta en `FONDOS` y `NOMBRES` de `tools/fondos.py`, pasar el guion, apuntarlo en `Fondos.java` y en esta tabla.

**Foto del día:** sigue, opcional (no va incluida; se descarga cada día de Wikimedia Commons con `FotoDia.java`). Muchas son CC BY-SA: por eso se enseña en pantalla autor y licencia mientras está puesta.

**Retiradas el 10-dic-2026:** las 24 fotografías CC0 y de dominio público (cine, proyector, salon, salon-dia, ciudad, ciudad-dia, estadio, noche-futbol, concierto, bahia, tierra, aurora, boreal, via-lactea, playa, costa, carretera, dunas, lago, alpes, otono, f1, tenis, combate), sus originales de `fondos/`, `scripts/hornear-fondos.py` y los buscadores de Wikimedia (`scripts/commons-*.py`). Quien tuviera una elegida pasa al campo más parecido (`Fondos.RETIRADAS`). Siguen en el historial de git, con su autor y licencia en la versión anterior de este fichero.

**Retiradas el 30-nov-2026** (ilustradas o generadas con IA, de los temas midnight-glass y twilight de cleanyourtv): cine (la anterior), arena, orbita, galaxia, concierto (la anterior), fuji, tren, arco.

**Carátulas:** las tarjetas Películas y Series solo enseñan las dos portadas reales que manda Tamix; sin ellas van limpias (icono y nombre), sin carteles de muestra.
