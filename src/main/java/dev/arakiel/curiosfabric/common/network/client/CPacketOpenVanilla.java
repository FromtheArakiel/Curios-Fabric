package dev.arakiel.curiosfabric.common.network.client;

import net.minecraft.world.item.ItemStack;
import dev.arakiel.gemini.network.NetworkCodec;

public record CPacketOpenVanilla(ItemStack carried) {

  public static final NetworkCodec<CPacketOpenVanilla> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> buffer.writeItem(packet.carried()),
          buffer -> new CPacketOpenVanilla(buffer.readItem()));
}
