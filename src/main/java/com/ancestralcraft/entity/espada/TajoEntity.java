package com.ancestralcraft.entity.espada;

import com.ancestralcraft.entity.ModEntityTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/** Media luna de energía que lanzan las espadas: avanza recta, atraviesa enemigos y se rompe en los muros. */
public class TajoEntity extends Entity {

    private static final EntityDataAccessor<Boolean> LIMBO =
            SynchedEntityData.defineId(TajoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double VELOCIDAD = 1.2;

    private @Nullable ServerPlayer dueno;
    private float dano;
    private double restante;
    private final Set<Integer> golpeados = new HashSet<>();

    public TajoEntity(EntityType<?> tipo, Level level) {
        super(tipo, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static void lanzar(ServerLevel level, ServerPlayer dueno, boolean limbo, float dano, double alcance) {
        TajoEntity t = new TajoEntity(ModEntityTypes.TAJO, level);
        t.dueno = dueno;
        t.dano = dano;
        t.restante = alcance;
        t.entityData.set(LIMBO, limbo);
        t.setPos(dueno.getEyePosition().add(0, -0.35, 0));
        t.setYRot(dueno.getYRot());
        t.setXRot(dueno.getXRot());
        t.setOldPosAndRot();
        level.addFreshEntity(t);
    }

    public boolean limbo() {
        return entityData.get(LIMBO);
    }

    /** Ancho de la media luna, en bloques. */
    public float ancho() {
        return limbo() ? 4.0F : 3.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (dueno == null || dueno.isRemoved() || restante <= 0) {
            discard();
            return;
        }
        Vec3 desde = position();
        Vec3 hasta = desde.add(getLookAngle().scale(Math.min(VELOCIDAD, restante)));
        HitResult muro = server.clip(new ClipContext(desde, hasta, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean choca = muro.getType() != HitResult.Type.MISS;
        setPos(choca ? muro.getLocation() : hasta);
        restante -= VELOCIDAD;
        golpear(server);
        server.sendParticles(limbo() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.WITCH,
                getX(), getY(), getZ(), 4, ancho() * 0.3, 0.1, ancho() * 0.3, 0.01);
        if (choca) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 8, 0.5, 0.2, 0.5, 0.02);
            discard();
        }
    }

    /** Comprueba cinco puntos a lo ancho de la media luna contra la caja de cada enemigo. */
    private void golpear(ServerLevel server) {
        double yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 lado = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        double medio = ancho() / 2 - 0.5;
        AABB zona = new AABB(position(), position()).inflate(ancho() / 2 + 0.5, 1.2, ancho() / 2 + 0.5);
        for (Entity e : server.getEntities(this, zona, Habilidades::cortable)) {
            if (golpeados.contains(e.getId())) continue;
            for (int i = -2; i <= 2; i++) {
                Vec3 p = position().add(lado.scale(medio * i / 2.0));
                if (e.getBoundingBox().intersects(new AABB(p, p).inflate(0.7))) {
                    golpeados.add(e.getId());
                    Habilidades.danar(server, dueno, e, dano);
                    break;
                }
            }
        }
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
        builder.define(LIMBO, false);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
    }
}
