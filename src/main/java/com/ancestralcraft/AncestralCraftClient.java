
package com.ancestralcraft;

import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.entity.client.*;
import com.ancestralcraft.entity.client.model.ModEntityModelLayers;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class AncestralCraftClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        com.ancestralcraft.client.MusicaHidraCliente.register();
        ModEntityModelLayers.registerModelLayers();

        registrar(
                ModEntityTypes.FANTASMA_NEGRO,
                FantasmaNegroRenderer::new
        );

        registrar(
                ModEntityTypes.FANTASMA_BLANCO,
                FantasmaBlancoRenderer::new
        );

        registrar(
                ModEntityTypes.FANTASMA_ROJO,
                FantasmaRojoRenderer::new
        );

        registrar(
                ModEntityTypes.FANTASMA_AMARILLO,
                FantasmaAmarilloRenderer::new
        );

        registrar(
                ModEntityTypes.PARCA,
                ParcaRenderer::new
        );

        registrar(ModEntityTypes.CABALLERO_ESPECTRAL, CaballeroEspectralRenderer::new);
        registrar(ModEntityTypes.GARGOLA, GargolaRenderer::new);
        registrar(ModEntityTypes.COLOSO, com.ancestralcraft.entity.client.ColosoRenderer::new);
        registrar(ModEntityTypes.HIDRA, com.ancestralcraft.entity.client.HidraRenderer::new);
        registrar(ModEntityTypes.HIDRA_CABEZA, net.minecraft.client.renderer.entity.NoopRenderer::new);
        registrar(ModEntityTypes.BOLA_ALIENTO_HIDRA, net.minecraft.client.renderer.entity.NoopRenderer::new);
        registrar(ModEntityTypes.TAJO, com.ancestralcraft.entity.client.TajoRenderer::new);
        registrar(ModEntityTypes.CABEZA_ESPECTRAL, com.ancestralcraft.entity.client.CabezaEspectralRenderer::new);

        AncestralCraft.LOGGER.info(
                "Renderizadores de los fantasmas registrados."
        );
    }

    private static <T extends Entity> void registrar(EntityType<? extends T> tipo, EntityRendererProvider<T> render) {
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, tipo, render);
    }
}
