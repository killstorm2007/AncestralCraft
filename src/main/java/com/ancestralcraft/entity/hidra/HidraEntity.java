package com.ancestralcraft.entity.hidra;

import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.item.ModItems;
import com.ancestralcraft.limbo.LimboAtalayaGenerator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Hidra del Limbo, jefa de la cima de la atalaya: cuerpo de 500 de vida y 8 cabezas golpeables
 * ({@link HidraCabezaEntity}). Cada cabeza viva le quita un 10 % del daño al cuerpo; las cortadas
 * dejan un muñón que renace si no se quema a tiempo. Aguanta más cuantos más jugadores pelean
 * ({@link EscaladoHidra}).
 */
public class HidraEntity extends Monster {

    private static final EntityDataAccessor<Integer> BITS_CABEZAS =
            SynchedEntityData.defineId(HidraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VOLANDO =
            SynchedEntityData.defineId(HidraEntity.class, EntityDataSerializers.BOOLEAN);
    public static final byte EV_GARRA = 70;
    public static final byte EV_MORDIDA = 71;
    public static final byte EV_ALIENTO = 72;
    public static final byte EV_COLETAZO = 73;
    public static final byte EV_RUGIDO = 74;
    private static final int TICKS_MUNON = 200;
    private static final int TICKS_MUNON_FURIA = 120;
    private static final double RANGO_BARRA = 100.0;

    // Animaciones (solo cliente).
    public final net.minecraft.world.entity.AnimationState animReposo = new net.minecraft.world.entity.AnimationState();
    public final net.minecraft.world.entity.AnimationState animVolar = new net.minecraft.world.entity.AnimationState();
    public final net.minecraft.world.entity.AnimationState animGarra = new net.minecraft.world.entity.AnimationState();
    public final net.minecraft.world.entity.AnimationState animMordida = new net.minecraft.world.entity.AnimationState();
    public final net.minecraft.world.entity.AnimationState animAliento = new net.minecraft.world.entity.AnimationState();
    public final net.minecraft.world.entity.AnimationState animColetazo = new net.minecraft.world.entity.AnimationState();
    public final net.minecraft.world.entity.AnimationState animRugido = new net.minecraft.world.entity.AnimationState();
    /** Solo cliente: hacia dónde mira cada cabeza (suavizado entre fotogramas). */
    public final float[] miradaYaw = new float[8];
    public final float[] miradaPitch = new float[8];
    public final net.minecraft.world.entity.AnimationState animMuerte = new net.minecraft.world.entity.AnimationState();
    private static final int TICKS_MUERTE = 40;

    private EstadoCabezas cabezas = new EstadoCabezas();
    /** Máximo de jugadores vistos a la vez en la pelea: no baja si alguno muere o se aleja. */
    private int jugadoresPelea = 1;
    private final AtaquesHidra ataques = new AtaquesHidra(this);
    private @org.jspecify.annotations.Nullable Vec3 hogar;
    private final HidraCabezaEntity[] entidadesCabeza = new HidraCabezaEntity[EstadoCabezas.CABEZAS];
    private final ServerBossEvent barra = new ServerBossEvent(UUID.randomUUID(),
            Component.translatable("entity.ancestralcraft.hidra"), BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.PROGRESS);

    public HidraEntity(EntityType<? extends Monster> tipo, Level level) {
        super(tipo, level);
        barra.setDarkenScreen(true);
        barra.setCreateWorldFog(true);
        xpReward = 0;                                      // la XP se da a mano al morir
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.ATTACK_DAMAGE, 27.0)
                .add(Attributes.STEP_HEIGHT, 2.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BITS_CABEZAS, 0);
        builder.define(VOLANDO, false);
    }

    @Override
    protected void registerGoals() {
        // Sin objetivos estándar: la IA va a mano en aiStep.
    }

    public EstadoCabezas cabezas() {
        return cabezas;
    }

    /** Estado de las cabezas visto desde el cliente (bits 0-7 muñón, 8-15 quemada). */
    public int bitsCabezas() {
        return entityData.get(BITS_CABEZAS);
    }

    public boolean volando() {
        return entityData.get(VOLANDO);
    }

    void setVolando(boolean volando) {
        entityData.set(VOLANDO, volando);
        setNoGravity(volando);
    }

    /** Donde apareció (centro de la pelea si no está en la arena). */
    Vec3 hogar() {
        if (hogar == null) hogar = position();
        return hogar;
    }

