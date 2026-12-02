
package com.ancestralcraft.entity.custom;

import com.ancestralcraft.limbo.LimboHealthData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public abstract class FantasmaBaseEntity extends Monster implements FantasmaAnimable {

    private final AnimationState animIdle = new AnimationState();
    private final AnimationState animAtaque = new AnimationState();

    @Override
    public AnimationState animIdle() {
        return animIdle;
    }

    @Override
    public AnimationState animAtaque() {
        return animAtaque;
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide()) {
            animIdle.startIfStopped(tickCount);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENTO_ATAQUE) {
            animAtaque.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Hace que los clientes reproduzcan la animación de ataque. */
    protected void anunciarAtaque(ServerLevel level) {
        level.broadcastEntityEvent(this, EVENTO_ATAQUE);
    }

    protected FantasmaBaseEntity(
            EntityType<? extends Monster> entityType,
            Level level
    ) {
        super(entityType, level);
    }

    protected double getVelocidadPersecucion() {
        return 1.2f;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(
                this,
                getVelocidadPersecucion(),
                true
        ) {
            @Override
            protected int getAttackInterval() {
                return FantasmaBaseEntity.this.getIntervaloAtaque();
            }
        });

        this.goalSelector.addGoal(
                2,
                new WaterAvoidingRandomStrollGoal(this, 1.0D)
        );

        this.goalSelector.addGoal(
                3,
                new LookAtPlayerGoal(this, Player.class, 16.0F)
        );

        this.goalSelector.addGoal(
                4,
                new RandomLookAroundGoal(this)
        );

        this.targetSelector.addGoal(
                1,
                new NearestAttackableTargetGoal<>(
                        this,
                        Player.class,
                        true
                )
        );

        this.targetSelector.addGoal(
                1
                , new WaterAvoidingRandomStrollGoal(
                        this,
                        1
                )
        );

    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        anunciarAtaque(level);
        boolean golpeo = super.doHurtTarget(level, target);
        if (golpeo) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), com.ancestralcraft.sound.ModSounds.FANTASMA_GOLPE,
                    net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.9F + getRandom().nextFloat() * 0.2F);
        }
        return golpeo;
    }

    // Flotan: sin pasos ni daño por caída.
    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState estado) {
    }

    @Override
    public boolean causeFallDamage(double distancia, float multiplicador, net.minecraft.world.damagesource.DamageSource fuente) {
        return false;
    }

    protected int getIntervaloAtaque() {
        return 20;
    }

    // =========================================================
    // SONIDOS: lamentos de almas en pena (propios, ver ModSounds).
    // =========================================================

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return com.ancestralcraft.sound.ModSounds.FANTASMA_REPOSO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource fuente) {
        return com.ancestralcraft.sound.ModSounds.FANTASMA_DANO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return com.ancestralcraft.sound.ModSounds.FANTASMA_MUERTE;
    }

    @Override
    public float getVoicePitch() {
        return 0.9F + getRandom().nextFloat() * 0.2F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }
}
