package com.ancestralcraft.entity.espada;

import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Cabeza espectral de la hidra: gira alrededor de su dueño y se lanza a morder a quien pelea cerca. */
public class CabezaEspectralEntity extends Entity {

    public static final int CABEZAS = 3;
    private static final int DURACION = 200;
    private static final int ENTRE_MORDIDAS = 20;
    private static final int MAX_EMBESTIDA = 20;
    private static final double ALCANCE = 8.0;
    private static final float DANO = 5.0F;
    private static final EntityDataAccessor<Boolean> MORDIENDO =
            SynchedEntityData.defineId(CabezaEspectralEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable ServerPlayer dueno;
    private int indice;
    private int espera;
    private int embestida;
    private @Nullable Entity presa;

    public CabezaEspectralEntity(EntityType<?> tipo, Level level) {
        super(tipo, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static void invocar(ServerLevel level, ServerPlayer dueno) {
        for (int i = 0; i < CABEZAS; i++) {
            CabezaEspectralEntity c = new CabezaEspectralEntity(ModEntityTypes.CABEZA_ESPECTRAL, level);
            c.dueno = dueno;
            c.indice = i;
            c.espera = 10 + i * 7;                         // no muerden todas a la vez
            c.setPos(c.sitio());
            c.setYRot(dueno.getYRot());
            c.setOldPosAndRot();
            level.addFreshEntity(c);
        }
    }

    public boolean mordiendo() {
        return entityData.get(MORDIENDO);
    }

    private Vec3 sitio() {
        double a = (indice * 360.0 / CABEZAS + tickCount * 3) * Mth.DEG_TO_RAD;
        double y = 1.7 + Math.sin(tickCount * 0.15 + indice) * 0.15;
        return dueno.position().add(Math.cos(a) * 1.5, y, Math.sin(a) * 1.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (dueno == null || dueno.isRemoved() || !dueno.isAlive() || dueno.level() != server || tickCount > DURACION) {
            server.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.3, getZ(), 8, 0.2, 0.2, 0.2, 0.03);
            discard();
            return;
        }
        if (presa != null) {
            embestir(server);
        } else {
            setPos(position().add(sitio().subtract(position()).scale(0.4)));
            girar(dueno.getYRot(), dueno.getXRot() * 0.5F);
            if (--espera <= 0) {
                presa = buscarPresa(server);
                embestida = 0;
                espera = presa == null ? 5 : ENTRE_MORDIDAS;
            }
        }
        entityData.set(MORDIENDO, presa != null);
        if (tickCount % 4 == 0) {
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.3, getZ(), 1, 0.15, 0.15, 0.15, 0.0);
        }
    }

    private @Nullable Entity buscarPresa(ServerLevel server) {
        Entity mejor = null;
        double distancia = Double.MAX_VALUE;
        for (Entity e : server.getEntities(this, dueno.getBoundingBox().inflate(ALCANCE), x -> Habilidades.enPelea(x, dueno))) {
            double d = e.distanceToSqr(this);
            if (d < distancia && dueno.hasLineOfSight(e)) {
                mejor = e;
                distancia = d;
            }
        }
        return mejor;
    }

    private void embestir(ServerLevel server) {
        if (!Habilidades.cortable(presa) || ++embestida > MAX_EMBESTIDA) {
            presa = null;
            return;
        }
        Vec3 hacia = presa.getBoundingBox().getCenter().subtract(position());
        double d = hacia.length();
        if (d > 1.0E-3) {
            girar((float) (Mth.atan2(hacia.z, hacia.x) * Mth.RAD_TO_DEG) - 90F,
                    (float) -(Mth.atan2(hacia.y, hacia.horizontalDistance()) * Mth.RAD_TO_DEG));
            setPos(position().add(hacia.scale(Math.min(0.9, d) / d)));
        }
        if (presa.getBoundingBox().inflate(0.3).intersects(getBoundingBox())) {
            Habilidades.danar(server, dueno, presa, DANO);
            server.playSound(null, getX(), getY(), getZ(), ModSounds.HIDRA_MORDIDA, SoundSource.PLAYERS, 0.5F, 1.5F);
            presa = null;
        }
    }

    private void girar(float yaw, float pitch) {
        setYRot(yaw);
        setXRot(pitch);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource fuente, float cantidad) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MORDIENDO, false);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
    }
}
