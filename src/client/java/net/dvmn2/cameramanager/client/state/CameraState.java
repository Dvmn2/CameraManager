package net.dvmn2.cameramanager.client.state;

/**
 * Shared per-frame camera state: the offsets sampled for the current frame and the failure flag of the render
 * hook. Written by the effect controller and read by the camera mixin; client thread only.
 */
public final class CameraState {

    private static final CameraOffsets OFFSETS = new CameraOffsets();

    private static boolean failed;

    private CameraState() {
    }

    /** Returns the shared offsets of the current frame. */
    public static CameraOffsets offsets() {
        return OFFSETS;
    }

    /** Returns true if the render hook failed and effects are disabled until restart. */
    public static boolean isFailed() {
        return failed;
    }

    /** Marks the render hook as failed. */
    public static void markFailed() {
        failed = true;
    }
}
