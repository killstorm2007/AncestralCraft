
package com.ancestralcraft.entity.custom;

import com.ancestralcraft.AncestralCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class FantasmaAmarilloEntity extends FantasmaBaseEntity {

    /** Magia que ignora la armadura y no cambia con la dificultad. */
    public static final ResourceKey<DamageType> MAGIA = ResourceKey.create(Registries.DAMAGE_TYPE, AncestralCraft.id("magia_fantasma"));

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
            // Con el fantasma como atacante: así cuentan la Armadura del Limbo y el mensaje de muerte.
            boolean golpeo = player.hurtServer(level, new DamageSource(
                    level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(MAGIA), this), 28.0F);
            if (golpeo) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), com.ancestralcraft.sound.ModSounds.FANTASMA_GOLPE,
                        net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.2F + getRandom().nextFloat() * 0.2F);
            }
            return golpeo;
        }

        return super.doHurtTarget(level, target);
    }
}
