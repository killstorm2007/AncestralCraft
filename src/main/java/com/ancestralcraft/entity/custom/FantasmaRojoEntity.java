
package com.ancestralcraft.entity.custom;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

public class FantasmaRojoEntity extends FantasmaBaseEntity {

    public FantasmaRojoEntity(
            EntityType<? extends FantasmaRojoEntity> type,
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
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ATTACK_SPEED,0.5)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.5);

    }

    @Override
    protected int getIntervaloAtaque() {
        return 2;
    }
}
