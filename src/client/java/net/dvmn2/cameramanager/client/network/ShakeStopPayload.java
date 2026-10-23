package net.dvmn2.cameramanager.client.network;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C {@code dvmn2:cm_shake_stop}: stop all active camera shakes.
 * <pre>
 * VarInt  protocol
 * </pre>
 * A packet that cannot be parsed is drained and delivered with {@code protocol == 0}, so receivers ignore it.
 */
public record ShakeStopPayload(int protocol) implements CustomPayload {

    public static final CustomPayload.Id<ShakeStopPayload> ID =
            new CustomPayload.Id<>(Identifier.of("dvmn2", "cm_shake_stop"));

    public static final PacketCodec<PacketByteBuf, ShakeStopPayload> CODEC = PacketCodec.of(
            (payload, buf) -> buf.writeVarInt(payload.protocol()),
            ShakeStopPayload::read);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    private static ShakeStopPayload read(PacketByteBuf buf) {
        try {
            int protocol = buf.readVarInt();
            buf.skipBytes(buf.readableBytes());
            return new ShakeStopPayload(protocol);
        } catch (RuntimeException ex) {
            // Boundary for foreign data: a malformed packet must not disconnect the client.
            buf.skipBytes(buf.readableBytes());
            return new ShakeStopPayload(0);
        }
    }
}
