package net.dvmn2.cameramanager.client.api;

/** Outcome of starting a camera effect on the client. */
public enum PlayResult {

    /** The effect is running. */
    STARTED,

    /** The player switched camera effects off with {@code /cameraclient off}; nothing was started. */
    DISABLED,

    /** The effect would not move the camera after the player's settings were applied; nothing was started. */
    IGNORED
}
