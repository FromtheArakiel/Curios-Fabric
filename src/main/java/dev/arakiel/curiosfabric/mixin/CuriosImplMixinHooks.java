package dev.arakiel.curiosfabric.mixin;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.event.CurioAttributeModifierEvent;
import dev.arakiel.curiosfabric.common.event.CuriosEventBus;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.common.capability.CurioInventoryCapability;
import dev.arakiel.curiosfabric.common.capability.ItemizedCurioCapability;
import dev.arakiel.curiosfabric.compat.CompatibilityRuntime;
import dev.arakiel.curiosfabric.common.data.CuriosEntityManager;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.server.SPacketBreak;

public final class CuriosImplMixinHooks {

  private static final Map<Item, ICurioItem> REGISTRY = new ConcurrentHashMap<>();
  private static final Map<String, UUID> UUIDS = new HashMap<>();
  private static final Map<ResourceLocation, Predicate<SlotResult>> SLOT_RESULT_PREDICATES =
      new HashMap<>();

  private CuriosImplMixinHooks() {
  }

  public static void registerCurio(Item item, ICurioItem curio) {
    REGISTRY.put(item, curio);
  }

  public static Optional<ICurioItem> getCurioFromRegistry(Item item) {
    return Optional.ofNullable(REGISTRY.get(item));
  }

  public static Map<String, ISlotType> getSlots(boolean isClient) {
    CuriosSlotManager manager = isClient ? CuriosSlotManager.CLIENT : CuriosSlotManager.SERVER;
    return manager.getSlots();
  }

  public static Map<String, ISlotType> getEntitySlots(EntityType<?> type, boolean isClient) {
    CuriosEntityManager manager = isClient ? CuriosEntityManager.CLIENT : CuriosEntityManager.SERVER;
    return manager.getEntitySlots(type);
  }

  public static Map<String, ISlotType> getItemStackSlots(ItemStack stack, boolean isClient) {
    Map<String, ISlotType> result = filteredSlots(slotType -> {
      SlotContext slotContext = new SlotContext(slotType.getIdentifier(), null, 0, false, true);
      return CuriosApi.testCurioPredicates(slotType.getValidators(),
          new SlotResult(slotContext, stack));
    }, CuriosApi.getSlots(isClient));
    addCompatSlots(result, CuriosApi.getSlots(isClient), stack, null, isClient);
    return result;
  }

  public static Map<String, ISlotType> getItemStackSlots(ItemStack stack,
                                                         LivingEntity livingEntity) {
    Map<String, ISlotType> result = filteredSlots(slotType -> {
      SlotContext slotContext =
          new SlotContext(slotType.getIdentifier(), livingEntity, 0, false, true);
      return CuriosApi.testCurioPredicates(slotType.getValidators(),
          new SlotResult(slotContext, stack));
    }, CuriosApi.getEntitySlots(livingEntity));
    addCompatSlots(result, CuriosApi.getEntitySlots(livingEntity), stack, livingEntity,
        livingEntity.level().isClientSide());
    return result;
  }

  private static void addCompatSlots(Map<String, ISlotType> result,
                                     Map<String, ISlotType> available, ItemStack stack,
                                     LivingEntity entity, boolean client) {
    for (String mappedId : CompatibilityRuntime.slotsForItem(stack, entity, client)) {
      available.forEach((id, slot) -> {
        if (dev.arakiel.curiosfabric.common.slottype.SlotMetadata.mappingIdentifier(slot)
            .equals(mappedId)) {
          result.putIfAbsent(id, slot);
        }
      });
    }
  }

  private static Map<String, ISlotType> filteredSlots(Predicate<ISlotType> filter,
                                                      Map<String, ISlotType> slots) {
    Map<String, ISlotType> result = new HashMap<>();
    slots.forEach((id, slot) -> {
      if (filter.test(slot)) {
        result.put(id, slot);
      }
    });
    return result;
  }

