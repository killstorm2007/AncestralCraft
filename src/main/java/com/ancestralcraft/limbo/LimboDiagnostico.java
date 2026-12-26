package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import net.minecraft.commands.arguments.IntegerArgument;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Comandos de diagnóstico del terreno del Limbo (solo operadores):
 * <ul>
 *   <li>{@code /ancestralcraft limbo trampas <radio>}: cuenta los puntos de pie desde los que no
 *   se puede salir de la zona a pie y escribe en el registro un mapa de la trampa mayor.</li>
 *   <li>{@code /ancestralcraft limbo rescatar}: talla la rampa de escape desde la posición dada.</li>
 * </ul>
 */
public final class LimboDiagnostico {

    private static final int Y_MIN = 8;
    private static final int Y_MAX = 176;

    private LimboDiagnostico() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, contexto, seleccion) -> dispatcher.register(
                Commands.literal("ancestralcraft")
                        .requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("limbo")
                                .then(Commands.literal("trampas")
                                        .then(Commands.argument("radio", IntegerArgument.integer(16, 256))
                                                .executes(LimboDiagnostico::comandoTrampas)))
                                .then(Commands.literal("rescatar")
                                        .executes(LimboDiagnostico::comandoRescatar)))));
    }

    private static int comandoRescatar(CommandContext<CommandSourceStack> c) {
        boolean tallo = LimboRescate.asegurarSalida(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
        c.getSource().sendSuccess(() -> Component.translatable(tallo ? "msg.ancestralcraft.rampa_tallada" : "msg.ancestralcraft.rampa_nada"), false);
        return tallo ? 1 : 0;
    }

    private static int comandoTrampas(CommandContext<CommandSourceStack> c) {
        ServerLevel level = c.getSource().getLevel();
        BlockPos centro = BlockPos.containing(c.getSource().getPosition());
        int radio = IntegerArgument.getInteger(c, "radio");
        for (int x = (centro.getX() - radio) >> 4; x <= (centro.getX() + radio) >> 4; x++) {
            for (int z = (centro.getZ() - radio) >> 4; z <= (centro.getZ() + radio) >> 4; z++) {
                level.getChunk(x, z);
            }
        }
        MallaTransito m = new MallaTransito(level, centro.getX(), centro.getZ(), radio, Y_MIN, Y_MAX);

        // Agrupa los atrapados por cercanía (celdas de 8×8) para dar coordenadas legibles.
        Map<Long, int[]> grupos = new HashMap<>();
        int atrapados = 0;
        int burbujas = 0;
        for (int u = 0; u < m.nodos.size(); u++) {
            if (m.sale[u]) continue;
            if (!m.alcanzable[u]) {
                burbujas++;
                continue;
            }
            atrapados++;
            int col = m.nodos.get(u)[0];
            int x = m.x(col);
            int z = m.z(col);
            int y = m.y(m.nodos.get(u)[1]);
            long clave = ((long) (x >> 3) << 32) ^ ((z >> 3) & 0xffffffffL);
            grupos.computeIfAbsent(clave, q -> new int[]{x, y, z, 0})[3]++;
        }
        List<int[]> zonas = new ArrayList<>(grupos.values());
        zonas.sort((a, b) -> b[3] - a[3]);
        if (!zonas.isEmpty()) {
            AncestralCraft.LOGGER.info(mapa(m, zonas.get(0)));
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Puntos de pie: ").append(m.nodos.size()).append(", atrapados: ").append(atrapados)
                .append(", zonas: ").append(zonas.size()).append(", burbujas selladas: ").append(burbujas);
        for (int i = 0; i < Math.min(8, zonas.size()); i++) {
            int[] z = zonas.get(i);
            sb.append(" | ").append(z[0]).append(' ').append(z[1]).append(' ').append(z[2]).append(" (").append(z[3]).append(')');
        }
        c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        return atrapados;
    }

    /**
     * Mapa alrededor de una trampa: altura del suelo relativa (0-9 arriba, a-i abajo),
     * '*' = punto atrapado, '+' = burbuja sellada, '#' = sin suelo a menos de 10 bloques (muro o roca).
     */
    private static String mapa(MallaTransito m, int[] zona) {
        StringBuilder mapa = new StringBuilder("Mapa de trampa en " + zona[0] + " " + zona[1] + " " + zona[2] + "\n");
        for (int dz = -14; dz <= 14; dz++) {
            for (int dx = -14; dx <= 14; dx++) {
                int c = m.columna(zona[0] + dx, zona[2] + dz);
                char ch = ' ';
                if (c >= 0) {
                    int mejor = Integer.MAX_VALUE;
                    for (int h : m.porColumna[c]) {
                        int rel = m.y(h) - zona[1];
                        if (Math.abs(rel) < Math.abs(mejor)) mejor = rel;
                    }
                    if (mejor == Integer.MAX_VALUE || Math.abs(mejor) > 9) {
                        ch = '#';
                    } else {
                        Integer u = m.indice.get(MallaTransito.clave(c, zona[1] + mejor - m.yMin + 1));
                        ch = u != null && m.trampa(u) ? '*' : u != null && !m.sale[u] ? '+' : mejor >= 0 ? (char) ('0' + mejor) : (char) ('a' - 1 - mejor);
                    }
                }
                mapa.append(ch);
            }
            mapa.append('\n');
        }
        return mapa.toString();
    }
}
