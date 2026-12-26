package com.ancestralcraft;

import com.ancestralcraft.creativemodetab.ModCreativeModeTabs;
import com.ancestralcraft.entity.ModEntitySpawns;
import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.item.ModBlocks;
import com.ancestralcraft.item.ModItems;
import com.ancestralcraft.item.custom.PicoAncestralItem;
import com.ancestralcraft.limbo.LimboBlockProtection;
import com.ancestralcraft.limbo.LimboEvents;
import com.ancestralcraft.limbo.LimboHealthData;
import com.ancestralcraft.loot.ModLoot;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AncestralCraft implements ModInitializer {
	public static final String MOD_ID = "ancestralcraft";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		com.ancestralcraft.sound.ModSounds.registrar();
		ModItems.registerModItems();
		ModLoot.register();
		ModCreativeModeTabs.registerModCreativeTabs();
		PicoAncestralItem.registerEvents();
		ModBlocks.registerModBlocks();
		com.ancestralcraft.limbo.RuinaLimboFeature.register();

		LimboHealthData.register();
		LimboEvents.register();
		com.ancestralcraft.limbo.LimboArenaJefe.register();
		LimboBlockProtection.register();
		com.ancestralcraft.limbo.LimboTumbas.register();
		com.ancestralcraft.limbo.LimboAltares.register();
		com.ancestralcraft.limbo.LimboAtriles.register();
		com.ancestralcraft.limbo.LimboDiagnostico.register();
		com.ancestralcraft.item.CodiceAncestral.register();

		ModEntityTypes.registerModEntityTypes();
		ModEntityTypes.registerAttributes();
		ModEntitySpawns.register();
		com.ancestralcraft.entity.custom.ParcaInvocacion.register();

	}
}
