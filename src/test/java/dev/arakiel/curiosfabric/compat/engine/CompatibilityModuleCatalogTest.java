package dev.arakiel.curiosfabric.compat.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.compat.core.contract.CompatibilityBridge;
import dev.arakiel.curiosfabric.compat.engine.registry.CompatibilityModuleCatalog;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompatibilityModuleCatalogTest {

  @Test
  void catalogHasDeterministicBuiltInModuleOrder() {
    List<CompatibilityBridge> bridges = CompatibilityModuleCatalog.builtInBridges();

    assertEquals(
        List.of(SlotSource.TRINKETS, SlotSource.NEOFORGE_CURIOS, SlotSource.ACCESSORIES),
        bridges.stream().map(bridge -> bridge.descriptor().source()).toList());
    assertFalse(bridges.getFirst().services().renderer() == null);
  }
}
