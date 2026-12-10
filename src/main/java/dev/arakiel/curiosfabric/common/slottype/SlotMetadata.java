package dev.arakiel.curiosfabric.common.slottype;

import dev.arakiel.curiosfabric.api.type.ISlotType;

public final class SlotMetadata {

  private SlotMetadata() {
  }

  public static String mappingIdentifier(ISlotType slot) {
    return slot instanceof SlotType concrete ? concrete.getMappingIdentifier() : slot.getIdentifier();
  }

  public static SlotSource source(ISlotType slot) {
    return slot instanceof SlotType concrete ? concrete.getSource() : SlotSource.CURIOSFABRIC;
  }

  public static boolean hasExplicitOrder(ISlotType slot) {
    return slot instanceof SlotType concrete && concrete.hasExplicitOrder();
  }
}
