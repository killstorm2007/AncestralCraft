"""Pinta el cristal de alma, los sellos y las animaciones de esencias y corazones. Uso: python pintar_limbo.py (desde la raíz)."""
import json, math, random
from PIL import Image
T = 'src/main/resources/assets/ancestralcraft/textures/'


def meta(ruta, tiempo, interpola=True):
    with open(ruta + '.mcmeta', 'w', newline='\n') as f:
        json.dump({"animation": {"frametime": tiempo, "interpolate": interpola}}, f, indent=2)


def cristal():
    random.seed(4)
    n = 8
    im = Image.new('RGBA', (16, 16 * n))
    ruido = [[random.uniform(-14, 14) for _ in range(16)] for _ in range(16)]
    for k in range(n):
        for y in range(16):
            for x in range(16):
                faceta = [26, 8, -10, -26][x % 4] if x % 4 != 3 else -34
                alto = 1 - y / 15                                    # la punta es más clara
                onda = max(0, math.cos((y / 16 + k / n) * 2 * math.pi)) ** 4 * 46
                b = 150 + alto * 62 + faceta + ruido[y][x] * .6 + onda
                im.putpixel((x, y + 16 * k), (int(max(0, min(255, b * .42 + alto * 70))), int(max(0, min(255, b * .98))), int(max(0, min(255, b * 1.08))), 255))
    im.save(T + 'block/cristal_alma.png')
    meta(T + 'block/cristal_alma.png', 5)


GLIFOS = {
    'negro': ("..###..", ".#####.", ".#.#.#.", ".#####.", "..#.#..", "..###..", "......."),     # calavera
    'blanco': ("...#...", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "...#..."),   # escarcha
    'rojo': ("...#...", "..##...", "..###..", ".####..", ".##.##.", ".#...#.", "..###.."),      # llama
    'amarillo': (".......", "#..#..#", "##.#.##", "#######", "#######", ".......", "#######"),  # corona
}
COLOR = {  # aro claro, aro oscuro, cara, cara en sombra, glifo
    'negro': ('8f7ab8', '3b2d57', '241c33', '15101f', 'c9a4ff'), 'blanco': ('ffffff', '8fa9c4', 'dfeaf5', 'b3c7dc', '2f9fe0'),
    'rojo': ('ff9a5c', '6b1410', 'a31f1a', '741310', 'ffd070'), 'amarillo': ('fff2a8', '9a6414', 'e0b03a', 'b98420', 'fffbe0')}


def hexa(c, a=255):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def sellos():
    for nombre, g in GLIFOS.items():
        claro, oscuro, cara, sombra, tinta = map(hexa, COLOR[nombre])
        im = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 8.5)
                if d <= 7.1:
                    luz = (x - 7.5) + (y - 8.5)
                    if d > 6.2: c = hexa('1a1420')
                    elif d > 5.0: c = claro if luz < 0 else oscuro
                    else: c = cara if luz < 3 else sombra
                    im.putpixel((x, y), c)
        for (x, y) in ((7, 0), (8, 0), (6, 1), (9, 1)):              # argolla
            im.putpixel((x, y), claro if x < 8 else oscuro)
        for y, fila in enumerate(g):
            for x, ch in enumerate(fila):
                if ch == '#': im.putpixel((4 + x, 5 + y), tinta)
        im.save(T + f'item/sello_{nombre}.png')


def destello(nombre, cuadros=12, quietos=6):
    """Un reflejo cruza el objeto en diagonal y descansa."""
    ruta = T + f'item/{nombre}.png'
    base = Image.open(ruta).convert('RGBA').crop((0, 0, 16, 16))
    im = Image.new('RGBA', (16, 16 * (cuadros + quietos)))
    for k in range(cuadros + quietos):
        for y in range(16):
            for x in range(16):
                r, g, b, a = base.getpixel((x, y))
                if a:
                    f = max(0, 1 - abs((x + y) - (k * 40 / cuadros - 5)) / 3) * .6 if k < cuadros else 0
                    r, g, b = (int(c + (255 - c) * f) for c in (r, g, b))
                im.putpixel((x, y + 16 * k), (r, g, b, a))
    im.save(ruta); meta(ruta, 3)


def latido(nombre):
    """Dos latidos seguidos y una pausa."""
    ruta = T + f'item/{nombre}.png'
    base = Image.open(ruta).convert('RGBA').crop((0, 0, 16, 16))
    fuerza = [0, .35, .1, .45, .2, 0, 0, 0, 0, 0]
    im = Image.new('RGBA', (16, 16 * len(fuerza)))
    for k, f in enumerate(fuerza):
        for y in range(16):
            for x in range(16):
                r, g, b, a = base.getpixel((x, y))
                im.putpixel((x, y + 16 * k), (int(r + (255 - r) * f), int(g + (255 - g) * f * .8), int(b + (255 - b) * f * .8), a))
    im.save(ruta); meta(ruta, 3)


if __name__ == '__main__':
    cristal(); sellos()
    for e in ('esencia_negra', 'esencia_blanca', 'esencia_roja', 'esencia_amarilla', 'esencia_alma', 'ceniza_alma', 'escama_hidra'): destello(e)
    for c in ('corazon_rojo', 'corazon_amarillo', 'corazon_del_limbo'): latido(c)
