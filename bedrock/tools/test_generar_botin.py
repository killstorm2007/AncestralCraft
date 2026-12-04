import json
import os
import shutil
import sys
import tempfile
import unittest

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
from generar_botin import anadir_piscinas, anadir_tradeo, generar  # noqa: E402

with open(os.path.join(AQUI, "..", "datos", "botin_cofres.json"), encoding="utf-8") as f:
    BOTIN = json.load(f)

VANILLA_COFRE = {"pools": [{"rolls": 1, "entries": [{"type": "item", "name": "minecraft:diamond"}]}]}
VANILLA_GRANJERO = {"tiers": [
    {"total_exp_required": 0, "groups": [{"num_to_select": 2, "trades": []}]},
    {"total_exp_required": 250, "groups": [{"num_to_select": 2, "trades": [{"wants": [], "gives": []}]}]},
]}


class GenerarBotinTest(unittest.TestCase):
    def test_ciudad_del_end(self):
        t = anadir_piscinas(json.loads(json.dumps(VANILLA_COFRE)), BOTIN["loot_tables/chests/end_city_treasure.json"])
        self.assertEqual(t["pools"][0], VANILLA_COFRE["pools"][0])
        self.assertEqual(len(t["pools"]), 4)
        rojo = [p for p in t["pools"] if p["entries"][0].get("name") == "ancestralcraft:corazon_rojo"][0]
        self.assertEqual(rojo["rolls"], 1)
        self.assertEqual(rojo["conditions"], [{"condition": "random_chance", "chance": 0.15}])

    def test_ciudad_antigua_sin_corazon_rojo(self):
        nombres = [e["item"] for e in BOTIN["loot_tables/chests/ancient_city.json"]]
        self.assertNotIn("ancestralcraft:corazon_rojo", nombres)
        self.assertEqual(len(BOTIN), 4)

    def test_tradeo_granjero(self):
        t = anadir_tradeo(json.loads(json.dumps(VANILLA_GRANJERO)))
        ultimo = t["tiers"][-1]
        nuevo = ultimo["groups"][-1]["trades"][-1]
        self.assertEqual(nuevo["wants"], [{"item": "minecraft:emerald", "quantity": 18, "price_multiplier": 0.2}])
        self.assertEqual(nuevo["gives"], [{"item": "ancestralcraft:corazon_del_limbo", "quantity": 3}])
        self.assertEqual(nuevo["max_uses"], 8)
        self.assertEqual(nuevo["trader_exp"], 2)
        self.assertEqual(len(t["tiers"][0]["groups"][0]["trades"]), 0)

    def test_generar_desde_carpeta_vanilla(self):
        tmp = tempfile.mkdtemp()
        try:
            vanilla, bp = os.path.join(tmp, "vanilla"), os.path.join(tmp, "bp")
            for ruta in BOTIN:
                os.makedirs(os.path.dirname(os.path.join(vanilla, ruta)), exist_ok=True)
                with open(os.path.join(vanilla, ruta), "w", encoding="utf-8") as f:
                    json.dump(VANILLA_COFRE, f)
            ruta_granjero = os.path.join(vanilla, "trading", "economy_trades", "farmer_trades.json")
            os.makedirs(os.path.dirname(ruta_granjero))
            with open(ruta_granjero, "w", encoding="utf-8") as f:
                json.dump(VANILLA_GRANJERO, f)
            generar(vanilla, bp, BOTIN)
            for ruta in BOTIN:
                self.assertTrue(os.path.exists(os.path.join(bp, ruta)), ruta)
            self.assertTrue(os.path.exists(os.path.join(bp, "trading", "economy_trades", "farmer_trades.json")))
        finally:
            shutil.rmtree(tmp)


class Fortaleza(unittest.TestCase):
    def test_nueve_tiradas_como_en_java(self):
        import generar_botin
        piscinas = generar_botin.tabla_fortaleza()["pools"]
        self.assertEqual([p["conditions"][0]["chance"] for p in piscinas],
                         [0.15, 0.2, 0.15, 0.12, 0.15, 0.25, 0.1, 0.2, 0.2])
        self.assertEqual(piscinas[0]["entries"][0]["functions"][0]["count"], {"min": 3, "max": 4})
        self.assertEqual(piscinas[8]["rolls"], {"min": 1, "max": 4})
        self.assertEqual(len(piscinas[8]["entries"]), 3)


class Tesoro(unittest.TestCase):
    def test_once_tiradas_como_en_java(self):
        import json
        import os
        import generar_botin
        raiz = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
        with open(os.path.join(raiz, "..", "src", "main", "resources", "data", "ancestralcraft", "loot_table",
                               "chests", "limbo_tesoro.json"), encoding="utf-8") as f:
            piscinas = generar_botin.tabla_tesoro(json.load(f))["pools"]
        self.assertEqual(len(piscinas), 11)
        self.assertNotIn("conditions", piscinas[0])
        self.assertEqual(piscinas[0]["entries"][0]["functions"][0]["count"], {"min": 8, "max": 20})
        self.assertEqual(piscinas[3]["conditions"][0]["chance"], 0.45)


if __name__ == "__main__":
    unittest.main()
