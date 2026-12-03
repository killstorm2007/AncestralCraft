package com.ancestralcraft.item;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.item.custom.*;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.references.ItemIds;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.equipment.ArmorType;

import java.util.List;
import java.util.function.Function;

public class ModItems {

    private static EquipmentSlotGroup getSlotGroup(ArmorType type) {
        return switch (type) {
            case HELMET -> EquipmentSlotGroup.HEAD;
            case CHESTPLATE -> EquipmentSlotGroup.CHEST;
            case LEGGINGS -> EquipmentSlotGroup.LEGS;
            case BOOTS -> EquipmentSlotGroup.FEET;
            case BODY -> EquipmentSlotGroup.BODY;
        };
    }

    private static Item.Properties vidaExtra(
            Item.Properties properties,
            ArmorType type,
            String nombre
    ) {
        EquipmentSlotGroup slotGroup = getSlotGroup(type);

        int defensa = ArmaduraAncestralMaterial.ARMADURA_ANCESTRAL_MATERIAL.defense().getOrDefault(type, 0);

        return properties.attributes(
                ItemAttributeModifiers.builder()
                        .add(
                                Attributes.ARMOR,
                                new AttributeModifier(
                                        Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, nombre + "_defense"),
                                        defensa,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                slotGroup
                        )
                        .add(
                                Attributes.ARMOR_TOUGHNESS,
                                new AttributeModifier(
                                        Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, nombre + "_toughness"),
                                        4.0,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                slotGroup
                        )
                        .add(
                                Attributes.KNOCKBACK_RESISTANCE,
                                new AttributeModifier(
                                        Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, nombre + "_knockback"),
                                        0.25,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                slotGroup
                        )
                        .add(
                                Attributes.MAX_HEALTH,
                                new AttributeModifier(
                                        Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, nombre),
                                        1.0,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                slotGroup
                        )
                        .build()
        );
    }

