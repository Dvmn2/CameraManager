package net.dvmn2.cameramanager.client.state;

/**
 * One active camera shake. Client thread only.
 *
 * <p>Invariant: {@code 0 <= ticksLeft <= totalTicks} and {@code totalTicks >= 1}.
 */
public final class ShakeInstance {

    private final float angleDegrees;
    private final float positionBlocks;
    private final int totalTicks;
    private int ticksLeft;

    public ShakeInstance(float angleDegrees, float positionBlocks, int totalTicks) {
        this.angleDegrees = angleDegrees;
        this.positionBlocks = positionBlocks;
        this.totalTicks = Math.max(1, totalTicks);
        this.ticksLeft = this.totalTicks;
    }

    public float angleDegrees() {
        return angleDegrees;
    }

    public float positionBlocks() {
        return positionBlocks;
    }

    /** Advances the shake by one game tick and returns true when it has finished. */
    public boolean tick() {
        if (ticksLeft > 0) {
            ticksLeft--;
        }
        return ticksLeft <= 0;
    }

    /** Returns the fade factor: 1.0 at the start, 0.0 at the end, quadratic. */
    public float fade() {
        float t = (float) ticksLeft / totalTicks;
        return t * t;
    }
}
