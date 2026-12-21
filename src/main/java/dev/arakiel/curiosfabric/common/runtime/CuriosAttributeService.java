package dev.arakiel.curiosfabric.common.runtime;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CurioAttributeModifiers;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.event.CurioAttributeModifierEvent;
import dev.arakiel.curiosfabric.api.event.CuriosEventBus;
import dev.arakiel.curiosfabric.common.CuriosFabricRegistry;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;

/** Resolves and mutates Curios attribute modifiers for the 1.21.1 component model. */
public final class CuriosAttributeService {

  private CuriosAttributeService() {
  }

  public static Multimap<Holder<Attribute>, AttributeModifier> getModifiers(
      SlotContext context, ResourceLocation id, ItemStack stack) {
    Multimap<Holder<Attribute>, AttributeModifier> modifiers = LinkedHashMultimap.create();
    CurioAttributeModifiers stored = stack.getOrDefault(
        CuriosFabricRegistry.CURIO_ATTRIBUTE_MODIFIERS, CurioAttributeModifiers.EMPTY);
    if (!stored.modifiers().isEmpty()) {
      for (CurioAttributeModifiers.Entry modifier : stored.modifiers()) {
        if (!modifier.slot().equals(context.identifier())) {
          continue;
        }
        ResourceLocation attributeId = modifier.attribute();
        AttributeModifier attributeModifier = modifier.modifier();
        if (attributeId == null) {
          continue;
        }
        if (CurioExtensions.isSlotNamespace(attributeId.getNamespace())) {
          LivingEntity entity = context.entity();
          boolean client = entity == null || entity.level().isClientSide();
          if (CuriosQueryService.getSlot(attributeId.getPath(), client).isPresent()) {
            addSlotModifier(
                modifiers, attributeId.getPath(), id,
                attributeModifier.amount(), attributeModifier.operation());
          }
        } else {
          Holder<Attribute> attribute =
              BuiltInRegistries.ATTRIBUTE.getHolder(attributeId).orElse(null);
          if (attribute != null) {
            modifiers.put(attribute, new AttributeModifier(
                id, attributeModifier.amount(), attributeModifier.operation()));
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

  public static void addSlotModifier(Multimap<Holder<Attribute>, AttributeModifier> map,
                                     String identifier, ResourceLocation id, double amount,
                                     AttributeModifier.Operation operation) {
    map.put(SlotAttribute.getOrCreate(identifier),
        new AttributeModifier(id, amount, operation));
  }

  public static void addSlotModifier(ItemStack stack, String identifier, ResourceLocation id,
                                     double amount, AttributeModifier.Operation operation,
                                     String slot) {
    addModifier(stack, SlotAttribute.getOrCreate(identifier), id, amount, operation, slot);
  }

  public static void addModifier(ItemStack stack, Holder<Attribute> attribute, ResourceLocation id,
                                 double amount, AttributeModifier.Operation operation,
                                 String slot) {
    ResourceLocation attributeId;
    if (attribute.value() instanceof SlotAttribute wrapper) {
      attributeId = ResourceLocation.fromNamespaceAndPath(
          CuriosFabricConstants.MOD_ID, wrapper.getIdentifier());
    } else {
      attributeId = BuiltInRegistries.ATTRIBUTE.getKey(attribute.value());
    }
    CurioAttributeModifiers.Entry entry = new CurioAttributeModifiers.Entry(
        attributeId, new AttributeModifier(id, amount, operation), slot);
    CurioAttributeModifiers current = stack.getOrDefault(
        CuriosFabricRegistry.CURIO_ATTRIBUTE_MODIFIERS, CurioAttributeModifiers.EMPTY);
    List<CurioAttributeModifiers.Entry> entries = new ArrayList<>(current.modifiers());
    entries.add(entry);
    stack.set(CuriosFabricRegistry.CURIO_ATTRIBUTE_MODIFIERS,
        new CurioAttributeModifiers(entries, current.showInTooltip()));
  }
}
