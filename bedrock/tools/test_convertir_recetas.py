import os
import shutil
import sys
import tempfile
import unittest

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
from convertir_recetas import convertir, convertir_carpeta, objetos_del_addon  # noqa: E402

RECETAS_JAVA = os.path.join(AQUI, "..", "..", "src", "main", "generated", "data", "ancestralcraft", "recipe")


class ConvertirRecetasTest(unittest.TestCase):
    def test_con_forma(self):
        java = {"type": "minecraft:crafting_shaped", "category": "building",
                "key": {"L": "ancestralcraft:lingote_ancestral"}, "pattern": ["LLL", "LLL", "LLL"],
                "result": {"id": "ancestralcraft:bloque_ancestral"}}
        r = convertir(java, "bloque_ancestral.json")["minecraft:recipe_shaped"]
        self.assertEqual(r["description"]["identifier"], "ancestralcraft:bloque_ancestral")
        self.assertEqual(r["tags"], ["crafting_table"])
        self.assertEqual(r["pattern"], ["LLL", "LLL", "LLL"])
        self.assertEqual(r["key"]["L"]["item"], "ancestralcraft:lingote_ancestral")
        self.assertEqual(r["result"]["item"], "ancestralcraft:bloque_ancestral")
        self.assertEqual(r["unlock"], {"context": "AlwaysUnlocked"})

    def test_herreria(self):
        java = {"type": "minecraft:smithing_transform", "addition": "ancestralcraft:escama_hidra",
                "base": "ancestralcraft:botas_ancestrales", "result": {"id": "ancestralcraft:botas_limbo"},
                "template": "ancestralcraft:plantilla_mejora_limbo"}
        r = convertir(java, "botas_limbo.json")["minecraft:recipe_smithing_transform"]
        self.assertEqual(r["tags"], ["smithing_table"])
        self.assertEqual(r["template"], "ancestralcraft:plantilla_mejora_limbo")
        self.assertEqual(r["base"], "ancestralcraft:botas_ancestrales")
        self.assertEqual(r["addition"], "ancestralcraft:escama_hidra")
        self.assertEqual(r["result"], "ancestralcraft:botas_limbo")

    def test_pico_desde_diamante(self):
        java = {"type": "minecraft:smithing_transform", "addition": "ancestralcraft:lingote_ancestral",
                "base": "minecraft:netherite_pickaxe", "result": {"id": "ancestralcraft:pico_ancestral"},
                "template": "minecraft:netherite_upgrade_smithing_template"}
        r = convertir(java, "pico_ancestral.json")["minecraft:recipe_smithing_transform"]
        self.assertEqual(r["base"], "minecraft:diamond_pickaxe")

    def test_tipo_desconocido(self):
        with self.assertRaisesRegex(ValueError, "rara.json"):
            convertir({"type": "minecraft:stonecutting"}, "rara.json")

    def test_carpeta_real(self):
        tmp = tempfile.mkdtemp()
        try:
            bp = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "behavior_pack")
            convertir_carpeta(RECETAS_JAVA, tmp, objetos_del_addon(bp))
            self.assertEqual(len(os.listdir(tmp)), 22)
        finally:
            shutil.rmtree(tmp)


if __name__ == "__main__":
    unittest.main()
