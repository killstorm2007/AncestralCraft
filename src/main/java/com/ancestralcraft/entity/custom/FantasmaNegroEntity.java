package com.ancestralcraft.entity.custom;

import com.ancestralcraft.limbo.LimboHealthData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Fantasma negro: el más rápido. Cada golpe que acierta arranca un corazón de salud máxima. */
public class FantasmaNegroEntity extends FantasmaBaseEntity {

    public FantasmaNegroEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected double getVelocidadPersecucion() {
        return 1.8D;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean golpeExitoso = super.doHurtTarget(level, target);
        if (golpeExitoso && target instanceof Player player) {
            LimboHealthData.perderCorazon(player);
        }
        return golpeExitoso;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.5);
    }
}
