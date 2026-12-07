package net.dvmn2.cameramanager.client.state;

import net.dvmn2.cameramanager.client.api.Space;

/**
 * Sum of all active effects for one frame: rotation offsets, position offsets per space and, after
 * {@link #resolve}, the total position shift in world coordinates. One shared instance, reused every frame so the
 * render path allocates nothing. Client thread only.
 */
public final class CameraOffsets {

    /** Axis indices accepted by {@link #add}. */
    public static final int AXIS_YAW = 0;
    public static final int AXIS_PITCH = 1;
    public static final int AXIS_ROLL = 2;
    public static final int AXIS_X = 3;
    public static final int AXIS_Y = 4;
    public static final int AXIS_Z = 5;
    public static final int AXIS_COUNT = 6;

    private float yaw;
    private float pitch;
    private float roll;
    private float right;
    private float up;
    private float forward;
    private float worldX;
    private float worldY;
    private float worldZ;
    private double deltaX;
    private double deltaY;
    private double deltaZ;

    /** Sets every offset to zero. */
    public void reset() {
        yaw = 0f;
        pitch = 0f;
        roll = 0f;
        right = 0f;
        up = 0f;
        forward = 0f;
        worldX = 0f;
        worldY = 0f;
        worldZ = 0f;
        deltaX = 0d;
        deltaY = 0d;
        deltaZ = 0d;
    }

    /**
     * Adds a value to one axis. Position axes go to the camera or the world sum depending on {@code space}.
     *
     * @param axis  one of the {@code AXIS_*} constants
     * @param space coordinate space of the position axes; ignored for rotation axes
     * @param value degrees for rotation axes, blocks for position axes
     */
    public void add(int axis, Space space, float value) {
        boolean camera = space == Space.CAMERA;
        switch (axis) {
            case AXIS_YAW -> yaw += value;
            case AXIS_PITCH -> pitch += value;
            case AXIS_ROLL -> roll += value;
            case AXIS_X -> {
                if (camera) {
                    right += value;
                } else {
                    worldX += value;
                }
            }
            case AXIS_Y -> {
                if (camera) {
                    up += value;
                } else {
                    worldY += value;
                }
            }
            case AXIS_Z -> {
                if (camera) {
                    forward += value;
                } else {
                    worldZ += value;
                }
            }
            default -> throw new IllegalArgumentException("Unknown axis: " + axis);
        }
    }

    /**
     * Computes the total position shift in world coordinates for a camera looking along the given direction.
     * The camera basis uses Minecraft's convention: yaw 0 faces +Z, positive yaw turns toward -X, positive pitch
     * looks down.
     *
     * @param yawDegrees   camera yaw, degrees
     * @param pitchDegrees camera pitch, degrees
     */
    public void resolve(float yawDegrees, float pitchDegrees) {
        double yawRadians = Math.toRadians(yawDegrees);
        double pitchRadians = Math.toRadians(pitchDegrees);
        double sinYaw = Math.sin(yawRadians);
        double cosYaw = Math.cos(yawRadians);
        double sinPitch = Math.sin(pitchRadians);
        double cosPitch = Math.cos(pitchRadians);
        deltaX = worldX - right * cosYaw - up * sinYaw * sinPitch - forward * sinYaw * cosPitch;
        deltaY = worldY + up * cosPitch - forward * sinPitch;
        deltaZ = worldZ - right * sinYaw + up * cosYaw * sinPitch + forward * cosYaw * cosPitch;
    }

    /** Returns the summed yaw offset, degrees. */
    public float yaw() {
        return yaw;
    }

    /** Returns the summed pitch offset, degrees. */
    public float pitch() {
        return pitch;
    }

    /** Returns the summed roll offset, degrees. */
    public float roll() {
        return roll;
    }

    /** Returns the world X shift computed by {@link #resolve}, blocks. */
    public double deltaX() {
        return deltaX;
    }

    /** Returns the world Y shift computed by {@link #resolve}, blocks. */
    public double deltaY() {
        return deltaY;
    }

    /** Returns the world Z shift computed by {@link #resolve}, blocks. */
    public double deltaZ() {
        return deltaZ;
    }
}
