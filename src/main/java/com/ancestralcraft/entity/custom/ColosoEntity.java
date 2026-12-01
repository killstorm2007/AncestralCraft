package com.ancestralcraft.entity.custom;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Coloso guardián de la atalaya: un caballero espectral de piedra el doble de grande. Lento y muy
 * resistente; cada golpe que acierta deja hambre, lentitud o debilidad.
 */
public class ColosoEntity extends CaballeroEspectralEntity {

    @SuppressWarnings("unchecked")
    private static final Holder<MobEffect>[] EFECTOS = new Holder[]{
            MobEffects.HUNGER, MobEffects.SLOWNESS, MobEffects.WEAKNESS
    };

    public ColosoEntity(EntityType<? extends Monster> tipo, Level level) {
        super(tipo, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return CaballeroEspectralEntity.createAttributes()
                .add(Attributes.SCALE, 2.0)
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.ATTACK_DAMAGE, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean golpeo = super.doHurtTarget(level, target);
        if (golpeo && target instanceof LivingEntity vivo) {
            Holder<MobEffect> efecto = EFECTOS[getRandom().nextInt(EFECTOS.length)];
            vivo.addEffect(new MobEffectInstance(efecto, 160, 1), this);   // 8 s, nivel II
            level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.2F, 0.6F);
        }
        return golpeo;
    }

    // =========================================================
    // SONIDOS: propios (ver ModSounds).
    // =========================================================

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return com.ancestralcraft.sound.ModSounds.COLOSO_REPOSO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource fuente) {
        return com.ancestralcraft.sound.ModSounds.COLOSO_DANO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return com.ancestralcraft.sound.ModSounds.COLOSO_MUERTE;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState estado) {
        playSound(com.ancestralcraft.sound.ModSounds.COLOSO_PASOS, 0.9F, 0.9F + getRandom().nextFloat() * 0.2F);
    }

    @Override
    public float getVoicePitch() {
        return 0.9F + getRandom().nextFloat() * 0.15F;
    }
}