    public int fase() {
        return FaseHidra.de(getHealth(), getMaxHealth());
    }

    public Vec3 posCabeza(int i) {
        return GeometriaHidra.posicion(this, i, cabezas.estado(i));
    }

    public ServerBossEvent barra() {
        return barra;
    }

    public void danarCabeza(int i, DamageSource fuente, float cantidad) {
        if (!(level() instanceof ServerLevel server)) return;
        if (cabezas.danar(i, cantidad / EscaladoHidra.cabeza(jugadoresPelea), fase() == 3 ? TICKS_MUNON_FURIA : TICKS_MUNON)) {
            Vec3 p = posCabeza(i);
            server.sendParticles(ParticleTypes.SOUL, p.x, p.y, p.z, 25, 0.6, 0.6, 0.6, 0.05);
            server.playSound(null, p.x, p.y, p.z, com.ancestralcraft.sound.ModSounds.HIDRA_DANO, SoundSource.HOSTILE, 2.0F, 0.8F);
        } else {
            server.playSound(null, getX(), getY(), getZ(), com.ancestralcraft.sound.ModSounds.HIDRA_DANO, SoundSource.HOSTILE, 1.0F, 1.1F);
        }
        if (fuente.getEntity() instanceof LivingEntity atacante) {
            setLastHurtByMob(atacante);
        }
    }

    public void quemarMunon(int i) {
        if (!(level() instanceof ServerLevel server)) return;
        if (cabezas.quemar(i) && entidadesCabeza[i] != null) {
            entidadesCabeza[i].efectoQuemado(server);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            boolean viva = !isDeadOrDying();
            animReposo.animateWhen(viva && !volando(), tickCount);
            animVolar.animateWhen(viva && volando(), tickCount);
            animMuerte.animateWhen(!viva, tickCount);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EV_GARRA -> animGarra.start(tickCount);
            case EV_MORDIDA -> animMordida.start(tickCount);
            case EV_ALIENTO -> animAliento.start(tickCount);
            case EV_COLETAZO -> animColetazo.start(tickCount);
            case EV_RUGIDO -> animRugido.start(tickCount);
            default -> super.handleEntityEvent(id);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel server && deathTime % 4 == 0) {
            server.sendParticles(ParticleTypes.SOUL, getX(), getY() + 3, getZ(), 20, 3, 2, 3, 0.05);
        }
        if (deathTime >= TICKS_MUERTE && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        float curacion = cabezas.tick();
        if (curacion > 0) {
            heal(curacion / EscaladoHidra.cuerpo(jugadoresPelea));   // en grupo cura lo mismo que en solitario
            server.playSound(null, getX(), getY(), getZ(), com.ancestralcraft.sound.ModSounds.HIDRA_RUGIDO, SoundSource.HOSTILE, 2.0F, 1.2F);
        }
        hogar();
        ataques.tick(server);
        moverCabezas(server);
        entityData.set(BITS_CABEZAS, cabezas.aBits());
        barra.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 20 == 0) {
            actualizarBarra(server);
            contarJugadores(server);
        }
    }

