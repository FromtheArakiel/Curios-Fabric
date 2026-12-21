package dev.arakiel.curiosfabric.common.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CurioEquipTargetingTest {

  @Test
  void universalCurioIsRecognizedWithAndWithoutNamespace() {
    assertTrue(CurioEquipTargeting.isUniversalCurio("curio"));
    assertTrue(CurioEquipTargeting.isUniversalCurio("curiosfabric:curio"));
    assertFalse(CurioEquipTargeting.isUniversalCurio("ring"));
    assertFalse(CurioEquipTargeting.isUniversalCurio("other:curio"));
  }

  @Test
  void sortingKeepsNonUniversalSlotsStableAndMovesUniversalLast() {
    List<Candidate> result = CurioEquipTargeting.sortByPriority(
        List.of(
            new Candidate("curio", false, false, false),
            new Candidate("ring", false, false, false),
            new Candidate("belt", false, false, false)),
        Candidate::slot);

    assertEquals(List.of("ring", "belt", "curio"),
        result.stream().map(Candidate::slot).toList());
  }

  @Test
  void rightClickPrefersNormalSwapOverAnEmptyUniversalSlot() {
    Candidate universal = new Candidate("curio", true, false, false);
    Candidate ring = new Candidate("ring", false, true, false);

    Optional<Candidate> selected = CurioEquipTargeting.selectRightClickTarget(
        List.of(universal, ring), Candidate::slot, Candidate::empty, Candidate::swappable);

    assertSame(ring, selected.orElseThrow());
  }

  @Test
  void rightClickFallsBackToUniversalWhenNoNormalTargetIsAvailable() {
    Candidate ring = new Candidate("ring", false, false, false);
    Candidate universal = new Candidate("curio", true, false, false);

    Optional<Candidate> selected = CurioEquipTargeting.selectRightClickTarget(
        List.of(ring, universal), Candidate::slot, Candidate::empty, Candidate::swappable);

    assertSame(universal, selected.orElseThrow());
  }

  @Test
  void quickMovePrefersNormalMergeThenNormalEmptyBeforeUniversal() {
    Candidate ringMerge = new Candidate("ring", false, false, true);
    Candidate ringEmpty = new Candidate("ring", true, false, false);
    Candidate universal = new Candidate("curio", true, false, true);

    Optional<Candidate> selected = CurioEquipTargeting.selectQuickMoveTarget(
        List.of(universal, ringEmpty, ringMerge),
        Candidate::slot, Candidate::mergeable, Candidate::empty);

    assertSame(ringMerge, selected.orElseThrow());
  }

  @Test
  void quickMoveUsesUniversalOnlyAfterNormalSlotsFail() {
    Candidate ring = new Candidate("ring", false, false, false);
    Candidate universal = new Candidate("curio", true, false, false);

    Optional<Candidate> selected = CurioEquipTargeting.selectQuickMoveTarget(
        List.of(universal, ring), Candidate::slot, Candidate::mergeable, Candidate::empty);

    assertSame(universal, selected.orElseThrow());
  }

  private record Candidate(String slot, boolean empty, boolean swappable, boolean mergeable) {
  }
}