    private static Item.Properties vidaExtraLimbo(
            Item.Properties properties,
            ArmorType type,
            String nombre
    ) {
        EquipmentSlotGroup slotGroup = getSlotGroup(type);

        int defensa = ArmaduraAncestralMaterial.ARMADURA_ANCESTRAL_MATERIAL.defense().getOrDefault(type, 0);

        return properties.attributes(
                ItemAttributeModifiers.builder()
                        .add(
                                Attributes.ARMOR,
                                new AttributeModifier(
                                        Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, nombre + "_defense"),
                                        defensa,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                slotGroup
                        )
                        .add(
                                Attributes.ARMOR_TOUGHNESS,
                                new AttributeModifier(
                                        Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, nombre + "_toughness"),
                                        5.0,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                slotGroup
                        )
                        .add(
                                Attributes.KNOCKBACK_RESISTANCE,
                                new AttributeModifier(
                                        Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, nombre + "_knockback"),
                                        0.35,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                slotGroup
                        )
                        .add(
                                Attributes.MAX_HEALTH,
                                new AttributeModifier(
                                        Identifier.fromNamespaceAndPath(AncestralCraft.MOD_ID, nombre),
                                        2.0,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                slotGroup
                        )
                        .build()
        );
    }


    public static final Item CASCO_ANCESTRAL = registerItem(
            "casco_ancestral",
            properties -> new Item(
                    vidaExtra(
                            properties.humanoidArmor(
                                            ArmaduraAncestralMaterial.ARMADURA_ANCESTRAL_MATERIAL,
                                            ArmorType.HELMET
                                    ).rarity(Rarity.RARE)
                            .component(DataComponents.LORE, Descripciones.armaduraAncestral(3300))
                                    .fireResistant(),
                            ArmorType.HELMET,
                            "casco_vida_extra"
                    )
            )
    );

    public static final Item PECHERA_ANCESTRAL = registerItem(
            "pechera_ancestral",
            properties -> new Item(
                    vidaExtra(
                            properties.humanoidArmor(
                                            ArmaduraAncestralMaterial.ARMADURA_ANCESTRAL_MATERIAL,
                                            ArmorType.CHESTPLATE
                                    ).rarity(Rarity.RARE)
                            .component(DataComponents.LORE, Descripciones.armaduraAncestral(4800))
                                    .fireResistant(),
                            ArmorType.CHESTPLATE,
                            "pechera_vida_extra"
                    )
            )
    );

    public static final Item PANTALONES_ANCESTRALES = registerItem(
            "pantalones_ancestrales",
            properties -> new Item(
                    vidaExtra(
                            properties.humanoidArmor(
                                            ArmaduraAncestralMaterial.ARMADURA_ANCESTRAL_MATERIAL,
                                            ArmorType.LEGGINGS
                                    ).rarity(Rarity.RARE)
                            .component(DataComponents.LORE, Descripciones.armaduraAncestral(4500))
                                    .fireResistant(),
                            ArmorType.LEGGINGS,
                            "pantalones_vida_extra"
                    )
            )
    );

    public static final Item BOTAS_ANCESTRALES = registerItem(
            "botas_ancestrales",
            properties -> new Item(
                    vidaExtra(
                            properties.humanoidArmor(
                                            ArmaduraAncestralMaterial.ARMADURA_ANCESTRAL_MATERIAL,
                                            ArmorType.BOOTS
                                    ).rarity(Rarity.RARE)
                            .component(DataComponents.LORE, Descripciones.armaduraAncestral(3900))
                                    .fireResistant(),
                            ArmorType.BOOTS,
                            "botas_vida_extra"
                    )
            )
    );

    public static final Item CASCO_LIMBO = registerItem(
            "casco_limbo",
            properties -> new Item(
                    vidaExtraLimbo(
                            properties.humanoidArmor(
                                            ArmaduraLimboMaterial.ARMADURA_LIMBO_MATERIAL,
                                            ArmorType.HELMET
                                    ).rarity(Rarity.RARE)
                                    .fireResistant()
                                    .component(DataComponents.LORE, Descripciones.armaduraLimbo(5500)),
                            ArmorType.HELMET,
                            "casco_vida_extra"
                    )
            )
    );

    public static final Item PECHERA_LIMBO = registerItem(
            "pechera_limbo",
            properties -> new Item(
                    vidaExtraLimbo(
                            properties.humanoidArmor(
                                            ArmaduraLimboMaterial.ARMADURA_LIMBO_MATERIAL,
                                            ArmorType.CHESTPLATE
                                    ).rarity(Rarity.RARE)
                                    .fireResistant()
                                    .component(DataComponents.LORE, Descripciones.armaduraLimbo(8000)),
                            ArmorType.CHESTPLATE,
                            "pechera_vida_extra"
                    )
            )
    );

    public static final Item PANTALONES_LIMBO = registerItem(
            "pantalones_limbo",
            properties -> new Item(
                    vidaExtraLimbo(
                            properties.humanoidArmor(
                                            ArmaduraLimboMaterial.ARMADURA_LIMBO_MATERIAL,
                                            ArmorType.LEGGINGS
                                    ).rarity(Rarity.RARE)
                                    .fireResistant()
                                    .component(DataComponents.LORE, Descripciones.armaduraLimbo(7500)),
                            ArmorType.LEGGINGS,
                            "pantalones_vida_extra"
                    )
            )
    );

    public static final Item BOTAS_LIMBO = registerItem(
            "botas_limbo",
            properties -> new Item(
                    vidaExtraLimbo(
                            properties.humanoidArmor(
                                            ArmaduraLimboMaterial.ARMADURA_LIMBO_MATERIAL,
                                            ArmorType.BOOTS
                                    ).rarity(Rarity.RARE)
                                    .fireResistant()
                                    .component(DataComponents.LORE, Descripciones.armaduraLimbo(6500)),
                            ArmorType.BOOTS,
                            "botas_vida_extra"
                    )
            )
    );

    public static final Item PIEDRA_ANCESTRAL = registerItem(
            "piedra_ancestral",
            properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.RARE)
                            .component(DataComponents.LORE, Descripciones.PIEDRA_ANCESTRAL)
            )
    );

    public static final Item LINGOTE_ANCESTRAL = registerItem(
            "lingote_ancestral",
            properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.EPIC)
                            .component(DataComponents.LORE, Descripciones.LINGOTE_ANCESTRAL)
            )
    );

    public static final Item ESENCIA_ROJA = registerItem(
            "esencia_roja", properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.UNCOMMON)
                            .component(DataComponents.LORE, Descripciones.esencia("Rojo", "Fantasma Rojo"))
            )
    );

    public static final Item ESENCIA_AMARILLA = registerItem(
            "esencia_amarilla", properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.UNCOMMON)
                            .component(DataComponents.LORE, Descripciones.esencia("Amarillo", "Fantasma Amarillo"))
            )
    );

    public static final Item ESENCIA_BLANCA = registerItem(
            "esencia_blanca", properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.UNCOMMON)
                            .component(DataComponents.LORE, Descripciones.esencia("Blanco", "Fantasma Blanco"))
            )
    );

    public static final Item ESENCIA_NEGRA = registerItem(
            "esencia_negra", properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.UNCOMMON)
                            .component(DataComponents.LORE, Descripciones.esencia("Negro", "Fantasma Negro"))
            )
    );

    public static final Item CORAZON_ROJO = registerItem(
            "corazon_rojo", properties -> new CorazonRojoItem(
                    properties
                            .rarity(Rarity.EPIC).component(DataComponents.LORE, Descripciones.CORAZON_ROJO)
            ));


    public static final Item CORAZON_DEL_LIMBO = registerItem(
            "corazon_del_limbo",
            properties -> new CorazonDelLimboItem(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.EPIC)
                            .food(
                                    new FoodProperties.Builder()
                                            .alwaysEdible()
                                            .build(),
                                    Consumables.defaultFood().build()
                            )
                            .component(DataComponents.LORE, Descripciones.CORAZON_DEL_LIMBO)
            )
    );


    public static final Item CORAZON_AMARILLO = registerItem(
            "corazon_amarillo",
            properties -> new CorazonAmarilloItem(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.EPIC)
                            .food(
                                    new FoodProperties.Builder()
                                            .alwaysEdible()
                                            .build(),
                                    Consumables.defaultFood().build()
                            )
                            .component(DataComponents.LORE, Descripciones.CORAZON_AMARILLO)
            )
    );


    public static final Item BOLSA = registerItem(
            "bolsa_ancestral",
            propierties -> new BolsaAncestralItem(
                    propierties
                            .stacksTo(1)
                            .rarity(Rarity.RARE)
                            .fireResistant()
                            .component(DataComponents.LORE, Descripciones.BOLSA)
            )
    );


    public static final Item CENIZA_LIMBO = registerItem(
            "ceniza_limbo",
            properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.UNCOMMON)
                            .component(DataComponents.LORE, Descripciones.CENIZA_LIMBO)
            )
    );


    public static final Item TOTEM_ALMA = registerItem(
            "totem_alma",
            properties -> new Item(
                    properties
                            .stacksTo(1)
                            .rarity(Rarity.UNCOMMON)
                            .component(
                                    DataComponents.DEATH_PROTECTION,
                                    DeathProtection.TOTEM_OF_UNDYING
                            )
                            .component(DataComponents.LORE, Descripciones.TOTEM_ALMA)
            )
    );


    public static final Item ESENCIA_ALMA = registerItem(
            "esencia_alma",
            properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.UNCOMMON)
                            .component(DataComponents.LORE, Descripciones.ESENCIA_ALMA)
            )
    );

    public static final Item CENIZA_ALMA = registerItem(
            "ceniza_alma",
            properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.UNCOMMON)
                            .component(DataComponents.LORE, Descripciones.CENIZA_ALMA)
            )
    );

    public static final Item ESCAMA_HIDRA = registerItem(
            "escama_hidra",
            properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.RARE)
                            .fireResistant()
                            .component(DataComponents.LORE, Descripciones.ESCAMA_HIDRA)
            )
    );

    public static final Item PLANTILLA_MEJORA_LIMBO = registerItem(
            "plantilla_mejora_limbo",
            properties -> new Item(
                    properties
                            .stacksTo(64)
                            .rarity(Rarity.UNCOMMON)
                            .component(DataComponents.LORE, Descripciones.PLANTILLA_LIMBO)
            )
    );


    public static final Item PICO_ANCESTRAL = registerItem(
            "pico_ancestral",
            properties -> new PicoAncestralItem(
                    properties
                            .pickaxe(
                                    ModToolMaterials.ANCESTRAL,
                                    1,
                                    -2.0F
                            )
                            .stacksTo(1)
                            .fireResistant()
                            .component(DataComponents.LORE, Descripciones.PICO_ANCESTRAL)
            )
    );

    public static final Item ESPADA_ANCESTRAL = registerItem(
            "espada_ancestral",
            properties -> new EspadaAncestralItem(
                    properties
                            .sword(ModToolMaterials.ANCESTRAL, 5.0F, -2.4F)
                            .rarity(Rarity.RARE)
                            .fireResistant()
                            .component(DataComponents.LORE, Descripciones.ESPADA_ANCESTRAL),
                    false
            )
    );

    public static final Item ESPADA_LIMBO = registerItem(
            "espada_limbo",
            properties -> new EspadaAncestralItem(
                    properties
                            .sword(ModToolMaterials.LIMBO, 6.0F, -2.4F)
                            .rarity(Rarity.EPIC)
                            .fireResistant()
                            .component(DataComponents.LORE, Descripciones.ESPADA_LIMBO),
                    true
            )
    );

    public static final Item SELLO_NEGRO = registerItem(
            "sello_negro",
            properties -> new Item(
                    properties
                            .stacksTo(1)
                            .rarity(Rarity.EPIC)
                            .component(DataComponents.LORE, Descripciones.sello("Negro", 0x9A9AAA))
            )
    );

    public static final Item SELLO_BLANCO = registerItem(
            "sello_blanco",
            properties -> new Item(
                    properties
                            .stacksTo(1)
                            .rarity(Rarity.EPIC)
                            .component(DataComponents.LORE, Descripciones.sello("Blanco", 0xF4F4FA))
            )
    );

    public static final Item SELLO_ROJO = registerItem(
            "sello_rojo",
            properties -> new Item(
                    properties
                            .stacksTo(1)
                            .rarity(Rarity.EPIC)
                            .component(DataComponents.LORE, Descripciones.sello("Rojo", 0xFF5555))
            )
    );

    public static final Item SELLO_AMARILLO = registerItem(
            "sello_amarillo",
            properties -> new Item(
                    properties
                            .stacksTo(1)
                            .rarity(Rarity.EPIC)
                            .component(DataComponents.LORE, Descripciones.sello("Amarillo", 0xFFE14D))
            )
    );

    private static Item registerItem(
            String name, Function<Item.Properties, Item> function) {

        Identifier id = Identifier.fromNamespaceAndPath(
                AncestralCraft.MOD_ID, name
        );

        return Registry.register(BuiltInRegistries.ITEM, id,
                function.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))
                        .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY))
        );
    }

    public static ResourceKey<Item> getRK(Item item) {
        return BuiltInRegistries.ITEM.getResourceKey(item).get();
    }

    public static void registerModItems() {

        AncestralCraft.LOGGER.info("Registering Mod Items for: " + AncestralCraft.MOD_ID);

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(output -> output.accept(BOLSA));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(CORAZON_ROJO));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(PIEDRA_ANCESTRAL));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(LINGOTE_ANCESTRAL));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(CASCO_ANCESTRAL));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(PECHERA_ANCESTRAL));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(PANTALONES_ANCESTRALES));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(BOTAS_ANCESTRALES));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(CASCO_LIMBO));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(PECHERA_LIMBO));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(PANTALONES_LIMBO));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(BOTAS_LIMBO));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(output -> output.accept(PICO_ANCESTRAL));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> {
                    output.accept(ESPADA_ANCESTRAL);
                    output.accept(ESPADA_LIMBO);
                });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(CORAZON_DEL_LIMBO));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(CORAZON_AMARILLO));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(ESENCIA_AMARILLA));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(ESENCIA_BLANCA));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(ESENCIA_ROJA));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(ESENCIA_NEGRA));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(CENIZA_LIMBO));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(CENIZA_ALMA));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(TOTEM_ALMA));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(PLANTILLA_MEJORA_LIMBO));
    }
}