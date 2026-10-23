package net.dvmn2.cameramanager.client.state;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared client state of the camera shake: active shakes, the offsets sampled for the current frame, and the
 * failure flag. Mutated and read only on the client thread; cleared on disconnect.
 */
public final class ShakeState {

    private static final List<ShakeInstance> ACTIVE = new ArrayList<>();

    private static float yawOffset;
    private static float pitchOffset;
    private static float rightOffset;
    private static float upOffset;
    private static boolean failed;

    private ShakeState() {
    }

    /** Returns the live list of active shakes; callers mutate it directly on the client thread. */
    public static List<ShakeInstance> active() {
        return ACTIVE;
    }

    public static void setOffsets(float yaw, float pitch, float right, float up) {
        yawOffset = yaw;
        pitchOffset = pitch;
        rightOffset = right;
        upOffset = up;
    }

    /** Camera yaw offset sampled for the current frame, degrees. */
    public static float yawOffset() {
        return yawOffset;
    }

    /** Camera pitch offset sampled for the current frame, degrees. */
    public static float pitchOffset() {
        return pitchOffset;
    }

    /** Camera offset along the camera's right axis sampled for the current frame, blocks. */
    public static float rightOffset() {
        return rightOffset;
    }

    /** Camera offset along the camera's up axis sampled for the current frame, blocks. */
    public static float upOffset() {
        return upOffset;
    }

    /** Returns true if the render hook failed and the shake is switched off until restart. */
    public static boolean isFailed() {
        return failed;
    }

    public static void markFailed() {
        failed = true;
    }
}