  public static Optional<ICurio> getCurio(ItemStack stack) {
    if (stack == null || stack.isEmpty()) {
      return Optional.empty();
    }
    ICurioItem curioItem = getCurioFromRegistry(stack.getItem()).orElse(null);
    if (curioItem == null && stack.getItem() instanceof ICurioItem itemCurio) {
      curioItem = itemCurio;
    }
    if (curioItem == null) {
      curioItem = CompatibilityRuntime.resolveItemBehavior(stack).orElse(null);
    }
    if (curioItem != null && curioItem.hasCurioCapability(stack)) {
      return Optional.of(new ItemizedCurioCapability(curioItem, stack));
    }
    return Optional.empty();
  }

  public static Optional<ICuriosItemHandler> getCuriosInventory(LivingEntity livingEntity) {
    if (livingEntity == null) {
      return Optional.empty();
    }
    return Optional.of(new CurioInventoryCapability(livingEntity));
  }

  public static boolean isStackValid(SlotContext slotContext, ItemStack stack) {
    String id = slotContext.identifier();
    LivingEntity entity = slotContext.entity();
    Map<String, ISlotType> slots = entity != null
        ? getItemStackSlots(stack, entity)
        : getItemStackSlots(stack, CuriosFabricConstants.IS_CLIENT);
    Set<String> identifiers = slots.keySet();
    if (!identifiers.isEmpty()) {
      return id.equals("curio") || identifiers.contains(id) || identifiers.contains("curio");
    }
    if (!id.equals("curio")) {
      return false;
    }
    if (stack.getTags().anyMatch(tag ->
        tag.location().getNamespace().equals(CuriosFabricConstants.MOD_ID)
            || CompatibilityRuntime.isSlotNamespace(tag.location().getNamespace()))) {
      return true;
    }
    SlotResult slotResult = new SlotResult(slotContext, stack);
    for (ISlotType slotType : CuriosApi.getSlots(false).values()) {
      for (ResourceLocation validator : slotType.getValidators()) {
        if (CuriosApi.getCurioPredicate(validator).map(value -> value.test(slotResult))
            .orElse(false)) {
          return true;
        }
      }
    }
    return CuriosApi.getCurio(stack).isPresent()
        || CompatibilityRuntime.matchesItemSlot(id, stack, false);
  }

  public static Multimap<Attribute, AttributeModifier> getAttributeModifiers(
      SlotContext slotContext, UUID uuid, ItemStack stack) {
    Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create();
    CompoundTag root = stack.getTag();
    if (root != null && root.contains("CurioAttributeModifiers", ListTag.TAG_LIST)) {
      ListTag list = root.getList("CurioAttributeModifiers", ListTag.TAG_COMPOUND);
      String identifier = slotContext.identifier();
      for (int i = 0; i < list.size(); i++) {
        CompoundTag entry = list.getCompound(i);
        if (!entry.getString("Slot").equals(identifier)) {
          continue;
        }
        ResourceLocation attributeId = ResourceLocation.tryParse(entry.getString("AttributeName"));
        if (attributeId == null) {
          continue;
        }
        UUID modifierUuid = entry.hasUUID("UUID") ? entry.getUUID("UUID") : uuid;
        if (modifierUuid.getLeastSignificantBits() == 0L
            && modifierUuid.getMostSignificantBits() == 0L) {
          continue;
        }
        Operation operation = Operation.fromValue(entry.getInt("Operation"));
        if (operation == null) {
          continue;
        }
        double amount = entry.getDouble("Amount");
        String name = entry.getString("Name");
        if (attributeId.getNamespace().equals(CuriosFabricConstants.MOD_ID)) {
          String slotId = attributeId.getPath();
          LivingEntity entity = slotContext.entity();
          boolean clientSide = entity == null || entity.level().isClientSide();
          if (CuriosApi.getSlot(slotId, clientSide).isPresent()) {
            addSlotModifier(modifiers, slotId, modifierUuid, amount, operation);
          }
        } else {
          Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(attributeId);
          if (attribute != null) {
            modifiers.put(attribute,
                new AttributeModifier(modifierUuid, name, amount, operation));
          }
        }
      }
    } else {
      modifiers = getCurio(stack)
          .map(curio -> curio.getAttributeModifiers(slotContext, uuid))
          .orElse(modifiers);
    }
    CurioAttributeModifierEvent event =
        new CurioAttributeModifierEvent(stack, slotContext, uuid, modifiers);
    CuriosEventBus.post(event);
    return LinkedHashMultimap.create(event.getModifiers());
  }

