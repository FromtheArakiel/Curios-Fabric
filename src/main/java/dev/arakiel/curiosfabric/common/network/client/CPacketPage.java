package dev.arakiel.curiosfabric.common.network.client;

import dev.arakiel.gemini.network.NetworkCodec;

public record CPacketPage(int windowId, boolean next) {

  public static final NetworkCodec<CPacketPage> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> {
        buffer.writeInt(packet.windowId());
        buffer.writeBoolean(packet.next());
      }, buffer -> new CPacketPage(buffer.readInt(), buffer.readBoolean()));
}
