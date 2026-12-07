package net.dvmn2.cameramanager.client.api;

/** Waveform of a {@link EffectType#SHAKE}. The constant order is the wire value and MUST NOT be changed. */
public enum NoiseMode {

    /** Smooth coherent noise; its pace is set by the frequency. */
    SMOOTH,

    /** A new random value every frame (jittery); the frequency is ignored. */
    RANDOM
}
