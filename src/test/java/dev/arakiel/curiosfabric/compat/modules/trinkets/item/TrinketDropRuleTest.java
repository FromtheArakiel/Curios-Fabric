package dev.arakiel.curiosfabric.compat.modules.trinkets.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import org.junit.jupiter.api.Test;

class TrinketDropRuleTest {

  @Test
  void mapsEveryTrinketsDropRuleWithoutFallingBackToDefault() {
    assertEquals(ICurio.DropRule.ALWAYS_KEEP,
        TrinketDropRules.toCurios(TestDropRule.KEEP.name()));
    assertEquals(ICurio.DropRule.ALWAYS_DROP,
        TrinketDropRules.toCurios(TestDropRule.DROP.name()));
    assertEquals(ICurio.DropRule.DESTROY,
        TrinketDropRules.toCurios(TestDropRule.DESTROY.name()));
    assertEquals(ICurio.DropRule.DEFAULT,
        TrinketDropRules.toCurios(TestDropRule.DEFAULT.name()));
  }

  private enum TestDropRule {
    KEEP,
    DROP,
    DESTROY,
    DEFAULT
  }
}
