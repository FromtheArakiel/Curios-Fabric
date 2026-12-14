package dev.arakiel.curiosfabric.compat.modules.accessories;

import io.wispforest.accessories.api.slot.SlotReference;

/**
 * Resolves mod-prefixed Accessories slots to the built-in helpers used by the default renderer.
 */
final class AccessoriesRendererSlots {

  private AccessoriesRendererSlots() {
  }

  static SlotReference defaultRendererReference(SlotReference reference) {
    String helperSlot = defaultRendererSlot(reference.slotName());
    if (helperSlot.equals(reference.slotName())) {
      return reference;
    }
    return SlotReference.of(reference.entity(), helperSlot, reference.slot());
  }

  static String defaultRendererSlot(String slotName) {
    if (slotName != null && slotName.endsWith("_cape")) {
      return "cape";
    }
    return slotName;
  }
}
