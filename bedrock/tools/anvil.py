"""Lector de bloques de las regiones .mca de Java (solo lectura)."""
import gzip
import os
import struct
import zlib

import nbt

AIRE = "minecraft:air"


class ChunkAusente(Exception):
    pass


def desempaquetar(largos, bits):
    por, mascara = 64 // bits, (1 << bits) - 1
    r = []
    for v in largos:
        v &= (1 << 64) - 1
        r += [(v >> (j * bits)) & mascara for j in range(por)]
    return r[:4096]


def canonico(entrada):
    """Admite el formato clásico ({Name, Properties}) y el de 26.3 (texto, {"": nombre} o {id, properties})."""
    if isinstance(entrada, str):
        return entrada
    nombre = entrada.get("id") or entrada.get("Name") or entrada[""]
    props = entrada.get("properties") or entrada.get("Properties")
    if not props:
        return nombre
    return nombre + "[" + ",".join(f"{k}={props[k]}" for k in sorted(props)) + "]"


class Mundo:
    def __init__(self, carpeta):
        self.carpeta = carpeta
        self._regiones = {}
        self._chunks = {}

    def _region(self, rx, rz):
        if (rx, rz) not in self._regiones:
            ruta = os.path.join(self.carpeta, f"r.{rx}.{rz}.mca")
            datos = None
            if os.path.exists(ruta):
                with open(ruta, "rb") as f:
                    datos = f.read()
            self._regiones[rx, rz] = datos
        return self._regiones[rx, rz]

    def _chunk(self, cx, cz):
        """{sy: (paleta, índices)} del chunk."""
        if (cx, cz) not in self._chunks:
            datos = self._region(cx >> 5, cz >> 5)
            sitio = 4 * ((cx & 31) + (cz & 31) * 32)
            desde = struct.unpack_from(">I", datos, sitio)[0] >> 8 if datos else 0
            if not desde:
                raise ChunkAusente(f"chunk {cx},{cz}")
            largo, tipo = struct.unpack_from(">iB", datos, desde * 4096)
            if tipo not in (1, 2, 3):
                raise ValueError(f"compresión {tipo} no admitida en el chunk {cx},{cz}")
            cuerpo = datos[desde * 4096 + 5: desde * 4096 + 4 + largo]
            raiz = nbt.leer({1: gzip.decompress, 2: zlib.decompress, 3: bytes}[tipo](cuerpo))
            estado = raiz.get("Status", "minecraft:full")
            if estado != "minecraft:full":
                raise ChunkAusente(f"chunk {cx},{cz} a medias ({estado})")
            secciones = {}
            for s in raiz["sections"]:
                bs = s.get("block_states")
                if not bs:
                    continue
                paleta = [canonico(p) for p in bs["palette"]]
                if "data" in bs:
                    bits = max(4, (len(paleta) - 1).bit_length())
                    indices = desempaquetar(bs["data"], bits)
                else:
                    indices = [0] * 4096
                secciones[int(s["Y"])] = (paleta, indices)
            self._chunks[cx, cz] = secciones
        return self._chunks[cx, cz]

    def seccion(self, cx, sy, cz):
        return self._chunk(cx, cz).get(sy) or ([AIRE], [0] * 4096)

    def bloque(self, x, y, z):
        paleta, indices = self.seccion(x >> 4, y >> 4, z >> 4)
        return paleta[indices[((y & 15) << 8) | ((z & 15) << 4) | (x & 15)]]

    def olvidar(self):
        self._chunks.clear()
