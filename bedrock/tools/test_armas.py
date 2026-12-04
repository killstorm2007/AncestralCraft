import math
import os
import unittest

import armas
import referencia_java

CLIENTE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "java", "com",
                       "ancestralcraft", "entity", "client")


class Armas(unittest.TestCase):
    def test_euler_ida_y_vuelta(self):
        m = armas.matriz([0.4, -0.7, 2.1])
        for a, b in zip(armas.matriz(armas.euler(m)), m):
            for x, y in zip(a, b):
                self.assertAlmostEqual(x, y, places=6)

    def test_las_manos_de_la_parca_llegan_al_mango(self):
        ruta = os.path.join(CLIENTE, "model", "ParcaModel.java")
        huesos = armas.reposo_de(referencia_java.modelo(ruta))
        camino = armas.recorrido(ruta, "SIEGA")
        self.assertEqual(len(camino), 10)
        for t in (0.0, 0.25, 0.46):
            p = armas.en(camino, t)
            pose = armas.postura_parca(p, huesos)
            r1 = armas.matriz(pose["brazo_der"][0])
            r2 = armas.por(r1, armas.matriz(pose["antebrazo_der"][0]))
            codo = armas.sumar(huesos["brazo_der"][0], armas.vec(r1, [0, 1, 0]), 6)
            mano = armas.sumar(codo, armas.vec(r2, [0, 1, 0]), 5.5)
            alta = armas.sumar(p[1], p[2], p[5])
            self.assertLess(math.dist(mano, alta), 1.0, t)

    def test_el_horneado_empieza_en_reposo(self):
        for modelo, huesos in (("parca", 5), ("caballero_espectral", 3)):
            fijo, ataque = armas.hornear(modelo, CLIENTE, 0.9)
            self.assertEqual(len(fijo), huesos, modelo)
            for canales in ataque.values():
                self.assertEqual(canales["rotation"]["0.0000"], [0, 0, 0])
                valores = list(canales["rotation"].values())
                saltos = [abs(a - b) for v, w in zip(valores, valores[1:]) for a, b in zip(v, w)]
                self.assertLess(max(saltos), 180)


if __name__ == "__main__":
    unittest.main()
