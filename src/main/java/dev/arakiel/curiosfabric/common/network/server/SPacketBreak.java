package dev.arakiel.curiosfabric.common.network.server;

import dev.arakiel.gemini.network.NetworkCodec;

public record SPacketBreak(int entityId, String curioId, int slotId) {

  public static final NetworkCodec<SPacketBreak> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> {
        buffer.writeInt(packet.entityId());
        buffer.writeUtf(packet.curioId());
        buffer.writeInt(packet.slotId());
      }, buffer -> new SPacketBreak(buffer.readInt(), buffer.readUtf(), buffer.readInt()));
}
