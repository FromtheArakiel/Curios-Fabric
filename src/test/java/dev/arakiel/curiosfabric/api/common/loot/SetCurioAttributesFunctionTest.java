package dev.arakiel.curiosfabric.api.common.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.api.CurioAttributeModifiers;

class SetCurioAttributesFunctionTest {

  @Test
  void replacementClearsExistingModifiersWhileAppendKeepsThem() {
    CurioAttributeModifiers base = CurioAttributeModifiers.builder()
        .addModifier(
            Attributes.ARMOR,
            new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                Identifier.parse("test:existing"), 1.0D,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
            "ring")
        .build();
    SetCurioAttributesFunction.Modifier added = new SetCurioAttributesFunction.Modifier(
        Identifier.parse("test:added"),
        Attributes.ARMOR,
        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE,
        ConstantValue.exactly(2.0F),
        List.of(dev.arakiel.curiosfabric.api.common.slot.SlotTypePredicate.builder()
            .withId("ring")
            .build()));

    CurioAttributeModifiers replaced = SetCurioAttributesFunction.applyModifiers(
        CurioAttributeModifiers.EMPTY, List.of(added), RandomSource.create(1L),
        ignored -> 2.0D);
    CurioAttributeModifiers appended = SetCurioAttributesFunction.applyModifiers(
        base, List.of(added), RandomSource.create(1L), ignored -> 2.0D);

    assertEquals(1, replaced.modifiers().size());
    assertTrue(replaced.modifiers().stream().anyMatch(
        entry -> entry.modifier().id().equals(Identifier.parse("test:added"))));
    assertEquals(2, appended.modifiers().size());
    assertTrue(appended.modifiers().stream().anyMatch(
        entry -> entry.modifier().id().equals(Identifier.parse("test:existing"))));
  }

  @Test
  void publicBuilderProducesARealLootFunction() {
    SetCurioAttributesFunction.ModifierBuilder modifier =
        SetCurioAttributesFunction.modifier(
            Identifier.parse("test:builder"),
            Attributes.ARMOR,
            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE,
            ConstantValue.exactly(1.0F))
            .forSlotId("ring");

    var built = SetCurioAttributesFunction.setAttributes()
        .withModifier(modifier)
        .build();

    assertInstanceOf(SetCurioAttributesFunction.class, built);
  }
}
