
package com.ancestralcraft.item.custom;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.tags.ModTags;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.EquipmentAsset;

public class ArmaduraLimboMaterial {

    public static final ResourceKey<? extends Registry<EquipmentAsset>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(
                    Identifier.withDefaultNamespace("equipment_asset")
            );

    public static final ResourceKey<EquipmentAsset> LIMBO_KEY =
            ResourceKey.create(
                    REGISTRY_KEY,
                    Identifier.fromNamespaceAndPath(
                            AncestralCraft.MOD_ID,
                            "limbo"
                    )
            );

    public static final ArmorMaterial ARMADURA_LIMBO_MATERIAL =
            new ArmorMaterial(
                    500,
                    ArmorMaterials.makeDefense(6, 10, 12, 6, 30),
                    25,
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    5.0F,
                    0.35F,
                    ModTags.Items.ANCESTRAL_REPAIR,
                    LIMBO_KEY
            );
}
