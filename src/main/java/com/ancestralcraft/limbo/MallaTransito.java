package com.ancestralcraft.limbo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Malla de tránsito a pie de una caja del mundo: dónde puede estar de pie un jugador y a qué
 * sitios puede llegar caminando, saltando 1 bloque o cayendo. Un punto "sale" si desde él se
 * llega al borde de la caja; si no, está atrapado (en el Limbo no se puede picar ni construir).
 */
final class MallaTransito {

    final int x0;
    final int z0;
    final int lado;
    final int yMin;
    final int alto;
    /** libre[columna][h]: el bloque (x, yMin - 1 + h, z) no tiene colisión. */
    final boolean[][] libre;
    final int[][] porColumna;
    final Map<Long, Integer> indice = new HashMap<>();
    final List<int[]> nodos = new ArrayList<>();
    final boolean[] sale;
    /** Se puede llegar a él desde el borde (caminando o cayendo). Un atrapado inalcanzable es una burbuja sellada. */
    final boolean[] alcanzable;

    MallaTransito(ServerLevel level, int cx, int cz, int radio, int yMin, int yMax) {
        this.lado = radio * 2 + 1;
        this.x0 = cx - radio;
        this.z0 = cz - radio;
        this.yMin = yMin;
        this.alto = yMax - yMin + 3;
        this.libre = new boolean[lado * lado][alto];

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < lado; i++) {
            for (int k = 0; k < lado; k++) {
                boolean[] col = libre[i * lado + k];
                for (int h = 0; h < alto; h++) {
                    pos.set(x0 + i, yMin - 1 + h, z0 + k);
                    col[h] = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
                }
            }
        }

        // Nodos: (columna, altura de los pies) con suelo debajo y dos bloques libres.
        porColumna = new int[lado * lado][];
        for (int c = 0; c < lado * lado; c++) {
            boolean[] col = libre[c];
            List<Integer> ys = new ArrayList<>();
            for (int h = 1; h < alto - 2; h++) {
                if (!col[h - 1] && col[h] && col[h + 1]) {
                    ys.add(h);
                    indice.put(clave(c, h), nodos.size());
                    nodos.add(new int[]{c, h});
                }
            }
            porColumna[c] = ys.stream().mapToInt(Integer::intValue).toArray();
        }

        // Aristas inversas: de cada nodo destino a los nodos que pueden llegar a él.
        int n = nodos.size();
        List<List<Integer>> entrantes = new ArrayList<>(n);
        for (int i = 0; i < n; i++) entrantes.add(new ArrayList<>(2));
        for (int u = 0; u < n; u++) {
            int c = nodos.get(u)[0];
            int h = nodos.get(u)[1];
            for (int nc : vecinas(c)) {
                if (nc < 0) continue;
                for (int h2 : porColumna[nc]) {
                    if (puedePasar(c, h, nc, h2)) entrantes.get(indice.get(clave(nc, h2))).add(u);
                }
            }
        }

        // Desde el borde hacia atrás: quien llega al borde no está atrapado.
        sale = new boolean[n];
        ArrayDeque<Integer> cola = new ArrayDeque<>();
        for (int u = 0; u < n; u++) {
            if (enBorde(nodos.get(u)[0])) {
                sale[u] = true;
                cola.add(u);
            }
        }
        while (!cola.isEmpty()) {
            int v = cola.poll();
            for (int u : entrantes.get(v)) {
                if (!sale[u]) {
                    sale[u] = true;
                    cola.add(u);
                }
            }
        }

        // Desde el borde hacia delante: a qué puntos se puede llegar desde fuera.
        List<List<Integer>> salientes = new ArrayList<>(n);
        for (int i = 0; i < n; i++) salientes.add(new ArrayList<>(2));
        for (int v = 0; v < n; v++) {
            for (int u : entrantes.get(v)) salientes.get(u).add(v);
        }
        alcanzable = new boolean[n];
        for (int u = 0; u < n; u++) {
            if (enBorde(nodos.get(u)[0])) {
                alcanzable[u] = true;
                cola.add(u);
            }
        }
        while (!cola.isEmpty()) {
            int u = cola.poll();
            for (int v : salientes.get(u)) {
                if (!alcanzable[v]) {
                    alcanzable[v] = true;
                    cola.add(v);
                }
            }
        }
    }

    /** Atrapado de verdad: se puede caer ahí desde fuera, pero no salir. */
    boolean trampa(int u) {
        return !sale[u] && alcanzable[u];
    }

    static long clave(int c, int h) {
        return (long) c * 1024 + h;
    }

    /** Las cuatro columnas vecinas (-1 si quedan fuera de la caja). */
    int[] vecinas(int c) {
        int i = c / lado;
        int k = c % lado;
        return new int[]{
                i + 1 < lado ? c + lado : -1,
                i > 0 ? c - lado : -1,
                k + 1 < lado ? c + 1 : -1,
                k > 0 ? c - 1 : -1};
    }

    boolean enBorde(int c) {
        int i = c / lado;
        int k = c % lado;
        return i == 0 || k == 0 || i == lado - 1 || k == lado - 1;
    }

    /** ¿Se puede ir a pie del punto (c, h) al punto vecino (nc, h2), ambos con suelo? */
    boolean puedePasar(int c, int h, int nc, int h2) {
        if (h2 == h + 1) {
            return h + 2 < alto && libre[c][h + 2];               // salto de 1 bloque
        }
        if (h2 > h) {
            return false;
        }
        for (int y = h2; y <= h + 1; y++) {                       // caminar o caer
            if (!libre[nc][y]) return false;
        }
        return true;
    }

    int x(int c) {
        return x0 + c / lado;
    }

    int z(int c) {
        return z0 + c % lado;
    }

    int y(int h) {
        return yMin - 1 + h;
    }

    /** Columna de una posición del mundo, o -1 si está fuera de la caja. */
    int columna(int x, int z) {
        int i = x - x0;
        int k = z - z0;
        return i < 0 || k < 0 || i >= lado || k >= lado ? -1 : i * lado + k;
    }

    /** Nodo en el que está de pie quien tiene los pies en esa posición (busca 1 bloque abajo), o -1. */
    int nodoEn(BlockPos pies) {
        int c = columna(pies.getX(), pies.getZ());
        if (c < 0) return -1;
        for (int dy = 0; dy >= -1; dy--) {
            Integer u = indice.get(clave(c, pies.getY() + dy - yMin + 1));
            if (u != null) return u;
        }
        return -1;
    }
}
