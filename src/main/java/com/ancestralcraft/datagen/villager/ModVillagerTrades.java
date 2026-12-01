
package com.ancestralcraft.datagen.villager;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.item.trading.VillagerTrade;

public class ModVillagerTrades {

    public static final ResourceKey<VillagerTrade> FARMER_5_EMERALD_CORAZON =
            createKey("farmer/5/emerald_corazon");

    public static void bootstrap(BootstrapContext<VillagerTrade> context) {
        context.register(
                FARMER_5_EMERALD_CORAZON,
                VillagerTrade.builder(
                        new TradeCost(Items.EMERALD, 18),
                        new ItemStackTemplate(ModItems.CORAZON_DEL_LIMBO, 3),
                        8,
                        2,
                        0.20F
                ).build()
        );
    }

    private static ResourceKey<VillagerTrade> createKey(String name) {
        return ResourceKey.create(
                Registries.VILLAGER_TRADE,
                Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, name)
        );
    }
}
