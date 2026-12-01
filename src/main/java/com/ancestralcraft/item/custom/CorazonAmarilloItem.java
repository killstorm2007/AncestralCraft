
package com.ancestralcraft.item.custom;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CorazonAmarilloItem extends Item {

    public CorazonAmarilloItem(Properties properties) {
        super(properties.food(
                new FoodProperties.Builder()
                        .alwaysEdible()
                        .nutrition(0)
                        .saturationModifier(0.0F)
                        .build()
        ));
    }

    @Override
    public ItemStack finishUsingItem(
            ItemStack stack,
            Level level,
            LivingEntity livingEntity
    ) {
        ItemStack result = super.finishUsingItem(stack, level, livingEntity);

        if (!level.isClientSide() && livingEntity instanceof Player player) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.ABSORPTION,
                    2400, // 2 minutos
                    4     // Absorción V
            ));
        }

        return result;
    }
}
