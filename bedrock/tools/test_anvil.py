import os
import struct
import tempfile
import unittest
import zlib

import anvil
import nbt


class Nbt(unittest.TestCase):
    def test_ida_y_vuelta(self):
        raiz = {"a": nbt.Byte(1), "b": nbt.Short(2), "c": nbt.Int(-3), "d": nbt.Long(1 << 40),
                "e": "ñ", "f": nbt.Lista(nbt.Int, [nbt.Int(1), nbt.Int(2)]), "g": {"h": nbt.IntArray([5])},
                "i": nbt.LongArray([-1])}
        for little in (False, True):
            leido = nbt.leer(nbt.escribir(raiz, little), little)
            self.assertEqual(leido, raiz)
            self.assertEqual(type(leido["a"]), nbt.Byte)


def empaquetar(indices, bits):
    por = 64 // bits
    largos = []
    for i in range(0, len(indices), por):
        v = 0
        for j, x in enumerate(indices[i:i + por]):
            v |= x << (j * bits)
        largos.append(v - (1 << 64) if v >= 1 << 63 else v)
    return largos


class Anvil(unittest.TestCase):
    def test_desempaquetar_sin_cruzar_palabras(self):
        for bits in (4, 5):
            ind = [(i * 7) % (1 << bits) for i in range(4096)]
            self.assertEqual(anvil.desempaquetar(empaquetar(ind, bits), bits), ind)

    def test_formas_de_la_paleta_26_3(self):
        self.assertEqual(anvil.canonico("minecraft:tuff"), "minecraft:tuff")
        self.assertEqual(anvil.canonico({"": "minecraft:tuff"}), "minecraft:tuff")
        self.assertEqual(anvil.canonico({"id": "minecraft:candle", "properties": {"lit": "true", "candles": "2"}}),
                         "minecraft:candle[candles=2,lit=true]")

    def test_chunk_sintetico(self):
        ind = [0] * 4096
        ind[(5 << 8) | (3 << 4) | 2] = 1  # y=5, z=3, x=2
        chunk = {"sections": nbt.Lista(dict, [{"Y": nbt.Byte(0), "block_states": {
            "palette": nbt.Lista(dict, [{"Name": "minecraft:air"},
                                        {"Name": "minecraft:oak_stairs",
                                         "Properties": {"half": "top", "facing": "east"}}]),
            "data": nbt.LongArray(empaquetar(ind, 4))}}])}
        datos = zlib.compress(nbt.escribir(chunk))
        sector = struct.pack(">iB", len(datos) + 1, 2) + datos
        cabecera = bytearray(8192)
        cabecera[0:4] = struct.pack(">I", (2 << 8) | 1)
        with tempfile.TemporaryDirectory() as d:
            with open(os.path.join(d, "r.0.0.mca"), "wb") as f:
                f.write(bytes(cabecera) + sector.ljust(4096, b"\0"))
            m = anvil.Mundo(d)
            self.assertEqual(m.bloque(2, 5, 3), "minecraft:oak_stairs[facing=east,half=top]")
            self.assertEqual(m.bloque(0, 0, 0), "minecraft:air")
            self.assertEqual(m.bloque(0, 100, 0), "minecraft:air")
            self.assertRaises(anvil.ChunkAusente, m.bloque, 16, 0, 0)
            self.assertRaises(anvil.ChunkAusente, m.bloque, -1, 0, 0)


if __name__ == "__main__":
    unittest.main()
