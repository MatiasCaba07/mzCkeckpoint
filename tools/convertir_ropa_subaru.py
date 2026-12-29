#!/usr/bin/env python3
"""La textura original del conjunto es para un modelo 3D propio (64x64). La armadura normal usa otra
distribucion (64x32): esto recompone cada parte (capa interior + exterior) en su sitio.
Uso: python3 -I tools/convertir_ropa_subaru.py <textura original 64x64>"""
import os, sys
from PIL import Image

src = Image.open(sys.argv[1]).convert('RGBA')
assert src.size == (64, 64), 'se espera la textura original de 64x64'
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..',
                   'src/main/resources/assets/mzcheckpoint/textures/entity/equipment')

def box(u, v, w, h, d):
    return src.crop((u, v, u + 2 * (w + d), v + d + h))

def layers(a, b, w=4, h=12, d=4):
    out = box(*a, w, h, d)
    out.alpha_composite(box(*b, w, h, d))
    return out

def mirror(img, w=4, h=12, d=4):
    """Espejo de una caja desplegada (los brazos y piernas del modelo original van al reves que en la armadura)."""
    out = Image.new('RGBA', img.size)
    def put(x, y, fw, fh, tx):
        out.paste(img.crop((x, y, x + fw, y + fh)).transpose(Image.FLIP_LEFT_RIGHT), (tx, y))
    put(d, 0, w, d, d); put(d + w, 0, w, d, d + w)                     # arriba y abajo
    put(0, d, d, h, d + w); put(d + w, d, d, h, 0)                     # costados
    put(d, d, w, h, d); put(2 * d + w, d, w, h, 2 * d + w)             # frente y espalda
    return out

def save(layer, parts):
    img = Image.new('RGBA', (64, 32))
    for pos, part in parts:
        img.paste(part, pos)
    path = f'{OUT}/{layer}/subaru_tracksuit.png'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

save('humanoid', [((16, 16), layers((0, 16), (32, 0), 8)),           # chaqueta
                  ((40, 16), mirror(layers((32, 16), (0, 48)))),     # mangas
                  ((0, 16), mirror(layers((16, 48), (32, 48))))])    # zapatillas
save('humanoid_leggings', [((16, 16), box(0, 32, 8, 12, 4)),         # cintura
                           ((0, 16), mirror(layers((24, 32), (40, 32))))])  # pantalones
