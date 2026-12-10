"""Genera los fondos de Tamix Home: campos de color suaves, sin fotos ni imágenes de IA.

    python tools/fondos.py            escribe app/assets/<id>.jpg (1920x1080)
    python tools/fondos.py --hoja R   además, una hoja de contacto en R

Paleta de tres colores (decisión del 10-dic-2026): la familia tinta/grafito del fondo, el blanco
translúcido del cristal (lo pone el código) y el rojo de Tamix como único acento, aquí apagado.
El velo (arriba para la hora, a la izquierda para el texto, abajo para la fila de apps) va
horneado: en el aparato no se pinta nada encima. Mismo resultado en cada pasada (semilla fija).
Necesita Pillow y numpy.
"""
import argparse
import os

import numpy as np
from PIL import Image

W, H = 1920, 1080
RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SALIDA = os.path.join(RAIZ, "app", "assets")

# Color 1, la familia del fondo: tinta y grafito fríos, un solo tono a distintas luces.
TINTA = (7, 8, 11)
GRAFITO = (52, 56, 66)
PIZARRA = (92, 98, 112)
PLATA = (150, 156, 170)
# Color 3, el acento: rojo de Tamix (#DC0A06) y su versión apagada.
ROJO = (220, 10, 6)
ASCUA = (120, 10, 8)

# id: (manchas [(cx, cy, rx, ry, color, fuerza)], luz del velo: 1 = de noche, menos = de día)
FONDOS = {
    # De noche
    "tinta": ([(.22, .18, .62, .55, PIZARRA, .50), (.86, .78, .55, .50, GRAFITO, .55)], 1.0),
    "humo": ([(.50, .30, .80, .55, PIZARRA, .55), (.12, .90, .50, .45, GRAFITO, .55)], 1.0),
    "eclipse": ([(.78, .05, .55, .38, PIZARRA, .65), (.78, .05, .22, .16, PLATA, .35), (.20, .85, .55, .45, GRAFITO, .40)], 1.0),
    "brasa": ([(.86, .80, .48, .52, ASCUA, .70), (.70, .95, .22, .25, ROJO, .30), (.18, .15, .60, .50, GRAFITO, .60)], 1.0),
    # De día: la misma familia, más luz
    "grafito": ([(.24, .12, .70, .58, PLATA, .55), (.84, .70, .55, .55, PIZARRA, .60)], .78),
    "niebla": ([(.55, .25, .90, .60, PLATA, .50), (.10, .80, .60, .50, PIZARRA, .55)], .78),
    "alba": ([(.70, .00, .75, .50, PLATA, .70), (.25, .75, .60, .50, PIZARRA, .45)], .78),
    "ascua": ([(.88, .20, .50, .55, ROJO, .42), (.60, .05, .50, .35, ASCUA, .40), (.20, .70, .70, .60, PIZARRA, .55)], .78),
}
# En el orden en que se ofrecen en Ajustes
NOMBRES = {
    "tinta": "Tinta", "grafito": "Grafito", "humo": "Humo", "niebla": "Niebla",
    "eclipse": "Eclipse", "alba": "Alba", "brasa": "Brasa", "ascua": "Ascua",
}


def campo(manchas, luz, semilla):
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    x /= W
    y /= H
    img = np.zeros((H, W, 3), np.float32) + np.array(TINTA, np.float32)
    for cx, cy, rx, ry, color, fuerza in manchas:
        d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
        w = (np.exp(-d * 1.7) * fuerza)[..., None]
        img = img * (1 - w) + np.array(color, np.float32) * w
    # Velo horneado: arriba (hora), a la izquierda (título) y abajo (fila de apps), más una viñeta.
    velo = np.ones((H, W), np.float32)
    velo *= 1 - .38 * luz * np.clip(1 - y / .30, 0, 1) ** 1.6
    velo *= 1 - .30 * luz * np.clip(1 - x / .55, 0, 1) ** 1.4
    velo *= 1 - .58 * luz * np.clip((y - .58) / .42, 0, 1) ** 1.3
    velo *= 1 - .28 * np.clip(((x - .5) ** 2 + (y - .5) ** 2) * 2.2, 0, 1)
    img *= velo[..., None]
    # Un degradado suave en 8 bits hace escalones: ruido de ±1,25 niveles antes de redondear.
    img += np.random.default_rng(semilla).uniform(-1.25, 1.25, img.shape)
    return Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8))


def main():
    a = argparse.ArgumentParser()
    a.add_argument("--hoja", help="ruta de una hoja de contacto con todos los fondos")
    args = a.parse_args()
    os.makedirs(SALIDA, exist_ok=True)
    tw, th = 480, 270
    hoja = Image.new("RGB", (tw * 4, th * 2))
    total = 0
    for i, (k, (manchas, luz)) in enumerate(FONDOS.items()):
        im = campo(manchas, luz, 1000 + i)
        ruta = os.path.join(SALIDA, k + ".jpg")
        im.save(ruta, quality=90, optimize=True, progressive=False, subsampling=0)
        total += os.path.getsize(ruta)
        print(f"{k:8s} {os.path.getsize(ruta) // 1024:4d} KB")
        hoja.paste(im.resize((tw, th), Image.LANCZOS), ((i % 4) * tw, (i // 4) * th))
    print(f"total    {total // 1024:4d} KB")
    if args.hoja:
        hoja.save(args.hoja, quality=90)


if __name__ == "__main__":
    main()
