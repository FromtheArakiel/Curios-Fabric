package dev.arakiel.curiosfabric.common.runtime;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosTags;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;

/**
 * Unified predicate registry.
 *
 * <p>Legacy API callers register {@link Predicate}{@code <SlotResult>} while the 26.1 API registers
 * {@link BiPredicate}{@code <SlotContext, ItemStack>}. Both views are stored as one registration so
 * slot validation and legacy lookups always observe the same predicate.</p>
 */
public final class CuriosPredicateService {

  private record Registered(
      BiPredicate<SlotContext, ItemStack> contextPredicate,
      Predicate<SlotResult> resultPredicate) {
  }

  private static final Map<Identifier, Registered> PREDICATES = new LinkedHashMap<>();

  private CuriosPredicateService() {
  }

  public static void registerContext(
      Identifier id, BiPredicate<SlotContext, ItemStack> predicate) {
    PREDICATES.put(id, new Registered(predicate,
        result -> predicate.test(result.slotContext(), result.stack())));
  }

  public static void registerResult(
      Identifier id, Predicate<SlotResult> predicate) {
    PREDICATES.putIfAbsent(id, new Registered(
        (context, stack) -> predicate.test(new SlotResult(context, stack)),
        predicate));
  }

  public static Optional<BiPredicate<SlotContext, ItemStack>> getContext(Identifier id) {
    return Optional.ofNullable(PREDICATES.get(id)).map(Registered::contextPredicate);
  }

  public static Optional<Predicate<SlotResult>> getResult(Identifier id) {
    return Optional.ofNullable(PREDICATES.get(id)).map(Registered::resultPredicate);
  }

  public static Map<Identifier, BiPredicate<SlotContext, ItemStack>> allContext() {
    Map<Identifier, BiPredicate<SlotContext, ItemStack>> result = new LinkedHashMap<>();
    PREDICATES.forEach((id, registered) ->
        result.put(id, registered.contextPredicate()));
    return Collections.unmodifiableMap(result);
  }

  public static Optional<Predicate<SlotResult>> findResult(Identifier id) {
    return getResult(id);
  }

  public static Map<Identifier, Predicate<SlotResult>> allResult() {
    Map<Identifier, Predicate<SlotResult>> result = new LinkedHashMap<>();
    PREDICATES.forEach((id, registered) ->
        result.put(id, registered.resultPredicate()));
    return Collections.unmodifiableMap(result);
  }

  public static boolean testContext(
      SlotContext context, ItemStack stack, Set<Identifier> ids) {
    for (Identifier id : ids) {
      if (getContext(id).map(predicate -> predicate.test(context, stack)).orElse(false)) {
        return true;
      }
    }
    return false;
  }

  public static boolean testResult(Set<Identifier> ids, SlotResult result) {
    for (Identifier id : ids) {
      if (getResult(id).map(predicate -> predicate.test(result)).orElse(false)) {
        return true;
      }
    }
    return false;
  }

  static {
    Identifier all =
        Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "all");
    Identifier none =
        Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "none");
    Identifier tag =
        Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "tag");
    registerContext(all, (context, stack) -> true);
    registerContext(none, (context, stack) -> false);
    registerContext(tag, (context, stack) -> {
      String id = context.identifier();
      boolean client = context.entity() != null
          ? context.entity().level().isClientSide()
          : CuriosFabricConstants.IS_CLIENT;
      return stack.is(CuriosTags.createItemTag(id))
          || stack.is(CuriosTags.CURIO)
          || CurioExtensions.matchesItemSlot(id, stack, context.entity(), client)
          || CurioExtensions.matchesItemSlot("curio", stack, context.entity(), client);
    });
  }
}
