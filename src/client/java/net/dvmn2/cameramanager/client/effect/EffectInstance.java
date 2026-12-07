package net.dvmn2.cameramanager.client.effect;

import net.dvmn2.cameramanager.client.api.CameraEffect;
import net.dvmn2.cameramanager.client.api.Curve;
import net.dvmn2.cameramanager.client.api.EffectType;
import net.dvmn2.cameramanager.client.api.NoiseMode;
import net.dvmn2.cameramanager.client.api.Space;
import net.dvmn2.cameramanager.client.state.CameraOffsets;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ThreadLocalRandom;

/**
 * One running camera effect: the effect after the player's settings were applied, plus its age. Every frame it
 * adds its contribution to {@link CameraOffsets}. Client thread only.
 */
final class EffectInstance {

    /** Rotation swing limit in reduce-motion mode, degrees. */
    static final float REDUCED_MAX_ANGLE_DEGREES = 3f;

    /** Shake frequency limit in reduce-motion mode, hertz. */
    static final float REDUCED_MAX_FREQUENCY_HZ = 2f;

    private static final int MILLIS_PER_TICK = 50;
    private static final float MILLIS_PER_SECOND = 1000f;
    private static final float HALF = 0.5f;
    private static final int SEED_STRIDE = 7919;

    private final String id;
    private final EffectType type;
    private final Curve curve;
    private final Space space;
    private final NoiseMode noise;
    private final float[] amplitude;
    private final int durationMillis;
    private final int attackMillis;
    private final int releaseMillis;
    private final float frequencyHz;
    private final int seed;

    private int ageTicks;

    private EffectInstance(CameraEffect effect, float[] amplitude, int attackMillis, int releaseMillis,
                           float frequencyHz, NoiseMode noise) {
        this.id = effect.id();
        this.type = effect.type();
        this.curve = effect.curve();
        this.space = effect.space();
        this.noise = noise;
        this.amplitude = amplitude;
        this.durationMillis = effect.durationMillis();
        this.attackMillis = attackMillis;
        this.releaseMillis = releaseMillis;
        this.frequencyHz = frequencyHz;
        this.seed = ThreadLocalRandom.current().nextInt();
    }

    /**
     * Applies the player's settings to the effect.
     *
     * <p>Intensity scales every axis. Reduce motion removes roll and position, limits yaw and pitch to
     * {@link #REDUCED_MAX_ANGLE_DEGREES}, limits the frequency and forces smooth noise.
     *
     * @param effect       requested effect
     * @param intensity    player intensity multiplier, 0..1
     * @param reduceMotion whether the player enabled reduce motion
     * @return the running instance, or null if the settings leave nothing to move
     */
    static @Nullable EffectInstance create(CameraEffect effect, float intensity, boolean reduceMotion) {
        float[] amplitude = {
                effect.yawDegrees() * intensity,
                effect.pitchDegrees() * intensity,
                effect.rollDegrees() * intensity,
                effect.xBlocks() * intensity,
                effect.yBlocks() * intensity,
                effect.zBlocks() * intensity
        };
        float frequency = effect.frequencyHz();
        NoiseMode noise = effect.noise();
        if (reduceMotion) {
            amplitude[CameraOffsets.AXIS_YAW] = Math.clamp(amplitude[CameraOffsets.AXIS_YAW],
                    -REDUCED_MAX_ANGLE_DEGREES, REDUCED_MAX_ANGLE_DEGREES);
            amplitude[CameraOffsets.AXIS_PITCH] = Math.clamp(amplitude[CameraOffsets.AXIS_PITCH],
                    -REDUCED_MAX_ANGLE_DEGREES, REDUCED_MAX_ANGLE_DEGREES);
            amplitude[CameraOffsets.AXIS_ROLL] = 0f;
            amplitude[CameraOffsets.AXIS_X] = 0f;
            amplitude[CameraOffsets.AXIS_Y] = 0f;
            amplitude[CameraOffsets.AXIS_Z] = 0f;
            frequency = Math.min(frequency, REDUCED_MAX_FREQUENCY_HZ);
            noise = NoiseMode.SMOOTH;
        }
        if (!anyNonZero(amplitude)) {
            return null;
        }

        int attack = effect.attackMillis();
        int release = effect.releaseMillis();
        long fade = (long) attack + release;
        if (fade > effect.durationMillis()) {
            float scale = (float) effect.durationMillis() / fade;
            attack = Math.round(attack * scale);
            release = Math.min(Math.round(release * scale), effect.durationMillis() - attack);
        }
        return new EffectInstance(effect, amplitude, attack, release, frequency, noise);
    }

    String id() {
        return id;
    }

    /**
     * Advances the effect by one game tick.
     *
     * @return true if the effect has run its full duration and must be removed
     */
    boolean tick() {
        ageTicks++;
        return (long) ageTicks * MILLIS_PER_TICK >= durationMillis;
    }

    /**
     * Adds this effect's contribution for the current frame.
     *
     * @param tickDelta progress of the current tick, 0..1
     * @param out       the sum of all effects
     */
    void addTo(float tickDelta, CameraOffsets out) {
        float timeMillis = (ageTicks + tickDelta) * MILLIS_PER_TICK;
        float weight = envelope(timeMillis);
        if (weight <= 0f) {
            return;
        }
        float phase = timeMillis / MILLIS_PER_SECOND * frequencyHz;
        for (int axis = 0; axis < CameraOffsets.AXIS_COUNT; axis++) {
            float value = amplitude[axis];
            if (value == 0f) {
                continue;
            }
            if (type == EffectType.SHAKE) {
                value = Math.abs(value) * HALF * wave(axis, phase);
            }
            out.add(axis, space, value * weight);
        }
    }

    /** Returns the strength 0..1 at the given time: rises during attack, holds, falls during release. */
    private float envelope(float timeMillis) {
        if (timeMillis >= durationMillis) {
            return 0f;
        }
        float time = Math.max(timeMillis, 0f);
        if (attackMillis > 0 && time < attackMillis) {
            return curve.apply(time / attackMillis);
        }
        float untilEnd = durationMillis - time;
        if (releaseMillis > 0 && untilEnd < releaseMillis) {
            return curve.apply(untilEnd / releaseMillis);
        }
        return 1f;
    }

    /** Returns a shake waveform sample in -1..1 for the axis; every axis has its own noise line. */
    private float wave(int axis, float phase) {
        if (noise == NoiseMode.RANDOM) {
            return ThreadLocalRandom.current().nextFloat() * 2f - 1f;
        }
        return Noise.smooth(phase, seed + axis * SEED_STRIDE);
    }

    private static boolean anyNonZero(float[] values) {
        for (float value : values) {
            if (value != 0f) {
                return true;
            }
        }
        return false;
    }
}
