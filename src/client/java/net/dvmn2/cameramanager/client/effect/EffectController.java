package net.dvmn2.cameramanager.client.effect;

import net.dvmn2.cameramanager.client.CameraManagerConfig;
import net.dvmn2.cameramanager.client.api.CameraEffect;
import net.dvmn2.cameramanager.client.api.PlayResult;
import net.dvmn2.cameramanager.client.network.EffectPayload;
import net.dvmn2.cameramanager.client.network.Protocol;
import net.dvmn2.cameramanager.client.network.StopPayload;
import net.dvmn2.cameramanager.client.state.CameraOffsets;
import net.dvmn2.cameramanager.client.state.CameraState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns the list of running camera effects: starts them from the network or the API, advances them every tick and
 * samples their sum for the camera mixin. Client thread only.
 */
public final class EffectController {

    private static final Logger LOGGER = LoggerFactory.getLogger("cameramanager");

    /** Upper bound of simultaneously running effects; the oldest is dropped beyond it. */
    private static final int MAX_ACTIVE_EFFECTS = 16;

    private static final List<EffectInstance> ACTIVE = new ArrayList<>();

    private EffectController() {
    }

    /**
     * Starts an effect with the player's settings applied. An effect with a non-empty id replaces the running
     * effect of the same id.
     */
    public static PlayResult play(CameraEffect effect) {
        CameraManagerConfig config = CameraManagerConfig.get();
        if (!config.enabled) {
            return PlayResult.DISABLED;
        }
        EffectInstance instance = EffectInstance.create(effect, config.intensity, config.reduceMotion);
        if (instance == null) {
            return PlayResult.IGNORED;
        }
        if (!instance.id().isEmpty()) {
            stop(instance.id());
        }
        if (ACTIVE.size() >= MAX_ACTIVE_EFFECTS) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(instance);
        return PlayResult.STARTED;
    }

    /**
     * Stops the running effects with the given id.
     *
     * @return true if at least one effect was stopped
     */
    public static boolean stop(String id) {
        return ACTIVE.removeIf(instance -> instance.id().equals(id));
    }

    /** Stops every running effect. */
    public static void stopAll() {
        ACTIVE.clear();
    }

    /** Advances every effect by one tick and removes the finished ones. */
    public static void tick() {
        ACTIVE.removeIf(EffectInstance::tick);
    }

    /**
     * Sums all running effects into {@link CameraState#offsets()} for the current frame.
     *
     * @param tickDelta progress of the current tick, 0..1
     * @return true if the camera must be moved this frame
     */
    public static boolean sample(float tickDelta) {
        if (CameraState.isFailed() || ACTIVE.isEmpty()) {
            return false;
        }
        CameraOffsets offsets = CameraState.offsets();
        offsets.reset();
        for (int i = 0; i < ACTIVE.size(); i++) {
            ACTIVE.get(i).addTo(tickDelta, offsets);
        }
        return true;
    }

    /** Handles a start packet from the server; packets of another protocol version or malformed ones are dropped. */
    public static void onEffect(EffectPayload payload) {
        if (payload.protocol() != Protocol.PROTOCOL) {
            return;
        }
        CameraEffect effect = payload.toEffect();
        if (effect != null) {
            play(effect);
        }
    }

    /** Handles a stop packet from the server; an empty id stops every effect. */
    public static void onStop(StopPayload payload) {
        if (payload.protocol() != Protocol.PROTOCOL) {
            return;
        }
        if (payload.id().isEmpty()) {
            stopAll();
        } else {
            stop(payload.id());
        }
    }

    /** Switches the effects off after a hook failure; logs the cause once. */
    public static void disableAfterFailure(Throwable cause) {
        if (CameraState.isFailed()) {
            return;
        }
        CameraState.markFailed();
        stopAll();
        LOGGER.error("Camera hook failed; camera effects are disabled until the game is restarted.", cause);
    }
}
