package dev.arakiel.curiosfabric.compat.contribution.slot;

import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import dev.arakiel.curiosfabric.common.slottype.SlotTypeMetadata;

/** A bridge-owned slot definition ready for final coordination. */
public record SlotCandidate(
    SlotCandidateKey key,
    String instanceId,
    String mappingId,
    SlotSource source,
    boolean nativeSlot,
    ISlotType slotType) {

  public SlotCandidate {
    if (key == null || instanceId == null || instanceId.isBlank()
        || mappingId == null || mappingId.isBlank() || source == null || slotType == null) {
      throw new IllegalArgumentException("slot candidate fields must not be null or blank");
    }
    if (!instanceId.equals(slotType.getIdentifier())) {
      throw new IllegalArgumentException("instanceId does not match the slot type identifier");
    }
    if (!mappingId.equals(SlotTypeMetadata.mappingId(slotType))) {
      throw new IllegalArgumentException("mappingId does not match the slot type mapping");
    }
    if (source != SlotTypeMetadata.source(slotType)) {
      throw new IllegalArgumentException("source does not match the slot type source");
    }
  }
}
