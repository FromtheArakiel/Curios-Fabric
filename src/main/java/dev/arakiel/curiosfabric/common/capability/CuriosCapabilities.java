package dev.arakiel.curiosfabric.common.capability;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import dev.arakiel.curiosfabric.api.CuriosCapability;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IItemHandler;
import dev.arakiel.curiosfabric.common.runtime.CuriosItemService;
import dev.arakiel.gemini.capability.CapabilityComponents;
import dev.arakiel.gemini.capability.CapabilityPriority;
import dev.arakiel.gemini.capability.CapabilityProvider;
import dev.arakiel.gemini.capability.CapabilityProviderHandle;
import dev.arakiel.gemini.capability.EntityCapabilityContext;
import dev.arakiel.gemini.capability.GeminiCapabilities;
import dev.arakiel.gemini.capability.ItemStorageView;

/** Registers Curios under the Gemini Capability registry. */
public final class CuriosCapabilities {

  private static final List<CapabilityProviderHandle> HANDLES = new ArrayList<>();
  private static boolean registered;

  private CuriosCapabilities() {
  }

  public static synchronized void register() {
    if (registered) {
      return;
    }
    registered = true;
    var registry = GeminiCapabilities.registry();
    CapabilityProvider<ICuriosItemHandler, EntityCapabilityContext>
        inventoryProvider = context -> {
          if (!(context.entity() instanceof LivingEntity livingEntity)) {
            return Optional.empty();
          }
          return findInventory(livingEntity, context.direction());
        };
    HANDLES.add(registry.registerEntityClass(
        CuriosCapability.INVENTORY,
        LivingEntity.class,
        inventoryProvider,
        CapabilityPriority.NORMAL));
    CapabilityProvider<IItemHandler, EntityCapabilityContext>
        itemHandlerProvider = context -> {
          if (!(context.entity() instanceof LivingEntity livingEntity)) {
            return Optional.empty();
          }
          return findItemHandler(livingEntity, context.direction());
        };
    HANDLES.add(registry.registerEntityClass(
        CuriosCapability.ITEM_HANDLER,
        LivingEntity.class,
        itemHandlerProvider,
        CapabilityPriority.NORMAL));
    CapabilityProvider<ItemStorageView, EntityCapabilityContext>
        itemStorageProvider = context -> {
          if (!(context.entity() instanceof LivingEntity livingEntity)) {
            return Optional.empty();
          }
          return findInventory(livingEntity, context.direction())
              .map(ICuriosItemHandler::getEquippedCurios)
              .map(CurioItemStorageView::new);
        };
    HANDLES.add(registry.registerEntityClass(
        GeminiCapabilities.ITEM_STORAGE,
        LivingEntity.class,
        itemStorageProvider,
        CapabilityPriority.LOW));
    HANDLES.add(registry.registerItemStack(
        CuriosCapability.ITEM,
        stack -> true,
        context -> CuriosItemService.resolve(context.stack()),
        CapabilityPriority.NORMAL));
  }

  public static List<CapabilityProviderHandle> handles() {
    return List.copyOf(HANDLES);
  }

  private static Optional<ICuriosItemHandler> findInventory(
      LivingEntity entity, Direction direction) {
    return CapabilityComponents.entity(CurioInventory.KEY, CurioInventory::capability)
        .find(new EntityCapabilityContext(entity, direction));
  }

  private static Optional<IItemHandler> findItemHandler(
      LivingEntity entity, Direction direction) {
    return CapabilityComponents.entity(CurioInventory.KEY, CurioInventory::itemHandler)
        .find(new EntityCapabilityContext(entity, direction));
  }
}
