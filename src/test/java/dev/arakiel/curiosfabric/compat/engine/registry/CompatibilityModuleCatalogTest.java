package dev.arakiel.curiosfabric.compat.engine.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import org.junit.jupiter.api.Test;

class CompatibilityModuleCatalogTest {

  @Test
  void onlyTrinketsModuleIsBuiltIn() {
    var bridges = CompatibilityModuleCatalog.builtInBridges();

    assertEquals(1, bridges.size());
    assertEquals("trinkets", bridges.getFirst().descriptor().id());
    assertEquals(SlotSource.TRINKETS, bridges.getFirst().descriptor().source());
    assertTrue(bridges.stream().noneMatch(
        bridge -> bridge.descriptor().id().contains("neoforge")
            || bridge.descriptor().id().contains("accessories")));
  }
}
