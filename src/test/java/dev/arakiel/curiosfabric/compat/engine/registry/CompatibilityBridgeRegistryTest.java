package dev.arakiel.curiosfabric.compat.engine.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeContext;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeGeneration;
import dev.arakiel.curiosfabric.compat.core.contract.BridgePhase;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeRefreshReason;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeSide;
import dev.arakiel.curiosfabric.compat.support.TestCompatibilityBridge;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompatibilityBridgeRegistryTest {

  @Test
  void activeBridgesPreserveRegistrationOrderAndSkipUnloadedBridges() {
    TestCompatibilityBridge trinkets =
        new TestCompatibilityBridge("trinkets", SlotSource.TRINKETS, true, false);
    TestCompatibilityBridge neoforge =
        new TestCompatibilityBridge(
            "neoforgecurios", SlotSource.NEOFORGE_CURIOS, false, false);
    CompatibilityBridgeRegistry registry =
        new CompatibilityBridgeRegistry(List.of(trinkets, neoforge));

    assertEquals(List.of(trinkets), registry.active(context()));
  }

  @Test
  void duplicateBridgeIdsAreRejected() {
    TestCompatibilityBridge first =
        new TestCompatibilityBridge("duplicate", SlotSource.TRINKETS, true, false);
    TestCompatibilityBridge second =
        new TestCompatibilityBridge("duplicate", SlotSource.NEOFORGE_CURIOS, true, false);

    assertThrows(IllegalArgumentException.class,
        () -> new CompatibilityBridgeRegistry(List.of(first, second)));
  }

  private static BridgeContext context() {
    return new BridgeContext(
        BridgeSide.SERVER, BridgePhase.DATA, BridgeRefreshReason.INIT,
        false, new BridgeGeneration(1));
  }
}
