package dev.arakiel.curiosfabric.common.network.client;

import dev.arakiel.gemini.network.NetworkCodec;

public record CPacketToggleRender(String identifier, int index) {

  public static final NetworkCodec<CPacketToggleRender> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> {
        buffer.writeUtf(packet.identifier());
        buffer.writeInt(packet.index());
      }, buffer -> new CPacketToggleRender(buffer.readUtf(), buffer.readInt()));
}