  public static void addSlotModifier(Multimap<Attribute, AttributeModifier> modifiers,
                                     String identifier, UUID uuid, double amount,
                                     Operation operation) {
    modifiers.put(SlotAttribute.getOrCreate(identifier),
        new AttributeModifier(uuid, identifier, amount, operation));
  }

  public static void addSlotModifier(ItemStack stack, String identifier, String name, UUID uuid,
                                     double amount, Operation operation, String slot) {
    addModifier(stack, SlotAttribute.getOrCreate(identifier), name, uuid, amount, operation, slot);
  }

  public static void addModifier(ItemStack stack, Attribute attribute, String name, UUID uuid,
                                 double amount, Operation operation, String slot) {
    CompoundTag root = stack.getOrCreateTag();
    if (!root.contains("CurioAttributeModifiers", ListTag.TAG_LIST)) {
      root.put("CurioAttributeModifiers", new ListTag());
    }
    ListTag list = root.getList("CurioAttributeModifiers", ListTag.TAG_COMPOUND);
    CompoundTag entry = new CompoundTag();
    entry.putString("Name", name);
    entry.putDouble("Amount", amount);
    entry.putInt("Operation", operation.toValue());
    if (uuid != null) {
      entry.putUUID("UUID", uuid);
    }
    String attributeId = attribute instanceof SlotAttribute slotAttribute
        ? CuriosFabricConstants.MOD_ID + ":" + slotAttribute.getIdentifier()
        : Optional.ofNullable(BuiltInRegistries.ATTRIBUTE.getKey(attribute))
            .map(ResourceLocation::toString).orElse("");
    if (!attributeId.isEmpty()) {
      entry.putString("AttributeName", attributeId);
      entry.putString("Slot", slot);
      list.add(entry);
    }
  }

  public static void broadcastCurioBreakEvent(SlotContext slotContext) {
    LivingEntity entity = slotContext.entity();
    if (entity != null) {
      NetworkHandler.sendToTrackingAndSelf(entity,
          new SPacketBreak(entity.getId(), slotContext.identifier(), slotContext.index()));
    }
  }

  public static UUID getSlotUuid(SlotContext slotContext) {
    String key = slotContext.identifier() + slotContext.index();
    return UUIDS.computeIfAbsent(key,
        value -> UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8)));
  }

  public static void registerCurioPredicate(ResourceLocation id,
                                            Predicate<SlotResult> predicate) {
    SLOT_RESULT_PREDICATES.putIfAbsent(id, predicate);
  }

  public static Optional<Predicate<SlotResult>> getCurioPredicate(ResourceLocation id) {
    return Optional.ofNullable(SLOT_RESULT_PREDICATES.get(id));
  }

  public static Map<ResourceLocation, Predicate<SlotResult>> getCurioPredicates() {
    return ImmutableMap.copyOf(SLOT_RESULT_PREDICATES);
  }

  public static boolean testCurioPredicates(Set<ResourceLocation> predicates,
                                            SlotResult slotResult) {
    for (ResourceLocation id : predicates) {
      if (getCurioPredicate(id).map(predicate -> predicate.test(slotResult)).orElse(false)) {
        return true;
      }
    }
    return false;
  }

  static {
    String namespace = CuriosFabricConstants.MOD_ID;
    registerCurioPredicate(new ResourceLocation(namespace, "all"), result -> true);
    registerCurioPredicate(new ResourceLocation(namespace, "none"), result -> false);
    registerCurioPredicate(new ResourceLocation(namespace, "tag"), result -> {
      String id = result.slotContext().identifier();
      ItemStack stack = result.stack();
      return stack.is(TagKey.create(Registries.ITEM, new ResourceLocation(namespace, id)))
          || stack.is(TagKey.create(Registries.ITEM, new ResourceLocation(namespace, "curio")));
    });
  }
}
