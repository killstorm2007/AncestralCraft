import os
import sys
import unittest

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
from bbmodel import cargar, geometria  # noqa: E402
import referencia_java as java  # noqa: E402

REPO = os.path.join(AQUI, "..", "..")
CLIENTE = os.path.join(REPO, "src", "main", "java", "com", "ancestralcraft", "entity", "client")
MODELOS = {
    "fantasma_negro": "FantasmaNegro", "fantasma_blanco": "FantasmaBlanco", "fantasma_rojo": "FantasmaRojo",
    "fantasma_amarillo": "FantasmaAmarillo", "caballero_espectral": "CaballeroEspectral", "gargola": "Gargola",
    "parca": "Parca",
}


def bb(nombre):
    return cargar(os.path.join(REPO, "blockbench", nombre + ".bbmodel"))


def huesos(nombre):
    g = geometria(bb(nombre), "geometry.ancestralcraft." + nombre)
    return {h["name"]: h for h in g["minecraft:geometry"][0]["bones"]}


class ModelosComoEnJava(unittest.TestCase):
    maxDiff = None

    def casi(self, a, b, tol, msg):
        self.assertEqual(len(a), len(b), msg)
        for x, y in zip(a, b):
            self.assertAlmostEqual(x, y, delta=tol, msg="%s: %s != %s" % (msg, a, b))

    def test_huesos_como_en_java(self):
        for nombre, clase in MODELOS.items():
            ref, hs = java.modelo(os.path.join(CLIENTE, "model", clase + "Model.java")), huesos(nombre)
            self.assertEqual(set(hs), set(ref) | {"raiz"}, nombre)
            self.assertEqual(hs["raiz"]["pivot"], [0, 0, 0])
            for n, r in ref.items():
                self.assertEqual(hs[n]["parent"], r["padre"] or "raiz", (nombre, n))
                self.casi(hs[n]["pivot"], r["pivote_abs"], 0.01, (nombre, n, "pivote"))
                self.casi(hs[n].get("rotation", [0, 0, 0]), r["rotacion_grados"], 0.05, (nombre, n, "rotacion"))

    def test_cubos_como_en_java(self):
        total = 0
        for nombre, clase in MODELOS.items():
            ref, hs = java.modelo(os.path.join(CLIENTE, "model", clase + "Model.java")), huesos(nombre)
            for n, r in ref.items():
                clave = lambda o, t: [round(v, 2) for v in o + t]
                mios = sorted((clave(c["origin"], c["size"]), c["uv"]["north"]["uv"]) for c in hs[n].get("cubes", []))
                suyos = sorted((clave(c["origen_abs"], c["tam"]),
                                [c["texoffs"][0] + c["tam"][2], c["texoffs"][1] + c["tam"][2]]) for c in r["cubos"])
                self.assertEqual(len(mios), len(suyos), (nombre, n))
                for (a, uva), (b, uvb) in zip(mios, suyos):
                    self.casi(a, b, 0.011, (nombre, n))
                    self.casi(uva, uvb, 0.01, (nombre, n, "uv"))
                total += len(mios)
        self.assertGreater(total, 200)

    def test_cara_fraccionaria(self):
        garra = [c for h in huesos("fantasma_rojo").values() for c in h.get("cubes", []) if c["size"] == [0.5, 2.5, 0.5]]
        self.assertTrue(garra)
        self.assertEqual(garra[0]["uv"]["north"]["uv_size"], [0.5, 2.5])


if __name__ == "__main__":
    unittest.main()
