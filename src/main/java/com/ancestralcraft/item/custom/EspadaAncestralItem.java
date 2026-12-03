package com.ancestralcraft.item.custom;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.espada.CabezaEspectralEntity;
import com.ancestralcraft.entity.espada.TajoEntity;
import com.ancestralcraft.sound.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.UseCooldown;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Espadas Ancestral y del Limbo. Clic derecho: Tajo ancestral. La del Limbo, agachado: tres cabezas
 * espectrales de la hidra. El daño doble a las cabezas de la Hidra está en HidraCabezaEntity.
 */
public class EspadaAncestralItem extends Item {

    private static final int ESPERA_TAJO = 120;
    private static final int ESPERA_CABEZAS = 600;
    private static final Identifier GRUPO_CABEZAS = AncestralCraft.id("cabezas_espectrales");

    private final boolean limbo;

    public EspadaAncestralItem(Properties properties, boolean limbo) {
        super(properties);
        this.limbo = limbo;
    }

    /** Si al cortar una cabeza de la Hidra también quema el muñón. */
    public boolean quemaMunones() {
        return limbo;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand mano) {
        if (mano != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        return limbo && player.isShiftKeyDown() ? cabezas(level, player, mano) : tajo(level, player, mano);
    }

    private InteractionResult tajo(Level level, Player player, InteractionHand mano) {
        ItemStack espada = player.getItemInHand(mano);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer jugador) {
            TajoEntity.lanzar(server, jugador, limbo, limbo ? 14.0F : 10.0F, limbo ? 16.0 : 12.0);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 1.2F, limbo ? 0.5F : 0.7F);
            player.getCooldowns().addCooldown(espada, ESPERA_TAJO);
            espada.hurtAndBreak(1, player, mano);
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult cabezas(Level level, Player player, InteractionHand mano) {
        // La espera va en un grupo propio, aparte de la del Tajo; se consulta con un objeto de ese grupo.
        ItemStack sonda = new ItemStack(Items.STICK);
        sonda.set(DataComponents.USE_COOLDOWN, new UseCooldown(1.0F, Optional.of(GRUPO_CABEZAS)));
        float falta = player.getCooldowns().getCooldownPercent(sonda, 0.0F);
        if (falta > 0) {
            if (player instanceof ServerPlayer jugador) {
                jugador.sendOverlayMessage(Component.translatable("item.ancestralcraft.espada_limbo.espera",
                        (int) Math.ceil(falta * ESPERA_CABEZAS / 20)));
            }
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer jugador) {
            CabezaEspectralEntity.invocar(server, jugador);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.HIDRA_RUGIDO,
                    SoundSource.PLAYERS, 0.8F, 1.5F);
            player.getCooldowns().addCooldown(GRUPO_CABEZAS, ESPERA_CABEZAS);
            player.getItemInHand(mano).hurtAndBreak(3, player, mano);
        }
        return InteractionResult.SUCCESS;
    }
}
