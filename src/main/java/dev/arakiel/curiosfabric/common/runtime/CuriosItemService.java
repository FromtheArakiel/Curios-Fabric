package dev.arakiel.curiosfabric.common.runtime;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.common.capability.ItemizedCurioCapability;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;

/** Owns registered and implicit item behavior resolution. */
public final class CuriosItemService {

  private static final Map<Item, ICurioItem> ITEMS = new ConcurrentHashMap<>();

  private CuriosItemService() {
  }

  public static void register(Item item, ICurioItem behavior) {
    ITEMS.put(item, behavior);
  }

  public static Optional<ICurioItem> registered(Item item) {
    return Optional.ofNullable(ITEMS.get(item));
  }

  public static Optional<ICurio> resolve(ItemStack stack) {
    if (stack == null || stack.isEmpty()) {
      return Optional.empty();
    }
    ICurioItem behavior = registered(stack.getItem()).orElse(null);
    if (behavior == null && stack.getItem() instanceof ICurioItem itemBehavior) {
      behavior = itemBehavior;
    }
    if (behavior == null) {
      behavior = CurioExtensions.resolveItemBehavior(stack).orElse(null);
    }
    if (behavior != null && behavior.hasCurioCapability(stack)) {
      return Optional.of(new ItemizedCurioCapability(behavior, stack));
    }
    return Optional.empty();
  }
}
