
package com.ancestralcraft.entity.custom;

import com.ancestralcraft.AncestralCraft;

import com.ancestralcraft.limbo.LimboSantuarioGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ParcaEntity extends Monster {

    private static final Identifier LIMBO_ID =
            Identifier.fromNamespaceAndPath(
                    AncestralCraft.MOD_ID,
                    "limbo"
            );

    /** Evento de entidad que avisa a los clientes que empieza el tajo. */
    private static final byte EVENTO_ATAQUE = 4;
    /** Ticks desde que empieza la animación hasta el impacto de la hoja (0,42 s). */
    private static final int TICKS_HASTA_IMPACTO = 9;
    /** Distancia máxima (al cuadrado) para que el tajo conecte al llegar el impacto. */
    private static final double ALCANCE_IMPACTO_SQR = 3.5 * 3.5;

    public final AnimationState idle = new AnimationState();
    public final AnimationState ataque = new AnimationState();

    private LivingEntity objetivoDelTajo;
    private int ticksParaImpacto;

    public ParcaEntity(
            EntityType<? extends Monster> entityType,
            Level level
    ) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void registerGoals() {
        // Mantenerse a flote si es necesario.
        this.goalSelector.addGoal(0, new FloatGoal(this));

        // Perseguir y atacar al jugador.
        this.goalSelector.addGoal(
                2,
                new MeleeAttackGoal(this, 1.2D, false)
        );

        // Movimiento y comportamiento ambiental.
        this.goalSelector.addGoal(
                5,
                new RandomStrollGoal(this, 1.0D)
        );

        this.goalSelector.addGoal(
                6,
                new LookAtPlayerGoal(this, Player.class, 8.0F)
        );

        this.goalSelector.addGoal(
                7,
                new RandomLookAroundGoal(this)
        );

        // Seleccionar jugadores como objetivos.
        this.targetSelector.addGoal(
                1,
                new NearestAttackableTargetGoal<>(
                        this,
                        Player.class,
                        true
                )
        );
    }

    /**
     * MeleeAttackGoal llama a este método al atacar. En lugar de dañar al instante,
     * inicia la animación y el daño se aplica cuando la hoja llega al impacto.
     */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (ticksParaImpacto > 0 || !(target instanceof LivingEntity vivo)) {
            return false;
        }

        objetivoDelTajo = vivo;
        ticksParaImpacto = TICKS_HASTA_IMPACTO;
        level.broadcastEntityEvent(this, EVENTO_ATAQUE);
        level.playSound(null, getX(), getY(), getZ(), com.ancestralcraft.sound.ModSounds.PARCA_TAJO,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.9F + getRandom().nextFloat() * 0.2F);
        return true;
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide()) {
            idle.startIfStopped(tickCount);
            return;
        }

        if (ticksParaImpacto > 0 && --ticksParaImpacto == 0) {
            golpearConLaHoja();
        }
    }

    private void golpearConLaHoja() {
        LivingEntity objetivo = objetivoDelTajo;
        objetivoDelTajo = null;

        if (objetivo == null || !objetivo.isAlive() || !isAlive()
                || distanceToSqr(objetivo) > ALCANCE_IMPACTO_SQR
                || !(level() instanceof ServerLevel serverLevel)) {
            return;                                    // el objetivo esquivó el tajo
        }

        boolean golpeado = super.doHurtTarget(serverLevel, objetivo);

        if (golpeado && objetivo instanceof ServerPlayer player) {
            desterrarJugador(player);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENTO_ATAQUE) {
            ataque.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void desterrarJugador(ServerPlayer player) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        ServerLevel limbo = serverLevel.getServer().getLevel(
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.DIMENSION,
                        LIMBO_ID
                )
        );

        // Comprobar que la dimensión exista.
        if (limbo == null) {
            AncestralCraft.LOGGER.error(
                    "No se pudo desterrar al jugador: la dimensión Limbo no está registrada."
            );
            return;
        }

        // Mundo recién creado: el Limbo aún se construye. La Parca sigue aquí y lo intentará en otro tajo.
        if (!LimboSantuarioGenerator.listo(limbo)) {
            player.sendSystemMessage(Component.translatable("msg.ancestralcraft.limbo_formandose"), true);
            return;
        }

        // El jugador aparece en un punto aleatorio de las cavernas;
        // debe encontrar el santuario (faro rosa) para llegar a la salida.
        BlockPos destino = LimboSantuarioGenerator.destinoDestierro(limbo, player.getUUID(), this.getRandom());

        player.sendSystemMessage(
                Component.translatable("msg.ancestralcraft.desterrado")
        );
        player.sendSystemMessage(Component.translatable("msg.ancestralcraft.pista_almas"));

        player.teleportTo(
                limbo,
                destino.getX() + 0.5,
                destino.getY(),
                destino.getZ() + 0.5,
                java.util.Set.of(),
                0.0F,
                player.getXRot(),
                false
        );

        // La Parca desaparece después del destierro.
        this.discard();
    }

    // =========================================================
    // SONIDOS: propios (ver ModSounds).
    // =========================================================

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return com.ancestralcraft.sound.ModSounds.PARCA_REPOSO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource fuente) {
        return com.ancestralcraft.sound.ModSounds.PARCA_DANO;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return com.ancestralcraft.sound.ModSounds.PARCA_MUERTE;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 120;
    }
}
