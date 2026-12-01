
package com.ancestralcraft.entity.custom;

import com.ancestralcraft.limbo.LimboHealthData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class FantasmaNegroEntity extends Monster implements FantasmaAnimable {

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

    public FantasmaNegroEntity(
            EntityType<? extends Monster> entityType,
            Level level
    ) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(
                1,
                new MeleeAttackGoal(
                        this,
                        1.8D,
                        true
                )
        );

        this.goalSelector.addGoal(
                2,
                new WaterAvoidingRandomStrollGoal(
                        this,
                        1.0D
                )
        );

        this.goalSelector.addGoal(
                3,
                new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(
                        this,
                        Player.class,
                        16.0F
                )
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
    }
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        anunciarAtaque(level);
        boolean golpeExitoso = super.doHurtTarget(level, target);

        if (golpeExitoso && target instanceof Player player) {
            LimboHealthData.perderCorazon(player);
        }

        return golpeExitoso;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.5);
    }
}