package dev.arakiel.curiosfabric.common.network.server.sync;

import dev.arakiel.gemini.network.NetworkCodec;

public record SPacketSyncRender(int entityId, String curioId, int slotId, boolean value) {

  public static final NetworkCodec<SPacketSyncRender> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> {
        buffer.writeInt(packet.entityId());
        buffer.writeUtf(packet.curioId());
        buffer.writeInt(packet.slotId());
        buffer.writeBoolean(packet.value());
      }, buffer -> new SPacketSyncRender(
          buffer.readInt(), buffer.readUtf(), buffer.readInt(), buffer.readBoolean()));
}
