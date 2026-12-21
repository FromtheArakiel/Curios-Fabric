package dev.arakiel.curiosfabric.api;

import java.util.function.UnaryOperator;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.common.slot.SlotTypePredicate;

/**
 * Public accessors for Curios data components.
 */
public final class CuriosDataComponents {

  public static final DataComponentType<CurioAttributeModifiers> ATTRIBUTE_MODIFIERS =
      DataComponentType.<CurioAttributeModifiers>builder()
          .persistent(CurioAttributeModifiers.CODEC)
          .networkSynchronized(CurioAttributeModifiers.STREAM_CODEC)
          .cacheEncoding()
          .build();

  public CuriosDataComponents() {
  }

  public static CurioAttributeModifiers getCurioAttributeModifiersOrEmpty(ItemStack stack) {
    return stack.getOrDefault(ATTRIBUTE_MODIFIERS, CurioAttributeModifiers.EMPTY);
  }

  public static void updateCurioAttributeModifiers(
      ItemStack stack, CurioAttributeModifiers modifiers) {
    updateCurioAttributeModifiers(stack, ignored -> modifiers);
  }

  public static void updateCurioAttributeModifiers(
      ItemStack stack,
      Holder<Attribute> attribute,
      AttributeModifier modifier,
      String... slots) {
    updateCurioAttributeModifiers(
        stack,
        modifiers -> modifiers.withModifierAdded(
            attribute,
            modifier,
            SlotTypePredicate.builder().withId(slots).build()));
  }

  public static void updateCurioAttributeModifiers(
      ItemStack stack, UnaryOperator<CurioAttributeModifiers> operator) {
    stack.update(ATTRIBUTE_MODIFIERS, CurioAttributeModifiers.EMPTY, operator);
  }
}
