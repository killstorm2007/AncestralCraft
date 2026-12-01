package com.ancestralcraft.entity.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Gárgola de la atalaya. Duerme como una estatua en su posadero (recibe la mitad de daño) hasta
 * que un jugador se acerca o la golpea; entonces vuela hacia él y ataca en picada. Si se queda sin
 * objetivo, vuelve a su posadero y se petrifica de nuevo.
 */
public class GargolaEntity extends Monster implements FantasmaAnimable {

    private static final EntityDataAccessor<Boolean> DORMIDA =
            SynchedEntityData.defineId(GargolaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double DISTANCIA_DESPERTAR = 9.0;
    private static final double RANGO_CAZA = 28.0;

    private final AnimationState animVolar = new AnimationState();
    private final AnimationState animAtaque = new AnimationState();
    private BlockPos posadero;
    private int esperaAtaque;
    private int ticksSinObjetivo;

    public GargolaEntity(EntityType<? extends Monster> tipo, Level level) {
        super(tipo, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DORMIDA, true);
    }

    public boolean isDormida() {
        return entityData.get(DORMIDA);
    }

    private void setDormida(boolean dormida) {
        entityData.set(DORMIDA, dormida);
    }

    /** Fija el posadero al que vuelve a dormir (se llama al crearla). */
    public void setPosadero(BlockPos pos) {
        this.posadero = pos.immutable();
    }

    @Override
    protected void registerGoals() {
        // Sin objetivos de IA estándar: el vuelo se controla a mano en aiStep.
    }

    @Override
    public AnimationState animIdle() {
        return animVolar;
    }

    @Override
    public AnimationState animAtaque() {
        return animAtaque;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            animVolar.animateWhen(!isDormida(), tickCount);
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
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (posadero == null) {
            posadero = blockPosition();
        }

        if (isDormida()) {
            setDeltaMovement(Vec3.ZERO);
            if (tickCount % 10 == 0) {
                Player cerca = server.getNearestPlayer(this, DISTANCIA_DESPERTAR);
                if (cerca != null && !cerca.isCreative() && !cerca.isSpectator()) {
                    despertar(server, cerca);
                }
            }
            return;
        }

        LivingEntity objetivo = getTarget();
        if (objetivo == null || !objetivo.isAlive() || distanceTo(objetivo) > RANGO_CAZA
                || (objetivo instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            setTarget(null);
            Player cerca = server.getNearestPlayer(this, RANGO_CAZA * 0.6);
            if (cerca != null && !cerca.isCreative() && !cerca.isSpectator()) {
                setTarget(cerca);
                return;
            }
            volverAlPosadero(server);
            return;
        }

        ticksSinObjetivo = 0;
        Vec3 destino = objetivo.getEyePosition().add(0, -0.4, 0);
        if (esperaAtaque > 0) {
            esperaAtaque--;
            destino = destino.add(0, 3.0, 0);                 // se eleva tras golpear y vuelve a picar
        }
        volarHacia(destino, 0.42);
        if (esperaAtaque <= 0 && distanceTo(objetivo) < 2.3) {
            doHurtTarget(server, objetivo);
            esperaAtaque = 30;
        }
    }

    private void volarHacia(Vec3 destino, double velocidadMax) {
        Vec3 dir = destino.subtract(position());
        double dist = dir.length();
        if (dist < 1.0E-3) return;
        Vec3 deseada = dir.normalize().scale(Math.min(velocidadMax, dist * 0.25));
        setDeltaMovement(getDeltaMovement().scale(0.6).add(deseada.scale(0.4)));
        float giro = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(giro);
        yBodyRot = giro;
        yHeadRot = giro;
    }

    private void volverAlPosadero(ServerLevel server) {
        Vec3 casa = Vec3.atBottomCenterOf(posadero);
        volarHacia(casa, 0.3);
        ticksSinObjetivo++;
        if (position().distanceTo(casa) < 0.8 && ticksSinObjetivo > 60) {
            setDormida(true);
            setDeltaMovement(Vec3.ZERO);
            setPos(casa.x, casa.y, casa.z);
        }
    }

    private void despertar(ServerLevel server, LivingEntity quien) {
        setDormida(false);
        setTarget(quien);
        ticksSinObjetivo = 0;
        server.playSound(null, blockPosition(), com.ancestralcraft.sound.ModSounds.GARGOLA_DESPERTAR, SoundSource.HOSTILE, 1.4F, 1.0F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource fuente, float cantidad) {
        if (isDormida()) {
            cantidad *= 0.5F;                                 // de piedra mientras duerme
            if (fuente.getEntity() instanceof LivingEntity atacante) {
                despertar(level, atacante);
            }
        }
        return super.hurtServer(level, fuente, cantidad);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENTO_ATAQUE);
        return super.doHurtTarget(level, target);
    }

    @Override
    public boolean isPushable() {
        return !isDormida() && super.isPushable();
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
        super.addAdditionalSaveData(salida);
        salida.putBoolean("Dormida", isDormida());
        if (posadero != null) {
            salida.putIntArray("Posadero", new int[]{posadero.getX(), posadero.getY(), posadero.getZ()});
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
        super.readAdditionalSaveData(entrada);
        setDormida(entrada.getBooleanOr("Dormida", true));
        entrada.getIntArray("Posadero").ifPresent(p -> {
            if (p.length == 3) posadero = new BlockPos(p[0], p[1], p[2]);
        });
    }

    // =========================================================
    // SONIDOS: propios (ver ModSounds).
    // =========================================================

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return isDormida() ? null : com.ancestralcraft.sound.ModSounds.GARGOLA_REPOSO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource fuente) {
        return com.ancestralcraft.sound.ModSounds.GARGOLA_DANO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return com.ancestralcraft.sound.ModSounds.GARGOLA_MUERTE;
    }
}
