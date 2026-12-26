package com.ancestralcraft.limbo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Almas guía: salen del jugador y recorren el camino a pie hacia la salida o, si tiene una tumba, hacia
 * ella. Solo las ve él. Acuden solas al llegar al Limbo y, después, cuando se agacha.
 */
public final class LimboGuia {

    /** Al llegar acuden solas durante este rato. */
    private static final int TICKS_ACOMPANAR = 3600;
    private static final int CADA_SOLA = 140;
    private static final int CADA_AGACHADO = 50;
    private static final int PASOS = 30;
    private static final double VELOCIDAD = 0.55;                      // nodos por tick
    private static final DustParticleOptions ROSA = new DustParticleOptions(0xFF5FC8, 1.4F);
    private static final DustParticleOptions AZUL = new DustParticleOptions(0x6FE8FF, 1.4F);

    /** Lo que se sabe de cada jugador mientras está en el Limbo. */
    private static final class Estado {
        int ticks;
        int agachado;
        int espera = 40;
    }

    private record Alma(ServerPlayer jugador, List<Vec3> camino, boolean tumba, double[] avance) {
    }

    private static final Map<UUID, Estado> ESTADOS = new HashMap<>();
    private static final List<Alma> ALMAS = new ArrayList<>();

    private LimboGuia() {
    }

    static void tick(ServerLevel level) {
        ESTADOS.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            Estado e = ESTADOS.computeIfAbsent(p.getUUID(), id -> new Estado());
            e.ticks++;
            e.espera--;
            e.agachado = p.isShiftKeyDown() && p.onGround() ? e.agachado + 1 : 0;
            if (e.agachado == 10) e.espera = Math.min(e.espera, 0);     // al agacharse acuden enseguida
            if (e.espera <= 0 && (e.agachado >= 10 || e.ticks < TICKS_ACOMPANAR)) {
                e.espera = e.agachado >= 10 ? CADA_AGACHADO : CADA_SOLA;
                llamar(level, p, e);
            }
        }
        mover(level);
    }

    private static void llamar(ServerLevel level, ServerPlayer p, Estado e) {
        BlockPos tumba = LimboTumbas.deJugador(level, p.getUUID());
        int[] ruta = tumba != null ? LimboMapa.rutaHacia(LimboMapa.metaHacia(tumba)).getNow(null) : LimboMapa.rutaSalida();
        List<BlockPos> pasos = LimboMapa.camino(ruta, p.blockPosition(), PASOS);
        List<Vec3> camino = pasos.size() > 1 ? suavizar(pasos) : recta(p, tumba);
        if (camino.isEmpty()) return;
        ALMAS.add(new Alma(p, camino, tumba != null, new double[1]));
        level.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.AMBIENT, 0.5F, 1.3F);
        if (e.agachado >= 10) {
            BlockPos fin = tumba != null ? tumba : new BlockPos(LimboSantuarioGenerator.ABISMO_X, LimboSantuarioGenerator.SUELO_Y, LimboSantuarioGenerator.ABISMO_Z);
            int bloques = (int) Math.round(Math.sqrt(p.blockPosition().distSqr(fin)));
            p.sendOverlayMessage(Component.translatable(tumba != null ? "msg.ancestralcraft.guia_tumba" : "msg.ancestralcraft.guia_salida", bloques));
        }
    }

    /** Sin camino en el mapa (lejos, o en la atalaya): al menos la dirección. */
    private static List<Vec3> recta(ServerPlayer p, @Nullable BlockPos tumba) {
        Vec3 meta = tumba != null ? Vec3.atCenterOf(tumba)
                : new Vec3(LimboSantuarioGenerator.ABISMO_X + 0.5, p.getY(), LimboSantuarioGenerator.ABISMO_Z + 0.5);
        Vec3 desde = p.position();
        Vec3 hacia = meta.subtract(desde);
        double largo = Math.min(14, hacia.length());
        if (largo < 3) return List.of();
        List<Vec3> camino = new ArrayList<>();
        for (int i = 0; i <= largo; i++) camino.add(desde.add(hacia.normalize().scale(i)));
        return camino;
    }

    /** El camino va de bloque en bloque; se redondean las esquinas. */
    private static List<Vec3> suavizar(List<BlockPos> pasos) {
        List<Vec3> camino = new ArrayList<>();
        for (int i = 0; i < pasos.size(); i++) {
            Vec3 suma = Vec3.ZERO;
            int n = 0;
            for (int k = Math.max(0, i - 1); k <= Math.min(pasos.size() - 1, i + 1); k++) {
                suma = suma.add(Vec3.atBottomCenterOf(pasos.get(k)));
                n++;
            }
            camino.add(suma.scale(1.0 / n));
        }
        return camino;
    }

    private static void mover(ServerLevel level) {
        for (Iterator<Alma> it = ALMAS.iterator(); it.hasNext(); ) {
            Alma a = it.next();
            a.avance[0] += VELOCIDAD;
            int i = (int) a.avance[0];
            if (i + 1 >= a.camino.size() || a.jugador.isRemoved() || a.jugador.level() != level) {
                it.remove();
                continue;
            }
            Vec3 p = a.camino.get(i).lerp(a.camino.get(i + 1), a.avance[0] - i);
            double y = p.y + 1.1 + Math.sin(a.avance[0] * 0.6) * 0.2;
            level.sendParticles(a.jugador, a.tumba ? AZUL : ROSA, true, true, p.x, y, p.z, 3, 0.08, 0.08, 0.08, 0.0);
            if (i % 3 == 0) {
                level.sendParticles(a.jugador, ParticleTypes.SOUL, true, true, p.x, y, p.z, 1, 0.05, 0.05, 0.05, 0.01);
            }
        }
    }
}
