import json
import unittest

import extraer_textos as x
import textos


class Textos(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.d = x.estructura(x.JAVA)
        cls.lore = x.lore(x.JAVA)

    def test_codice_doce_capitulos_y_diez_pasos(self):
        self.assertEqual(len(self.d["capitulos"]), 12)
        self.assertEqual(len(self.d["camino"]), 10)
        for idioma in textos.IDIOMAS:
            t = textos.cargar(idioma)
            for c in self.d["capitulos"]:
                for n in range(1, c["paginas"] + 1):
                    self.assertIn("codice.ancestralcraft.%s.%d" % (c["id"], n), t)

    def test_siete_atriles_con_sus_paginas(self):
        a = self.d["atriles"]
        self.assertEqual(len(a), 7)
        self.assertEqual(a[0], {"pos": [0, 65, 280], "id": "leyenda", "paginas": 3})
        self.assertEqual(a[6], {"pos": [4, 101, 680], "id": "atalaya", "paginas": 3})

    def test_todas_las_claves_de_las_descripciones_existen(self):
        self.assertEqual(len(self.lore), 33)  # los 31 objetos, el bloque y la cabeza
        usadas = set()

        def mirar(v):
            if isinstance(v, dict):
                if "translate" in v:
                    usadas.add(v["translate"])
                for w in v.values():
                    mirar(w)
            elif isinstance(v, list):
                for w in v:
                    mirar(w)

        mirar(self.lore)
        self.assertEqual(sorted(usadas - set(textos.cargar("en_US"))), [])
        self.assertIn("§f3300", json.dumps(self.lore["casco_ancestral"], ensure_ascii=False))

    def test_porcentaje_sencillo_y_saltos_aparte(self):
        lineas = textos.lineas_lang("es_ES")
        self.assertTrue(any(l.startswith("codice.ancestralcraft.corazones.1.l0=") for l in lineas))
        for l in lineas:
            if "%s" not in l:
                self.assertNotIn("%%", l)
        self.assertTrue(any("=-30% " in l for l in lineas))


if __name__ == "__main__":
    unittest.main()
