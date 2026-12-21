package dev.arakiel.curiosfabric.common.runtime;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.common.capability.CurioInventoryCapability;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.server.SPacketBreak;

/** Inventory access and commands that operate on an entity's Curios component. */
public final class CuriosInventoryService {

  private CuriosInventoryService() {
  }

  public static Optional<ICuriosItemHandler> get(LivingEntity entity) {
    if (entity == null || CuriosQueryService.getEntitySlots(entity).isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(new CurioInventoryCapability(entity));
  }

  public static void broadcastBreak(SlotContext context) {
    LivingEntity entity = context.entity();
    if (entity != null) {
      NetworkHandler.sendToTrackingAndSelf(entity,
          new SPacketBreak(entity.getId(), context.identifier(), context.index()));
    }
  }

  public static ResourceLocation slotId(SlotContext context) {
    String key = context.identifier() + context.index();
    return ResourceLocation.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, key);
  }
}
