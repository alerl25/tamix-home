"""Baja fotos de Commons por título a fondos/ (1920x1080) e imprime su línea para FONDOS.md. Luego: hornear-fondos.py. Uso: commons-bajar.py nombre=Título ..."""
import sys, json, time, urllib.request, urllib.parse, os, re, io
from PIL import Image
UA = 'fondos-tele/1.0 (uso personal; python-urllib)'
OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'fondos')

def get(u):
    return urllib.request.urlopen(urllib.request.Request(u, headers={'User-Agent': UA}), timeout=90).read()

for par in sys.argv[1:]:
    nombre, titulo = par.split('=', 1)
    q = urllib.parse.urlencode(dict(action='query', format='json', titles=titulo, prop='imageinfo', iiprop='url|extmetadata', iiurlwidth=1920))
    p = list(json.loads(get('https://commons.wikimedia.org/w/api.php?' + q))['query']['pages'].values())[0]['imageinfo'][0]
    e = p['extmetadata']; art = re.sub('<[^>]+>', '', e.get('Artist', {}).get('value', '')).strip()
    im = Image.open(io.BytesIO(get(p['thumburl']))).convert('RGB')
    w, h = im.size; th = round(w * 9 / 16)
    if th <= h:
        y = (h - th) // 2; im = im.crop((0, y, w, y + th))
    else:
        tw = round(h * 16 / 9); x = (w - tw) // 2; im = im.crop((x, 0, x + tw, h))
    im = im.resize((1920, 1080), Image.LANCZOS)
    f = os.path.join(OUT, nombre + '.jpg'); im.save(f, quality=84, optimize=True)
    print('| %s.jpg | [%s](%s) | %s | %s |' % (nombre, titulo[5:-4], p['descriptionurl'], art, e.get('LicenseShortName', {}).get('value', '')))
    time.sleep(4)
