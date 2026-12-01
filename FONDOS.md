# Fondos incluidos

Solo **fotografías reales** con licencia CC0 o dominio público (decisión del 30-nov-2026: fuera las ilustradas o generadas con IA). Licencia leída en la ficha de cada fichero en Wikimedia Commons el 30-nov-2026 (las nuevas, por su API) o, las anteriores, en el `CREDITS.md` de [cleanyourtv](https://github.com/Gathin23/cleanyourtv) y el `SOURCES.md` de deportes de Tamix el 29-nov-2026.

- `fondos/` — originales recortados a 16:9 (como mucho 1920x1080). No entran en la APK.
- `app/assets/` — los mismos con el velo oscuro ya pintado. Se regeneran con `python scripts/hornear-fondos.py` (Pillow y numpy). Sin subcarpeta: aapt2 en Windows la guarda con barra invertida y Android no la encuentra.

Para añadir una foto: dejarla en `fondos/nombre.jpg`, pasar el guion, darla de alta en `Fondos.java` y apuntarla aquí con su licencia.

| Fichero | Origen (Wikimedia Commons) | Autor | Licencia |
|---|---|---|---|
| cine.jpg | [Kino Atlas Interier J](https://commons.wikimedia.org/wiki/File:Kino_Atlas_Interier_J.jpg) | Mojmir Churavy | CC0 |
| proyector.jpg | [Noom Peerapong 2015 (Unsplash)](https://commons.wikimedia.org/wiki/File:Noom_Peerapong_2015_(Unsplash).jpg) | Noom Peerapong | CC0 |
| salon.jpg | [2K Life (Unsplash)](https://commons.wikimedia.org/wiki/File:2K_Life_(Unsplash).jpg) | Rhett Noonan | CC0 |
| ciudad-dia.jpg | [53rd St Sunrise (Unsplash)](https://commons.wikimedia.org/wiki/File:53rd_St_Sunrise_(Unsplash).jpg) | ben o'bro | CC0 |
| salon-dia.jpg | [Budapest Apartment (Unsplash)](https://commons.wikimedia.org/wiki/File:Budapest_Apartment_(Unsplash).jpg) | Justin Schüler | CC0 |
| ciudad.jpg | [City of lights (Unsplash)](https://commons.wikimedia.org/wiki/File:City_of_lights_(Unsplash).jpg) | Luca Bravo | CC0 |
| bahia.jpg | [City Lights at Night (Unsplash)](https://commons.wikimedia.org/wiki/File:City_Lights_at_Night_(Unsplash_-uzgaA9LfNw).jpg) | Alex Wong | CC0 |
| tierra.jpg | [ISS-65 Northwest America at night, city lights](https://commons.wikimedia.org/wiki/File:ISS-65_Northwest_America_at_night,_city_lights.jpg) | NASA; no respalda el proyecto | Dominio público |
| concierto.jpg | [Smoke and light beams (Unsplash)](https://commons.wikimedia.org/wiki/File:Smoke_and_light_beams_(Unsplash).jpg) | Daniel Robert | CC0 |
| playa.jpg | [Sunset over beach (Unsplash)](https://commons.wikimedia.org/wiki/File:Sunset_over_beach_(Unsplash).jpg) | Charlie Hang | CC0 |
| boreal.jpg | [Northern Lights above Iceland (Unsplash)](https://commons.wikimedia.org/wiki/File:Northern_Lights_above_Iceland_(Unsplash).jpg) | Vincent Guth | CC0 |
| via-lactea.jpg | [Milky Way Silverthorne (Unsplash)](https://commons.wikimedia.org/wiki/File:Milky_Way_Silverthorne_(Unsplash).jpg) | Nathan Anderson | CC0 |
| carretera.jpg | [Bird's-eye view of an autumn road (Unsplash)](https://commons.wikimedia.org/wiki/File:Bird%27s-eye_view_of_an_autumn_road_(Unsplash).jpg) | Tim Gouw | CC0 |
| costa.jpg | [Carmel by the Sea Coastline (Unsplash)](https://commons.wikimedia.org/wiki/File:Carmel_by_the_Sea_Coastline_(Unsplash).jpg) | Chris Leipelt | CC0 |
| dunas.jpg | [Desert Dunes (Unsplash)](https://commons.wikimedia.org/wiki/File:Desert_Dunes_(Unsplash).jpg) | Joe Mania | CC0 |
| lago.jpg | [Where the mountains meet the sky (Unsplash)](https://commons.wikimedia.org/wiki/File:Where_the_mountains_meet_the_sky_(Unsplash).jpg) | Linford Miles | CC0 |
| alpes.jpg | [Swiss Alps (Unsplash)](https://commons.wikimedia.org/wiki/File:Swiss_Alps_(Unsplash).jpg) | Vladimir Nordmann | CC0 |
| otono.jpg | [White Mount Baker slope (Unsplash)](https://commons.wikimedia.org/wiki/File:White_Mount_Baker_slope_(Unsplash).jpg) | David Preston | CC0 |
| aurora.jpg | [The aurora borealis blankets the Earth (iss072e159172)](https://commons.wikimedia.org/wiki/File:The_aurora_borealis_blankets_the_Earth_(iss072e159172).jpg) | NASA (Expedición 72); no respalda el proyecto | Dominio público |
| estadio.jpg | [Well lit soccer stadium (Unsplash)](https://commons.wikimedia.org/wiki/File:Well_lit_soccer_stadium_(Unsplash).jpg) | — | CC0 |
| noche-futbol.jpg | [Dinamo Zagreb v Maribor](https://commons.wikimedia.org/wiki/File:Dinamo_Zagreb_v_Maribor.jpg) | — | CC0 |
| f1.jpg | [Formula 1 2016](https://commons.wikimedia.org/wiki/File:Formula_1_2016_-i---i-_(30063705664).jpg) | — | CC0 |
| tenis.jpg | [Centre court 2006](https://commons.wikimedia.org/wiki/File:Centre_court_2006.JPG) | — | Dominio público |
| combate.jpg | [BRAVE Darius-7](https://commons.wikimedia.org/wiki/File:BRAVE_Darius-7.jpg) | — | CC0 |

**Foto del día:** no va incluida; se descarga cada día de Wikimedia Commons (`FotoDia.java`). Muchas son CC BY-SA: por eso se enseña en pantalla autor y licencia mientras está puesta.

**Retiradas el 30-nov-2026** (ilustradas o generadas con IA, de los temas midnight-glass y twilight de cleanyourtv): cine (la anterior), arena, orbita, galaxia, concierto (la anterior), fuji, tren, arco. Siguen en el historial de git.

**Fuera a propósito:** cualquier foto con CC BY o CC BY-SA (obligan a citar al autor en pantalla) y las carátulas de películas y series, que tienen dueño: las tarjetas Películas y Series llevan recortes de estas fotos hasta que Tamix entrega dos carátulas reales de cada tipo.
