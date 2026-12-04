import unittest

import convertir_limbo as c
import malla
import nbt

PALETA = [("minecraft:air", {}), ("minecraft:deepslate", {"pillar_axis": "y"}),
          ("minecraft:chest", {"minecraft:cardinal_direction": "north"})]
AIRE, ROCA, COFRE = 0, 1, 2


class Piezas(unittest.TestCase):
    def test_uniforme_se_rellena_sin_fichero(self):
        entrada, datos = c.describir_pieza((0, 0, 0), bytearray([ROCA]) * 32768, PALETA, set())
        self.assertEqual(entrada["relleno"], "minecraft:deepslate")
        self.assertNotIn("estructura", entrada)
        self.assertIsNone(datos)

    def test_mezcla_es_estructura_con_hash_estable(self):
        ids = bytearray(32768)
        ids[0] = ROCA
        a, datos = c.describir_pieza((-160, 32, -64), ids, PALETA, set())
        b, _ = c.describir_pieza((-160, 32, -64), bytearray(ids), PALETA, set())
        self.assertEqual(a["estructura"], "limbo:p_0_1_0")
        self.assertEqual(a["hash"], b["hash"])
        self.assertEqual(len(a["hash"]), 8)
        r = nbt.leer(datos, little=True)
        self.assertEqual(len(r["structure"]["palette"]["default"]["block_palette"]), 2)

    def test_recorta_las_capas_lisas_de_arriba_y_abajo(self):
        ids = bytearray(32768)                       # aire
        for x in range(32):
            for z in range(32):
                for y in range(10):
                    ids[x * 1024 + y * 32 + z] = ROCA
        ids[3 * 1024 + 12 * 32 + 4] = COFRE
        e, datos = c.describir_pieza((0, 0, 0), ids, PALETA, set())
        self.assertEqual(e["abajo"], {"alto": 10, "bloque": "minecraft:deepslate"})
        self.assertEqual(e["arriba"], {"alto": 19, "bloque": "minecraft:air"})
        r = nbt.leer(datos, little=True)
        self.assertEqual(r["size"], [32, 3, 32])
        pos = list(r["structure"]["palette"]["default"]["block_position_data"])
        self.assertEqual(pos, [str(3 * 96 + 2 * 32 + 4)])
        self.assertEqual(e["cofres"], [[3, 12, 4]])

    def test_los_cofres_del_tesoro_llevan_su_tabla(self):
        ids = bytearray(32768)
        ids[31 * 1024 + 1 * 32 + 17] = COFRE  # (-1, 65, 337 - 320 + 17)
        _, datos = c.describir_pieza((-32, 64, 320), ids, PALETA, set())
        e = list(nbt.leer(datos, little=True)["structure"]["palette"]["default"]["block_position_data"].values())[0]
        self.assertIn("limbo_fortaleza", e["block_entity_data"]["LootTable"])
        ids = bytearray(32768)
        ids[31 * 1024 + 1 * 32 + 19] = COFRE  # (-1, 65, 339)
        _, datos = c.describir_pieza((-32, 64, 320), ids, PALETA, set())
        e = list(nbt.leer(datos, little=True)["structure"]["palette"]["default"]["block_position_data"].values())[0]
        self.assertIn("limbo_tesoro", e["block_entity_data"]["LootTable"])

    def test_la_maceta_guarda_su_planta(self):
        ids = bytearray(32768)
        ids[5] = 1
        paleta = [("minecraft:air", {}), ("minecraft:flower_pot", {"update_bit": False})]
        _, datos = c.describir_pieza((0, 0, 0), ids, paleta, set(), {1: "minecraft:wither_rose"})
        e = nbt.leer(datos, little=True)["structure"]["palette"]["default"]["block_position_data"]["5"]
        self.assertEqual(e["block_entity_data"]["PlantBlock"]["name"], "minecraft:wither_rose")

    def test_cofre_con_su_botin(self):
        ids = bytearray(32768)
        ids[5] = COFRE
        _, datos = c.describir_pieza((0, 0, 0), ids, PALETA, set())
        e = nbt.leer(datos, little=True)["structure"]["palette"]["default"]["block_position_data"]["5"]
        self.assertEqual(e["block_entity_data"]["LootTable"], "loot_tables/chests/ancestralcraft/limbo_fortaleza.json")

    def test_borde_y_suelo_de_roca(self):
        ids = bytearray(32768)
        c.forzar_borde(ids, (-160, 0, -64), ROCA)
        self.assertEqual(ids[0 * 1024 + 5 * 32 + 5], ROCA)   # x = -160
        self.assertEqual(ids[5 * 1024 + 5 * 32 + 0], ROCA)   # z = -64
        self.assertEqual(ids[5 * 1024 + 0 * 32 + 5], ROCA)   # y = 0
        self.assertEqual(ids[5 * 1024 + 5 * 32 + 5], AIRE)
        dentro = bytearray(32768)
        c.forzar_borde(dentro, (0, 32, 0), ROCA)
        self.assertEqual(dentro.count(ROCA), 0)

    def test_orden_por_tesela_y_de_abajo_arriba(self):
        orden = c.orden_piezas()
        self.assertEqual(len(orden), 10 * 8 * 28)
        self.assertEqual(len(set(orden)), len(orden))
        primera = orden[:200]
        self.assertTrue(all(x < 0 and z < 96 for x, _, z in primera))
        self.assertEqual([y for _, y, _ in primera], sorted(y for _, y, _ in primera))


