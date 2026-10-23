package net.dvmn2.cameramanager.client.shake;

import net.dvmn2.cameramanager.client.CameraManagerConfig;
import net.dvmn2.cameramanager.client.network.Protocol;
import net.dvmn2.cameramanager.client.network.ShakePayload;
import net.dvmn2.cameramanager.client.network.ShakeStopPayload;
import net.dvmn2.cameramanager.client.state.ShakeInstance;
import net.dvmn2.cameramanager.client.state.ShakeState;
import net.minecraft.util.math.random.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Applies server shake requests under the player's own limits and computes per-frame camera offsets.
 *
 * <p>Client thread only: packets are handed over with {@code client.execute}, ticks come from the client tick
 * event and sampling from the camera mixin. The server only requests an effect; the player's configuration
 * (enabled, intensity, reduce motion) always has the last word.
 */
public final class ShakeController {

    private static final Logger LOGGER = LoggerFactory.getLogger("cameramanager");

    /** Absolute bounds; mirror {@code ShakeParams} of the plugin. */
    private static final float MAX_ANGLE_DEGREES = 180f;
    private static final float MAX_POSITION_BLOCKS = 16f;
    private static final int MIN_DURATION_MILLIS = 50;
    private static final int MAX_DURATION_MILLIS = 600_000;

    /** Upper bound of the rotation swing in reduce-motion mode, degrees. */
    private static final float REDUCED_MAX_ANGLE_DEGREES = 3f;

    private static final int MILLIS_PER_TICK = 50;
    private static final int MAX_ACTIVE_SHAKES = 16;
    private static final float HALF = 0.5f;

    private static final Random RANDOM = Random.create();

    private ShakeController() {
    }

    /** Handles a start packet. */
    public static void onShake(ShakePayload payload) {
        if (payload.protocol() != Protocol.PROTOCOL) {
            return;
        }
        CameraManagerConfig config = CameraManagerConfig.get();
        if (!config.enabled) {
            return;
        }
        float angle = sanitize(payload.angleDegrees(), MAX_ANGLE_DEGREES) * config.intensity;
        float position = sanitize(payload.positionBlocks(), MAX_POSITION_BLOCKS) * config.intensity;
        if (config.reduceMotion) {
            angle = Math.min(angle, REDUCED_MAX_ANGLE_DEGREES);
            position = 0f;
        }
        if (angle <= 0f && position <= 0f) {
            return;
        }
        int millis = Math.clamp(payload.durationMillis(), MIN_DURATION_MILLIS, MAX_DURATION_MILLIS);
        int ticks = (millis + MILLIS_PER_TICK - 1) / MILLIS_PER_TICK;

        List<ShakeInstance> active = ShakeState.active();
        if (active.size() >= MAX_ACTIVE_SHAKES) {
            active.remove(0);
        }
        active.add(new ShakeInstance(angle, position, ticks));
    }

    /** Handles a stop packet. */
    public static void onStop(ShakeStopPayload payload) {
        if (payload.protocol() != Protocol.PROTOCOL) {
            return;
        }
        stopAll();
    }

    /** Stops all active shakes immediately. */
    public static void stopAll() {
        ShakeState.active().clear();
    }

    /** Advances all shakes by one game tick and removes finished ones. */
    public static void tick() {
        List<ShakeInstance> active = ShakeState.active();
        for (int i = active.size() - 1; i >= 0; i--) {
            if (active.get(i).tick()) {
                active.remove(i);
            }
        }
    }

    /**
     * Samples random offsets for the current frame into {@link ShakeState}.
     *
     * @return true if the camera must be shifted by the sampled offsets
     */
    public static boolean sample() {
        List<ShakeInstance> active = ShakeState.active();
        if (ShakeState.isFailed() || active.isEmpty()) {
            return false;
        }
        float yaw = 0f;
        float pitch = 0f;
        float right = 0f;
        float up = 0f;
        for (int i = 0; i < active.size(); i++) {
            ShakeInstance shake = active.get(i);
            float angle = shake.angleDegrees() * shake.fade();
            float position = shake.positionBlocks() * shake.fade();
            yaw += (RANDOM.nextFloat() - HALF) * angle;
            pitch += (RANDOM.nextFloat() - HALF) * angle;
            right += (RANDOM.nextFloat() - HALF) * position;
            up += (RANDOM.nextFloat() - HALF) * position;
        }
        ShakeState.setOffsets(yaw, pitch, right, up);
        return true;
    }

    /** Switches the shake off after a hook failure; logs the cause once. */
    public static void disableAfterFailure(Throwable cause) {
        if (ShakeState.isFailed()) {
            return;
        }
        ShakeState.markFailed();
        stopAll();
        LOGGER.error("Camera shake hook failed; the shake is disabled until the game is restarted.", cause);
    }

    /** NaN becomes zero (no effect); other values are limited to 0..max. */
    private static float sanitize(float value, float max) {
        if (Float.isNaN(value)) {
            return 0f;
        }
        return Math.clamp(value, 0f, max);
    }
}
