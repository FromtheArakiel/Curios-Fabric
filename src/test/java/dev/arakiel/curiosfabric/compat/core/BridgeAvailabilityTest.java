package dev.arakiel.curiosfabric.compat.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.compat.core.contract.BridgeAvailability;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeGeneration;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeState;
import org.junit.jupiter.api.Test;

class BridgeAvailabilityTest {

  @Test
  void loadedBridgesRemainActiveWhenHealthDegradesOrFails() {
    BridgeGeneration generation = new BridgeGeneration(1);

    assertTrue(BridgeAvailability.unavailable(
        BridgeState.DEGRADED, "partial", generation).active());
    assertTrue(BridgeAvailability.unavailable(
        BridgeState.FAILED, "probe failed", generation).active());
    assertFalse(BridgeAvailability.unavailable(
        BridgeState.UNLOADED, "absent", generation).active());
  }
}
