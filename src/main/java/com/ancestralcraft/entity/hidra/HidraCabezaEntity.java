package com.ancestralcraft.entity.hidra;

import com.ancestralcraft.item.custom.EspadaAncestralItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Zona de golpe invisible de una cabeza de la hidra. La crea y la mueve el cuerpo; no se guarda.
 * Enruta el daño a su cabeza y, si es un muñón, lo quema con fuego (Aspecto Ígneo, flecha en
 * llamas, mechero o carga de fuego).
 */
public class HidraCabezaEntity extends Entity {

    private static final EntityDataAccessor<Boolean> SELECCIONABLE =
            SynchedEntityData.defineId(HidraCabezaEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable HidraEntity cuerpo;
    private int indice;

    public HidraCabezaEntity(EntityType<?> tipo, Level level) {
        super(tipo, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public void vincular(HidraEntity cuerpo, int indice) {
        this.cuerpo = cuerpo;
        this.indice = indice;
    }

    public int indice() {
        return indice;
    }

    private EstadoCabezas.@Nullable Estado estado() {
        return cuerpo == null ? null : cuerpo.cabezas().estado(indice);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        if (cuerpo == null || cuerpo.isRemoved() || !cuerpo.isAlive()) {
            discard();                                    // sin cuerpo no hay cabeza
            return;
        }
        // Aspecto Ígneo y las flechas en llamas prenden la entidad: si es un muñón, se quema.
        if (isOnFire()) {
            if (estado() == EstadoCabezas.Estado.MUNON) {
                cuerpo.quemarMunon(indice);
            }
            clearFire();
        }
        entityData.set(SELECCIONABLE, estado() != EstadoCabezas.Estado.QUEMADA);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource fuente, float cantidad) {
        if (cuerpo == null || isInvulnerableToBase(fuente)) {
            return false;
        }
        EstadoCabezas.Estado e = estado();
        if (e == EstadoCabezas.Estado.MUNON) {
            if (esFuego(fuente)) {
                cuerpo.quemarMunon(indice);
                return true;
            }
            return false;
        }
        if (e != EstadoCabezas.Estado.VIVA || fuente.is(DamageTypeTags.IS_FIRE)) {
            return false;
        }
        // Cortacabezas: las espadas del mod hacen el doble de daño y la del Limbo cauteriza el corte.
        ItemStack arma = fuente.getWeaponItem();
        EspadaAncestralItem espada = arma != null && arma.getItem() instanceof EspadaAncestralItem esp ? esp : null;
        cuerpo.danarCabeza(indice, fuente, espada == null ? cantidad : cantidad * 2);
        if (espada != null && espada.quemaMunones() && estado() == EstadoCabezas.Estado.MUNON) {
            cuerpo.quemarMunon(indice);
        }
        return true;
    }

    private static boolean esFuego(DamageSource fuente) {
        return fuente.is(DamageTypeTags.IS_FIRE)
                || (fuente.getDirectEntity() != null && fuente.getDirectEntity() != fuente.getEntity()
                && fuente.getDirectEntity().isOnFire());
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand mano, Vec3 donde) {
        ItemStack objeto = player.getItemInHand(mano);
        boolean mechero = objeto.is(Items.FLINT_AND_STEEL);
        if (!mechero && !objeto.is(Items.FIRE_CHARGE)) {
            return InteractionResult.PASS;
        }
        if (estado() != EstadoCabezas.Estado.MUNON) {
            return InteractionResult.PASS;
        }
        if (level() instanceof ServerLevel) {
            cuerpo.quemarMunon(indice);
            if (mechero) {
                objeto.hurtAndBreak(1, player, mano);
            } else {
                objeto.consume(1, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Efecto al quemar un muñón (lo llama el cuerpo). */
    void efectoQuemado(ServerLevel level) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.8, getZ(), 30, 0.5, 0.5, 0.5, 0.05);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.8, getZ(), 12, 0.4, 0.4, 0.4, 0.02);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.5F, 0.7F);
    }

    @Override
    public boolean isPickable() {
        return entityData.get(SELECCIONABLE);
    }

    @Override
    public Entity getGraphRoot() {
        return cuerpo == null ? super.getGraphRoot() : cuerpo;    // la cabeza es parte del cuerpo
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SELECCIONABLE, true);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
    }
}
