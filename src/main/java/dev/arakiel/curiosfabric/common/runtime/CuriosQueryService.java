package dev.arakiel.curiosfabric.common.runtime;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosTags;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.data.CuriosEntityManager;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;
import dev.arakiel.curiosfabric.common.slottype.SlotTypeMetadata;

/** Read-only slot and compatibility queries. */
public final class CuriosQueryService {

  private CuriosQueryService() {
  }

  public static Map<String, ISlotType> getSlots(boolean client) {
    CuriosSlotManager manager = client ? CuriosSlotManager.CLIENT : CuriosSlotManager.SERVER;
    return manager.getSlots();
  }

  public static Optional<ISlotType> getSlot(String id, boolean client) {
    return Optional.ofNullable(getSlots(client).get(id));
  }

  public static Map<String, ISlotType> getEntitySlots(EntityType<?> type, boolean client) {
    CuriosEntityManager manager = client ? CuriosEntityManager.CLIENT : CuriosEntityManager.SERVER;
    return manager.getEntitySlots(type);
  }

  public static Map<String, ISlotType> getEntitySlots(LivingEntity entity) {
    return entity == null
        ? Map.of()
        : getEntitySlots(entity.getType(), entity.level().isClientSide());
  }

  public static Map<String, ISlotType> getItemStackSlots(ItemStack stack, boolean client) {
    Map<String, ISlotType> allSlots = getSlots(client);
    Map<String, ISlotType> result = filterSlots(slotType -> {
      SlotContext context =
          new SlotContext(SlotTypeMetadata.mappingId(slotType), null, 0, false, true);
      return CuriosPredicateService.testContext(
          context, stack, slotType.getValidators());
    }, allSlots);
    addCompatSlots(stack, result, allSlots, client);
    addGenericSlot(stack, result, allSlots);
    return result;
  }

  public static Map<String, ISlotType> getItemStackSlots(
      ItemStack stack, LivingEntity entity) {
    Map<String, ISlotType> allSlots = getEntitySlots(entity);
    Map<String, ISlotType> result = filterSlots(slotType -> {
      SlotContext context = new SlotContext(
          SlotTypeMetadata.mappingId(slotType), entity, 0, false, true);
      return CuriosPredicateService.testContext(
          context, stack, slotType.getValidators());
    }, allSlots);
    addCompatSlots(stack, result, allSlots, entity, entity.level().isClientSide());
    addGenericSlot(stack, result, allSlots);
    return result;
  }

  public static boolean isStackValid(SlotContext context, ItemStack stack) {
    String id = context.identifier();
    LivingEntity entity = context.entity();
    boolean client = entity != null
        ? entity.level().isClientSide()
        : CuriosFabricConstants.IS_CLIENT;
    ISlotType target = getSlot(id, client).orElse(null);
    String mappingId = target == null ? id : SlotTypeMetadata.mappingId(target);
    Map<String, ISlotType> slots = entity != null
        ? getItemStackSlots(stack, entity)
        : getItemStackSlots(stack, CuriosFabricConstants.IS_CLIENT);
    Set<String> identifiers = slots.keySet();
    if (!identifiers.isEmpty()) {
      boolean matching = identifiers.stream().anyMatch(slot ->
          getSlot(slot, client)
              .map(type -> SlotTypeMetadata.mappingId(type).equals(mappingId))
              .orElse(false));
      return mappingId.equals("curio") || matching || identifiers.contains("curio");
    }
    if (!mappingId.equals("curio")) {
      return false;
    }
    if (stack.typeHolder().tags().anyMatch(tag ->
        CurioExtensions.isSlotNamespace(tag.location().getNamespace()))) {
      return true;
    }
    SlotResult result = new SlotResult(context, stack);
    for (ISlotType slotType : getSlots(false).values()) {
      if (CuriosPredicateService.testResult(slotType.getValidators(), result)) {
        return true;
      }
    }
    return CuriosItemService.resolve(stack).isPresent();
  }

  private static void addGenericSlot(
      ItemStack stack, Map<String, ISlotType> result, Map<String, ISlotType> allSlots) {
    if (result.isEmpty() || stack.is(CuriosTags.GENERIC_EXCLUSIONS)) {
      return;
    }
    String genericId = "curio";
    ISlotType generic = allSlots.get(genericId);
    if (generic == null) {
      generic = allSlots.values().stream()
          .filter(slot -> genericId.equals(SlotTypeMetadata.mappingId(slot)))
          .findFirst()
          .orElse(null);
    }
    if (generic != null) {
      result.putIfAbsent(generic.getIdentifier(), generic);
    }
  }

  private static void addCompatSlots(
      ItemStack stack, Map<String, ISlotType> result, Map<String, ISlotType> allSlots,
      boolean client) {
    addCompatSlots(stack, result, allSlots, null, client);
  }

  private static void addCompatSlots(
      ItemStack stack, Map<String, ISlotType> result, Map<String, ISlotType> allSlots,
      LivingEntity entity, boolean client) {
    for (String mappedId : CurioExtensions.slotsForItem(stack, entity, client)) {
      allSlots.forEach((id, slot) -> {
        if (SlotTypeMetadata.mappingId(slot).equals(mappedId)) {
          result.putIfAbsent(id, slot);
        }
      });
    }
  }

  private static Map<String, ISlotType> filterSlots(
      Predicate<ISlotType> filter, Map<String, ISlotType> slots) {
    Map<String, ISlotType> result = new HashMap<>();
    slots.forEach((id, slot) -> {
      if (filter.test(slot)) {
        result.put(id, slot);
      }
    });
    return result;
  }
}
