package net.dvmn2.cameramanager.client.network;

import net.dvmn2.cameramanager.client.api.CameraEffect;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C {@code dvmn2:cm_stop}: stop camera effects.
 * <pre>
 * VarInt  protocol
 * String  id          effect id; empty = stop all effects
 * </pre>
 * A packet that cannot be parsed is drained and delivered with {@code protocol == 0}, so receivers ignore it.
 */
public record StopPayload(int protocol, String id) implements CustomPayload {

    public static final CustomPayload.Id<StopPayload> ID =
            new CustomPayload.Id<>(Identifier.of("dvmn2", "cm_stop"));

    public static final PacketCodec<PacketByteBuf, StopPayload> CODEC = PacketCodec.of(
            (payload, buf) -> {
                buf.writeVarInt(payload.protocol());
                buf.writeString(payload.id());
            },
            StopPayload::read);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    private static StopPayload read(PacketByteBuf buf) {
        try {
            int protocol = buf.readVarInt();
            if (protocol != Protocol.PROTOCOL) {
                buf.skipBytes(buf.readableBytes());
                return new StopPayload(0, "");
            }
            String id = buf.readString(CameraEffect.MAX_ID_LENGTH);
            buf.skipBytes(buf.readableBytes());
            return new StopPayload(protocol, id);
        } catch (RuntimeException ex) {
            // Boundary for foreign data: a malformed packet must not disconnect the client.
            buf.skipBytes(buf.readableBytes());
            return new StopPayload(0, "");
        }
    }
}
