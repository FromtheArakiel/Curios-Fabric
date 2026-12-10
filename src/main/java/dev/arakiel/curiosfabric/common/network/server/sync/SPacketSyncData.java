package dev.arakiel.curiosfabric.common.network.server.sync;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import dev.arakiel.gemini.network.NetworkCodec;

public class SPacketSyncData {

  public static final NetworkCodec<SPacketSyncData> STREAM_CODEC =
      NetworkCodec.of((buf, packet) -> {
        CompoundTag tag = new CompoundTag();
        tag.put("SlotData", packet.slotData);
        tag.put("EntityData", packet.entityData);
        buf.writeNbt(tag);
      }, SPacketSyncData::new);

  public final ListTag slotData;
  public final ListTag entityData;

  public SPacketSyncData(ListTag slotData, ListTag entityData) {
    this.slotData = slotData;
    this.entityData = entityData;
  }

  public SPacketSyncData(final FriendlyByteBuf buf) {
    CompoundTag tag = buf.readNbt();

    if (tag != null) {
      this.slotData = tag.getList("SlotData", Tag.TAG_COMPOUND);
      this.entityData = tag.getList("EntityData", Tag.TAG_COMPOUND);
    } else {
      this.slotData = new ListTag();
      this.entityData = new ListTag();
    }
  }
}
