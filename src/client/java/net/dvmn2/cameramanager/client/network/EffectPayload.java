package net.dvmn2.cameramanager.client.network;

import net.dvmn2.cameramanager.client.api.CameraEffect;
import net.dvmn2.cameramanager.client.api.Curve;
import net.dvmn2.cameramanager.client.api.EffectType;
import net.dvmn2.cameramanager.client.api.NoiseMode;
import net.dvmn2.cameramanager.client.api.Space;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * S2C {@code dvmn2:cm_effect}: start a camera effect.
 * <pre>
 * VarInt  protocol
 * String  id          up to 64 characters, empty = anonymous
 * VarInt  type        EffectType ordinal
 * VarInt  duration    milliseconds
 * VarInt  attack      milliseconds
 * VarInt  release     milliseconds
 * VarInt  curve       Curve ordinal
 * VarInt  space       Space ordinal
 * VarInt  noise       NoiseMode ordinal
 * Float   yaw         degrees
 * Float   pitch       degrees
 * Float   roll        degrees
 * Float   x           blocks
 * Float   y           blocks
 * Float   z           blocks
 * Float   frequency   hertz
 * </pre>
 * A packet with another protocol version, or one that cannot be parsed, is drained and delivered with
 * {@code protocol == 0}, so receivers ignore it instead of the connection failing. Enum ordinals and values are
 * validated by {@link #toEffect()}.
 */
public record EffectPayload(
        int protocol,
        String id,
        int type,
        int durationMillis,
        int attackMillis,
        int releaseMillis,
        int curve,
        int space,
        int noise,
        float yawDegrees,
        float pitchDegrees,
        float rollDegrees,
        float xBlocks,
        float yBlocks,
        float zBlocks,
        float frequencyHz) implements CustomPayload {

    public static final CustomPayload.Id<EffectPayload> ID =
            new CustomPayload.Id<>(Identifier.of("dvmn2", "cm_effect"));

    public static final PacketCodec<PacketByteBuf, EffectPayload> CODEC = PacketCodec.of(
            (payload, buf) -> {
                buf.writeVarInt(payload.protocol());
                buf.writeString(payload.id());
                buf.writeVarInt(payload.type());
                buf.writeVarInt(payload.durationMillis());
                buf.writeVarInt(payload.attackMillis());
                buf.writeVarInt(payload.releaseMillis());
                buf.writeVarInt(payload.curve());
                buf.writeVarInt(payload.space());
                buf.writeVarInt(payload.noise());
                buf.writeFloat(payload.yawDegrees());
                buf.writeFloat(payload.pitchDegrees());
                buf.writeFloat(payload.rollDegrees());
                buf.writeFloat(payload.xBlocks());
                buf.writeFloat(payload.yBlocks());
                buf.writeFloat(payload.zBlocks());
                buf.writeFloat(payload.frequencyHz());
            },
            EffectPayload::read);

    private static final EffectPayload IGNORED =
            new EffectPayload(0, "", 0, 0, 0, 0, 0, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0f);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    /**
     * Converts the packet to an effect.
     *
     * @return the effect, or null if an enum ordinal is unknown or the id is invalid
     */
    public @Nullable CameraEffect toEffect() {
        EffectType[] types = EffectType.values();
        Curve[] curves = Curve.values();
        Space[] spaces = Space.values();
        NoiseMode[] noises = NoiseMode.values();
        if (type < 0 || type >= types.length || curve < 0 || curve >= curves.length
                || space < 0 || space >= spaces.length || noise < 0 || noise >= noises.length) {
            return null;
        }
        try {
            return new CameraEffect(id, types[type], durationMillis, attackMillis, releaseMillis,
                    curves[curve], spaces[space], yawDegrees, pitchDegrees, rollDegrees,
                    xBlocks, yBlocks, zBlocks, frequencyHz, noises[noise]);
        } catch (IllegalArgumentException ex) {
            // Boundary for foreign data: an invalid id must not fail the client.
            return null;
        }
    }

    private static EffectPayload read(PacketByteBuf buf) {
        try {
            int protocol = buf.readVarInt();
            if (protocol != Protocol.PROTOCOL) {
                buf.skipBytes(buf.readableBytes());
                return IGNORED;
            }
            String id = buf.readString(CameraEffect.MAX_ID_LENGTH);
            int type = buf.readVarInt();
            int duration = buf.readVarInt();
            int attack = buf.readVarInt();
            int release = buf.readVarInt();
            int curve = buf.readVarInt();
            int space = buf.readVarInt();
            int noise = buf.readVarInt();
            float yaw = buf.readFloat();
            float pitch = buf.readFloat();
            float roll = buf.readFloat();
            float x = buf.readFloat();
            float y = buf.readFloat();
            float z = buf.readFloat();
            float frequency = buf.readFloat();
            buf.skipBytes(buf.readableBytes());
            return new EffectPayload(protocol, id, type, duration, attack, release, curve, space, noise,
                    yaw, pitch, roll, x, y, z, frequency);
        } catch (RuntimeException ex) {
            // Boundary for foreign data: a malformed packet must not disconnect the client.
            buf.skipBytes(buf.readableBytes());
            return IGNORED;
        }
    }
}
