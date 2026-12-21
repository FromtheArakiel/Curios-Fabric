package dev.arakiel.curiosfabric.common.runtime;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.event.CurioAttributeModifierEvent;
import dev.arakiel.curiosfabric.common.event.CuriosEventBus;

/** Resolves and mutates Curios attribute modifiers for the 1.20.1 data model. */
public final class CuriosAttributeService {

  private CuriosAttributeService() {
  }

  public static Multimap<Attribute, AttributeModifier> getModifiers(
      SlotContext context, UUID id, ItemStack stack) {
    Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create();
    CompoundTag root = stack.getTag();
    if (root != null && root.contains("CurioAttributeModifiers", ListTag.TAG_LIST)) {
      ListTag list = root.getList("CurioAttributeModifiers", ListTag.TAG_COMPOUND);
      for (int i = 0; i < list.size(); i++) {
        CompoundTag entry = list.getCompound(i);
        if (!entry.getString("Slot").equals(context.identifier())) {
          continue;
        }
        ResourceLocation attributeId = ResourceLocation.tryParse(entry.getString("AttributeName"));
        if (attributeId == null) {
          continue;
        }
        UUID modifierUuid = entry.hasUUID("UUID") ? entry.getUUID("UUID") : id;
        if (modifierUuid.getLeastSignificantBits() == 0L
            && modifierUuid.getMostSignificantBits() == 0L) {
          continue;
        }
        Operation operation = Operation.fromValue(entry.getInt("Operation"));
        if (operation == null) {
          continue;
        }
        double amount = entry.getDouble("Amount");
        if (attributeId.getNamespace().equals(CuriosFabricConstants.MOD_ID)) {
          LivingEntity entity = context.entity();
          boolean client = entity == null || entity.level().isClientSide();
          String slotId = attributeId.getPath();
          if (CuriosQueryService.getSlot(slotId, client).isPresent()) {
            addSlotModifier(modifiers, slotId, modifierUuid, amount, operation);
          }
        } else {
          Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(attributeId);
          if (attribute != null) {
            modifiers.put(attribute, new AttributeModifier(
                modifierUuid, entry.getString("Name"), amount, operation));
          }
        }
      }
    } else {
      modifiers = CuriosItemService.resolve(stack)
          .map(curio -> curio.getAttributeModifiers(context, id))
          .orElse(modifiers);
    }
    CurioAttributeModifierEvent event =
        new CurioAttributeModifierEvent(stack, context, id, modifiers);
    CuriosEventBus.post(event);
    return LinkedHashMultimap.create(event.getModifiers());
  }

  public static void addSlotModifier(Multimap<Attribute, AttributeModifier> modifiers,
                                     String identifier, UUID id, double amount,
                                     Operation operation) {
    modifiers.put(SlotAttribute.getOrCreate(identifier),
        new AttributeModifier(id, identifier, amount, operation));
  }

  public static void addSlotModifier(ItemStack stack, String identifier, String name, UUID id,
                                     double amount, Operation operation, String slot) {
    addModifier(stack, SlotAttribute.getOrCreate(identifier), name, id, amount, operation, slot);
  }

  public static void addModifier(ItemStack stack, Attribute attribute, String name, UUID id,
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
    if (id != null) {
      entry.putUUID("UUID", id);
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
}
