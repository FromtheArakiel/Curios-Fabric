package dev.arakiel.curiosfabric.common.network.client;

import dev.arakiel.gemini.network.NetworkCodec;

public record CPacketDestroy() {

  public static final NetworkCodec<CPacketDestroy> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> {
      }, buffer -> new CPacketDestroy());
}
