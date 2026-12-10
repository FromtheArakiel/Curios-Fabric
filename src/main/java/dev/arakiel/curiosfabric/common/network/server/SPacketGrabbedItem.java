package dev.arakiel.curiosfabric.common.network.server;

import net.minecraft.world.item.ItemStack;
import dev.arakiel.gemini.network.NetworkCodec;

public record SPacketGrabbedItem(ItemStack stack) {

  public static final NetworkCodec<SPacketGrabbedItem> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> buffer.writeItem(packet.stack()),
          buffer -> new SPacketGrabbedItem(buffer.readItem()));
}
