package net.dvmn2.cameramanager.client;

import net.dvmn2.cameramanager.client.api.CameraEffect;
import net.dvmn2.cameramanager.client.api.PlayResult;
import net.dvmn2.cameramanager.client.effect.EffectController;

import java.util.Objects;

/**
 * Entry point for other client mods that want to move the camera. Effects started here go through the same
 * pipeline as effects from servers, so the player's own settings (off switch, intensity, reduce motion) always
 * apply.
 *
 * <p>All methods MUST be called from the client main thread; from another thread wrap the call in
 * {@code MinecraftClient.execute}. Declare the dependency on the {@code cameramanager} mod id in your
 * {@code fabric.mod.json}.
 */
public final class CameraManagerClientApi {

    private CameraManagerClientApi() {
    }

    /** Returns false if the player switched camera effects off with {@code /cameraclient off}. */
    public static boolean isEnabled() {
        return CameraManagerConfig.get().enabled;
    }

    /**
     * Starts a camera effect. An effect with a non-empty {@link CameraEffect#id()} replaces the running effect
     * of the same id.
     *
     * @param effect effect to start
     * @return {@link PlayResult#STARTED} if running, {@link PlayResult#DISABLED} if the player switched effects
     *         off, {@link PlayResult#IGNORED} if the player's settings leave nothing to move
     */
    public static PlayResult play(CameraEffect effect) {
        return EffectController.play(Objects.requireNonNull(effect, "effect"));
    }

    /**
     * Stops the running effects with the given id.
     *
     * @param id effect id, as given to {@link CameraEffect#id()}
     * @return true if at least one effect was stopped
     */
    public static boolean stop(String id) {
        return EffectController.stop(Objects.requireNonNull(id, "id"));
    }

    /** Stops every running effect, including those started by servers. */
    public static void stopAll() {
        EffectController.stopAll();
    }
}
