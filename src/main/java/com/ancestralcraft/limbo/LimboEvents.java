package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.entity.ModEntityTypes;
import com.ancestralcraft.entity.custom.CaballeroEspectralEntity;
import com.ancestralcraft.entity.custom.ColosoEntity;
import com.ancestralcraft.entity.custom.FantasmaAmarilloEntity;
import com.ancestralcraft.entity.custom.GargolaEntity;
import com.ancestralcraft.entity.custom.FantasmaBlancoEntity;
import com.ancestralcraft.entity.custom.FantasmaNegroEntity;
import com.ancestralcraft.entity.custom.FantasmaRojoEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

public final class LimboEvents {

    private static final ResourceKey<Level> LIMBO =
            ResourceKey.create(
                    Registries.DIMENSION,
                    AncestralCraft.id("limbo")
            );

    private static final double LIMITE_MIN = -5000.0;
    private static final double LIMITE_MAX = 5000.0;

    private static final int ESPERA_AGUA = 40;
    private static final int INTERVALO_LIMPIEZA = 20;
    private static final int INTERVALO_APARICION = 30;
    private static final int MAX_FANTASMAS_CERCANOS = 8;

    private static int contadorTicks = 0;

    private LimboEvents() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(
                LimboEvents::revisarJugadores
        );

