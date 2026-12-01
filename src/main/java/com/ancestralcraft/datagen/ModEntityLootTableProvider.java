package com.ancestralcraft.datagen;

import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.item.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricEntityLootSubProvider;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public class ModEntityLootTableProvider extends FabricEntityLootSubProvider {

    public ModEntityLootTableProvider(
            FabricPackOutput output,
            CompletableFuture<HolderLookup.Provider> registriesFuture
    ) {
        super(output, registriesFuture);
    }

    @Override
    public void generate() {

        // Fantasma negro: 25% de probabilidad
        add(ModEntityTypes.FANTASMA_NEGRO,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .setRolls(Holder.direct(new ConstantValue(1)))
                                .add(LootItem.lootTableItem(ModItems.ESENCIA_NEGRA))
                                .when(LootItemRandomChanceCondition.randomChance(0.25F))
                        )
        );

        // Fantasma blanco: 25% de probabilidad
        add(ModEntityTypes.FANTASMA_BLANCO,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .setRolls(Holder.direct(new ConstantValue(1)))
                                .add(LootItem.lootTableItem(ModItems.ESENCIA_BLANCA))
                                .when(LootItemRandomChanceCondition.randomChance(0.25F))
                        )
        );

        // Fantasma rojo: 25% de probabilidad
        add(ModEntityTypes.FANTASMA_ROJO,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .setRolls(Holder.direct(new ConstantValue(1)))
                                .add(LootItem.lootTableItem(ModItems.ESENCIA_ROJA))
                                .when(LootItemRandomChanceCondition.randomChance(0.25F))
                        )
        );

        // Fantasma amarillo: 25% de probabilidad
        add(ModEntityTypes.FANTASMA_AMARILLO,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .setRolls(Holder.direct(new ConstantValue(1)))
                                .add(LootItem.lootTableItem(ModItems.ESENCIA_AMARILLA))
                                .when(LootItemRandomChanceCondition.randomChance(0.25F))
                        )
        );
    }

    protected Stream<EntityType<?>> getKnownEntityTypes() {
        return Stream.of(
                ModEntityTypes.FANTASMA_NEGRO,
                ModEntityTypes.FANTASMA_BLANCO,
                ModEntityTypes.FANTASMA_ROJO,
                ModEntityTypes.FANTASMA_AMARILLO
        );
    }
}