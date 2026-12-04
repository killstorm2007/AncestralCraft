import json
import os
import shutil
import tempfile
import unittest

import generar_hidra
import generar_mobs
import generar_objetos

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


class Hidra(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.mkdtemp()
        cls.bp, cls.rp = os.path.join(cls.tmp, "bp"), os.path.join(cls.tmp, "rp")
        for g in (generar_objetos, generar_mobs, generar_hidra):
            g.generar(RAIZ, cls.bp, cls.rp)

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp)

    def leer(self, *ruta):
        with open(os.path.join(self.rp, *ruta), encoding="utf-8") as f:
            return json.load(f)

    def test_cabezas_en_el_modelo_y_ocultables(self):
        huesos = {h["name"] for h in self.leer("models", "entity", "hidra.geo.json")["minecraft:geometry"][0]["bones"]}
        partes = self.leer("render_controllers", "hidra.render_controllers.json")["render_controllers"]
        ocultables = {k for p in list(partes.values())[0]["part_visibility"] for k in p} - {"*"}
        self.assertEqual(len(ocultables), 16)
        self.assertLessEqual(ocultables, huesos)
        anims = self.leer("animations", "hidra.animation.json")["animations"]
        self.assertEqual(len(anims), 10)
        cabeza = anims["animation.ancestralcraft.hidra.cuellos"]["bones"]["cabeza_1"]["rotation"][0]
        self.assertTrue(cabeza.startswith("-25.78"), cabeza)  # las cabezas van alzadas
        for a in anims.values():
            self.assertLessEqual(set(a["bones"]), huesos)

    def test_sonidos_y_musica_sin_perder_los_de_los_mobs(self):
        d = self.leer("sounds", "sound_definitions.json")["sound_definitions"]
        self.assertIn("ancestralcraft.parca.tajo", d)
        self.assertEqual(len(d["ancestralcraft.musica.hidra"]["sounds"]), 2)
        for s in d["ancestralcraft.hidra.rugido"]["sounds"]:
            self.assertTrue(os.path.exists(os.path.join(self.rp, s + ".ogg")))

    def test_barra_propia_sin_tocar_las_demas(self):
        ui = self.leer("ui", "hud_screen.json")["boss_health_panel"]["controls"]
        self.assertEqual([list(c)[0] for c in ui], ["normal", "hidra"])
        for e in generar_hidra.estados_barra():
            self.assertTrue(os.path.exists(os.path.join(self.rp, "textures", "ui", "hidra", e + ".png")), e)
        with open(os.path.join(self.bp, "entities", "hidra_barra.json"), encoding="utf-8") as f:
            entidad = json.load(f)["minecraft:entity"]
        self.assertEqual(entidad["component_groups"]["n64"]["minecraft:boss"]["name"], "hidra:n64")
        self.assertIn("ancestralcraft:barra_f1", entidad["events"])
        from PIL import Image
        vacia = Image.open(os.path.join(self.rp, "textures", "ui", "hidra", "n64.png"))
        llena = Image.open(os.path.join(self.rp, "textures", "ui", "hidra", "n96.png"))
        self.assertEqual(vacia.size, (240, 18))
        self.assertNotEqual(vacia.getpixel((200, 10)), llena.getpixel((200, 10)))  # tramo azul
        self.assertEqual(vacia.getpixel((60, 10)), llena.getpixel((60, 10)))       # el rojo sigue

    def test_trofeo(self):
        self.assertTrue(os.path.exists(os.path.join(self.bp, "blocks", "cabeza_hidra.json")))
        with open(os.path.join(self.bp, "blocks", "cabeza_hidra.json"), encoding="utf-8") as f:
            caja = json.load(f)["minecraft:block"]["components"]["minecraft:collision_box"]
        self.assertIsInstance(caja, list)
        self.assertIn("ancestralcraft:cabeza_hidra", self.leer("textures", "terrain_texture.json")["texture_data"])
        with open(os.path.join(self.rp, "texts", "es_ES.lang"), encoding="utf-8") as f:
            self.assertIn("tile.ancestralcraft:cabeza_hidra.name=", f.read())


if __name__ == "__main__":
    unittest.main()
