package net.dvmn2.cameramanager.client.effect;

/** Deterministic one-dimensional gradient noise. Stateless. */
public final class Noise {

    private static final int HASH_CELL = 374761393;
    private static final int HASH_SEED = 668265263;
    private static final int HASH_MIX = 1274126177;
    private static final int HASH_SHIFT_A = 13;
    private static final int HASH_SHIFT_B = 16;
    private static final int HASH_MASK = 0xFFFF;
    private static final float HASH_HALF_RANGE = 32767.5f;

    /** One-dimensional Perlin noise spans -0.5..0.5; doubling it fills -1..1. */
    private static final float RANGE_SCALE = 2f;

    private Noise() {
    }

    /**
     * Samples smooth noise: continuous, with a continuous first derivative, and zero at integer positions.
     *
     * @param x    position along the noise line; one unit is one lattice cell
     * @param seed selects an independent noise line
     * @return value in -1..1
     */
    public static float smooth(float x, int seed) {
        int cell = (int) Math.floor(x);
        float frac = x - cell;
        float fade = frac * frac * frac * (frac * (frac * 6f - 15f) + 10f);
        float left = gradient(cell, seed) * frac;
        float right = gradient(cell + 1, seed) * (frac - 1f);
        return Math.clamp((left + (right - left) * fade) * RANGE_SCALE, -1f, 1f);
    }

    /** Returns a pseudo-random gradient in -1..1 for a lattice cell. */
    private static float gradient(int cell, int seed) {
        int hash = cell * HASH_CELL + seed * HASH_SEED;
        hash = (hash ^ (hash >>> HASH_SHIFT_A)) * HASH_MIX;
        hash ^= hash >>> HASH_SHIFT_B;
        return (hash & HASH_MASK) / HASH_HALF_RANGE - 1f;
    }
}
