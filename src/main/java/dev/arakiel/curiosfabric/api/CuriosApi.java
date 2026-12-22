package dev.arakiel.curiosfabric.api;

import com.google.common.collect.Multimap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.common.runtime.CuriosAttributeService;
import dev.arakiel.curiosfabric.common.runtime.CuriosInventoryService;
import dev.arakiel.curiosfabric.common.runtime.CuriosItemService;
import dev.arakiel.curiosfabric.common.runtime.CuriosPredicateService;
import dev.arakiel.curiosfabric.common.runtime.CuriosQueryService;

/** Public entry point of the 26.1 Curios API. */
public final class CuriosApi {

  public static final String MODID = CuriosResources.MOD_ID;

  public CuriosApi() {
  }

  public static void registerCurio(Item item, ICurioItem curio) {
    CuriosItemService.register(item, curio);
  }

  public static Optional<ICurio> getCurio(ItemStack stack) {
    return CuriosItemService.resolve(stack);
  }

  public static ICurio getCurioOrNull(ItemStack stack) {
    return getCurio(stack).orElse(null);
  }

  public static Optional<ICuriosItemHandler> getCuriosInventory(LivingEntity entity) {
    return CuriosInventoryService.get(entity);
  }

  public static ICuriosItemHandler getCuriosInventoryOrNull(LivingEntity entity) {
    return getCuriosInventory(entity).orElse(null);
  }

  public static boolean isStackValid(SlotContext slotContext, ItemStack stack) {
    return CuriosQueryService.isStackValid(slotContext, stack);
  }

  public static Identifier getSlotId(SlotContext slotContext) {
    return CuriosInventoryService.slotId(slotContext);
  }

  public static void broadcastCurioBreakEvent(SlotContext slotContext) {
    CuriosInventoryService.broadcastBreak(slotContext);
  }

  public static Optional<ISlotType> getSlot(String id, Level level) {
    return getSlot(id, level.isClientSide());
  }

  public static Optional<ISlotType> getSlot(String id, boolean isClient) {
    return Optional.ofNullable(getSlots(isClient).get(id));
  }

  public static Map<String, ISlotType> getSlots(Level level) {
    return getSlots(level.isClientSide());
  }

  public static Map<String, ISlotType> getSlots(boolean isClient) {
    return CuriosQueryService.getSlots(isClient);
  }

  public static Map<String, ISlotType> getPlayerSlots(Level level) {
    return getPlayerSlots(level.isClientSide());
  }

  public static Map<String, ISlotType> getPlayerSlots(boolean isClient) {
    return getEntitySlots(EntityTypes.PLAYER, isClient);
  }

  public static Map<String, ISlotType> getPlayerSlots(Player player) {
    return getEntitySlots(player);
  }

  public static Map<String, ISlotType> getEntitySlots(LivingEntity entity) {
    return entity == null
        ? Map.of()
        : getEntitySlots(entity.getType(), entity.level());
  }

  public static Map<String, ISlotType> getEntitySlots(EntityType<?> type, Level level) {
    return getEntitySlots(type, level.isClientSide());
  }

  public static Map<String, ISlotType> getEntitySlots(
      EntityType<?> type, boolean isClient) {
    return CuriosQueryService.getEntitySlots(type, isClient);
  }

  public static Map<String, ISlotType> getItemStackSlots(ItemStack stack, Level level) {
    return getItemStackSlots(stack, level.isClientSide());
  }

  public static Map<String, ISlotType> getItemStackSlots(
      ItemStack stack, boolean isClient) {
    return CuriosQueryService.getItemStackSlots(stack, isClient);
  }

  public static Map<String, ISlotType> getItemStackSlots(
      ItemStack stack, LivingEntity entity) {
    return CuriosQueryService.getItemStackSlots(stack, entity);
  }

  public static Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(
      SlotContext slotContext, Identifier id, ItemStack stack) {
    return CuriosAttributeService.getModifiers(slotContext, id, stack);
  }

  public static void addSlotModifier(
      Multimap<Holder<Attribute>, AttributeModifier> map,
      String identifier,
      Identifier id,
      double amount,
      AttributeModifier.Operation operation) {
    CuriosAttributeService.addSlotModifier(map, identifier, id, amount, operation);
  }

  public static void addSlotModifier(
      ItemStack stack,
      String identifier,
      Identifier id,
      double amount,
      AttributeModifier.Operation operation,
      String slot) {
    CuriosAttributeService.addSlotModifier(stack, identifier, id, amount, operation, slot);
  }

  public static ItemAttributeModifiers withSlotModifier(
      ItemAttributeModifiers modifiers,
      String identifier,
      Identifier id,
      double amount,
      AttributeModifier.Operation operation,
      EquipmentSlotGroup slotGroup) {
    return modifiers.withModifierAdded(
        SlotAttribute.getOrCreate(identifier),
        new AttributeModifier(id, amount, operation),
        slotGroup);
  }

  public static void addModifier(
      ItemStack stack,
      Holder<Attribute> attribute,
      Identifier id,
      double amount,
      AttributeModifier.Operation operation,
      String slot) {
    CuriosAttributeService.addModifier(stack, attribute, id, amount, operation, slot);
  }

  public static void registerCurioPredicate(
      Identifier id, Predicate<SlotResult> predicate) {
    CuriosPredicateService.registerResult(id, predicate);
  }

  public static Optional<Predicate<SlotResult>> getCurioPredicate(Identifier id) {
    return CuriosPredicateService.getResult(id);
  }

  public static Map<Identifier, Predicate<SlotResult>> getCurioPredicates() {
    return CuriosPredicateService.allResult();
  }

  public static boolean testCurioPredicates(
      Set<Identifier> predicates, SlotResult slotResult) {
    return CuriosPredicateService.testResult(predicates, slotResult);
  }
}
