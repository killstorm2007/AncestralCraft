
package com.ancestralcraft;

import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.entity.client.*;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class AncestralCraftClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        com.ancestralcraft.client.MusicaHidraCliente.register();
        ModEntityModelLayers.registerModelLayers();

        EntityRenderers.register(
                ModEntityTypes.FANTASMA_NEGRO,
                FantasmaNegroRenderer::new
        );

        EntityRenderers.register(
                ModEntityTypes.FANTASMA_BLANCO,
                FantasmaBlancoRenderer::new
        );

        EntityRenderers.register(
                ModEntityTypes.FANTASMA_ROJO,
                FantasmaRojoRenderer::new
        );

        EntityRenderers.register(
                ModEntityTypes.FANTASMA_AMARILLO,
                FantasmaAmarilloRenderer::new
        );

        EntityRenderers.register(
                ModEntityTypes.PARCA,
                ParcaRenderer::new
        );

        EntityRenderers.register(ModEntityTypes.CABALLERO_ESPECTRAL, CaballeroEspectralRenderer::new);
        EntityRenderers.register(ModEntityTypes.GARGOLA, GargolaRenderer::new);
        EntityRenderers.register(ModEntityTypes.COLOSO, com.ancestralcraft.entity.client.ColosoRenderer::new);
        EntityRenderers.register(ModEntityTypes.HIDRA, com.ancestralcraft.entity.client.HidraRenderer::new);
        EntityRenderers.register(ModEntityTypes.HIDRA_CABEZA, net.minecraft.client.renderer.entity.NoopRenderer::new);
        EntityRenderers.register(ModEntityTypes.BOLA_ALIENTO_HIDRA, net.minecraft.client.renderer.entity.NoopRenderer::new);
        EntityRenderers.register(ModEntityTypes.TAJO, com.ancestralcraft.entity.client.TajoRenderer::new);
        EntityRenderers.register(ModEntityTypes.CABEZA_ESPECTRAL, com.ancestralcraft.entity.client.CabezaEspectralRenderer::new);

        AncestralCraft.LOGGER.info(
                "Renderizadores de los fantasmas registrados."
        );
    }
}
