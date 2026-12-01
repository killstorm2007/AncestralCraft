package com.ancestralcraft.entity.custom;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Guardia de la atalaya: armadura oxidada sobre un cuerpo de almas, lento, resistente y con alabarda. */
public class CaballeroEspectralEntity extends Monster implements FantasmaAnimable {

    private final AnimationState animIdle = new AnimationState();
    private final AnimationState animAtaque = new AnimationState();

    public CaballeroEspectralEntity(EntityType<? extends Monster> tipo, Level level) {
        super(tipo, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 15.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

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

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENTO_ATAQUE);
        return super.doHurtTarget(level, target);
    }

    // =========================================================
    // SONIDOS: propios (ver ModSounds).
    // =========================================================

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return com.ancestralcraft.sound.ModSounds.CABALLERO_REPOSO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource fuente) {
        return com.ancestralcraft.sound.ModSounds.CABALLERO_DANO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return com.ancestralcraft.sound.ModSounds.CABALLERO_MUERTE;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState estado) {
        playSound(com.ancestralcraft.sound.ModSounds.CABALLERO_PASOS, 0.5F, 0.9F + getRandom().nextFloat() * 0.2F);
    }

    @Override
    public float getVoicePitch() {
        return 0.9F + getRandom().nextFloat() * 0.2F;
    }
}
