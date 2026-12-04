import unittest

import parches


def mundo(extra):
    return lambda x, y, z: extra.get((x, y, z), "minecraft:air")


def tramo():
    """Tres peldaños hacia el este y el suelo del piso de arriba."""
    m = {(x, x, 0): "minecraft:deepslate_brick_stairs[facing=east]" for x in range(3)}
    m[3, 3, 0] = "minecraft:dark_oak_planks"
    return m


class Parches(unittest.TestCase):
    def test_el_bloque_del_final_pasa_a_ser_peldano(self):
        self.assertEqual(parches.ultimo_peldano(mundo(tramo()), 2, 2, 0),
                         ((3, 3, 0), "minecraft:deepslate_brick_stairs[facing=east]"))

    def test_no_toca_un_peldano_suelto_ni_a_mitad_de_tramo(self):
        self.assertIsNone(parches.ultimo_peldano(mundo(tramo()), 1, 1, 0))
        m = tramo()
        del m[0, 0, 0]
        self.assertIsNone(parches.ultimo_peldano(mundo(m), 2, 2, 0))

    def test_no_abre_paso_donde_no_se_cabe(self):
        m = tramo()
        m[3, 4, 0] = "minecraft:deepslate_bricks"
        self.assertIsNone(parches.ultimo_peldano(mundo(m), 2, 2, 0))

    def test_barandas_solo_en_el_lado_este_del_pozo(self):
        p = parches.barandas_del_pozo()
        self.assertTrue(p)
        self.assertTrue(all(x > parches.POZO_X and z < parches.POZO_Z and y == 65 for (x, y, z), _ in p))


if __name__ == "__main__":
    unittest.main()
