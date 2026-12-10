package dev.arakiel.curiosfabric.common.network.server.sync;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.gemini.network.NetworkCodec;

public class SPacketSyncCurios {

  public static final NetworkCodec<SPacketSyncCurios> STREAM_CODEC =
      NetworkCodec.of((buf, packet) -> {
        buf.writeInt(packet.entityId);
        buf.writeInt(packet.entrySize);
        for (Map.Entry<String, CompoundTag> entry : packet.map.entrySet()) {
          buf.writeUtf(entry.getKey());
          buf.writeNbt(entry.getValue());
        }
      }, SPacketSyncCurios::new);

  public final int entityId;
  public final int entrySize;
  public final Map<String, CompoundTag> map;

  public SPacketSyncCurios(int entityId, Map<String, ICurioStacksHandler> map) {
    Map<String, CompoundTag> result = new LinkedHashMap<>();

    for (Map.Entry<String, ICurioStacksHandler> entry : map.entrySet()) {
      result.put(entry.getKey(), entry.getValue().getSyncTag());
    }
    this.entityId = entityId;
    this.entrySize = map.size();
    this.map = result;
  }

  public SPacketSyncCurios(final FriendlyByteBuf buf) {
    int entityId = buf.readInt();
    int entrySize = buf.readInt();
    Map<String, CompoundTag> map = new LinkedHashMap<>();

    for (int i = 0; i < entrySize; i++) {
      String key = buf.readUtf();
      map.put(key, buf.readNbt());
    }
    this.entityId = entityId;
    this.entrySize = map.size();
    this.map = map;
  }
}
