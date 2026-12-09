package dev.arakiel.curiosfabric.compat.modules.accessories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.common.slottype.SlotType;
import dev.arakiel.curiosfabric.compat.engine.algorithm.SlotFinalizer;
import java.util.List;
import org.junit.jupiter.api.Test;

class AccessoriesQueueSemanticsTest {

  @Test
  void accessoriesBehavesLikeTrinketsAndQueuesAfterIt() {
    ISlotType trinkets = new SlotType.Builder("trinkets_custom")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("trinkets_custom")
        .build();
    ISlotType accessories = new SlotType.Builder("accessories_custom")
        .source(SlotSource.ACCESSORIES)
        .mappingIdentifier("accessories_custom")
        .order(1000)
        .build();

    List<String> order = SlotFinalizer.finalizeOrder(List.of(accessories, trinkets)).stream()
        .map(ISlotType::getIdentifier)
        .toList();

    assertEquals(List.of("trinkets_custom", "accessories_custom"), order);
    assertFalse(SlotSource.ACCESSORIES.usesOrderAnchors());
    assertFalse(SlotSource.ACCESSORIES.usesDirectTagAliases());
    assertTrue(SlotSource.ACCESSORIES.queueRank() > SlotSource.TRINKETS.queueRank());
  }
}
