package dev.arakiel.curiosfabric.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.SlotAttribute;

/**
 * Formats the curio attribute tooltip lines.
 *
 * <p>Forge's {@code AttributeUtil} did this in the Forge edition. Since that helper (and the
 * {@code neoforge.*} translation keys it used) is not available on Fabric, the lines are built the
 * same way vanilla renders item attribute modifiers, which is also fully localized.</p>
 */
public final class CuriosTooltips {

  private CuriosTooltips() {
  }

  /**
   * Builds a single tooltip line for an attribute modifier of a curio.
   *
   * @param attribute The attribute
   * @param modifier  The modifier
   * @return The tooltip line
   */
  public static Component attributeModifier(Attribute attribute,
                                            AttributeModifier modifier) {
    double value = modifier.getAmount();
    AttributeModifier.Operation operation = modifier.getOperation();
    double displayed = switch (operation) {
      case MULTIPLY_BASE, MULTIPLY_TOTAL -> value * 100.0D;
      case ADDITION ->
          attribute == Attributes.KNOCKBACK_RESISTANCE ? value * 10.0D : value;
    };
    boolean positive = value > 0.0D;

    if (attribute instanceof SlotAttribute slotAttribute) {
      String key = "curios.modifiers.slots." + (positive ? "plus." : "take.")
          + operation.toValue();
      Component amount = Component.literal(
          ItemStack.ATTRIBUTE_MODIFIER_FORMAT.format(positive ? displayed : -displayed));
      return Component.translatable(key, amount,
              Component.translatable("curios.identifier." + slotAttribute.getIdentifier()))
          .withStyle(positive ? ChatFormatting.BLUE : ChatFormatting.RED);
    }
    String key =
        "attribute.modifier." + (positive ? "plus." : "take.") + operation.toValue();
    Component amount = Component.literal(
        ItemStack.ATTRIBUTE_MODIFIER_FORMAT.format(positive ? displayed : -displayed));
    return Component.translatable(key, amount,
        Component.translatable(attribute.getDescriptionId()))
        .withStyle(positive ? ChatFormatting.BLUE : ChatFormatting.RED);
  }
}
