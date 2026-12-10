package dev.arakiel.curiosfabric.common.network.server;

import dev.arakiel.gemini.network.NetworkCodec;

public record SPacketQuickMove(int windowId, int moveIndex) {

  public static final NetworkCodec<SPacketQuickMove> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> {
        buffer.writeInt(packet.windowId());
        buffer.writeInt(packet.moveIndex());
      }, buffer -> new SPacketQuickMove(buffer.readInt(), buffer.readInt()));
}
