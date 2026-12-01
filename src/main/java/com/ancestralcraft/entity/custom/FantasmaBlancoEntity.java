
package com.ancestralcraft.entity.custom;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class FantasmaBlancoEntity extends FantasmaBaseEntity {

    public FantasmaBlancoEntity(
            EntityType<? extends FantasmaBlancoEntity> type,
            Level level
    ) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.5);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean golpeExitoso = super.doHurtTarget(level, target);

        if (golpeExitoso && target instanceof Player player) {
            player.addEffect(
                    new MobEffectInstance(
                            MobEffects.SLOWNESS,
                            60,
                            0
                    ),
                    this
            );
        }

        return golpeExitoso;
    }
}
