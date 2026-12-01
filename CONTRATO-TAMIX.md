# Contrato Tamix ↔ Tamix Home (v1)

## 1. Enlaces que abre Tamix Home

`VIEW` dirigido a `com.tamix.iptv`: `tamix://movies`, `tamix://series`, `tamix://tv`, `tamix://sports`. Si no resuelven, abre la app normal.
«Para seguir viendo» abre `tamix://title/<tipo>/<id>` si Tamix publicó `abreElementos=true` y el enlace resuelve; si no, `tamix://<tipo>`; si no, la app normal. El id es aleatorio (32 hex) y solo Tamix sabe a qué título corresponde.

## 2. «Para seguir viendo»: Tamix entrega, Tamix Home guarda

Tamix llama al buzón; Tamix Home nunca despierta a Tamix ni lee sus datos. Sin entrega, la fila no existe.

- Proveedor: `content://com.tamix.home.seguir`, método `call`.
- Permiso de firma `com.tamix.home.permission.PUBLICAR_SEGUIR`: **las dos APK con la misma clave**. Además se comprueba que quien llama es `com.tamix.iptv`.
- `publicar` sustituye la lista entera; `borrar` la vacía. Devuelve `version`, `aceptados`, `rechazados`.

| Extra | Tipo | |
|---|---|---|
| `version` | int | 1 |
| `abreElementos` | boolean | ver apartado 1 |
| `elementos` | ArrayList\<Bundle\> | hasta 12 |
| `portadas` | Bundle, opcional | byte[] `movies0`, `movies1`, `series0`, `series1` para las tarjetas; mismas reglas que `caratula` |

| Campo del elemento | Tipo | Regla |
|---|---|---|
| `id` | String | `[A-Za-z0-9_-]{1,64}`, opaco: **nunca** la dirección ni algo de lo que se deduzca la cuenta |
| `tipo` | String | `movies`, `series`, `tv`, `sports` |
| `titulo` | String | 1–80 caracteres |
| `subtitulo` | String, opcional | hasta 80 («T2 · E4») |
| `progreso` | int | 0–100 |
| `actualizado` | long | ms desde 1970; ordena la fila |
| `caratula` | byte[] | JPEG/PNG/WebP de hasta 48 KB, 228x342 aprox. Los bytes, no la dirección |

Lista blanca cerrada: un campo de más, un tipo que no cuadra o un texto con pinta de dirección, correo, IP, lista o credencial descarta **el elemento entero**. Validación y pruebas: `logica/ContratoSeguir`, `pruebas/`.
Se guarda en la carpeta privada de Tamix Home (`allowBackup=false`); nadie puede leerlo por el proveedor.

## 3. Lado Tamix (en el repositorio de Tamix IPTV, que no es público)

- Nativo: `TamixHomePlugin` (solo en tele, con Tamix Home instalada y el permiso de firma concedido), `TamixHomeFeed` (validación, sin Android), `TamixHomeCovers` (carteles de `image.tmdb.org` sin seguir redirecciones, reducidos a 228x342 y 30 KB como mucho; sin cartel, uno propio con el título). Permiso y `<queries>` en el manifiesto.
- Web: `services/tamix-home/`. Publica al navegar, al volver del reproductor, al irse al inicio y al cambiar la biblioteca (10 s de espera), y solo si algo ha cambiado.
- Control parental: lo que tiene una copia en una categoría bloqueada no se entrega **nunca** con el control activado, ni con el PIN metido (el inicio lo ve todo el mundo). Al cambiar un bloqueo se retira en el momento.
- Solo listas Xtream (las del catálogo unificado). El permiso lo define Tamix Home: si Tamix se instaló antes, reinstalarla por encima (`install -r`) por si Android no se lo concede solo [sin comprobar].