def sala():
    """9×9×10: suelo macizo hasta y=4, un pozo de 3 de hondo en (6, 6)."""
    r = malla.Rejilla(9, 9, 10)
    for x in range(9):
        for z in range(9):
            borde = x in (0, 8) or z in (0, 8)
            for y in range(10):
                r.poner(x, y, z, malla.SOLIDO if borde or y <= 4 else malla.LIBRE)
    for y in (2, 3, 4):
        r.poner(6, y, 6, malla.LIBRE)
    return r


class Malla(unittest.TestCase):
    def test_del_pozo_no_se_sale(self):
        r = sala()
        nodos = r.puntos_de_pie()
        self.assertIn(r.indice(2, 5, 2), nodos)
        self.assertIn(r.indice(6, 2, 6), nodos)
        buenos = malla.salen(r, nodos, {r.indice(2, 5, 2)})
        self.assertIn(r.indice(7, 5, 7), buenos)
        self.assertNotIn(r.indice(6, 2, 6), buenos)

    def test_con_escalera_de_mano_si_se_sale(self):
        r = sala()
        for y in (2, 3, 4, 5):
            r.poner(6, y, 6, malla.ESCALERA)
        buenos = malla.salen(r, r.puntos_de_pie(), {r.indice(2, 5, 2)})
        self.assertIn(r.indice(6, 2, 6), buenos)

    def test_el_agua_no_se_pisa(self):
        r = sala()
        r.poner(3, 5, 3, malla.AGUA)
        self.assertNotIn(r.indice(3, 5, 3), r.puntos_de_pie())


class Listas(unittest.TestCase):
    def test_estructuras(self):
        for x, z in ((0, 0), (0, 159), (0, 306), (0, 500), (0, 690)):
            self.assertTrue(c.en_estructura(x, z), (x, z))
        self.assertFalse(c.en_estructura(-120, 0))

    def test_exclusiones_de_llegada(self):
        self.assertTrue(c.zona_de_llegada(-100, 120))
        self.assertFalse(c.zona_de_llegada(0, 160))      # a 40 del abismo
        self.assertFalse(c.zona_de_llegada(150, 120))    # a 150
        self.assertFalse(c.zona_de_llegada(0, 40))       # corredor
        self.assertFalse(c.zona_de_llegada(0, 200))      # caverna de la fortaleza

    def test_salida_de_trampa_es_el_nodo_bueno_mas_cercano(self):
        r = sala()
        nodos = r.puntos_de_pie()
        buenos = malla.salen(r, nodos, {r.indice(2, 5, 2)})
        t = c.agrupar_trampas(r, nodos - buenos, buenos)
        pozo = r.indice(6, 2, 6)
        salida = t[pozo]
        self.assertIn(salida, buenos)
        self.assertEqual(r.xyz(salida)[1], 5)
        self.assertLessEqual(abs(r.xyz(salida)[0] - 6) + abs(r.xyz(salida)[2] - 6), 1)




class Enterrada(unittest.TestCase):
    def test_solo_cambia_la_roca_que_no_se_ve(self):
        BASE, VETA, VACIO = 0, 1, 2
        n = 5
        vol = bytearray([BASE]) * n ** 3
        i = lambda x, y, z: (x * n + z) * n + y
        vol[i(2, 2, 2)] = VETA          # enterrada
        vol[i(1, 1, 1)] = VETA          # junto al hueco
        vol[i(1, 2, 1)] = VACIO
        vol[i(0, 3, 3)] = VETA          # en la cara de fuera
        c.enterrar(vol, n, n, n, {BASE, VETA}, {VETA}, BASE)
        self.assertEqual(vol[i(2, 2, 2)], BASE)
        self.assertEqual(vol[i(1, 1, 1)], VETA)
        self.assertEqual(vol[i(0, 3, 3)], VETA)
        self.assertEqual(vol[i(1, 2, 1)], VACIO)


if __name__ == "__main__":
    unittest.main()
