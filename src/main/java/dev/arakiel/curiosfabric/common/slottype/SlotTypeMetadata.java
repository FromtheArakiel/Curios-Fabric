package dev.arakiel.curiosfabric.common.slottype;

import java.util.OptionalInt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import dev.arakiel.curiosfabric.api.type.ISlotType;

/** Internal metadata retained for source-aware compatibility behavior. */
public final class SlotTypeMetadata {

  private SlotTypeMetadata() {
  }

  public static String mappingId(ISlotType slot) {
    return slot instanceof SlotType concrete ? concrete.getMappingIdentifier() : slot.getId();
  }

  public static SlotSource source(ISlotType slot) {
    return slot instanceof SlotType concrete ? concrete.getSource() : SlotSource.CURIOSFABRIC;
  }

  public static OptionalInt explicitOrder(ISlotType slot) {
    return slot instanceof SlotType concrete
        ? concrete.getOrderOptional()
        : OptionalInt.of(slot.getOrder());
  }

  public static CompoundTag writeNbt(ISlotType slot) {
    if (slot instanceof SlotType concrete) {
      return concrete.writeNbt();
    }
    return (CompoundTag) ISlotType.CODEC.encodeStart(NbtOps.INSTANCE, slot)
        .result()
        .orElseGet(CompoundTag::new);
  }
}
