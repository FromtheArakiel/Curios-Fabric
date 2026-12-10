package dev.arakiel.curiosfabric.common.network.client;

import dev.arakiel.gemini.network.NetworkCodec;

/** Opens the independent 54-slot Curios list at the requested page. */
public record CPacketOpenCuriosTab(int page) {

  public static final NetworkCodec<CPacketOpenCuriosTab> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> buffer.writeVarInt(packet.page()),
          buffer -> new CPacketOpenCuriosTab(buffer.readVarInt()));
}
