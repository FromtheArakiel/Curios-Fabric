package dev.arakiel.curiosfabric.compat.engine.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.compat.core.contract.BridgeContribution;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeSide;
import org.junit.jupiter.api.Test;

class BridgeStateStoreTest {

  @Test
  void clientAndServerGenerationsAreIndependent() {
    BridgeStateStore store = new BridgeStateStore();

    assertEquals(1, store.nextGeneration(BridgeSide.CLIENT).value());
    assertEquals(0, store.currentGeneration(BridgeSide.SERVER).value());
    assertEquals(1, store.nextGeneration(BridgeSide.SERVER).value());
  }

  @Test
  void invalidatingOneSideDoesNotClearTheOther() {
    BridgeStateStore store = new BridgeStateStore();
    store.put("test", BridgeSide.CLIENT, BridgeContribution.empty());
    store.put("test", BridgeSide.SERVER, BridgeContribution.empty());

    store.invalidate(BridgeSide.CLIENT);

    assertTrue(store.contribution("test", BridgeSide.CLIENT).isEmpty());
    assertTrue(store.contribution("test", BridgeSide.SERVER).isPresent());
  }
}
