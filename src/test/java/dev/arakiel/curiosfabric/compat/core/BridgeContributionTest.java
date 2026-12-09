package dev.arakiel.curiosfabric.compat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.arakiel.curiosfabric.compat.core.contract.BridgeContribution;
import dev.arakiel.curiosfabric.compat.core.contract.ContributionStatus;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BridgeContributionTest {

  @Test
  void emptyAndNotApplicableRemainDistinct() {
    assertEquals(ContributionStatus.EMPTY, BridgeContribution.empty().status());
    assertEquals(
        ContributionStatus.NOT_APPLICABLE, BridgeContribution.notApplicable().status());
    assertNotEquals(BridgeContribution.empty(), BridgeContribution.notApplicable());
  }

  @Test
  void contributionsDefensivelyCopyCollections() {
    List<dev.arakiel.curiosfabric.compat.contribution.slot.SlotCandidate> slots =
        new ArrayList<>();
    BridgeContribution contribution = new BridgeContribution(
        ContributionStatus.EMPTY, slots, List.of(), List.of());

    slots.clear();

    assertEquals(0, contribution.slots().size());
    assertThrows(UnsupportedOperationException.class, () -> contribution.slots().clear());
  }
}
