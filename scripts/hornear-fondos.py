"""Pinta el velo oscuro dentro de cada foto de fondos/ y la deja en app/assets/.

El velo (más oscuro arriba, abajo y a la izquierda, para que se lean la hora y los títulos) se pintaba
en el aparato cada vez que cambiaba el fondo: 2 millones de píxeles por software. Hecho aquí una sola
vez, el aparato decodifica la foto directamente a memoria de vídeo y no la toca.

    python scripts/hornear-fondos.py            # todas
    python scripts/hornear-fondos.py cine lago  # solo esas

Necesita Pillow y numpy. Los originales (fondos/) no se empaquetan en la APK.
"""
import os
import sys

import numpy as np
from PIL import Image

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ORIGEN, DESTINO = os.path.join(RAIZ, 'fondos'), os.path.join(RAIZ, 'app', 'assets')

# Los mismos degradados que Pintor.foto(): (posición, alfa, r, g, b)
VERTICAL = [(0, 0x80, 0, 0, 0), (.26, 0, 0, 0, 0), (.42, 0x0D, 0, 0, 0), (.74, 0x99, 4, 5, 12), (1, 0xE0, 4, 5, 12)]
IZQUIERDA_ALFA, IZQUIERDA_HASTA = 0x73, .48


def hornear(nombre):
    im = Image.open(os.path.join(ORIGEN, nombre)).convert('RGB')
    w, h = im.size
    if w * 9 > h * 16:  # sobra ancho
        nw = round(h * 16 / 9)
        im = im.crop(((w - nw) // 2, 0, (w - nw) // 2 + nw, h))
    else:
        nh = round(w * 9 / 16)
        im = im.crop((0, (h - nh) // 2, w, (h - nh) // 2 + nh))
    if im.width > 1920:
        im = im.resize((1920, 1080), Image.LANCZOS)
    w, h = im.size
    px = np.asarray(im, dtype=np.float32)

    y = (np.arange(h, dtype=np.float32) + .5) / h
    pos = [p[0] for p in VERTICAL]
    alfa = np.interp(y, pos, [p[1] / 255 for p in VERTICAL])[:, None, None]
    color = np.stack([np.interp(y, pos, [p[k] for p in VERTICAL]) for k in (2, 3, 4)], axis=1)[:, None, :]
    px = px * (1 - alfa) + color * alfa

    x = (np.arange(w, dtype=np.float32) + .5) / w
    lado = (IZQUIERDA_ALFA / 255) * np.clip(1 - x / IZQUIERDA_HASTA, 0, 1)
    px = px * (1 - lado[None, :, None])

    # Ruido de medio nivel antes de redondear: sin él, el degradado oscuro hace bandas.
    rng = np.random.default_rng(7)
    px = np.clip(px + rng.uniform(-.5, .5, px.shape), 0, 255).round().astype(np.uint8)
    salida = os.path.join(DESTINO, nombre)
    Image.fromarray(px).save(salida, quality=88, optimize=True)
    print('%-18s %dx%d  %d KB' % (nombre, w, h, os.path.getsize(salida) // 1024))


if __name__ == '__main__':
    quiere = set(sys.argv[1:])
    for f in sorted(os.listdir(ORIGEN)):
        if f.endswith('.jpg') and (not quiere or f[:-4] in quiere):
            hornear(f)
