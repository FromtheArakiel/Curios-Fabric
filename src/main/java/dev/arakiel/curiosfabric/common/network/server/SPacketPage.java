package dev.arakiel.curiosfabric.common.network.server;

import dev.arakiel.gemini.network.NetworkCodec;

public record SPacketPage(int windowId, int page) {

  public static final NetworkCodec<SPacketPage> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> {
        buffer.writeInt(packet.windowId());
        buffer.writeInt(packet.page());
      }, buffer -> new SPacketPage(buffer.readInt(), buffer.readInt()));
}
