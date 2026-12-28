package dev.arakiel.curiosfabric.api;

import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.runtime.CuriosQueryService;
import dev.arakiel.curiosfabric.common.runtime.CuriosPredicateService;

/**
 * Slot type discovery and item validity predicates for the 26.1 public API.
 */
public final class CuriosSlotTypes {

  public CuriosSlotTypes() {
  }

  public static ISlotType getSlotType(String id) {
    return getSlotType(id, CuriosFabricConstants.IS_CLIENT);
  }

  public static ISlotType getSlotType(String id, boolean isClient) {
    return getSlotTypes(isClient).get(id);
  }

  public static Map<String, ISlotType> getSlotTypes() {
    return getSlotTypes(CuriosFabricConstants.IS_CLIENT);
  }

  public static Map<String, ISlotType> getSlotTypes(boolean isClient) {
    return CuriosQueryService.getSlots(isClient);
  }

  public static Map<String, ISlotType> getItemSlotTypes(ItemStack stack, boolean isClient) {
    return CuriosQueryService.getItemStackSlots(stack, isClient);
  }

  public static Map<String, ISlotType> getItemSlotTypes(ItemStack stack, LivingEntity holder) {
    return CuriosQueryService.getItemStackSlots(stack, holder);
  }

  public static Map<String, ISlotType> getDefaultPlayerSlotTypes(boolean isClient) {
    return getDefaultEntitySlotTypes(EntityTypes.PLAYER, isClient);
  }

  public static Map<String, ISlotType> getDefaultEntitySlotTypes(
      EntityType<?> type, boolean isClient) {
    return CuriosQueryService.getEntitySlots(type, isClient);
  }

  public static Map<String, ISlotType> getDefaultEntitySlotTypes(LivingEntity holder) {
    return CuriosQueryService.getEntitySlots(holder);
  }

  public static void registerPredicate(
      Identifier id, BiPredicate<SlotContext, ItemStack> predicate) {
    CuriosPredicateService.registerContext(id, predicate);
  }

  public static BiPredicate<SlotContext, ItemStack> getPredicate(Identifier id) {
    return CuriosPredicateService.getContext(id).orElse(null);
  }

  public static Map<Identifier, BiPredicate<SlotContext, ItemStack>> getPredicates() {
    return CuriosPredicateService.allContext();
  }

  public static boolean testPredicates(
      SlotContext slotContext, ItemStack stack, Set<Identifier> predicates) {
    return CuriosPredicateService.testContext(slotContext, stack, predicates);
  }

  public enum Preset {
    BACK("back"),
    BELT("belt"),
    BODY("body"),
    BRACELET("bracelet"),
    CHARM("charm"),
    CURIO("curio"),
    FEET("feet"),
    HANDS("hands"),
    HEAD("head"),
    NECKLACE("necklace"),
    RING("ring");

    private final String id;

    Preset(String id) {
      this.id = id;
    }

    public String id() {
      return this.id;
    }
  }
}
