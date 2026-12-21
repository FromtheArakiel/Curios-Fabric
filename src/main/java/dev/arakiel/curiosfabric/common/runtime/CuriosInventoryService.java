package dev.arakiel.curiosfabric.common.runtime;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.common.capability.CurioInventoryCapability;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.server.SPacketBreak;

/** Inventory access and commands that operate on an entity's Curios component. */
public final class CuriosInventoryService {

  private static final Map<String, UUID> SLOT_UUIDS = new HashMap<>();

  private CuriosInventoryService() {
  }

  public static Optional<ICuriosItemHandler> get(LivingEntity entity) {
    return entity == null
        ? Optional.empty()
        : Optional.of(new CurioInventoryCapability(entity));
  }

  public static void broadcastBreak(SlotContext context) {
    LivingEntity entity = context.entity();
    if (entity != null) {
      NetworkHandler.sendToTrackingAndSelf(entity,
          new SPacketBreak(entity.getId(), context.identifier(), context.index()));
    }
  }

  public static UUID slotUuid(SlotContext context) {
    String key = context.identifier() + context.index();
    return SLOT_UUIDS.computeIfAbsent(key,
        value -> UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8)));
  }
}
