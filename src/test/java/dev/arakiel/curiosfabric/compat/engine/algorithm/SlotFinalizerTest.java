package dev.arakiel.curiosfabric.compat.engine.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.common.slottype.SlotType;
import java.util.List;
import org.junit.jupiter.api.Test;

class SlotFinalizerTest {

  @Test
  void defaultSlotsRemainBeforeBridgeQueues() {
    ISlotType defaultRing = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .mappingIdentifier("ring")
        .build();
    ISlotType curiosCustom = new SlotType.Builder("curios_custom")
        .source(SlotSource.CURIOSFABRIC)
        .mappingIdentifier("curios_custom")
        .build();
    ISlotType neoforgeCustom = new SlotType.Builder("neoforgecurios_custom")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("neo_custom")
        .build();
    ISlotType trinketsCustom = new SlotType.Builder("trinkets_custom")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("trinkets_custom")
        .build();

    List<String> order = SlotFinalizer.finalizeOrder(
        List.of(trinketsCustom, neoforgeCustom, curiosCustom, defaultRing)).stream()
        .map(ISlotType::getIdentifier)
        .toList();

    assertEquals(
        List.of("ring", "curios_custom", "neoforgecurios_custom", "trinkets_custom"),
        order);
  }
}