        AncestralCraft.LOGGER.info(
                "Eventos del Limbo registrados."
        );
    }

    private static void revisarJugadores(MinecraftServer server) {
        contadorTicks++;

        for (ServerLevel world : server.getAllLevels()) {
            if (!world.dimension().equals(LIMBO)) {
                continue;
            }

            if (!LimboSantuarioGenerator.prepararSiNecesario(world)) {
                continue;
            }
            // Primero el mapa de las cavernas (y las galerías de la salida); después, el lago y la atalaya.
            if (LimboMapa.preparar(world)) {
                LimboAtalayaGenerator.tick(world);
            }
            LimboGuia.tick(world);
            LimboTumbas.tick(world, contadorTicks);
            if (LimboAtalayaGenerator.terminada(world)) {
                LimboArenaJefe.tick(world);
            }

            // En pacífico los monstruos se borran al aparecer: solo quedarían sus lamentos.
            boolean pacifico = world.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;

            if (!pacifico && contadorTicks % 20 == 0 && LimboAtalayaGenerator.terminada(world)) {
                guardiasAtalaya(world);
            }

            if (contadorTicks % 10 == 0) {
                LimboSalida.emitirLuz(world);
            }

            if (contadorTicks % INTERVALO_LIMPIEZA == 0) {
                eliminarMobsNoPermitidos(world);
            }

            // Se usa una copia porque un jugador puede cambiar de dimensión.
            List<ServerPlayer> jugadores =
                    new ArrayList<>(world.players());

            for (ServerPlayer player : jugadores) {
                if (!player.isAlive()) {
                    continue;
                }

                limitarCoordenadas(player);

                // La salida se revisa antes de aplicar la penalización por agua.
                if (revisarSalida(server, world, player)) {
                    continue;
                }

                revisarAgua(player);

                if (!pacifico && contadorTicks % INTERVALO_APARICION == 0) {
                    intentarAparicionNatural(world, player);
                }

                // Salida garantizada de los pozos sin escape.
                if (contadorTicks % 40 == 0) {
                    LimboRescate.revisar(world, player);
                }
            }
        }
    }

    // =========================================================
    // SALIDA DEL LIMBO
    // =========================================================

    private static boolean revisarSalida(
            MinecraftServer server,
            ServerLevel world,
            ServerPlayer player
    ) {
        double dx = player.getX() - (LimboSantuarioGenerator.ABISMO_X + 0.5);
        double dz = player.getZ() - (LimboSantuarioGenerator.ABISMO_Z + 0.5);
        double radio = LimboSantuarioGenerator.RADIO_ABISMO + 1.5;

        // Solo cuenta dentro del pozo del abismo, no en cualquier caída.
        if (dx * dx + dz * dz > radio * radio
                || player.getY() > LimboSantuarioGenerator.SUELO_Y + 2.0) {
            return false;
        }

        // Evita acumular daño de caída durante el descenso.
        player.resetFallDistance();

        if (player.getY() > LimboSantuarioGenerator.ALTURA_ESCAPE) {
            return false;
        }

        regresarAlOverworld(server, player);
        return true;
    }

    private static void regresarAlOverworld(
            MinecraftServer server,
            ServerPlayer player
    ) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);

        if (overworld == null) {
            return;
        }

        // A su cama si la conserva; si no (o si reaparece en otra dimensión), a un sitio libre junto al punto inicial.
        TeleportTransition destino = player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
        if (destino.missingRespawnBlock() || !destino.newLevel().dimension().equals(Level.OVERWORLD)) {
            destino = TeleportTransition.createDefault(player, TeleportTransition.DO_NOTHING);
        }
        ServerPlayer llegado = player.teleport(destino);
        if (llegado == null) {
            return;
        }
        player = llegado;

        player.resetFallDistance();
        player.setDeltaMovement(0.0, 0.0, 0.0);

        player.sendSystemMessage(
                net.minecraft.network.chat.Component.translatable("msg.ancestralcraft.escapado")
        );

        AncestralCraft.LOGGER.info(
                "Un jugador ha escapado del Limbo."
        );
    }


    // =========================================================
    // LIMPIEZA DE MOBS
    // =========================================================

    private static void eliminarMobsNoPermitidos(
            ServerLevel world
    ) {
        List<Entity> entidades = new ArrayList<>();

        for (Entity entity : world.getAllEntities()) {
            entidades.add(entity);
        }

        for (Entity entity : entidades) {
            if (!(entity instanceof Mob mob)) {
                continue;
            }

            if (!esFantasmaPermitido(mob)) {
                mob.discard();
            }
        }
    }

    private static boolean esFantasmaPermitido(Mob mob) {
        return mob instanceof FantasmaNegroEntity
                || mob instanceof CaballeroEspectralEntity
                || mob instanceof GargolaEntity
                || mob instanceof FantasmaBlancoEntity
                || mob instanceof FantasmaRojoEntity
                || mob instanceof FantasmaAmarilloEntity
                || mob instanceof com.ancestralcraft.entity.hidra.HidraEntity;
    }

    // =========================================================
    // APARICIÓN NATURAL DE FANTASMAS
    // =========================================================

    private static void intentarAparicionNatural(
            ServerLevel world,
            Player player
    ) {
        // Zona segura: arena de llegada, corredor rosa y cámara de la salida.
        // Tampoco aparecen en la arena del jefe mientras dura la pelea.
        if (enZonaSegura(player.getX(), player.getZ())
                || (LimboArenaJefe.peleaActiva(world) && LimboArenaJefe.enArena(player.position()))) {
            return;
        }

        AABB zona = player.getBoundingBox()
                .inflate(48.0, 24.0, 48.0);

        int fantasmas = world.getEntitiesOfClass(
                Mob.class,
                zona,
                LimboEvents::esFantasmaPermitido
        ).size();

        if (fantasmas >= MAX_FANTASMAS_CERCANOS) {
            return;
        }

        if (world.getRandom().nextInt(4) != 0) {
            return;
        }

        boolean enFortaleza = enCavernaFortaleza(player.getX(), player.getZ());
        EntityType<? extends Mob> tipo = elegirTipo(world, enFortaleza, player.blockPosition());

        // A veces aparecen en grupo (2 o 3 del mismo tipo), sin pasar del límite.
        int grupo = world.getRandom().nextInt(5) == 0 ? 2 + world.getRandom().nextInt(2) : 1;
        grupo = Math.min(grupo, MAX_FANTASMAS_CERCANOS - fantasmas);

        BlockPos centro = null;
        for (int i = 0; i < grupo; i++) {
            BlockPos aparecio = generarFantasma(world, player, tipo, centro);
            if (aparecio != null && centro == null) {
                centro = aparecio;
            }
        }
    }

    private static final ResourceKey<net.minecraft.world.level.biome.Biome> VALLE_ALMAS =
            ResourceKey.create(Registries.BIOME, AncestralCraft.id("limbo_almas"));
    private static final ResourceKey<net.minecraft.world.level.biome.Biome> OSARIO =
            ResourceKey.create(Registries.BIOME, AncestralCraft.id("limbo_osario"));

    /**
     * Cada zona atrae un color: negros en la ceniza, blancos en el valle de las almas, amarillos en el osario
     * y rojos en la fortaleza. Así se puede ir a buscar la esencia que falta.
     */
    private static EntityType<? extends Mob> elegirTipo(ServerLevel world, boolean enFortaleza, BlockPos donde) {
        int r = world.getRandom().nextInt(100);
        if (!enFortaleza && world.getBiome(donde).is(VALLE_ALMAS)) {
            if (r < 20) return ModEntityTypes.FANTASMA_NEGRO;
            if (r < 70) return ModEntityTypes.FANTASMA_BLANCO;
            if (r < 88) return ModEntityTypes.FANTASMA_ROJO;
            return ModEntityTypes.FANTASMA_AMARILLO;
        }
        if (!enFortaleza && world.getBiome(donde).is(OSARIO)) {
            if (r < 25) return ModEntityTypes.FANTASMA_NEGRO;
            if (r < 45) return ModEntityTypes.FANTASMA_BLANCO;
            if (r < 65) return ModEntityTypes.FANTASMA_ROJO;
            return ModEntityTypes.FANTASMA_AMARILLO;
        }
        if (enFortaleza) {
            if (r < 25) return ModEntityTypes.FANTASMA_NEGRO;
            if (r < 45) return ModEntityTypes.FANTASMA_BLANCO;
            if (r < 75) return ModEntityTypes.FANTASMA_ROJO;
            return ModEntityTypes.FANTASMA_AMARILLO;
        }
        if (r < 45) return ModEntityTypes.FANTASMA_NEGRO;
        if (r < 72) return ModEntityTypes.FANTASMA_BLANCO;
        if (r < 90) return ModEntityTypes.FANTASMA_ROJO;
        return ModEntityTypes.FANTASMA_AMARILLO;
    }

    /**
     * Mantiene la guardia de la atalaya: 2 caballeros en el descansillo más cercano al jugador
     * (o en la plaza de la puerta si está fuera) y repone gárgolas dormidas en los posaderos vacíos.
     */
    private static void guardiasAtalaya(ServerLevel world) {
        int ix = LimboAtalayaGenerator.ISLA_X;
        int iz = LimboAtalayaGenerator.ISLA_Z;
        AABB zona = new AABB(ix - 48, LimboAtalayaGenerator.BASE_ATALAYA_Y - 10, iz - 48,
                ix + 48, LimboAtalayaGenerator.CIMA_Y + 10, iz + 48);
        // Cada vez empieza por un jugador distinto: si el grupo se reparte por la torre, todos encuentran guardias.
        List<ServerPlayer> jugadores = new ArrayList<>(world.players());
        if (!jugadores.isEmpty()) java.util.Collections.rotate(jugadores, contadorTicks / 20);
        for (ServerPlayer player : jugadores) {
            if (!zona.contains(player.position()) || player.isSpectator()) continue;
            if (LimboArenaJefe.peleaActiva(world) && LimboArenaJefe.enArena(player.position())) continue;

            int caballeros = world.getEntitiesOfClass(CaballeroEspectralEntity.class, zona, LimboEvents::esCaballero).size();
            if (caballeros < 10) {
                double y = player.getY() - LimboAtalayaGenerator.BASE_ATALAYA_Y;
                double dx = player.getX() - ix;
                double dz = player.getZ() - iz;
                boolean dentro = dx * dx + dz * dz < LimboAtalayaGenerator.RADIO_ATALAYA * LimboAtalayaGenerator.RADIO_ATALAYA && y > -2;
                int n = -1;
                BlockPos centro;
                if (dentro) {
                    n = Math.max(0, Math.min(LimboAtalayaGenerator.VUELTAS - 1,
                            (int) Math.round(y / LimboAtalayaGenerator.SUBIDA_POR_VUELTA)));
                    centro = new BlockPos(ix, LimboAtalayaGenerator.BASE_ATALAYA_Y + n * LimboAtalayaGenerator.SUBIDA_POR_VUELTA, iz);
                } else {
                    centro = new BlockPos(ix, LimboAtalayaGenerator.BASE_ATALAYA_Y, iz - LimboAtalayaGenerator.RADIO_ATALAYA - 7);
                }
                AABB rellano = new AABB(centro).inflate(LimboAtalayaGenerator.RADIO_ATALAYA, 4, LimboAtalayaGenerator.RADIO_ATALAYA).move(0, 2, 0);
                if (world.getEntitiesOfClass(CaballeroEspectralEntity.class, rellano, LimboEvents::esCaballero).size() < 2) {
                    for (int intento = 0; intento < 6; intento++) {
                        BlockPos p = n >= 0 ? LimboAtalayaGenerator.puntoEnDescansillo(world.getRandom(), n)
                                : LimboAtalayaGenerator.puntoEnPlaza(world.getRandom());
                        if (p.distSqr(player.blockPosition()) > 36 && LimboAtalayaGenerator.generarCaballero(world, p)) break;
                    }
                }
                // Un coloso por descansillo (y en la plaza), hasta 4 en toda la atalaya.
                if (world.getEntitiesOfClass(ColosoEntity.class, zona).size() < 4
                        && world.getEntitiesOfClass(ColosoEntity.class, rellano).isEmpty()) {
                    for (int intento = 0; intento < 6; intento++) {
                        BlockPos p = n >= 0 ? LimboAtalayaGenerator.puntoEnDescansillo(world.getRandom(), n)
                                : LimboAtalayaGenerator.puntoEnPlaza(world.getRandom());
                        if (p.distSqr(player.blockPosition()) > 64 && LimboAtalayaGenerator.generarColoso(world, p)) break;
                    }
                }
            }

            // Gárgolas dormidas en los posaderos libres, hasta 14 (las primeras aparecen todas juntas).
            if (contadorTicks % 200 == 0) {
                List<BlockPos> posaderos = new ArrayList<>(LimboAtalayaGenerator.posaderos());
                java.util.Collections.shuffle(posaderos, new java.util.Random(world.getRandom().nextLong()));
                int gargolas = world.getEntitiesOfClass(GargolaEntity.class, zona.inflate(20)).size();
                for (BlockPos p : posaderos) {
                    if (gargolas >= 14) break;
                    if (world.hasChunkAt(p)
                            && world.getEntitiesOfClass(Mob.class, new AABB(p).inflate(2)).isEmpty()
                            && p.distSqr(player.blockPosition()) > 12 * 12) {
                        LimboAtalayaGenerator.generarGargola(world, p);
                        gargolas++;
                    }
                }
            }
            return;                                                   // con un jugador por tick basta
        }
    }

    private static boolean esCaballero(CaballeroEspectralEntity c) {
        return !(c instanceof ColosoEntity);
    }

    private static boolean enZonaSegura(double x, double z) {
        double dx = x - LimboSantuarioGenerator.ABISMO_X;
        return Math.abs(dx) < 34 && z > -40 && z < LimboSantuarioGenerator.ABISMO_Z + 28;
    }

    private static boolean enCavernaFortaleza(double x, double z) {
        double dx = x - LimboSantuarioGenerator.FORTALEZA_X;
        double dz = z - LimboSantuarioGenerator.FORTALEZA_Z;
        return dx * dx + dz * dz < 135.0 * 135.0;
    }

    /**
     * Busca un hueco con suelo cerca del jugador (o junto a {@code cerca}, para los grupos)
     * y hace aparecer al fantasma con una nube de almas. Devuelve dónde apareció.
     */
    private static <T extends Mob> BlockPos generarFantasma(
            ServerLevel world,
            Player player,
            EntityType<T> tipo,
            BlockPos cerca
    ) {
        for (int intento = 0; intento < 12; intento++) {
            int x;
            int z;
            int baseY;
            if (cerca != null) {
                x = cerca.getX() + world.getRandom().nextInt(7) - 3;
                z = cerca.getZ() + world.getRandom().nextInt(7) - 3;
                baseY = cerca.getY();
            } else {
                int dx = 14 + world.getRandom().nextInt(23);
                int dz = 14 + world.getRandom().nextInt(23);
                if (world.getRandom().nextBoolean()) dx = -dx;
                if (world.getRandom().nextBoolean()) dz = -dz;
                x = (int) Math.floor(player.getX()) + dx;
                z = (int) Math.floor(player.getZ()) + dz;
                baseY = (int) Math.floor(player.getY());
            }

            if (enZonaSegura(x, z)) {
                continue;
            }

            for (int dy = -6; dy <= 6; dy++) {
                BlockPos pos = new BlockPos(x, baseY + dy, z);

                if (!world.hasChunkAt(pos)) {
                    continue;
                }

                if (!world.getBlockState(pos).isAir()
                        || !world.getBlockState(pos.above()).isAir()
                        || !world.getBlockState(pos.above(2)).isAir()
                        || world.getBlockState(pos.below()).isAir()
                        || !world.getFluidState(pos.below()).isEmpty()) {
                    continue;
                }

                T fantasma = tipo.create(world, EntitySpawnReason.NATURAL);
                if (fantasma == null) {
                    return null;
                }

                fantasma.setPos(x + 0.5, pos.getY(), z + 0.5);
                fantasma.setYRot(world.getRandom().nextFloat() * 360.0F);

                if (world.noCollision(fantasma) && world.addFreshEntity(fantasma)) {
                    efectoAparicion(world, x + 0.5, pos.getY(), z + 0.5);
                    return pos;
                }

                fantasma.discard();
            }
        }
        return null;
    }

    /** El fantasma se materializa: remolino de almas, humo y un lamento. */
    private static void efectoAparicion(ServerLevel world, double x, double y, double z) {
        world.sendParticles(ParticleTypes.SCULK_SOUL, x, y + 1.0, z, 18, 0.35, 0.9, 0.35, 0.03);
        world.sendParticles(ParticleTypes.SOUL, x, y + 0.2, z, 14, 0.5, 0.1, 0.5, 0.02);
        world.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.6, z, 10, 0.4, 0.5, 0.4, 0.01);
        world.playSound(null, x, y, z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.2F,
                0.6F + world.getRandom().nextFloat() * 0.3F);
    }

    // =========================================================
    // PENALIZACIÓN POR AGUA
    // =========================================================

    private static void revisarAgua(Player player) {
        int espera = player.getAttachedOrElse(
                LimboHealthData.ESPERA_AGUA,
                0
        );

        if (espera > 0) {
            player.setAttached(
                    LimboHealthData.ESPERA_AGUA,
                    espera - 1
            );
        }

        if (player.isInWater() && espera <= 0) {
            aplicarPenalizacion(player);

            player.setAttached(
                    LimboHealthData.ESPERA_AGUA,
                    ESPERA_AGUA
            );
        }
    }

    // =========================================================
    // LÍMITES DE LA DIMENSIÓN
    // =========================================================

    private static void limitarCoordenadas(Player player) {
        double x = player.getX();
        double z = player.getZ();

        double nuevaX = Math.max(
                LIMITE_MIN,
                Math.min(LIMITE_MAX, x)
        );

        double nuevaZ = Math.max(
                LIMITE_MIN,
                Math.min(LIMITE_MAX, z)
        );

        if (x != nuevaX || z != nuevaZ) {
            // teleportTo avisa al cliente; con setPos el jugador se desincronizaba en el borde.
            player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
            player.teleportTo(nuevaX, player.getY(), nuevaZ);
        }
    }

    public static void aplicarPenalizacion(Player player) {
        if (player == null || !player.isAlive()) {
            return;
        }

        LimboHealthData.perderCorazon(player);
    }
}