    private void moverCabezas(ServerLevel server) {
        for (int i = 0; i < EstadoCabezas.CABEZAS; i++) {
            Vec3 p = posCabeza(i);
            HidraCabezaEntity c = entidadesCabeza[i];
            if (c == null || c.isRemoved()) {
                c = ModEntityTypes.HIDRA_CABEZA.create(server, EntitySpawnReason.TRIGGERED);
                if (c == null) continue;
                c.vincular(this, i);
                c.setPos(p.x, p.y - c.getBbHeight() / 2, p.z);
                entidadesCabeza[i] = c;
                server.addFreshEntity(c);
            }
            c.setPos(p.x, p.y - c.getBbHeight() / 2, p.z);
            if (cabezas.estado(i) == EstadoCabezas.Estado.MUNON && tickCount % 5 == 0) {
                server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 4, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }

    private void contarJugadores(ServerLevel server) {
        int n = 0;
        for (ServerPlayer jugador : server.players()) {
            if (jugador.isAlive() && !jugador.isSpectator() && !jugador.isCreative()
                    && ataques.enZona(jugador.position())) n++;
        }
        jugadoresPelea = Math.max(jugadoresPelea, EscaladoHidra.limitar(n));
    }

    private void actualizarBarra(ServerLevel server) {
        for (ServerPlayer jugador : server.players()) {
            if (jugador.isAlive() && jugador.distanceToSqr(this) < RANGO_BARRA * RANGO_BARRA) {
                barra.addPlayer(jugador);
            } else {
                barra.removePlayer(jugador);
            }
        }
        for (ServerPlayer jugador : List.copyOf(barra.getPlayers())) {
            if (jugador.level() != server) barra.removePlayer(jugador);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource fuente, float cantidad) {
        if (fuente.is(DamageTypeTags.IS_FIRE) || fuente.is(DamageTypeTags.IS_FALL)) {
            return false;
        }
        return super.hurtServer(level, fuente, cantidad * cabezas.factorDanoCuerpo() / EscaladoHidra.cuerpo(jugadoresPelea));
    }

    @Override
    public void die(DamageSource fuente) {
        boolean yaMuerta = dead;
        super.die(fuente);
        if (!yaMuerta && level() instanceof ServerLevel server) {
            soltarBotin(server);
            com.ancestralcraft.limbo.LimboArenaJefe.alMorirHidra(server, this);
        }
    }

    private void soltarBotin(ServerLevel server) {
        Vec3 centro = new Vec3(LimboAtalayaGenerator.ISLA_X + 0.5, LimboAtalayaGenerator.CIMA_Y,
                LimboAtalayaGenerator.ISLA_Z + 0.5);
        Vec3 donde = position().distanceTo(centro) < LimboAtalayaGenerator.RADIO_ZONA_JEFE ? centro : position();
        ExperienceOrb.award(server, donde, 3000);
        // En grupo aguanta más, así que también reparte más: 3 escamas por cada jugador de más.
        int escamas = 6 + getRandom().nextInt(5) + cabezas.quemadas() + 3 * (jugadoresPelea - 1);
        soltar(server, donde, new ItemStack(ModItems.ESCAMA_HIDRA, escamas));
        soltar(server, donde, new ItemStack(com.ancestralcraft.item.ModBlocks.CABEZA_HIDRA));
    }

    private static void soltar(ServerLevel server, Vec3 donde, ItemStack objeto) {
        ItemEntity item = new ItemEntity(server, donde.x, donde.y + 0.5, donde.z, objeto);
        item.setDefaultPickUpDelay();
        server.addFreshEntity(item);
    }

    @Override
    public void remove(RemovalReason razon) {
        super.remove(razon);
        barra.removeAllPlayers();
        // Las cabezas se van con el cuerpo aunque estén en un chunk que no se actualiza.
        for (HidraCabezaEntity c : entidadesCabeza) {
            if (c != null && !c.isRemoved()) c.discard();
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer jugador) {
        super.stopSeenByPlayer(jugador);
        barra.removePlayer(jugador);
    }

    @Override
    protected void checkFallDamage(boolean enSuelo, net.minecraft.world.level.block.state.BlockState estado,
                                   net.minecraft.core.BlockPos pos) {
        // No recibe daño de caída (aterriza tras volar).
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
        super.addAdditionalSaveData(salida);
        salida.putIntArray("Cabezas", cabezas.guardar());
        salida.putBoolean("Volando", volando());
        salida.putInt("JugadoresPelea", jugadoresPelea);
        Vec3 h = hogar();
        salida.putIntArray("Hogar", new int[]{(int) Math.floor(h.x), (int) Math.floor(h.y), (int) Math.floor(h.z)});
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
        super.readAdditionalSaveData(entrada);
        entrada.getIntArray("Cabezas").ifPresent(d -> cabezas = EstadoCabezas.cargar(d));
        setVolando(entrada.getBooleanOr("Volando", false));
        jugadoresPelea = EscaladoHidra.limitar(entrada.getIntOr("JugadoresPelea", 1));
        entrada.getIntArray("Hogar").ifPresent(h -> {
            if (h.length == 3) hogar = new Vec3(h[0] + 0.5, h[1], h[2] + 0.5);
        });
    }

    // =========================================================
    // SONIDOS: propios (ver ModSounds).
    // =========================================================

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return com.ancestralcraft.sound.ModSounds.HIDRA_RUGIDO;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    /** El rugido de reposo también abre las bocas (animación de rugido en los clientes). */
    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (level() instanceof ServerLevel server) {
            server.broadcastEntityEvent(this, EV_RUGIDO);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource fuente) {
        return com.ancestralcraft.sound.ModSounds.HIDRA_DANO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return com.ancestralcraft.sound.ModSounds.HIDRA_MUERTE;
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }
}
