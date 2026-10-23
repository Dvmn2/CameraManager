package net.dvmn2.cameramanager.client.network;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C {@code dvmn2:cm_shake}: start a camera shake.
 * <pre>
 * VarInt  protocol
 * Float   angle       peak-to-peak rotation swing, degrees
 * Float   position    peak-to-peak position swing, blocks
 * VarInt  duration    milliseconds
 * </pre>
 * A packet with another protocol version, or one that cannot be parsed, is drained and delivered with
 * {@code protocol == 0}, so receivers ignore it instead of the connection failing.
 */
public record ShakePayload(int protocol, float angleDegrees, float positionBlocks, int durationMillis)
        implements CustomPayload {

    public static final CustomPayload.Id<ShakePayload> ID =
            new CustomPayload.Id<>(Identifier.of("dvmn2", "cm_shake"));

    public static final PacketCodec<PacketByteBuf, ShakePayload> CODEC = PacketCodec.of(
            (payload, buf) -> {
                buf.writeVarInt(payload.protocol());
                buf.writeFloat(payload.angleDegrees());
                buf.writeFloat(payload.positionBlocks());
                buf.writeVarInt(payload.durationMillis());
            },
            ShakePayload::read);

    private static final ShakePayload IGNORED = new ShakePayload(0, 0f, 0f, 0);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    private static ShakePayload read(PacketByteBuf buf) {
        try {
            int protocol = buf.readVarInt();
            if (protocol != Protocol.PROTOCOL) {
                buf.skipBytes(buf.readableBytes());
                return IGNORED;
            }
            return new ShakePayload(protocol, buf.readFloat(), buf.readFloat(), buf.readVarInt());
        } catch (RuntimeException ex) {
            // Boundary for foreign data: a malformed packet must not disconnect the client.
            buf.skipBytes(buf.readableBytes());
            return IGNORED;
        }
    }
}
