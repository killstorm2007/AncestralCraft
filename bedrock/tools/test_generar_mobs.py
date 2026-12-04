import json
import os
import re
import shutil
import sys
import tempfile
import unittest

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
from generar_mobs import generar  # noqa: E402

RAIZ = os.path.dirname(AQUI)
FANTASMAS = {"fantasma_negro": "negra", "fantasma_blanco": "blanca", "fantasma_rojo": "roja", "fantasma_amarillo": "amarilla"}
MOBS = list(FANTASMAS) + ["caballero_espectral", "coloso", "gargola", "parca"]


class Base(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.mkdtemp()
        cls.bp, cls.rp = os.path.join(cls.tmp, "bp"), os.path.join(cls.tmp, "rp")
        generar(RAIZ, cls.bp, cls.rp)

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp)

    def leer(self, *ruta):
        with open(os.path.join(*ruta), encoding="utf-8") as f:
            return json.load(f)

    def cliente(self, m):
        return self.leer(self.rp, "entity", m + ".entity.json")["minecraft:client_entity"]["description"]

    def comp(self, m):
        return self.leer(self.bp, "entities", m + ".json")["minecraft:entity"]["components"]

    def todas(self, carpeta, clave):
        r = {}
        for n in os.listdir(os.path.join(self.rp, carpeta)):
            r.update(self.leer(self.rp, carpeta, n)[clave])
        return r


class ClienteTest(Base):
    def test_todo_lo_que_se_nombra_existe(self):
        geos = {g["description"]["identifier"]: g for n in os.listdir(os.path.join(self.rp, "models", "entity"))
                for g in self.leer(self.rp, "models", "entity", n)["minecraft:geometry"]}
        anims = self.todas("animations", "animations")
        ctrl = self.todas("animation_controllers", "animation_controllers")
        sonidos = self.leer(self.rp, "sounds", "sound_definitions.json")["sound_definitions"]
        entidades = self.leer(self.rp, "sounds.json")["entity_sounds"]["entities"]
        self.assertEqual(len(os.listdir(os.path.join(self.rp, "entity"))), 8)
        for m in MOBS:
            c = self.cliente(m)
            self.assertEqual(c["identifier"], "ancestralcraft:" + m)
            geo = geos[c["geometry"]["default"]]
            huesos = {h["name"] for h in geo["bones"]}
            self.assertTrue(os.path.exists(os.path.join(self.rp, c["textures"]["default"] + ".png")), m)
            for corto, a in c["animations"].items():
                if a.startswith("controller."):
                    for e in ctrl[a]["states"].values():
                        self.assertLessEqual(set(e.get("animations", [])), set(c["animations"]), m)
                else:
                    self.assertIn(a, anims, m)
                    self.assertLessEqual(set(anims[a]["bones"]), huesos, (m, a))
            for a in c["scripts"]["animate"]:
                self.assertIn(a if isinstance(a, str) else list(a)[0], c["animations"])
            for e in entidades["ancestralcraft:" + m]["events"].values():
                self.assertIn(e if isinstance(e, str) else e["sound"], sonidos)
        for d in sonidos.values():
            for s in d["sounds"]:
                self.assertTrue(os.path.exists(os.path.join(self.rp, s + ".ogg")), s)

    def test_movimiento_solo_de_huesos_propios(self):
        anims = self.todas("animations", "animations")
        self.assertIn("halo", anims["animation.ancestralcraft.fantasma_amarillo.vida"]["bones"])
        self.assertNotIn("halo", anims["animation.ancestralcraft.fantasma_rojo.vida"]["bones"])
        self.assertIn("raiz", anims["animation.ancestralcraft.fantasma_rojo.vida"]["bones"])
        self.assertNotIn("raiz", anims["animation.ancestralcraft.parca.vida"]["bones"])

    def test_molang_equilibrado(self):
        texto = json.dumps(self.todas("animations", "animations"))
        for e in re.findall(r'"([^"]*(?:q\.|math\.)[^"]*)"', texto):
            self.assertEqual(e.count("("), e.count(")"), e)

    def test_materiales(self):
        self.assertEqual(self.cliente("fantasma_negro")["materials"]["default"], "entity_alphablend")
        self.assertEqual(self.cliente("gargola")["materials"]["default"], "entity_alphatest")

    def test_la_parca_avisa_con_el_tajo(self):
        self.assertEqual(self.cliente("parca")["sound_effects"], {"tajo": "ancestralcraft.parca.tajo"})
        c = self.todas("animation_controllers", "animation_controllers")["controller.animation.ancestralcraft.parca.ataque"]
        self.assertEqual(c["states"]["ataque"]["sound_effects"], [{"effect": "tajo"}])

    def test_coloso_reutiliza_el_caballero(self):
        c = self.cliente("coloso")
        self.assertEqual(c["geometry"]["default"], "geometry.ancestralcraft.caballero_espectral")
        self.assertEqual(c["textures"]["default"], "textures/entity/coloso")

    def test_gargola_dormida_es_una_estatua(self):
        for a in self.cliente("gargola")["scripts"]["animate"]:
            self.assertIn("!q.property('ancestralcraft:dormida')", list(a.values())[0])

    def test_sonidos(self):
        s = self.leer(self.rp, "sounds", "sound_definitions.json")["sound_definitions"]
        self.assertEqual(len(s["ancestralcraft.fantasma.golpe"]["sounds"]), 2)
        self.assertFalse([k for k in s if "hidra" in k or "music" in k])
        ev = self.leer(self.rp, "sounds.json")["entity_sounds"]["entities"]
        self.assertEqual(ev["ancestralcraft:coloso"]["events"]["step"]["volume"], 0.9)
        self.assertNotIn("step", ev["ancestralcraft:fantasma_negro"]["events"])


