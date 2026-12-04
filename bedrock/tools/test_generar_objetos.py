import json
import os
import shutil
import sys
import tempfile
import unittest

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
from generar_objetos import generar  # noqa: E402

RAIZ = os.path.dirname(AQUI)


class GenerarObjetosTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.mkdtemp()
        cls.bp = os.path.join(cls.tmp, "bp")
        cls.rp = os.path.join(cls.tmp, "rp")
        generar(RAIZ, cls.bp, cls.rp)

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp)

    def item(self, id_):
        with open(os.path.join(self.bp, "items", id_ + ".json"), encoding="utf-8") as f:
            return json.load(f)["minecraft:item"]["components"]

    def test_32_objetos_y_1_bloque(self):
        self.assertEqual(len(os.listdir(os.path.join(self.bp, "items"))), 32)
        self.assertTrue(os.path.exists(os.path.join(self.bp, "blocks", "bloque_ancestral.json")))

    def test_bloque_en_construccion_sin_grupo_propio(self):
        with open(os.path.join(self.bp, "blocks", "bloque_ancestral.json"), encoding="utf-8") as f:
            b = json.load(f)["minecraft:block"]
        self.assertEqual(b["description"]["menu_category"], {"category": "construction"})
        self.assertEqual(b["components"]["minecraft:geometry"], "minecraft:geometry.full_block")
        # Java: explosionResistance(1200) e IMMOVEABLE.
        self.assertIs(b["components"]["minecraft:destructible_by_explosion"], False)
        self.assertEqual(b["components"]["minecraft:movable"], {"movement_type": "immovable"})
        with open(os.path.join(self.bp, "item_catalog", "crafting_item_catalog.json"), encoding="utf-8") as f:
            self.assertNotIn("bloque_ancestral", f.read())

    def test_bolsa_es_un_objeto_normal(self):
        # El contenido lo lleva el script: un saco propio (storage_item) se vacía solo en Bedrock 1.26.65.
        c = self.item("bolsa_ancestral")
        self.assertEqual(c["minecraft:icon"], "ancestralcraft:bolsa_ancestral")
        self.assertEqual(c["minecraft:max_stack_size"], 1)
        self.assertEqual(c["minecraft:fire_resistant"], {"value": True})
        for k in ("minecraft:storage_item", "minecraft:storage_weight_limit", "minecraft:bundle_interaction"):
            self.assertNotIn(k, c)

    def test_totem_en_mano_secundaria(self):
        self.assertTrue(self.item("totem_alma")["minecraft:allow_off_hand"])

    def test_casco_limbo(self):
        c = self.item("casco_limbo")
        self.assertEqual(c["minecraft:wearable"], {"slot": "slot.armor.head", "protection": 6})
        self.assertEqual(c["minecraft:durability"]["max_durability"], 5500)
        self.assertEqual(c["minecraft:enchantable"], {"slot": "armor_head", "value": 25})
        self.assertEqual(c["minecraft:repairable"]["repair_items"][0]["items"], ["ancestralcraft:lingote_ancestral"])
        self.assertEqual(c["minecraft:max_stack_size"], 1)
        self.assertEqual(c["minecraft:rarity"], "rare")
        for t in ("minecraft:is_armor", "minecraft:transformable_items"):
            self.assertIn(t, c["minecraft:tags"]["tags"])

    def test_pico(self):
        c = self.item("pico_ancestral")
        self.assertEqual(c["minecraft:durability"]["max_durability"], 3000)
        self.assertEqual(c["minecraft:damage"], 7)
        self.assertTrue(c["minecraft:digger"]["use_efficiency"])
        self.assertIn("minecraft:is_pickaxe_item_destructible", json.dumps(c["minecraft:digger"]["destroy_speeds"]))
        self.assertIn("minecraft:is_pickaxe", c["minecraft:tags"]["tags"])

    def test_comidas(self):
        for id_ in ("corazon_amarillo", "corazon_del_limbo"):
            c = self.item(id_)
            self.assertTrue(c["minecraft:food"]["can_always_eat"])
            self.assertEqual(c["minecraft:food"]["nutrition"], 0)
            self.assertEqual(c["minecraft:use_modifiers"]["use_duration"], 1.6)
            self.assertEqual(c["minecraft:use_animation"], "eat")

    def test_tags_de_herreria(self):
        self.assertIn("minecraft:transform_templates", self.item("plantilla_mejora_limbo")["minecraft:tags"]["tags"])
        for id_ in ("escama_hidra", "lingote_ancestral"):
            self.assertIn("minecraft:transform_materials", self.item(id_)["minecraft:tags"]["tags"])

    def test_idioma(self):
        with open(os.path.join(self.rp, "texts", "es_ES.lang"), encoding="utf-8") as f:
            texto = f.read()
        self.assertIn("item.ancestralcraft:corazon_rojo=Coraz", texto)
        self.assertIn("tile.ancestralcraft:bloque_ancestral.name=Bloque Ancestral", texto)
        self.assertIn("pack.description=", texto)

    def test_texturas(self):
        with open(os.path.join(self.rp, "textures", "item_texture.json"), encoding="utf-8") as f:
            datos = json.load(f)["texture_data"]
        self.assertEqual(len(datos), 32)
        for id_, v in datos.items():
            if v["textures"] == "textures/items/book_written":  # textura del juego
                continue
            ruta = os.path.join(self.rp, v["textures"] + ".png")
            self.assertTrue(os.path.exists(ruta), ruta)
        self.assertTrue(os.path.exists(os.path.join(self.rp, "textures", "blocks", "bloque_ancestral.png")))
        for n in ("armadura_ancestral_1", "armadura_ancestral_2", "armadura_limbo_1", "armadura_limbo_2"):
            self.assertTrue(os.path.exists(os.path.join(self.rp, "textures", "models", "armor", n + ".png")))
        self.assertEqual(len(os.listdir(os.path.join(self.rp, "attachables"))), 8)


if __name__ == "__main__":
    unittest.main()
