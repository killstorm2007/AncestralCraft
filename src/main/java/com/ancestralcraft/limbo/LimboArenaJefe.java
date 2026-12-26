package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.entity.hidra.HidraEntity;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * Arena del jefe en la cima de la atalaya: pisar el sello central invoca a la Hidra, los barrotes
 * cierran la llegada de la escalera mientras dura la pelea, la hidra se retira si no quedan
 * jugadores y, al morir, la arena queda 10 minutos en enfriamiento. El estado se guarda en el mundo.
 */
public final class LimboArenaJefe {

    private static final ResourceKey<Level> LIMBO = ResourceKey.create(Registries.DIMENSION, AncestralCraft.id("limbo"));
    private static final Vec3 CENTRO = new Vec3(LimboAtalayaGenerator.ISLA_X + 0.5, LimboAtalayaGenerator.CIMA_Y,
            LimboAtalayaGenerator.ISLA_Z + 0.5);
    private static final int ENFRIAMIENTO = 12000;
    private static final int TICKS_RETIRADA = 600;
    private static final int TICKS_DESAPARECIDA = 100;
    private static final int ALTURA_APARICION = 30;

    /** Estado guardado de la arena. */
    record Estado(boolean activa, long finEnfriamiento, Optional<UUID> hidra) {
        static final Estado INICIAL = new Estado(false, 0, Optional.empty());
        static final Codec<Estado> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.fieldOf("activa").forGetter(Estado::activa),
                Codec.LONG.fieldOf("fin_enfriamiento").forGetter(Estado::finEnfriamiento),
                UUIDUtil.CODEC.optionalFieldOf("hidra").forGetter(Estado::hidra)
        ).apply(i, Estado::new));
    }

    static final AttachmentType<Estado> ESTADO = AttachmentRegistry.create(AncestralCraft.id("arena_jefe"),
            b -> b.initializer(() -> Estado.INICIAL).persistent(Estado.CODEC));

    private static int sinJugadores;
    private static int desaparecida;

    private LimboArenaJefe() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, contexto, seleccion) -> dispatcher.register(
                Commands.literal("ancestralcraft")
                        .requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("hidra")
                                .then(Commands.literal("iniciar")
                                        .executes(c -> comandoIniciar(c, false))
                                        .then(Commands.literal("respetar_enfriamiento")
                                                .executes(c -> comandoIniciar(c, true))))
                                .then(Commands.literal("reiniciar")
                                        .executes(LimboArenaJefe::comandoReiniciar)))));
    }

    // =========================================================
    // CONSULTAS
    // =========================================================

    /** Centro de la arena, a la altura donde se pisa. */
    public static Vec3 centro() {
        return CENTRO;
    }

    /** Arena con sus islas aéreas: radio horizontal ≤ RADIO_ZONA_JEFE y altura entre CIMA_Y - 12 y CIMA_Y + 60. */
    public static boolean enArena(Vec3 p) {
        double dx = p.x - CENTRO.x;
        double dz = p.z - CENTRO.z;
        double r = LimboAtalayaGenerator.RADIO_ZONA_JEFE;
        return dx * dx + dz * dz <= r * r
                && p.y >= LimboAtalayaGenerator.CIMA_Y - 12 && p.y <= LimboAtalayaGenerator.CIMA_Y + 60;
    }

    public static boolean peleaActiva(ServerLevel limbo) {
        return estado(limbo).activa();
    }

    private static Estado estado(ServerLevel limbo) {
        return limbo.getAttachedOrElse(ESTADO, Estado.INICIAL);
    }

    private static void guardar(ServerLevel limbo, Estado e) {
        limbo.setAttached(ESTADO, e);
    }

    // =========================================================
    // CICLO
    // =========================================================

    public static void tick(ServerLevel limbo) {
        Estado e = estado(limbo);
        if (!e.activa()) {
            if (limbo.getGameTime() % 10 == 0 && limbo.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
                long falta = e.finEnfriamiento() - limbo.getGameTime();
                for (ServerPlayer p : limbo.players()) {
                    if (pisaElSello(p)) {
                        if (falta > 0) {
                            p.sendOverlayMessage(Component.translatable("msg.ancestralcraft.sello_duerme", (falta + 1199) / 1200));
                            continue;
                        }
                        iniciar(limbo);
                        return;
                    }
                }
            }
            return;
        }

        Entity hidra = e.hidra().map(limbo::getEntity).orElse(null);
        if (hidra == null || !hidra.isAlive()) {
            if (limbo.hasChunkAt(BlockPos.containing(CENTRO)) && ++desaparecida > TICKS_DESAPARECIDA) {
                AncestralCraft.LOGGER.info("Arena del jefe: la hidra desapareció sin morir; se reinicia la arena.");
                terminar(limbo, false);
            }
            return;
        }
        desaparecida = 0;

        boolean hayJugadores = false;
        for (ServerPlayer p : limbo.players()) {
            if (p.isAlive() && !p.isSpectator() && enArena(p.position())) {
                hayJugadores = true;
                break;
            }
        }
        sinJugadores = hayJugadores ? 0 : sinJugadores + 1;
        if (sinJugadores >= TICKS_RETIRADA) {
            limbo.sendParticles(ParticleTypes.SOUL, hidra.getX(), hidra.getY() + 3, hidra.getZ(), 80, 3, 3, 3, 0.1);
            limbo.playSound(null, hidra.getX(), hidra.getY(), hidra.getZ(), SoundEvents.ENDER_DRAGON_FLAP,
                    SoundSource.HOSTILE, 4.0F, 0.5F);
            hidra.discard();
            AncestralCraft.LOGGER.info("Arena del jefe: sin jugadores durante 30 s, la hidra se retira.");
            terminar(limbo, false);
        }
    }

    private static boolean pisaElSello(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || p.isCreative() || !p.onGround()) return false;
        double dx = p.getX() - CENTRO.x;
        double dz = p.getZ() - CENTRO.z;
        return dx * dx + dz * dz <= 1.5 * 1.5 && p.getBlockY() == LimboAtalayaGenerator.CIMA_Y;
    }

    /** Invoca a la hidra y cierra la arena. No hace nada si ya hay pelea o la arena está en enfriamiento. */
    public static boolean iniciar(ServerLevel limbo) {
        Estado e = estado(limbo);
        if (e.activa() || limbo.getGameTime() < e.finEnfriamiento()) {
            return false;
        }
        HidraEntity hidra = ModEntityTypes.HIDRA.create(limbo, EntitySpawnReason.EVENT);
        if (hidra == null) {
            return false;
        }
        hidra.setPos(CENTRO.x, CENTRO.y + ALTURA_APARICION, CENTRO.z);
        hidra.setYRot(180F);                               // mira hacia la llegada de la escalera (norte)
        hidra.yBodyRot = 180F;
        limbo.addFreshEntity(hidra);
        guardar(limbo, new Estado(true, e.finEnfriamiento(), Optional.of(hidra.getUUID())));
        sinJugadores = 0;
        desaparecida = 0;
        ponerBarrotes(limbo, true);
        for (ServerPlayer p : limbo.players()) {
            if (enArena(p.position())) {
                limbo.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3.0F, 0.6F);
            }
        }
        AncestralCraft.LOGGER.info("Arena del jefe: comienza la pelea contra la hidra.");
        return true;
    }

    /** La llama la hidra al morir: solo cuenta si es la hidra de la arena. */
    public static void alMorirHidra(ServerLevel limbo, HidraEntity hidra) {
        if (!limbo.dimension().equals(LIMBO)) return;
        Estado e = estado(limbo);
        if (e.activa() && e.hidra().map(hidra.getUUID()::equals).orElse(false)) {
            terminar(limbo, true);
        }
    }

    private static void terminar(ServerLevel limbo, boolean muerta) {
        long fin = muerta ? limbo.getGameTime() + ENFRIAMIENTO : 0;
        guardar(limbo, new Estado(false, fin, Optional.empty()));
        ponerBarrotes(limbo, false);
        sinJugadores = 0;
        desaparecida = 0;
    }

    /**
     * Barrotes sobre el hueco por donde llega la escalera: una rejilla a la altura del piso y dos
     * filas encima. Solo se ponen en aire y solo se quitan barrotes.
     */
    private static void ponerBarrotes(ServerLevel limbo, boolean poner) {
        int r = (int) Math.ceil(LimboAtalayaGenerator.RADIO_ESCALERA);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (!LimboAtalayaGenerator.enLlegada(dx, dz)) continue;
                for (int y = LimboAtalayaGenerator.CIMA_Y - 1; y <= LimboAtalayaGenerator.CIMA_Y + 1; y++) {
                    BlockPos pos = new BlockPos(LimboAtalayaGenerator.ISLA_X + dx, y, LimboAtalayaGenerator.ISLA_Z + dz);
                    if (poner && limbo.getBlockState(pos).isAir()) {
                        limbo.setBlockAndUpdate(pos, Blocks.IRON_BARS.defaultBlockState());
                    } else if (!poner && limbo.getBlockState(pos).is(Blocks.IRON_BARS)) {
                        limbo.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    // =========================================================
    // COMANDOS DE PRUEBA
    // =========================================================

    private static ServerLevel limbo(CommandContext<CommandSourceStack> c) {
        return c.getSource().getServer().getLevel(LIMBO);
    }

    private static int comandoIniciar(CommandContext<CommandSourceStack> c, boolean respetarEnfriamiento) {
        ServerLevel limbo = limbo(c);
        if (limbo == null) return 0;
        Estado e = estado(limbo);
        if (e.activa()) {
            c.getSource().sendFailure(Component.translatable("msg.ancestralcraft.pelea_activa"));
            return 0;
        }
        if (limbo.getGameTime() < e.finEnfriamiento()) {
            if (respetarEnfriamiento) {
                c.getSource().sendFailure(Component.translatable("msg.ancestralcraft.enfriamiento"));
                return 0;
            }
            guardar(limbo, Estado.INICIAL);
        }
        if (!iniciar(limbo)) {
            c.getSource().sendFailure(Component.translatable("msg.ancestralcraft.hidra_error"));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable("msg.ancestralcraft.hidra_invocada"), true);
        return Command.SINGLE_SUCCESS;
    }

    /** Retira a la hidra, si la hay, y deja la arena lista para otra pelea. */
    static void cancelar(ServerLevel limbo) {
        estado(limbo).hidra().map(limbo::getEntity).ifPresent(Entity::discard);
        terminar(limbo, false);
    }

    private static int comandoReiniciar(CommandContext<CommandSourceStack> c) {
        ServerLevel limbo = limbo(c);
        if (limbo == null) return 0;
        cancelar(limbo);
        c.getSource().sendSuccess(() -> Component.translatable("msg.ancestralcraft.arena_reiniciada"), true);
        return Command.SINGLE_SUCCESS;
    }
}
