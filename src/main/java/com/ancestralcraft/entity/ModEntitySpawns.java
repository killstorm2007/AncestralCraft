package com.ancestralcraft.entity;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;

public final class ModEntitySpawns {

    private ModEntitySpawns() {
    }

    public static void register() {
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.SOUL_SAND_VALLEY),
                MobCategory.MONSTER,
                ModEntityTypes.FANTASMA_NEGRO,
                15,
                1,
                1
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.SOUL_SAND_VALLEY),
                MobCategory.MONSTER,
                ModEntityTypes.FANTASMA_BLANCO,
                15,
                1,
                1
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.SOUL_SAND_VALLEY),
                MobCategory.MONSTER,
                ModEntityTypes.FANTASMA_ROJO,
                15,
                1,
                1
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.SOUL_SAND_VALLEY),
                MobCategory.MONSTER,
                ModEntityTypes.FANTASMA_AMARILLO,
                15,
                1,
                1
        );

        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.DEEP_DARK),
                MobCategory.MONSTER,
                ModEntityTypes.FANTASMA_NEGRO,
                15,
                1,
                1
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.DEEP_DARK),
                MobCategory.MONSTER,
                ModEntityTypes.FANTASMA_BLANCO,
                15,
                1,
                1
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.DEEP_DARK),
                MobCategory.MONSTER,
                ModEntityTypes.FANTASMA_AMARILLO,
                15,
                1,
                1
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.DEEP_DARK),
                MobCategory.MONSTER,
                ModEntityTypes.FANTASMA_ROJO,
                15,
                1,
                1
        );
    }
}