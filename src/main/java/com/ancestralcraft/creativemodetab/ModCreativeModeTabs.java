package com.ancestralcraft.creativemodetab;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.item.ModBlocks;
import com.ancestralcraft.item.ModItems;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ModCreativeModeTabs {
    public static final CreativeModeTab OBJETOS_ANCESTRALES_TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, "objetos_ancestrales"),
            FabricCreativeModeTab.builder().icon(()-> new ItemStack(ModItems.BOLSA))
                    .title(Component.translatable("creativetab.ancestralcraft.objetos_ancestrales"))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BOTAS_ANCESTRALES);
                        output.accept(ModItems.PANTALONES_ANCESTRALES);
                        output.accept(ModItems.PECHERA_ANCESTRAL);
                        output.accept(ModItems.CASCO_ANCESTRAL);
                        output.accept(ModItems.CASCO_LIMBO);
                        output.accept(ModItems.PECHERA_LIMBO);
                        output.accept(ModItems.PANTALONES_LIMBO);
                        output.accept(ModItems.BOTAS_LIMBO);
                        output.accept(ModItems.LINGOTE_ANCESTRAL);
                        output.accept(ModItems.CORAZON_ROJO);
                        output.accept(ModItems.PIEDRA_ANCESTRAL);
                        output.accept(ModItems.BOLSA);
                        output.accept(ModItems.PICO_ANCESTRAL);
                        output.accept(ModItems.ESPADA_ANCESTRAL);
                        output.accept(ModItems.ESPADA_LIMBO);
                        output.accept(ModBlocks.BLOQUE_ANCESTRAL);
                        output.accept(ModItems.CORAZON_DEL_LIMBO);
                        output.accept(ModItems.ESENCIA_NEGRA);
                        output.accept(ModItems.ESENCIA_AMARILLA);
                        output.accept(ModItems.ESENCIA_ROJA);
                        output.accept(ModItems.ESENCIA_BLANCA);
                        output.accept(ModItems.ESENCIA_ALMA);
                        output.accept(ModItems.TOTEM_ALMA);
                        output.accept(ModItems.CENIZA_LIMBO);
                        output.accept(ModItems.CENIZA_ALMA);
                        output.accept(ModItems.ESCAMA_HIDRA);
                        output.accept(ModBlocks.CABEZA_HIDRA);
                        output.accept(ModBlocks.CRISTAL_ALMA);
                        output.accept(ModItems.SELLO_NEGRO);
                        output.accept(ModItems.SELLO_BLANCO);
                        output.accept(ModItems.SELLO_ROJO);
                        output.accept(ModItems.SELLO_AMARILLO);
                        output.accept(ModItems.CORAZON_AMARILLO);
                    }).build());

    public static void registerModCreativeTabs() {
        AncestralCraft.LOGGER.info("Registrando Creative Tabs para: " + AncestralCraft.MOD_ID);
    }
}
