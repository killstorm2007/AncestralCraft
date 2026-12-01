package com.ancestralcraft.entity.hidra;

import com.ancestralcraft.entity.ModEntityTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Bola de aliento de la hidra (fase 2). Al impactar se queda quieta como una nube de llamas del
 * alma durante 5 s, que quema 4,5 por segundo a los jugadores en radio 3.
 */
public class BolaAlientoHidra extends AbstractHurtingProjectile {

    private static final int DURACION_NUBE = 100;
    private static final double RADIO_NUBE = 3.0;
    private static final float DANO_NUBE = 4.5F;

    private int nube = -1;                                 // ticks de nube restantes; -1 = aún vuela

    public BolaAlientoHidra(EntityType<? extends BolaAlientoHidra> tipo, Level level) {
        super(tipo, level);
    }

    public BolaAlientoHidra(Level level, LivingEntity dueno, Vec3 direccion) {
        super(ModEntityTypes.BOLA_ALIENTO_HIDRA, dueno, direccion, level);
    }

    @Override
    public void tick() {
        if (nube < 0) {
            super.tick();
            if (!level().isClientSide() && tickCount > 200) {
                discard();                                 // nunca chocó con nada
            }
            return;
        }
        baseTick();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.3, getZ(), 6,
                RADIO_NUBE * 0.6, 0.3, RADIO_NUBE * 0.6, 0.01);
        server.sendParticles(PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), getX(), getY() + 0.3, getZ(), 3,
                RADIO_NUBE * 0.6, 0.2, RADIO_NUBE * 0.6, 0.0);
        if (nube % 20 == 0) {
            Entity dueno = getOwner();
            for (Player p : server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(RADIO_NUBE, 1.5, RADIO_NUBE))) {
                if (p.distanceToSqr(this) <= RADIO_NUBE * RADIO_NUBE + 2 && !p.isSpectator() && !p.isCreative()) {
                    p.hurtServer(server, damageSources().indirectMagic(this, dueno), DANO_NUBE);
                }
            }
        }
        if (--nube <= 0) {
            discard();
        }
    }

    @Override
    protected void onHit(HitResult resultado) {
        if (nube >= 0 || level().isClientSide()) {
            return;
        }
        if (resultado.getType() == HitResult.Type.ENTITY && ownedBy(((EntityHitResult) resultado).getEntity())) {
            return;
        }
        if (resultado.getType() == HitResult.Type.ENTITY
                && ((EntityHitResult) resultado).getEntity() instanceof HidraCabezaEntity) {
            return;                                        // atraviesa las cabezas de su dueña
        }
        nube = DURACION_NUBE;
        setPos(resultado.getLocation());
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SOUL_FIRE_FLAME;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return nube < 0 && super.isPickable();
    }
}
