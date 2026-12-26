package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.custom.ParcaEntity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tumbas del Limbo: quien muere allí no pierde sus cosas. Quedan guardadas en el último sitio firme que
 * pisó, con una calavera encima, y solo su dueño puede recogerlas: basta con acercarse.
 */
public final class LimboTumbas {

    private static final ResourceKey<Level> LIMBO = ResourceKey.create(Registries.DIMENSION, AncestralCraft.id("limbo"));
    private static final double ALCANCE = 2.5;

    record Tumba(UUID dueno, BlockPos pos, List<ItemStackWithSlot> objetos) {
        static final Codec<Tumba> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("dueno").forGetter(Tumba::dueno),
                BlockPos.CODEC.fieldOf("pos").forGetter(Tumba::pos),
                ItemStackWithSlot.CODEC.listOf().fieldOf("objetos").forGetter(Tumba::objetos)
        ).apply(i, Tumba::new));
    }

    static final AttachmentType<List<Tumba>> TUMBAS = AttachmentRegistry.create(AncestralCraft.id("tumbas"),
            b -> b.initializer(List::of).persistent(Tumba.CODEC.listOf()));

    /** Último suelo seco que pisó cada jugador: la tumba nunca queda en el agua ni en el vacío. */
    private static final Map<UUID, BlockPos> SUELO_FIRME = new HashMap<>();

    private LimboTumbas() {
    }

    public static void register() {
        LimboSalida.register();
        // La guadaña destierra, no mata: quien vuelve a por su tumba suele llegar sin equipo y con pocos corazones.
        ServerLivingEntityEvents.ALLOW_DEATH.register((herido, fuente, cantidad) -> {
            if (!(herido instanceof ServerPlayer jugador) || !(fuente.getEntity() instanceof ParcaEntity)) return true;
            ServerLevel limbo = jugador.level().getServer().getLevel(LIMBO);
            if (limbo == null || jugador.level() == limbo || !LimboSantuarioGenerator.listo(limbo)) return true;
            jugador.setHealth(Math.min(jugador.getMaxHealth(), 6.0F));
            return false;
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((antes, ahora, vivo) -> {
            ServerLevel limbo = ahora.level().getServer().getLevel(LIMBO);
            if (vivo || limbo == null || deJugador(limbo, ahora.getUUID()) == null) return;
            ahora.sendSystemMessage(Component.translatable("msg.ancestralcraft.tumba_espera"));
        });
    }

    private static List<Tumba> todas(ServerLevel limbo) {
        return limbo.getAttachedOrElse(TUMBAS, List.of());
    }

    /** La tumba más reciente de ese jugador, o null. */
    static @Nullable BlockPos deJugador(ServerLevel limbo, UUID id) {
        BlockPos ultima = null;
        for (Tumba t : todas(limbo)) {
            if (t.dueno.equals(id)) ultima = t.pos;
        }
        return ultima;
    }

    /** La llama el mixin justo antes de que el inventario caiga al suelo. */
    public static void guardar(ServerPlayer jugador) {
        if (!(jugador.level() instanceof ServerLevel limbo) || !limbo.dimension().equals(LIMBO)) return;
        Inventory inv = jugador.getInventory();
        List<ItemStackWithSlot> objetos = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) objetos.add(new ItemStackWithSlot(i, s.copy()));
        }
        if (objetos.isEmpty()) return;
        BlockPos pos = SUELO_FIRME.getOrDefault(jugador.getUUID(), jugador.blockPosition());
        for (Tumba t : todas(limbo)) {
            if (t.pos.equals(pos)) pos = pos.above();                 // no compartir hueco con otra tumba
        }
        List<Tumba> lista = new ArrayList<>(todas(limbo));
        lista.add(new Tumba(jugador.getUUID(), pos, objetos));
        limbo.setAttached(TUMBAS, List.copyOf(lista));
        inv.clearContent();
        LimboMapa.rutaHacia(pos);                                     // ya estará lista cuando vuelva
        if (limbo.getBlockState(pos).isAir()) {
            limbo.setBlockAndUpdate(pos, Blocks.SKELETON_SKULL.defaultBlockState());
        }
        limbo.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5F, 0.5F);
    }

    static void tick(ServerLevel limbo, int ticks) {
        SUELO_FIRME.keySet().removeIf(id -> limbo.getPlayerByUUID(id) == null);   // no arrastrar sitios de otra visita u otro mundo
        for (ServerPlayer p : limbo.players()) {
            if (p.isAlive() && p.onGround() && !p.isInWater() && !p.isSpectator()) {
                SUELO_FIRME.put(p.getUUID(), p.blockPosition());
            }
        }
        if (ticks % 5 != 0) return;
        for (Tumba t : todas(limbo)) {
            if (!limbo.isLoaded(t.pos)) continue;
            double x = t.pos.getX() + 0.5;
            double y = t.pos.getY();
            double z = t.pos.getZ() + 0.5;
            limbo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.7, z, 2, 0.2, 0.3, 0.2, 0.01);
            if (ticks % 20 == 0) limbo.sendParticles(ParticleTypes.SOUL, true, true, x, y + 2.0, z, 4, 0.15, 1.2, 0.15, 0.01);
            if (limbo.getPlayerByUUID(t.dueno) instanceof ServerPlayer dueno && dueno.isAlive() && !dueno.isSpectator()
                    && dueno.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(t.pos)) <= ALCANCE) {
                recoger(limbo, t, dueno);
                return;                                               // la lista ha cambiado
            }
        }
    }

    private static void recoger(ServerLevel limbo, Tumba t, ServerPlayer dueno) {
        List<Tumba> lista = new ArrayList<>(todas(limbo));
        lista.remove(t);
        limbo.setAttached(TUMBAS, List.copyOf(lista));
        LimboMapa.olvidarRuta(t.pos);
        if (limbo.getBlockState(t.pos).is(Blocks.SKELETON_SKULL)) limbo.removeBlock(t.pos, false);
        Inventory inv = dueno.getInventory();
        List<ItemStack> sobran = new ArrayList<>();
        for (ItemStackWithSlot o : t.objetos) {                       // cada cosa a su sitio, si está libre
            ItemStack s = o.stack().copy();
            if (o.slot() < inv.getContainerSize() && inv.getItem(o.slot()).isEmpty()) inv.setItem(o.slot(), s);
            else sobran.add(s);
        }
        for (ItemStack s : sobran) {
            if (!inv.add(s)) dueno.drop(s, false, net.minecraft.util.Prediction.PREDICTED);
        }
        dueno.sendSystemMessage(Component.translatable("msg.ancestralcraft.tumba_recogida"));
        limbo.playSound(null, t.pos, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
        limbo.sendParticles(ParticleTypes.SCULK_SOUL, t.pos.getX() + 0.5, t.pos.getY() + 0.8, t.pos.getZ() + 0.5, 30, 0.4, 0.6, 0.4, 0.04);
    }
}
