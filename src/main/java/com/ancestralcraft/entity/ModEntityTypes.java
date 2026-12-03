
package com.ancestralcraft.entity;

import com.ancestralcraft.entity.custom.ColosoEntity;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.custom.*;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntityTypes {

    private static ResourceKey<EntityType<?>> entityKey(String name) {
        return ResourceKey.create(
                Registries.ENTITY_TYPE,
                AncestralCraft.id(name)
        );
    }

    public static final ResourceKey<EntityType<?>> FANTASMA_NEGRO_KEY =
            entityKey("fantasma_negro");

    public static final ResourceKey<EntityType<?>> FANTASMA_BLANCO_KEY =
            entityKey("fantasma_blanco");

    public static final ResourceKey<EntityType<?>> FANTASMA_ROJO_KEY =
            entityKey("fantasma_rojo");

    public static final ResourceKey<EntityType<?>> FANTASMA_AMARILLO_KEY =
            entityKey("fantasma_amarillo");

    public static final EntityType<FantasmaNegroEntity> FANTASMA_NEGRO =
            registrar(
                    FANTASMA_NEGRO_KEY,
                    EntityType.Builder.of(
                                    FantasmaNegroEntity::new,
                                    MobCategory.MONSTER
                            )
                            .sized(0.8F, 2.0F)
                            .clientTrackingRange(8)
                            .updateInterval(6)
                            .canSpawnFarFromPlayer()
                            .notInPeaceful()
            );

    public static final EntityType<FantasmaBlancoEntity> FANTASMA_BLANCO =
            registrar(
                    FANTASMA_BLANCO_KEY,
                    EntityType.Builder.of(
                                    FantasmaBlancoEntity::new,
                                    MobCategory.MONSTER
                            )
                            .sized(0.8F, 2.0F)
                            .clientTrackingRange(8)
                            .updateInterval(6)
                            .canSpawnFarFromPlayer()
                            .notInPeaceful()
            );

    public static final EntityType<FantasmaRojoEntity> FANTASMA_ROJO =
            registrar(
                    FANTASMA_ROJO_KEY,
                    EntityType.Builder.of(
                                    FantasmaRojoEntity::new,
                                    MobCategory.MONSTER
                            )
                            .sized(0.8F, 2.0F)
                            .clientTrackingRange(8)
                            .updateInterval(6)
                            .canSpawnFarFromPlayer()
                            .notInPeaceful()
            );

    public static final EntityType<FantasmaAmarilloEntity> FANTASMA_AMARILLO =
            registrar(
                    FANTASMA_AMARILLO_KEY,
                    EntityType.Builder.of(
                                    FantasmaAmarilloEntity::new,
                                    MobCategory.MONSTER
                            )
                            .sized(0.8F, 2.0F)
                            .clientTrackingRange(8)
                            .updateInterval(6)
                            .canSpawnFarFromPlayer()
                            .notInPeaceful()
            );


    public static final ResourceKey<EntityType<?>> PARCA_KEY =
            entityKey("parca");

    private ModEntityTypes() {
    }

    private static <T extends Entity> EntityType<T> registrar(
            ResourceKey<EntityType<?>> key,
            EntityType.Builder<T> builder
    ) {
        return Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                key,
                builder.build(key)
        );
    }

    public static void registerModEntityTypes() {
        AncestralCraft.LOGGER.info(
                "Registrando entidades de " + AncestralCraft.MOD_ID
        );
    }


    public static void registerAttributes() {
        FabricDefaultAttributeRegistry.register(
                FANTASMA_NEGRO,
                FantasmaNegroEntity.createAttributes()
        );

        FabricDefaultAttributeRegistry.register(
                FANTASMA_BLANCO,
                FantasmaBlancoEntity.createAttributes()
        );

        FabricDefaultAttributeRegistry.register(
                FANTASMA_ROJO,
                FantasmaRojoEntity.createAttributes()
        );

        FabricDefaultAttributeRegistry.register(
                FANTASMA_AMARILLO,
                FantasmaAmarilloEntity.createAttributes()
        );

        FabricDefaultAttributeRegistry.register(
                PARCA,
                ParcaEntity.createAttributes()
        );

        FabricDefaultAttributeRegistry.register(CABALLERO_ESPECTRAL, CaballeroEspectralEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(GARGOLA, GargolaEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(COLOSO, ColosoEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(HIDRA, com.ancestralcraft.entity.hidra.HidraEntity.createAttributes());


    }

    public static final EntityType<ParcaEntity> PARCA =
            registrar(
                    PARCA_KEY,
                    EntityType.Builder.of(
                                    ParcaEntity::new,
                                    MobCategory.MONSTER
                            )
                            .sized(0.8F, 2.4F)
                            .clientTrackingRange(10)
                            .updateInterval(3)
                            .notInPeaceful()
            );

    public static final EntityType<CaballeroEspectralEntity> CABALLERO_ESPECTRAL =
            registrar(
                    entityKey("caballero_espectral"),
                    EntityType.Builder.of(CaballeroEspectralEntity::new, MobCategory.MONSTER)
                            .sized(0.9F, 2.4F)
                            .clientTrackingRange(10)
                            .updateInterval(3)
                            .notInPeaceful()
            );

    public static final EntityType<GargolaEntity> GARGOLA =
            registrar(
                    entityKey("gargola"),
                    EntityType.Builder.of(GargolaEntity::new, MobCategory.MONSTER)
                            .sized(0.9F, 1.4F)
                            .clientTrackingRange(10)
                            .updateInterval(2)
                            .notInPeaceful()
            );

    public static final EntityType<com.ancestralcraft.entity.hidra.HidraEntity> HIDRA =
            registrar(
                    entityKey("hidra"),
                    EntityType.Builder.of(com.ancestralcraft.entity.hidra.HidraEntity::new, MobCategory.MONSTER)
                            .sized(5.0F, 6.0F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .fireImmune()
                            .notInPeaceful()
            );

    public static final EntityType<com.ancestralcraft.entity.hidra.HidraCabezaEntity> HIDRA_CABEZA =
            registrar(
                    entityKey("hidra_cabeza"),
                    EntityType.Builder.<com.ancestralcraft.entity.hidra.HidraCabezaEntity>of(com.ancestralcraft.entity.hidra.HidraCabezaEntity::new, MobCategory.MISC)
                            .sized(1.6F, 1.6F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
            );

    public static final EntityType<com.ancestralcraft.entity.hidra.BolaAlientoHidra> BOLA_ALIENTO_HIDRA =
            registrar(
                    entityKey("bola_aliento_hidra"),
                    EntityType.Builder.<com.ancestralcraft.entity.hidra.BolaAlientoHidra>of(com.ancestralcraft.entity.hidra.BolaAlientoHidra::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .noSave()
            );

    public static final EntityType<com.ancestralcraft.entity.espada.TajoEntity> TAJO =
            registrar(
                    entityKey("tajo"),
                    EntityType.Builder.<com.ancestralcraft.entity.espada.TajoEntity>of(com.ancestralcraft.entity.espada.TajoEntity::new, MobCategory.MISC)
                            .sized(0.6F, 0.3F)
                            .clientTrackingRange(6)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
            );

    public static final EntityType<com.ancestralcraft.entity.espada.CabezaEspectralEntity> CABEZA_ESPECTRAL =
            registrar(
                    entityKey("cabeza_espectral"),
                    EntityType.Builder.<com.ancestralcraft.entity.espada.CabezaEspectralEntity>of(com.ancestralcraft.entity.espada.CabezaEspectralEntity::new, MobCategory.MISC)
                            .sized(0.6F, 0.6F)
                            .clientTrackingRange(6)
                            .updateInterval(1)
                            .noSave()
                            .noSummon()
            );

    public static final EntityType<ColosoEntity> COLOSO =
            registrar(
                    entityKey("coloso"),
                    EntityType.Builder.of(ColosoEntity::new, MobCategory.MONSTER)
                            .sized(0.9F, 2.4F)
                            .clientTrackingRange(10)
                            .updateInterval(3)
                            .notInPeaceful()
            );
}
