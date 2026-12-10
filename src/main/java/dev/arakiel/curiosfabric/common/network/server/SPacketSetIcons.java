package dev.arakiel.curiosfabric.common.network.server;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import dev.arakiel.gemini.network.NetworkCodec;

public class SPacketSetIcons {

  public static final NetworkCodec<SPacketSetIcons> STREAM_CODEC =
      NetworkCodec.of((buf, packet) -> {
        buf.writeInt(packet.entrySize);
        for (Map.Entry<String, ResourceLocation> entry : packet.map.entrySet()) {
          buf.writeUtf(entry.getKey());
          buf.writeUtf(entry.getValue().toString());
        }
      }, SPacketSetIcons::new);

  private final int entrySize;
  public final Map<String, ResourceLocation> map;

  public SPacketSetIcons(Map<String, ResourceLocation> map) {
    this.entrySize = map.size();
    this.map = map;
  }

  public SPacketSetIcons(final FriendlyByteBuf buf) {
    int entrySize = buf.readInt();
    Map<String, ResourceLocation> map = new HashMap<>();

    for (int i = 0; i < entrySize; i++) {
      map.put(buf.readUtf(), new ResourceLocation(buf.readUtf()));
    }
    this.entrySize = map.size();
    this.map = map;
  }
}
