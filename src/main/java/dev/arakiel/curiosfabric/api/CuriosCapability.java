package dev.arakiel.curiosfabric.api;

import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IItemHandler;
import dev.arakiel.curiosfabric.common.capability.CuriosCapabilities;
import dev.arakiel.gemini.capability.CapabilityKey;
import dev.arakiel.gemini.capability.EntityCapabilityContext;
import dev.arakiel.gemini.capability.GeminiCapabilities;
import dev.arakiel.gemini.capability.ItemCapabilityContext;

/**
 * Public capability identifiers and lookups.
 *
 * <p>Gemini capability identifiers use this project's {@code curiosfabric} namespace. Fabric and
 * Gemini replace only the provider container types; all queries still go through the real Gemini
 * Capability registry.</p>
 */
public class CuriosCapability {

  public static final Identifier ID_INVENTORY = CuriosResources.resource("inventory");
  public static final Identifier ID_ITEM_HANDLER = CuriosResources.resource("item_handler");
  public static final Identifier ID_ITEM = CuriosResources.resource("item");

  public static final CapabilityKey<ICuriosItemHandler> INVENTORY =
      CapabilityKey.create(ID_INVENTORY);
  public static final CapabilityKey<IItemHandler> ITEM_HANDLER =
      CapabilityKey.create(ID_ITEM_HANDLER);
  public static final CapabilityKey<ICurio> ITEM = CapabilityKey.create(ID_ITEM);

  public CuriosCapability() {
  }

  /** Registers the real Gemini providers. Called once during mod initialization. */
  public static void register() {
    CuriosCapabilities.register();
  }

  public static Optional<ICuriosItemHandler> getInventory(LivingEntity entity) {
    if (entity == null) {
      return Optional.empty();
    }
    CuriosCapabilities.register();
    return GeminiCapabilities.registry().find(
        INVENTORY, new EntityCapabilityContext(entity, null));
  }

  public static Optional<IItemHandler> getItemHandler(LivingEntity entity) {
    if (entity == null) {
      return Optional.empty();
    }
    CuriosCapabilities.register();
    return GeminiCapabilities.registry().find(
        ITEM_HANDLER, new EntityCapabilityContext(entity, null));
  }

  public static Optional<ICurio> getItem(ItemStack stack) {
    if (stack == null || stack.isEmpty()) {
      return Optional.empty();
    }
    CuriosCapabilities.register();
    return GeminiCapabilities.registry().find(
        ITEM, new ItemCapabilityContext(stack, null, null));
  }

  public static Optional<ICurio> getItem(
      ItemStack stack, LivingEntity holder, String slotId) {
    if (stack == null || stack.isEmpty()) {
      return Optional.empty();
    }
    CuriosCapabilities.register();
    return GeminiCapabilities.registry().find(
        ITEM, new ItemCapabilityContext(stack, holder, slotId));
  }
}
