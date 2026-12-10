package dev.arakiel.curiosfabric.common.network.client;

import dev.arakiel.gemini.network.NetworkCodec;

public record CPacketToggleCosmetics(int windowId) {

  public static final NetworkCodec<CPacketToggleCosmetics> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> buffer.writeInt(packet.windowId()),
          buffer -> new CPacketToggleCosmetics(buffer.readInt()));
}
