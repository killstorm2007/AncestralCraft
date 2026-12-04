import json
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(__file__))
from generar_salud import generar  # noqa: E402

ENTRADA = {
    "format_version": "1.21.0",
    "minecraft:entity": {
        "description": {"identifier": "minecraft:player"},
        "component_groups": {"minecraft:add_bad_omen": {"minecraft:spell_effects": {}}},
        "components": {"minecraft:health": {"value": 20, "max": 20}},
        "events": {"minecraft:gain_bad_omen": {"add": {"component_groups": ["minecraft:add_bad_omen"]}}},
    },
}


class GenerarSaludTest(unittest.TestCase):
    def setUp(self):
        self.salida = generar(json.loads(json.dumps(ENTRADA)))
        self.ent = self.salida["minecraft:entity"]

    def test_hay_110_grupos_de_salud(self):
        grupos = [g for g in self.ent["component_groups"] if g.startswith("ancestralcraft:salud_")]
        self.assertEqual(len(grupos), 110)

    def test_grupo_37(self):
        self.assertEqual(self.ent["component_groups"]["ancestralcraft:salud_37"],
                         {"minecraft:health": {"value": 37, "max": 37}})

    def test_evento_37_anade_su_grupo_y_quita_los_demas(self):
        ev = self.ent["events"]["ancestralcraft:salud_37"]
        self.assertEqual(ev["add"]["component_groups"], ["ancestralcraft:salud_37"])
        quitar = ev["remove"]["component_groups"]
        self.assertEqual(len(quitar), 109)
        self.assertNotIn("ancestralcraft:salud_37", quitar)

    def test_grupos_de_empuje(self):
        grupos = [g for g in self.ent["component_groups"] if g.startswith("ancestralcraft:empuje_")]
        self.assertEqual(len(grupos), 21)
        self.assertEqual(self.ent["component_groups"]["ancestralcraft:empuje_35"],
                         {"minecraft:knockback_resistance": {"value": 0.35}})
        ev = self.ent["events"]["ancestralcraft:empuje_35"]
        self.assertEqual(ev["add"]["component_groups"], ["ancestralcraft:empuje_35"])
        self.assertEqual(len(ev["remove"]["component_groups"]), 20)

    def test_lo_vanilla_sigue_igual(self):
        self.assertEqual(self.ent["description"], ENTRADA["minecraft:entity"]["description"])
        self.assertEqual(self.ent["components"], ENTRADA["minecraft:entity"]["components"])
        self.assertIn("minecraft:add_bad_omen", self.ent["component_groups"])
        self.assertIn("minecraft:gain_bad_omen", self.ent["events"])

    def test_linea_de_ordenes(self):
        from generar_salud import main
        with tempfile.TemporaryDirectory() as d:
            ent, sal = os.path.join(d, "e.json"), os.path.join(d, "s.json")
            with open(ent, "w", encoding="utf-8") as f:
                json.dump(ENTRADA, f)
            main([ent, sal])
            with open(sal, encoding="utf-8") as f:
                self.assertIn("ancestralcraft:salud_1", json.load(f)["minecraft:entity"]["events"])


if __name__ == "__main__":
    unittest.main()
