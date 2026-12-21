package dev.arakiel.curiosfabric.compat.modules.trinkets.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.api.common.DropRule;
import eu.pb4.trinkets.api.TrinketDropRule;
import org.junit.jupiter.api.Test;

class TrinketDropRulesTest {

  @Test
  void convertsEveryDropRuleInBothDirections() {
    for (TrinketDropRule upstream : TrinketDropRule.values()) {
      DropRule curios = TrinketDropRules.toCurios(upstream);
      assertEquals(upstream, TrinketDropRules.toTrinkets(curios));
    }
  }

  @Test
  void nullsUseDefault() {
    assertEquals(DropRule.DEFAULT, TrinketDropRules.toCurios(null));
    assertEquals(TrinketDropRule.DEFAULT, TrinketDropRules.toTrinkets(null));
  }
}
