import unittest

import bloques
import mcstructure
import nbt


def T(j):
    return bloques.traducir("minecraft:" + j)


class Bloques(unittest.TestCase):
    def test_simples(self):
        self.assertEqual(T("air"), ("minecraft:air", {}))
        self.assertEqual(T("deepslate"), ("minecraft:deepslate", {"pillar_axis": "y"}))
        self.assertEqual(T("cobweb"), ("minecraft:web", {}))
        self.assertEqual(T("pink_stained_glass"), ("minecraft:pink_stained_glass", {}))
        self.assertEqual(T("water[level=0]"), ("minecraft:water", {"liquid_depth": 0}))
        self.assertEqual(T("iron_chain[axis=x]"), ("minecraft:iron_chain", {"pillar_axis": "x"}))
        self.assertEqual(T("iron_bars[east=true,west=true]"), ("minecraft:iron_bars", {}))

    def test_escaleras_y_losas(self):
        for cara, n in (("east", 0), ("west", 1), ("south", 2), ("north", 3)):
            self.assertEqual(T(f"deepslate_brick_stairs[facing={cara},half=bottom]"),
                             ("minecraft:deepslate_brick_stairs", {"weirdo_direction": n, "upside_down_bit": False}))
        self.assertEqual(T("deepslate_tile_slab")[1], {"minecraft:vertical_half": "bottom"})
        self.assertEqual(T("deepslate_tile_slab[type=top]")[1], {"minecraft:vertical_half": "top"})

    def test_muro(self):
        self.assertEqual(T("deepslate_brick_wall[east=low,north=tall,south=none,up=false,west=none]")[1],
                         {"wall_connection_type_east": "short", "wall_connection_type_north": "tall",
                          "wall_connection_type_south": "none", "wall_connection_type_west": "none",
                          "wall_post_bit": False})
        self.assertTrue(T("deepslate_brick_wall")[1]["wall_post_bit"])

    def test_velas_y_luces(self):
        self.assertEqual(T("candle[candles=4,lit=true]"), ("minecraft:candle", {"candles": 3, "lit": True}))
        self.assertEqual(T("black_candle"), ("minecraft:black_candle", {"candles": 0, "lit": False}))
        self.assertEqual(T("soul_lantern[hanging=true]")[1], {"hanging": True})
        self.assertEqual(T("soul_lantern")[1], {"hanging": False})

    def test_resto_del_censo(self):
        self.assertEqual(T("ladder[facing=east]")[1], {"facing_direction": 5})
        self.assertEqual(T("chest")[1], {"minecraft:cardinal_direction": "north"})
        for b in ("anvil", "barrel", "bedrock", "bookshelf", "chiseled_bookshelf", "chiseled_deepslate",
                  "cobbled_deepslate", "cracked_deepslate_bricks", "cracked_deepslate_tiles", "crying_obsidian",
                  "deepslate_bricks", "deepslate_tiles", "grindstone", "lectern", "pearlescent_froglight",
                  "polished_deepslate", "purple_stained_glass", "raw_gold_block", "reinforced_deepslate",
                  "skeleton_skull[powered=false,rotation=6]", "smithing_table", "soul_campfire", "tuff"):
            T(b)

    def test_decoracion_de_la_fortaleza(self):
        self.assertEqual(T("snow")[0], "minecraft:snow_layer")
        self.assertEqual(T("snow_block"), ("minecraft:snow", {}))
        self.assertEqual(T("magma_block")[0], "minecraft:magma")
        self.assertEqual(T("dead_bush")[0], "minecraft:deadbush")
        self.assertEqual(T("dark_oak_slab[type=top]")[1], {"minecraft:vertical_half": "top"})
        self.assertEqual(T("lantern[hanging=true]")[1], {"hanging": True})
        self.assertEqual(T("potted_wither_rose")[0], "minecraft:flower_pot")
        self.assertEqual(bloques.maceta("minecraft:potted_wither_rose"), "minecraft:wither_rose")
        carpeta = T("pale_moss_carpet[bottom=true,north=low]")[1]
        self.assertEqual(carpeta["pale_moss_carpet_side_north"], "short")
        self.assertFalse(carpeta["upper_block_bit"])

    def test_desconocido(self):
        self.assertRaises(bloques.SinEquivalente, T, "inventado")

    def test_agua_dentro(self):
        self.assertTrue(bloques.mojado("minecraft:ladder[facing=east,waterlogged=true]"))
        self.assertFalse(bloques.mojado("minecraft:ladder[facing=east,waterlogged=false]"))


class McStructure(unittest.TestCase):
    def test_releer(self):
        paleta = [("minecraft:air", {}), ("minecraft:candle", {"candles": 1, "lit": True})]
        ind = [0] * 8
        ind[3] = 1
        r = nbt.leer(mcstructure.escribir((2, 2, 2), paleta, ind, {3: {"id": "Chest"}}, agua=[3]), little=True)
        self.assertEqual(r["format_version"], 1)
        self.assertEqual(r["size"], [2, 2, 2])
        capa1, capa2 = r["structure"]["block_indices"]
        self.assertEqual(capa1, ind)
        d = r["structure"]["palette"]["default"]
        self.assertEqual([p["name"] for p in d["block_palette"]],
                         ["minecraft:air", "minecraft:candle", "minecraft:water"])
        self.assertEqual(capa2, [-1, -1, -1, 2, -1, -1, -1, -1])
        self.assertEqual(d["block_palette"][1]["states"], {"candles": 1, "lit": 1})
        self.assertEqual(d["block_position_data"]["3"]["block_entity_data"]["id"], "Chest")

    def test_indice_fuera_de_la_paleta(self):
        self.assertRaises(ValueError, mcstructure.escribir, (1, 1, 1), [("minecraft:air", {})], [1], {})


if __name__ == "__main__":
    unittest.main()
