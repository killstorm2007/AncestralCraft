package com.ancestralcraft.mixin;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.item.ModItems;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LimboArmorMixin {

    @Inject(
            method = "getDamageAfterMagicAbsorb",
            at = @At("RETURN"),
            cancellable = true
    )
    private void ancestralcraft$limboArmorResistance(
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Float> cir
    ) {
        LivingEntity entity = (LivingEntity) (Object) this;

        // Solo afecta a jugadores.
        if (!(entity instanceof Player player)) {
            return;
        }

        // Comprobar que el atacante existe.
        if (source.getEntity() == null) {
            return;
        }

        // Solo afecta a entidades dentro de la dimensión del Limbo.
        Identifier dimensionId = Identifier.fromNamespaceAndPath(
                AncestralCraft.MOD_ID,
                "limbo"
        );

        if (!source.getEntity().level().dimension().identifier()
                .equals(dimensionId)) {
            return;
        }

        // Comprobar las cuatro piezas de la armadura del Limbo.
        boolean armaduraCompleta =
                player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CASCO_LIMBO)
                        && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.PECHERA_LIMBO)
                        && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.PANTALONES_LIMBO)
                        && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.BOTAS_LIMBO);

        if (!armaduraCompleta) {
            return;
        }

        // Reducir el daño recibido un 30 %.
        cir.setReturnValue(cir.getReturnValue() * 0.70F);
    }
}