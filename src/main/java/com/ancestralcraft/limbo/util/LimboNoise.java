package com.ancestralcraft.limbo.util;

import net.minecraft.util.RandomSource;

/**
 * Simplex Noise 2D/3D adaptado para Minecraft.
 */
public final class LimboNoise {

    private static final int[][] GRAD3 = {
            {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
            {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
            {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}
    };

    private final short[] perm = new short[512];
    private final short[] permMod12 = new short[512];

    private static final double F2 = 0.5 * (Math.sqrt(3.0) - 1.0);
    private static final double G2 = (3.0 - Math.sqrt(3.0)) / 6.0;
    private static final double F3 = 1.0 / 3.0;
    private static final double G3 = 1.0 / 6.0;

    public LimboNoise(long seed) {
        java.util.Random random = new java.util.Random(seed);
        short[] p = new short[256];
        for (int i = 0; i < 256; i++) p[i] = (short) i;
        for (int i = 255; i > 0; i--) {
            int j = random.nextInt(i + 1);
            short tmp = p[i];
            p[i] = p[j];
            p[j] = tmp;
        }
        for (int i = 0; i < 512; i++) {
            perm[i] = p[i & 255];
            permMod12[i] = (short) (perm[i] % 12);
        }
    }

    public LimboNoise(RandomSource random) {
        this(random.nextLong());
    }

    private static int fastFloor(double x) {
        int xi = (int) x;
        return x < xi ? xi - 1 : xi;
    }

    public double getNoise2D(double xin, double yin) {
        double n0, n1, n2;
        double s = (xin + yin) * F2;
        int i = fastFloor(xin + s);
        int j = fastFloor(yin + s);
        double t = (i + j) * G2;
        double X0 = i - t, Y0 = j - t;
        double x0 = xin - X0, y0 = yin - Y0;
        int i1, j1;
        if (x0 > y0) { i1 = 1; j1 = 0; } else { i1 = 0; j1 = 1; }
        double x1 = x0 - i1 + G2, y1 = y0 - j1 + G2;
        double x2 = x0 - 1.0 + 2.0 * G2, y2 = y0 - 1.0 + 2.0 * G2;
        int ii = i & 255, jj = j & 255;
        int gi0 = permMod12[ii + perm[jj]];
        int gi1 = permMod12[ii + i1 + perm[jj + j1]];
        int gi2 = permMod12[ii + 1 + perm[jj + 1]];
        double t0 = 0.5 - x0 * x0 - y0 * y0;
        n0 = t0 < 0 ? 0.0 : (t0 *= t0) * t0 * dot(GRAD3[gi0], x0, y0);
        double t1 = 0.5 - x1 * x1 - y1 * y1;
        n1 = t1 < 0 ? 0.0 : (t1 *= t1) * t1 * dot(GRAD3[gi1], x1, y1);
        double t2 = 0.5 - x2 * x2 - y2 * y2;
        n2 = t2 < 0 ? 0.0 : (t2 *= t2) * t2 * dot(GRAD3[gi2], x2, y2);
        return 70.0 * (n0 + n1 + n2);
    }

    public double getNoise3D(double xin, double yin, double zin) {
        double n0, n1, n2, n3;
        double s = (xin + yin + zin) * F3;
        int i = fastFloor(xin + s);
        int j = fastFloor(yin + s);
        int k = fastFloor(zin + s);
        double t = (i + j + k) * G3;
        double X0 = i - t, Y0 = j - t, Z0 = k - t;
        double x0 = xin - X0, y0 = yin - Y0, z0 = zin - Z0;
        int i1, j1, k1, i2, j2, k2;
        if (x0 >= y0) {
            if (y0 >= z0)      { i1=1; j1=0; k1=0; i2=1; j2=1; k2=0; }
            else if (x0 >= z0) { i1=1; j1=0; k1=0; i2=1; j2=0; k2=1; }
            else               { i1=0; j1=0; k1=1; i2=1; j2=0; k2=1; }
        } else {
            if (y0 < z0)       { i1=0; j1=0; k1=1; i2=0; j2=1; k2=1; }
            else if (x0 < z0)  { i1=0; j1=1; k1=0; i2=0; j2=1; k2=1; }
            else               { i1=0; j1=1; k1=0; i2=1; j2=1; k2=0; }
        }
        double x1 = x0 - i1 + G3, y1 = y0 - j1 + G3, z1 = z0 - k1 + G3;
        double x2 = x0 - i2 + 2.0*G3, y2 = y0 - j2 + 2.0*G3, z2 = z0 - k2 + 2.0*G3;
        double x3 = x0 - 1.0 + 3.0*G3, y3 = y0 - 1.0 + 3.0*G3, z3 = z0 - 1.0 + 3.0*G3;
        int ii = i & 255, jj = j & 255, kk = k & 255;
        int gi0 = permMod12[ii + perm[jj + perm[kk]]];
        int gi1 = permMod12[ii + i1 + perm[jj + j1 + perm[kk + k1]]];
        int gi2 = permMod12[ii + i2 + perm[jj + j2 + perm[kk + k2]]];
        int gi3 = permMod12[ii + 1 + perm[jj + 1 + perm[kk + 1]]];
        double t0 = 0.6 - x0*x0 - y0*y0 - z0*z0;
        n0 = t0 < 0 ? 0.0 : (t0 *= t0) * t0 * dot(GRAD3[gi0], x0, y0, z0);
        double t1 = 0.6 - x1*x1 - y1*y1 - z1*z1;
        n1 = t1 < 0 ? 0.0 : (t1 *= t1) * t1 * dot(GRAD3[gi1], x1, y1, z1);
        double t2 = 0.6 - x2*x2 - y2*y2 - z2*z2;
        n2 = t2 < 0 ? 0.0 : (t2 *= t2) * t2 * dot(GRAD3[gi2], x2, y2, z2);
        double t3 = 0.6 - x3*x3 - y3*y3 - z3*z3;
        n3 = t3 < 0 ? 0.0 : (t3 *= t3) * t3 * dot(GRAD3[gi3], x3, y3, z3);
        return 32.0 * (n0 + n1 + n2 + n3);
    }

    public double getFractalNoise2D(
            double x, double y, int octaves,
            double persistence, double lacunarity
    ) {
        double total = 0.0, frequency = 1.0, amplitude = 1.0, max = 0.0;
        for (int i = 0; i < octaves; i++) {
            total += getNoise2D(x * frequency, y * frequency) * amplitude;
            max += amplitude;
            amplitude *= persistence;
            frequency *= lacunarity;
        }
        return total / max;
    }

    private static double dot(int[] g, double x, double y) {
        return g[0] * x + g[1] * y;
    }

    private static double dot(int[] g, double x, double y, double z) {
        return g[0] * x + g[1] * y + g[2] * z;
    }
}