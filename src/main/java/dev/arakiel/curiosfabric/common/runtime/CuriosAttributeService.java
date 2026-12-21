package dev.arakiel.curiosfabric.common.runtime;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.CuriosDataComponents;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;

/** Resolves and mutates Curios attribute modifiers for the 26.1.2 component model. */
public final class CuriosAttributeService {

  private CuriosAttributeService() {
  }

  public static Multimap<Holder<Attribute>, AttributeModifier> getModifiers(
      SlotContext context, Identifier id, ItemStack stack) {
    Multimap<Holder<Attribute>, AttributeModifier> modifiers = LinkedHashMultimap.create();
    ICurioItem.forEachModifier(stack, context, modifiers::put);
    return modifiers;
  }

  public static void addSlotModifier(
      Multimap<Holder<Attribute>, AttributeModifier> map,
      String identifier, Identifier id, double amount,
      AttributeModifier.Operation operation) {
    map.put(SlotAttribute.getOrCreate(identifier),
        new AttributeModifier(id, amount, operation));
  }

  public static void addSlotModifier(
      ItemStack stack, String identifier, Identifier id, double amount,
      AttributeModifier.Operation operation, String slot) {
    addModifier(stack, SlotAttribute.getOrCreate(identifier), id, amount, operation, slot);
  }

  public static void addModifier(
      ItemStack stack, Holder<Attribute> attribute, Identifier id, double amount,
      AttributeModifier.Operation operation, String slot) {
    CuriosDataComponents.updateCurioAttributeModifiers(
        stack, attribute, new AttributeModifier(id, amount, operation), slot);
  }
}
