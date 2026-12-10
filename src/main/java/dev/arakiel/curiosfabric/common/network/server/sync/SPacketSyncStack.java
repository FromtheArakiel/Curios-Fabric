package dev.arakiel.curiosfabric.common.network.server.sync;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.gemini.network.NetworkCodec;

public record SPacketSyncStack(int entityId, String curioId, int slotId, ItemStack stack,
                               int handlerType, CompoundTag compoundTag) {

  public static final NetworkCodec<SPacketSyncStack> STREAM_CODEC =
      NetworkCodec.of((buffer, packet) -> {
        buffer.writeInt(packet.entityId());
        buffer.writeUtf(packet.curioId());
        buffer.writeInt(packet.slotId());
        buffer.writeItem(packet.stack());
        buffer.writeInt(packet.handlerType());
        buffer.writeNbt(packet.compoundTag());
      }, buffer -> {
        int entityId = buffer.readInt();
        String curioId = buffer.readUtf();
        int slotId = buffer.readInt();
        ItemStack stack = buffer.readItem();
        int handlerType = buffer.readInt();
        CompoundTag tag = buffer.readNbt();
        return new SPacketSyncStack(entityId, curioId, slotId, stack, handlerType,
            tag == null ? new CompoundTag() : tag);
      });

  public enum HandlerType {
    EQUIPMENT, COSMETIC;

    public static HandlerType fromValue(int value) {
      try {
        return HandlerType.values()[value];
      } catch (ArrayIndexOutOfBoundsException e) {
        throw new IllegalArgumentException("Unknown handler value: " + value);
      }
    }
  }
}
