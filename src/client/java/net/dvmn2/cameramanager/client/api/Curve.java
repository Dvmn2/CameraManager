package net.dvmn2.cameramanager.client.api;

/** Easing curve of the attack and release phases. The constant order is the wire value and MUST NOT be changed. */
public enum Curve {

    /** Constant speed. */
    LINEAR,

    /** Gentle start and end (half cosine). */
    SINE,

    /** Quadratic ease in and out. */
    QUAD,

    /** Cubic ease in and out; the most pronounced start and end. */
    CUBIC;

    private static final float HALF = 0.5f;

    /**
     * Maps linear progress to eased progress.
     *
     * @param progress linear progress; values outside 0..1 are clamped
     * @return eased progress, 0..1; 0 maps to 0 and 1 maps to 1
     */
    public float apply(float progress) {
        float t = Math.clamp(progress, 0f, 1f);
        float rest = 1f - t;
        return switch (this) {
            case LINEAR -> t;
            case SINE -> HALF - HALF * (float) Math.cos(Math.PI * t);
            case QUAD -> t < HALF ? 2f * t * t : 1f - 2f * rest * rest;
            case CUBIC -> t < HALF ? 4f * t * t * t : 1f - 4f * rest * rest * rest;
        };
    }
}
