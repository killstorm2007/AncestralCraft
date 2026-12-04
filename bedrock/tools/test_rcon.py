import struct
import unittest

import generar_limbo_java as gen
import rcon


class Rcon(unittest.TestCase):
    def test_paquete(self):
        self.assertEqual(rcon.paquete(1, 3, "abc"), struct.pack("<iii", 13, 1, 3) + b"abc\0\0")

    def test_tandas_cubren_la_caja_sin_repetir(self):
        chunks = []
        for x0, z0, x1, z1 in gen.tandas(gen.CAJA):
            tanda = [(x, z) for x in range(x0 >> 4, (x1 >> 4) + 1) for z in range(z0 >> 4, (z1 >> 4) + 1)]
            self.assertLessEqual(len(tanda), 256)
            chunks += tanda
        self.assertEqual(len(chunks), 20 * 56)
        self.assertEqual(len(set(chunks)), 20 * 56)
        self.assertEqual((min(chunks), max(chunks)), ((-10, -4), (9, 51)))


if __name__ == "__main__":
    unittest.main()
