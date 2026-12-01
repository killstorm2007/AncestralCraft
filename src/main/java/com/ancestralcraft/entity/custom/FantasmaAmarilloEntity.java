
package com.ancestralcraft.entity.custom;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class FantasmaAmarilloEntity extends FantasmaBaseEntity {

    public FantasmaAmarilloEntity(
            EntityType<? extends FantasmaAmarilloEntity> type,
            Level level
    ) {
        super(type, level);
    }

    @Override
    protected double getVelocidadPersecucion() {
        return 1.5D;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 36.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.5);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (target instanceof Player player) {
            anunciarAtaque(level);
            return player.hurtServer(
                    level,
                    level.damageSources().magic(),
                    28.0F
            );
        }

        return super.doHurtTarget(level, target);
    }
}