class ServidorTest(Base):
    def test_fantasma_rojo(self):
        c = self.comp("fantasma_rojo")
        self.assertEqual(c["minecraft:health"], {"value": 40, "max": 40})
        self.assertEqual(c["minecraft:attack"], {"damage": 12})
        self.assertEqual(c["minecraft:movement"], {"value": 0.25})
        g = c["minecraft:behavior.melee_box_attack"]
        self.assertEqual((g["speed_multiplier"], g["cooldown_time"]), (1.5, 0.1))
        self.assertEqual(c["minecraft:behavior.nearest_attackable_target"]["entity_types"][0]["max_dist"], 40)

    def test_fantasmas_sin_caida_y_con_esencia(self):
        for m, color in FANTASMAS.items():
            c = self.comp(m)
            t = c["minecraft:damage_sensor"]["triggers"][0]
            self.assertEqual((t["cause"], t["deals_damage"]), ("fall", "no"))
            botin = self.leer(self.bp, c["minecraft:loot"]["table"])["pools"]
            self.assertEqual(len(botin), 1)
            self.assertEqual(botin[0]["conditions"], [{"condition": "random_chance", "chance": 0.25}])
            self.assertEqual(botin[0]["entries"][0]["name"], "ancestralcraft:esencia_" + color)

    def test_apariciones(self):
        self.assertEqual(sorted(os.listdir(os.path.join(self.bp, "spawn_rules"))), sorted(m + ".json" for m in FANTASMAS))
        for m in FANTASMAS:
            cs = self.leer(self.bp, "spawn_rules", m + ".json")["minecraft:spawn_rules"]["conditions"]
            self.assertEqual([c["minecraft:biome_filter"]["value"] for c in cs], ["soulsand_valley", "deep_dark"])
            for c in cs:
                self.assertEqual(c["minecraft:weight"], {"default": 15})
                self.assertEqual(c["minecraft:herd"], {"min_size": 1, "max_size": 1})
                self.assertEqual(c["minecraft:difficulty_filter"], {"min": "easy", "max": "hard"})
                self.assertNotIn("minecraft:brightness_filter", c)

    def test_caballero_y_coloso(self):
        a, b = self.comp("caballero_espectral"), self.comp("coloso")
        self.assertEqual((a["minecraft:health"]["max"], a["minecraft:knockback_resistance"]["value"]), (80, 0.8))
        self.assertNotIn("minecraft:scale", a)
        self.assertEqual((b["minecraft:health"]["max"], b["minecraft:attack"]["damage"]), (160, 20))
        self.assertEqual((b["minecraft:scale"]["value"], b["minecraft:knockback_resistance"]["value"]), (2, 1))
        self.assertEqual(b["minecraft:variable_max_auto_step"]["base_value"], 1)
        for c in (a, b):
            self.assertIn("minecraft:persistent", c)
            self.assertNotIn("minecraft:despawn", c)

    def test_gargola_sin_ia(self):
        e = self.leer(self.bp, "entities", "gargola.json")["minecraft:entity"]
        self.assertEqual(e["description"]["properties"]["ancestralcraft:dormida"],
                         {"type": "bool", "default": True, "client_sync": True})
        self.assertFalse(e["components"]["minecraft:physics"]["has_gravity"])
        # Sin esto, Bedrock usa "ambient" cuando la condición no se cumple y la estatua gruñiría.
        self.assertEqual(e["components"]["minecraft:ambient_sound_interval"]["event_name"], "undefined")
        self.assertFalse([k for k in e["components"] if "behavior." in k or "navigation" in k])

    def test_parca(self):
        c = self.comp("parca")
        self.assertEqual(c["minecraft:attack"], {"damage": 8})
        d = c["minecraft:behavior.delayed_attack"]
        self.assertNotIn("cooldown_time", d)  # Bedrock 1.26.65 descarta la entidad entera
        self.assertEqual((d["attack_duration"], d["hit_delay_pct"], d["speed_multiplier"]), (0.95, 0.47, 1.2))
        self.assertNotIn("minecraft:behavior.melee_box_attack", c)
        self.assertIn("minecraft:persistent", c)


class NombresTest(unittest.TestCase):
    def test_idiomas(self):
        from generar_objetos import lang
        with open(os.path.join(RAIZ, "datos", "objetos.json"), encoding="utf-8") as f:
            d = json.load(f)
        es = lang(RAIZ, "es_ES", d["objetos"], d["bloques"])
        self.assertIn("entity.ancestralcraft:gargola.name=Gárgola\n", es)
        self.assertIn("item.spawn_egg.entity.ancestralcraft:gargola.name=Huevo generador de Gárgola\n", es)
        self.assertIn("entity.ancestralcraft:parca.name=Parca\n", es)
        self.assertIn("subtitles.ancestralcraft.parca.tajo=", es)


if __name__ == "__main__":
    unittest.main()
