package dev.arakiel.curiosfabric.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.TestBootstrap;

class CuriosDataComponentsTest {

  @BeforeAll
  static void setup() {
    TestBootstrap.bootStrap();
  }

  @Test
  void componentUsesTheCuriosFabricNamespaceAndUpdatesByModifierId() {
    assertEquals("curiosfabric", CuriosResources.MOD_ID);
    assertEquals(
        Identifier.parse("curiosfabric:attribute_modifiers"),
        CuriosResources.resource("attribute_modifiers"));
    ItemStack stack = new ItemStack(Items.STONE);
    AttributeModifier first = new AttributeModifier(
        Identifier.parse("test:armor"), 1.0D,
        AttributeModifier.Operation.ADD_VALUE);
    AttributeModifier replacement = new AttributeModifier(
        Identifier.parse("test:armor"), 3.0D,
        AttributeModifier.Operation.ADD_VALUE);

    CuriosDataComponents.updateCurioAttributeModifiers(
        stack, Attributes.ARMOR, first, "ring");
    CuriosDataComponents.updateCurioAttributeModifiers(
        stack, Attributes.ARMOR, replacement, "ring");

    CurioAttributeModifiers modifiers =
        CuriosDataComponents.getCurioAttributeModifiersOrEmpty(stack);
    assertEquals(1, modifiers.modifiers().size());
    assertEquals(3.0D, modifiers.modifiers().getFirst().modifier().amount());
    assertTrue(modifiers.modifiers().getFirst().slotType().id().contains("ring"));
  }
}
