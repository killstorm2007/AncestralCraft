
package com.ancestralcraft.datagen;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.item.custom.ArmaduraAncestralMaterial;
import com.ancestralcraft.item.custom.ArmaduraLimboMaterial;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAsset;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public class ModEquipmentAssetProvider implements DataProvider {

    private final PackOutput.PathProvider pathProvider;

    public ModEquipmentAssetProvider(
            PackOutput packOutput,
            CompletableFuture<HolderLookup.Provider> registriesFuture
    ) {
        this.pathProvider = packOutput.createPathProvider(
                PackOutput.Target.RESOURCE_PACK,
                "equipment"
        );
    }

    private static void bootstrap(
            BiConsumer<ResourceKey<EquipmentAsset>, EquipmentClientInfo> consumer
    ) {
        consumer.accept(
                ArmaduraAncestralMaterial.ANCESTRAL_KEY,
                EquipmentClientInfo.builder()
                        .addHumanoidLayers(
                                Identifier.fromNamespaceAndPath(
                                        AncestralCraft.MOD_ID,
                                        "armadura_ancestral"
                                )
                        )
                        .build()
        );

        consumer.accept(
                ArmaduraLimboMaterial.LIMBO_KEY,
                EquipmentClientInfo.builder()
                        .addHumanoidLayers(
                                Identifier.fromNamespaceAndPath(
                                        AncestralCraft.MOD_ID,
                                        "armadura_limbo"
                                )
                        )
                        .build()
        );
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Map<ResourceKey<EquipmentAsset>, EquipmentClientInfo> equipmentAssets =
                new HashMap<>();

        bootstrap((id, asset) -> {
            if (equipmentAssets.putIfAbsent(id, asset) != null) {
                throw new IllegalStateException(
                        "Tried to register equipment asset twice for id: " + id
                );
            }
        });

        return DataProvider.saveAll(
                cache,
                EquipmentClientInfo.CODEC,
                this.pathProvider::json,
                equipmentAssets
        );
    }

    @Override
    public String getName() {
        return "Equipment Asset Provider";
    }
}
