package dev.arakiel.curiosfabric.compat.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeContribution;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeGeneration;
import dev.arakiel.curiosfabric.compat.core.contract.BridgePhase;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeRefreshReason;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeSide;
import dev.arakiel.curiosfabric.compat.core.contract.ContributionStatus;
import dev.arakiel.curiosfabric.compat.engine.registry.CompatibilityBridgeRegistry;
import dev.arakiel.curiosfabric.compat.support.TestCompatibilityBridge;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompatibilityCoordinatorTest {

  @Test
  void oneBridgeFailureDoesNotBlockOtherContributions() {
    TestCompatibilityBridge failed =
        new TestCompatibilityBridge(
            "failed", SlotSource.NEOFORGE_CURIOS, true, false, true);
    TestCompatibilityBridge healthy =
        new TestCompatibilityBridge("healthy", SlotSource.TRINKETS, true, false);
    CompatibilityCoordinator coordinator = new CompatibilityCoordinator(
        new CompatibilityBridgeRegistry(List.of(failed, healthy)));
    var context = coordinator.newContext(
        BridgeSide.SERVER, BridgePhase.DATA, BridgeRefreshReason.INIT,
        false);

    coordinator.refresh(context);

    assertEquals(
        ContributionStatus.FAILED,
        coordinator.contribution("failed", BridgeSide.SERVER)
            .map(BridgeContribution::status).orElseThrow());
    assertEquals(
        ContributionStatus.EMPTY,
        coordinator.contribution("healthy", BridgeSide.SERVER)
            .map(BridgeContribution::status).orElseThrow());
  }
}
