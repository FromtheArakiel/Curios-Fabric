package dev.arakiel.curiosfabric.common.network.server.sync;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.gemini.network.NetworkCodec;

public class SPacketSyncModifiers {

  public static final NetworkCodec<SPacketSyncModifiers> STREAM_CODEC =
      NetworkCodec.of((buf, packet) -> {
        buf.writeInt(packet.entityId);
        buf.writeInt(packet.entrySize);
        for (Map.Entry<String, CompoundTag> entry : packet.updates.entrySet()) {
          buf.writeUtf(entry.getKey());
          buf.writeNbt(entry.getValue());
        }
      }, SPacketSyncModifiers::new);

  public final int entityId;
  public final int entrySize;
  public final Map<String, CompoundTag> updates;

  public SPacketSyncModifiers(int entityId, Set<ICurioStacksHandler> updates) {
    Map<String, CompoundTag> result = new LinkedHashMap<>();

    for (ICurioStacksHandler stacksHandler : updates) {
      result.put(stacksHandler.getIdentifier(), stacksHandler.getSyncTag());
    }
    this.entityId = entityId;
    this.entrySize = result.size();
    this.updates = result;
  }

  public SPacketSyncModifiers(final FriendlyByteBuf buf) {
    int entityId = buf.readInt();
    int entrySize = buf.readInt();
    Map<String, CompoundTag> map = new LinkedHashMap<>();

    for (int i = 0; i < entrySize; i++) {
      String key = buf.readUtf();
      map.put(key, buf.readNbt());
    }
    this.entityId = entityId;
    this.entrySize = map.size();
    this.updates = map;
  }
}
