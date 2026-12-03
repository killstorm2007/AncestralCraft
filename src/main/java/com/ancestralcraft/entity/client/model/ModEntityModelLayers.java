package com.ancestralcraft.entity.client.model;

import com.ancestralcraft.AncestralCraft;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class ModEntityModelLayers {

    public static final ModelLayerLocation FANTASMA_NEGRO =
            new ModelLayerLocation(
                    AncestralCraft.id("fantasma_negro"),
                    "main"
            );

    public static final ModelLayerLocation FANTASMA_BLANCO =
            new ModelLayerLocation(
                    AncestralCraft.id("fantasma_blanco"),
                    "main"
            );

    public static final ModelLayerLocation FANTASMA_ROJO =
            new ModelLayerLocation(
                    AncestralCraft.id("fantasma_rojo"),
                    "main"
            );

    public static final ModelLayerLocation FANTASMA_AMARILLO =
            new ModelLayerLocation(
                    AncestralCraft.id("fantasma_amarillo"),
                    "main"
            );

    public static final ModelLayerLocation PARCA =
            new ModelLayerLocation(
                    AncestralCraft.id("parca"),
                    "main"
            );

    public static final ModelLayerLocation CABALLERO_ESPECTRAL =
            new ModelLayerLocation(AncestralCraft.id("caballero_espectral"), "main");

    public static final ModelLayerLocation GARGOLA =
            new ModelLayerLocation(AncestralCraft.id("gargola"), "main");

    public static final ModelLayerLocation HIDRA =
            new ModelLayerLocation(AncestralCraft.id("hidra"), "main");

    public static final ModelLayerLocation TAJO =
            new ModelLayerLocation(AncestralCraft.id("tajo"), "main");

    private ModEntityModelLayers() {
    }

    public static void registerModelLayers() {
        ModelLayerRegistry.registerModelLayer(
                FANTASMA_NEGRO,
                FantasmaNegroModel::createLayer
        );

        ModelLayerRegistry.registerModelLayer(
                FANTASMA_BLANCO,
                FantasmaBlancoModel::createLayer
        );

        ModelLayerRegistry.registerModelLayer(
                FANTASMA_ROJO,
                FantasmaRojoModel::createLayer
        );

        ModelLayerRegistry.registerModelLayer(
                FANTASMA_AMARILLO,
                FantasmaAmarilloModel::createLayer
        );

        ModelLayerRegistry.registerModelLayer(
                PARCA,
                ParcaModel::createLayer
        );

        ModelLayerRegistry.registerModelLayer(CABALLERO_ESPECTRAL, CaballeroEspectralModel::createLayer);
        ModelLayerRegistry.registerModelLayer(GARGOLA, GargolaModel::createLayer);
        ModelLayerRegistry.registerModelLayer(HIDRA, HidraModel::createLayer);
        ModelLayerRegistry.registerModelLayer(TAJO, com.ancestralcraft.entity.client.TajoRenderer::createLayer);

    }
}