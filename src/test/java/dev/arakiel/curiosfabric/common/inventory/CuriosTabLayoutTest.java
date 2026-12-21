package dev.arakiel.curiosfabric.common.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.common.inventory.container.CuriosTabLayout;
import java.util.List;
import org.junit.jupiter.api.Test;

class CuriosTabLayoutTest {

  @Test
  void pageCountUsesFiftyFourSlotPages() {
    assertEquals(1, CuriosTabLayout.pageCount(0));
    assertEquals(1, CuriosTabLayout.pageCount(1));
    assertEquals(1, CuriosTabLayout.pageCount(54));
    assertEquals(2, CuriosTabLayout.pageCount(55));
    assertEquals(2, CuriosTabLayout.pageCount(108));
    assertEquals(3, CuriosTabLayout.pageCount(109));
  }

  @Test
  void rowCountIsThreeToSixAndGeometryMatchesResources() {
    assertEquals(3, CuriosTabLayout.rows(0));
    assertEquals(3, CuriosTabLayout.rows(1));
    assertEquals(3, CuriosTabLayout.rows(27));
    assertEquals(4, CuriosTabLayout.rows(28));
    assertEquals(6, CuriosTabLayout.rows(54));
    assertEquals(17, CuriosTabLayout.SLOT_START_Y);
    assertEquals(166, CuriosTabLayout.imageHeight(3));
    assertEquals(184, CuriosTabLayout.imageHeight(4));
    assertEquals(202, CuriosTabLayout.imageHeight(5));
    assertEquals(220, CuriosTabLayout.imageHeight(6));
    assertEquals(84, CuriosTabLayout.playerInventoryY(3));
    assertEquals(142, CuriosTabLayout.playerHotbarY(3));
    assertEquals(138, CuriosTabLayout.playerInventoryY(6));
    assertEquals(196, CuriosTabLayout.playerHotbarY(6));
    assertEquals(73, CuriosTabLayout.playerInventoryLabelY(3));
    assertEquals(10, CuriosTabLayout.PAGE_BUTTON_WIDTH);
    assertEquals(11, CuriosTabLayout.PAGE_BUTTON_HEIGHT);
    assertEquals(52, CuriosTabLayout.nextPageButtonX(30));
    assertEquals(41, CuriosTabLayout.previousPageButtonX(30));
  }

  @Test
  void paginationRetainsFlattenedQueueOrder() {
    List<CuriosVisibleSlots.Entry> entries = java.util.stream.IntStream.range(0, 109)
        .mapToObj(index -> new CuriosVisibleSlots.Entry("slot-" + index, null, index))
        .toList();

    assertEquals(54, CuriosVisibleSlots.page(entries, 0).size());
    assertEquals("slot-0", CuriosVisibleSlots.page(entries, 0).get(0).identifier());
    List<CuriosVisibleSlots.Entry> firstPage = CuriosVisibleSlots.page(entries, 0);
    assertEquals("slot-53", firstPage.get(firstPage.size() - 1).identifier());
    assertEquals(54, CuriosVisibleSlots.page(entries, 1).size());
    List<CuriosVisibleSlots.Entry> secondPage = CuriosVisibleSlots.page(entries, 1);
    assertEquals("slot-54", secondPage.get(0).identifier());
    assertEquals("slot-107", secondPage.get(secondPage.size() - 1).identifier());
    assertEquals(1, CuriosVisibleSlots.page(entries, 2).size());
    assertEquals("slot-108", CuriosVisibleSlots.page(entries, 2).get(0).identifier());
  }

  @Test
  void negativePageStartsAtTheFirstSlot() {
    CuriosVisibleSlots.Entry entry = new CuriosVisibleSlots.Entry("ring", null, 0);
    assertEquals(List.of(entry), CuriosVisibleSlots.page(List.of(entry), -1));
  }

  @Test
  void layoutComparisonTracksIdentifierOrderAndSlotIndex() {
    List<CuriosVisibleSlots.Entry> first = List.of(
        new CuriosVisibleSlots.Entry("ring", null, 0),
        new CuriosVisibleSlots.Entry("ring", null, 1));
    List<CuriosVisibleSlots.Entry> same = List.of(
        new CuriosVisibleSlots.Entry("ring", null, 0),
        new CuriosVisibleSlots.Entry("ring", null, 1));
    List<CuriosVisibleSlots.Entry> resized = List.of(
        new CuriosVisibleSlots.Entry("ring", null, 0),
        new CuriosVisibleSlots.Entry("ring", null, 1),
        new CuriosVisibleSlots.Entry("ring", null, 2));

    assertTrue(CuriosVisibleSlots.sameLayout(first, same));
    assertFalse(CuriosVisibleSlots.sameLayout(first, resized));
  }
}
