package dev.arakiel.curiosfabric.api.common.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import dev.arakiel.curiosfabric.TestBootstrap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SetCurioAttributesFunctionTest {

  @BeforeAll
  static void bootstrap() {
    TestBootstrap.bootStrap();
  }

  @Test
  void builderRetainsTheNewContextFloatProviderAndSlotPredicate() {
    SetCurioAttributesFunction.ModifierBuilder modifier =
        SetCurioAttributesFunction.modifier(
                Identifier.parse("test:added"),
                Attributes.ARMOR,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE,
                ContextFloatProviders.exactly(2.0F))
            .forSlotId("ring");

    SetCurioAttributesFunction function =
        (SetCurioAttributesFunction) SetCurioAttributesFunction.setAttributes()
            .withModifier(modifier)
            .build();
    SetCurioAttributesFunction.Modifier built = function.modifiers.getFirst();

    assertEquals(Identifier.parse("test:added"), built.id());
    assertEquals(Attributes.ARMOR, built.attribute());
    assertEquals("ring", built.slotTypePredicate().getFirst().id().getFirst());
    assertTrue(built.amount().value()
        .getFloatOrThrow(null) > 0.0F);
  }

  @Test
  void modifierCodecUsesTheContextFloatProviderShape() {
    SetCurioAttributesFunction.Modifier modifier =
        SetCurioAttributesFunction.modifier(
                Identifier.parse("test:codec"),
                Attributes.ARMOR,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE,
                ContextFloatProviders.exactly(1.0F))
            .forSlotId("ring")
            .build();

    var encoded = SetCurioAttributesFunction.Modifier.CODEC
        .encodeStart(JsonOps.INSTANCE, modifier)
        .getOrThrow();
    var decoded = SetCurioAttributesFunction.Modifier.CODEC
        .parse(JsonOps.INSTANCE, encoded)
        .getOrThrow();

    assertEquals(modifier.id(), decoded.id());
    assertEquals(modifier.attribute(), decoded.attribute());
  }
}
