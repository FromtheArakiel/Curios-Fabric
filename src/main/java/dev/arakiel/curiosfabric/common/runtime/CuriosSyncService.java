package dev.arakiel.curiosfabric.common.runtime;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.ICuriosMenu;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.data.CuriosEntityManager;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.server.SPacketSetIcons;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncCurios;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncData;

/** Schedules and sends the complete Curios client synchronization bundle. */
public final class CuriosSyncService {

  private static final int MAX_ATTEMPTS = 200;
  private static final Map<UUID, Integer> PENDING = new ConcurrentHashMap<>();

  private CuriosSyncService() {
  }

  public static void queue(ServerPlayer player) {
    PENDING.putIfAbsent(player.getUUID(), 0);
    sync(player);
  }

  public static void forget(UUID playerId) {
    PENDING.remove(playerId);
  }

  public static boolean syncBeforeOpen(ServerPlayer player) {
    return sync(player);
  }

  public static void defer(ServerPlayer player) {
    MinecraftServer server = ((ServerLevel) player.level()).getServer();
    if (server != null) {
      PENDING.putIfAbsent(player.getUUID(), 0);
      server.execute(() -> sync(player));
    }
  }

  public static void retry(MinecraftServer server) {
    if (PENDING.isEmpty()) {
      return;
    }
    for (UUID playerId : PENDING.keySet()) {
      ServerPlayer player = server.getPlayerList().getPlayer(playerId);
      if (player == null) {
        PENDING.remove(playerId);
        continue;
      }
      if (sync(player)) {
        continue;
      }
      int attempts = PENDING.merge(playerId, 1, Integer::sum);
      if (attempts >= MAX_ATTEMPTS) {
        PENDING.remove(playerId);
        CuriosFabricConstants.LOG.warn(
            "Gave up syncing curios to {} after {} Gemini handshake attempts",
            player.getScoreboardName(), attempts);
      }
    }
  }

  private static boolean sync(ServerPlayer player) {
    try {
      boolean sent = send(player);
      if (sent) {
        PENDING.remove(player.getUUID());
      }
      return sent;
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.warn(
          "Failed to sync the curios inventory to {}",
          player.getScoreboardName(), throwable);
      return false;
    }
  }

  private static boolean send(ServerPlayer player) {
    List<Object> payloads = new ArrayList<>();
    payloads.add(new SPacketSyncData(
        CuriosSlotManager.getSyncPacket(), CuriosEntityManager.getSyncPacket()));
    CuriosInventoryService.get(player).ifPresent(handler -> {
      if (handler.getCurios().isEmpty()) {
        handler.reset();
      }
      payloads.add(new SPacketSyncCurios(player.getId(), handler.getCurios()));
      if (player.containerMenu instanceof ICuriosMenu menu) {
        menu.resetSlots();
      }
    });
    payloads.add(createIcons(player));
    return NetworkHandler.sendBundle(player, payloads);
  }

  private static SPacketSetIcons createIcons(ServerPlayer player) {
    Collection<ISlotType> types = CuriosQueryService.getEntitySlots(player).values();
    Map<String, ResourceLocation> icons = new HashMap<>();
    types.forEach(type -> icons.put(type.getIdentifier(), type.getIcon()));
    return new SPacketSetIcons(icons);
  }
}
