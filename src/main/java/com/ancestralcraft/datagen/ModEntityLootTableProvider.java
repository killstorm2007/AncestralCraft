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
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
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

        // Fantasma negro: 40% de probabilidad (+8% por nivel de Saqueo)
        add(ModEntityTypes.FANTASMA_NEGRO,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .setRolls(Holder.direct(new ConstantValue(1)))
                                .add(LootItem.lootTableItem(ModItems.ESENCIA_NEGRA))
                                .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(enchantments, 0.40F, 0.08F))
                        )
        );

        // Fantasma blanco: 40% de probabilidad (+8% por nivel de Saqueo)
        add(ModEntityTypes.FANTASMA_BLANCO,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .setRolls(Holder.direct(new ConstantValue(1)))
                                .add(LootItem.lootTableItem(ModItems.ESENCIA_BLANCA))
                                .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(enchantments, 0.40F, 0.08F))
                        )
        );

        // Fantasma rojo: 40% de probabilidad (+8% por nivel de Saqueo)
        add(ModEntityTypes.FANTASMA_ROJO,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .setRolls(Holder.direct(new ConstantValue(1)))
                                .add(LootItem.lootTableItem(ModItems.ESENCIA_ROJA))
                                .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(enchantments, 0.40F, 0.08F))
                        )
        );

        // Fantasma amarillo: 40% de probabilidad (+8% por nivel de Saqueo)
        add(ModEntityTypes.FANTASMA_AMARILLO,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .setRolls(Holder.direct(new ConstantValue(1)))
                                .add(LootItem.lootTableItem(ModItems.ESENCIA_AMARILLA))
                                .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(enchantments, 0.40F, 0.08F))
                        )
        );

        // Antes no soltaban nada. La Parca solo da huesos: se la llama rompiendo camas, sin límite.
        add(ModEntityTypes.CABALLERO_ESPECTRAL, LootTable.lootTable()
                .withPool(botin(ModItems.CENIZA_LIMBO, 0.30F, 1, 1))
                .withPool(botin(net.minecraft.world.item.Items.IRON_INGOT, 0.40F, 1, 3)));
        add(ModEntityTypes.COLOSO, LootTable.lootTable()
                .withPool(botin(ModItems.CENIZA_LIMBO, 1.0F, 1, 3))
                .withPool(botin(ModItems.PIEDRA_ANCESTRAL, 0.20F, 1, 1)));
        add(ModEntityTypes.GARGOLA, LootTable.lootTable()
                .withPool(botin(ModItems.CENIZA_LIMBO, 0.20F, 1, 1))
                .withPool(botin(net.minecraft.world.item.Items.FLINT, 0.50F, 1, 2)));
        add(ModEntityTypes.PARCA, LootTable.lootTable()
                .withPool(botin(net.minecraft.world.item.Items.BONE, 1.0F, 1, 3)));
    }

    /** Solo si lo mata un jugador; Saqueo sube la probabilidad. */
    private LootPool.Builder botin(net.minecraft.world.level.ItemLike objeto, float probabilidad, int min, int max) {
        return LootPool.lootPool()
                .setRolls(Holder.direct(new ConstantValue(1)))
                .add(LootItem.lootTableItem(objeto).apply(net.minecraft.world.level.storage.loot.functions.SetItemCountFunction.setCount(
                        Holder.direct(new net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator(Holder.direct(new ConstantValue(min)), Holder.direct(new ConstantValue(max)))))))
                .when(net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition.killedByPlayer())
                .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(enchantments, probabilidad, 0.08F));
    }

    protected Stream<EntityType<?>> getKnownEntityTypes() {
        return Stream.of(
                ModEntityTypes.FANTASMA_NEGRO,
                ModEntityTypes.FANTASMA_BLANCO,
                ModEntityTypes.FANTASMA_ROJO,
                ModEntityTypes.FANTASMA_AMARILLO,
                ModEntityTypes.CABALLERO_ESPECTRAL,
                ModEntityTypes.COLOSO,
                ModEntityTypes.GARGOLA,
                ModEntityTypes.PARCA
        );
    }
}