package dev.arakiel.curiosfabric.common.runtime;

import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosCapability;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.common.capability.CuriosCapabilities;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.server.SPacketBreak;
import dev.arakiel.gemini.capability.EntityCapabilityContext;
import dev.arakiel.gemini.capability.GeminiCapabilities;

/** Capability-backed inventory access and entity-scoped Curios commands. */
public final class CuriosInventoryService {

  private CuriosInventoryService() {
  }

  public static Optional<ICuriosItemHandler> get(LivingEntity entity) {
    if (entity == null) {
      return Optional.empty();
    }
    CuriosCapabilities.register();
    return GeminiCapabilities.registry().find(
        CuriosCapability.INVENTORY, new EntityCapabilityContext(entity, null));
  }

  public static void broadcastBreak(SlotContext context) {
    LivingEntity entity = context.entity();
    if (entity != null) {
      NetworkHandler.sendToTrackingAndSelf(entity,
          new SPacketBreak(entity.getId(), context.identifier(), context.index()));
    }
  }

  public static Identifier slotId(SlotContext context) {
    String key = context.identifier() + context.index();
    return Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, key);
  }
}
