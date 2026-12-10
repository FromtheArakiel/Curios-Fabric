package dev.arakiel.curiosfabric.common.network.client;

import net.minecraft.world.item.ItemStack;
import dev.arakiel.gemini.network.NetworkCodec;

public record CPacketOpenCurios(ItemStack carried) {

  public static final NetworkCodec<CPacketOpenCurios> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> buffer.writeItem(packet.carried()),
          buffer -> new CPacketOpenCurios(buffer.readItem()));
}
