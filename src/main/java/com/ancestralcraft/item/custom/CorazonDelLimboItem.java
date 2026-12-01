
package com.ancestralcraft.item.custom;

import com.ancestralcraft.limbo.LimboHealthData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CorazonDelLimboItem extends Item {

    public CorazonDelLimboItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(
            ItemStack stack,
            Level level,
            LivingEntity livingEntity
    ) {
        ItemStack result = super.finishUsingItem(
                stack,
                level,
                livingEntity
        );

        if (!level.isClientSide() && livingEntity instanceof Player player) {
            LimboHealthData.restaurarCorazones(player);
        }

        return result;
    }
}