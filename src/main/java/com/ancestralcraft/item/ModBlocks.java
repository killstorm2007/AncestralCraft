package com.ancestralcraft.item;

import com.ancestralcraft.AncestralCraft;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Function;

public class ModBlocks {

    public static final Block BLOQUE_ANCESTRAL = registerBlock("bloque_ancestral",
            properties -> new Block(properties.strength(4f)
                    .requiresCorrectToolForDrops()
                    .sound(BlockSoundSets.NETHERITE_BLOCK)
                    .explosionResistance(1200.0f)
                    .pushReaction(PushReaction.IMMOVEABLE)), Descripciones.BLOQUE_ANCESTRAL);

    public static final Block CABEZA_HIDRA = registerBlock("cabeza_hidra",
            properties -> new com.ancestralcraft.item.custom.CabezaHidraBlock(properties.strength(1.0f)
                    .sound(BlockSoundSets.BONE_BLOCK)
                    .noOcclusion()
                    .pushReaction(PushReaction.POPPED)), Descripciones.CABEZA_HIDRA);

    /** Cristal que alumbra el valle de las almas. Se coloca en cualquier cara, como la amatista. */
    public static final Block CRISTAL_ALMA = registerBlock("cristal_alma",
            properties -> new net.minecraft.world.level.block.AmethystClusterBlock(11.0f, 10.0f, properties.strength(0.8f)
                    .sound(BlockSoundSets.AMETHYST_CLUSTER)
                    .lightLevel(estado -> 11)
                    .noOcclusion()
                    .pushReaction(PushReaction.POPPED)), Descripciones.CRISTAL_ALMA);

    private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block > function,
                                       net.minecraft.world.item.component.ItemLore descripcion) {
        Block toRegister = function.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, name))));
        registerBlockItem(name, toRegister, descripcion);
        return Registry.register(BuiltInRegistries.BLOCK, Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, name), toRegister);
    }

    private static void registerBlockItem(String name, Block block, net.minecraft.world.item.component.ItemLore descripcion) {
        Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, name),
                new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix()
                        .component(net.minecraft.core.component.DataComponents.LORE, descripcion)
                        .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, name)))));
    }

    public static ResourceKey<Block> getRK(Block block) {
        return BuiltInRegistries.BLOCK.getResourceKey(block).get();
    }



    public static void registerModBlocks() {
        AncestralCraft.LOGGER.info("Registrando Bloques para " + AncestralCraft.MOD_ID);

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS)
                .register(output -> output.accept(BLOQUE_ANCESTRAL));
    }
}
