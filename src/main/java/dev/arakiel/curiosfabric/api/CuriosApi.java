package dev.arakiel.curiosfabric.api;

import com.google.common.collect.Multimap;
import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nonnull;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.util.ICuriosHelper;
import dev.arakiel.curiosfabric.api.type.util.IIconHelper;
import dev.arakiel.curiosfabric.api.type.util.ISlotHelper;
import dev.arakiel.curiosfabric.common.runtime.CuriosAttributeService;
import dev.arakiel.curiosfabric.common.runtime.CuriosInventoryService;
import dev.arakiel.curiosfabric.common.runtime.CuriosItemService;
import dev.arakiel.curiosfabric.common.runtime.CuriosLegacyHelperRegistry;
import dev.arakiel.curiosfabric.common.runtime.CuriosPredicateService;
import dev.arakiel.curiosfabric.common.runtime.CuriosQueryService;

public final class CuriosApi {

  private static final Logger LOGGER = LogUtils.getLogger();
  public static final String MODID = CuriosFabricConstants.MOD_ID;
  private CuriosApi() {
  }

  public static void registerCurio(Item item, ICurioItem curio) {
    CuriosItemService.register(item, curio);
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
    return getEntitySlots(EntityType.PLAYER, isClient);
  }

  public static Map<String, ISlotType> getPlayerSlots(Player player) {
    return getEntitySlots(player);
  }

  public static Map<String, ISlotType> getEntitySlots(LivingEntity livingEntity) {
    return livingEntity != null
        ? getEntitySlots(livingEntity.getType(), livingEntity.level()) : Map.of();
  }

  public static Map<String, ISlotType> getEntitySlots(EntityType<?> type, Level level) {
    return getEntitySlots(type, level.isClientSide());
  }

  public static Map<String, ISlotType> getEntitySlots(EntityType<?> type, boolean isClient) {
    return CuriosQueryService.getEntitySlots(type, isClient);
  }

  public static Map<String, ISlotType> getItemStackSlots(ItemStack stack, Level level) {
    return getItemStackSlots(stack, level.isClientSide());
  }

  public static Map<String, ISlotType> getItemStackSlots(ItemStack stack, boolean isClient) {
    return CuriosQueryService.getItemStackSlots(stack, isClient);
  }

  public static Map<String, ISlotType> getItemStackSlots(ItemStack stack,
                                                        LivingEntity livingEntity) {
    return CuriosQueryService.getItemStackSlots(stack, livingEntity);
  }

  public static Optional<ICurio> getCurio(ItemStack stack) {
    return CuriosItemService.resolve(stack);
  }

  public static Optional<ICuriosItemHandler> getCuriosInventory(LivingEntity livingEntity) {
    return CuriosInventoryService.get(livingEntity);
  }

  public static boolean isStackValid(SlotContext slotContext, ItemStack stack) {
    return CuriosQueryService.isStackValid(slotContext, stack);
  }

  public static Multimap<Attribute, AttributeModifier> getAttributeModifiers(
      SlotContext slotContext, UUID uuid, ItemStack stack) {
    return CuriosAttributeService.getModifiers(slotContext, uuid, stack);
  }

  public static void addSlotModifier(Multimap<Attribute, AttributeModifier> map,
                                     String identifier, UUID uuid, double amount,
                                     Operation operation) {
    CuriosAttributeService.addSlotModifier(map, identifier, uuid, amount, operation);
  }

  public static void addSlotModifier(ItemStack stack, String identifier, String name, UUID uuid,
                                     double amount, Operation operation, String slot) {
    CuriosAttributeService.addSlotModifier(
        stack, identifier, name, uuid, amount, operation, slot);
  }

  public static void addModifier(ItemStack stack, Attribute attribute, String name, UUID uuid,
                                 double amount, Operation operation, String slot) {
    CuriosAttributeService.addModifier(
        stack, attribute, name, uuid, amount, operation, slot);
  }

  public static void registerCurioPredicate(ResourceLocation id, Predicate<SlotResult> predicate) {
    CuriosPredicateService.register(id, predicate);
  }

  public static Optional<Predicate<SlotResult>> getCurioPredicate(ResourceLocation id) {
    return CuriosPredicateService.get(id);
  }

  public static Map<ResourceLocation, Predicate<SlotResult>> getCurioPredicates() {
    return CuriosPredicateService.all();
  }

  public static boolean testCurioPredicates(Set<ResourceLocation> predicates,
                                            SlotResult slotResult) {
    return CuriosPredicateService.testAny(predicates, slotResult);
  }

  public static UUID getSlotUuid(SlotContext slotContext) {
    return CuriosInventoryService.slotUuid(slotContext);
  }

  public static void broadcastCurioBreakEvent(SlotContext slotContext) {
    CuriosInventoryService.broadcastBreak(slotContext);
  }

  @Deprecated(forRemoval = true)
  public static Optional<ISlotType> getSlot(String id) {
    return getSlot(id, false);
  }

  @Deprecated(forRemoval = true)
  @Nonnull
  public static ResourceLocation getSlotIcon(String id) {
    return getSlot(id, true).map(ISlotType::getIcon)
        .orElse(new ResourceLocation(MODID, "slot/empty_curio_slot"));
  }

  @Deprecated(forRemoval = true)
  public static Map<String, ISlotType> getSlots() {
    return getSlots(false);
  }

  @Deprecated(forRemoval = true)
  public static Map<String, ISlotType> getEntitySlots(EntityType<?> type) {
    return getEntitySlots(type, false);
  }

  @Deprecated(forRemoval = true)
  public static Map<String, ISlotType> getPlayerSlots() {
    return getPlayerSlots(false);
  }

  @Deprecated(forRemoval = true)
  public static Map<String, ISlotType> getItemStackSlots(ItemStack stack) {
    return getItemStackSlots(stack, CuriosFabricConstants.IS_CLIENT);
  }

  @Deprecated(forRemoval = true)
  public static void setIconHelper(IIconHelper helper) {
    CuriosLegacyHelperRegistry.setIconHelperIfAbsent(helper);
  }

  @Deprecated(forRemoval = true)
  public static IIconHelper getIconHelper() {
    return CuriosLegacyHelperRegistry.iconHelper();
  }

  @Deprecated(forRemoval = true)
  public static void setCuriosHelper(ICuriosHelper helper) {
    CuriosLegacyHelperRegistry.setCuriosHelperIfAbsent(helper);
  }

  @Deprecated(forRemoval = true)
  public static ICuriosHelper getCuriosHelper() {
    return CuriosLegacyHelperRegistry.curiosHelper();
  }

  @Deprecated(forRemoval = true)
  public static ISlotHelper getSlotHelper() {
    return CuriosLegacyHelperRegistry.slotHelper();
  }

  @Deprecated(forRemoval = true)
  public static void setSlotHelper(ISlotHelper helper) {
    CuriosLegacyHelperRegistry.setSlotHelper(helper);
  }

  static void apiError() {
    LOGGER.error("Missing Curios API implementation!");
  }
}
