"""Icono de los dos paquetes, hecho con el arte del mod: la cabeza de la Hidra, la espada y el corazón.

Uso: python tools/generar_icono.py   (solo hace falta al cambiar el diseño; necesita Pillow)
"""
import os
import random

from PIL import Image

BEDROCK = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURAS = os.path.join(BEDROCK, "..", "src", "main", "resources", "assets", "ancestralcraft", "textures")
LADO = 64  # se dibuja pequeño y se amplía sin suavizar


def icono():
    r = Image.new("RGBA", (LADO, LADO))
    azar = random.Random(3)
    for y in range(LADO):
        for x in range(LADO):
            luz = max(0.0, 1 - ((x - 32) ** 2 + (y - 26) ** 2) ** 0.5 / 38)
            grano = azar.randint(-4, 4)
            r.putpixel((x, y), (int(14 + 62 * luz) + grano, int(11 + 24 * luz) + grano, int(24 + 96 * luz) + grano, 255))

    def pegar(imagen, lado, donde):
        r.alpha_composite(imagen.resize((imagen.width * lado, imagen.height * lado), Image.NEAREST), donde)

    barra = Image.open(os.path.join(BEDROCK, "datos", "barra_hidra.png")).convert("RGBA")
    cabeza = barra.crop((0, 0, 18, 18))
    cabeza = cabeza.crop(cabeza.getbbox())
    pegar(cabeza, 3, ((LADO - cabeza.width * 3) // 2, 4))
    for nombre, donde in (("espada_limbo", (2, 30)), ("corazon_rojo", (30, 30))):
        pegar(Image.open(os.path.join(TEXTURAS, "item", nombre + ".png")).convert("RGBA").crop((0, 0, 16, 16)), 2, donde)
    # Marco dorado.
    for i in range(LADO):
        for borde, color in ((0, (58, 40, 16, 255)), (1, (214, 170, 72, 255))):
            fin = LADO - 1 - borde
            if borde <= i <= fin:
                for p in ((i, borde), (i, fin), (borde, i), (fin, i)):
                    r.putpixel(p, color)
    return r.resize((256, 256), Image.NEAREST)


def main():
    imagen = icono()
    for paquete in ("behavior_pack", "resource_pack"):
        imagen.save(os.path.join(BEDROCK, paquete, "pack_icon.png"))
    print("Icono generado.")


if __name__ == "__main__":
    main()
