package dev.arakiel.curiosfabric.common.runtime;

import com.google.common.collect.ImmutableMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosTags;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;

/** Registry for item eligibility predicates used by data-driven slot validators. */
public final class CuriosPredicateService {

  private static final Map<ResourceLocation, Predicate<SlotResult>> PREDICATES = new HashMap<>();

  private CuriosPredicateService() {
  }

  public static void register(ResourceLocation id, Predicate<SlotResult> predicate) {
    PREDICATES.putIfAbsent(id, predicate);
  }

  public static Optional<Predicate<SlotResult>> get(ResourceLocation id) {
    return Optional.ofNullable(PREDICATES.get(id));
  }

  public static Map<ResourceLocation, Predicate<SlotResult>> all() {
    return ImmutableMap.copyOf(PREDICATES);
  }

  public static boolean testAny(Set<ResourceLocation> ids, SlotResult result) {
    for (ResourceLocation id : ids) {
      if (get(id).map(predicate -> predicate.test(result)).orElse(false)) {
        return true;
      }
    }
    return false;
  }

  static {
    ResourceLocation all =
        ResourceLocation.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "all");
    ResourceLocation none =
        ResourceLocation.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "none");
    ResourceLocation tag =
        ResourceLocation.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "tag");
    register(all, result -> true);
    register(none, result -> false);
    register(tag, result -> {
      String id = result.slotContext().identifier();
      ItemStack stack = result.stack();
      if (stack.is(CuriosTags.createItemTag(id)) || stack.is(CuriosTags.CURIO)) {
        return true;
      }
      return CurioExtensions.matchesItemSlot(id, stack, null, false)
          || CurioExtensions.matchesItemSlot("curio", stack, null, false);
    });
  }
}
