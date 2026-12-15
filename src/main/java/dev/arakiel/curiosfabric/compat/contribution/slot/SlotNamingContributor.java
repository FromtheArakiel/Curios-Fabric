package dev.arakiel.curiosfabric.compat.contribution.slot;

import dev.arakiel.curiosfabric.api.type.SlotSource;

/** Resolves a slot's theoretical language key while preserving its source semantics. */
public interface SlotNamingContributor {

  String translationKey(String slotId, String mappingId, SlotSource source);

  /**
   * Optional legacy header key supplied by an upstream provider for a bridged slot.
   */
  default String modifierTranslationKey(String slotId, String mappingId, SlotSource source) {
    return null;
  }
}
