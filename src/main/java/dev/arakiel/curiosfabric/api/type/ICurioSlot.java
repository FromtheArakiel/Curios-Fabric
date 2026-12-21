package dev.arakiel.curiosfabric.api.type;

import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.extensions.ICurioSlotExtension;

/** Implemented by menu slots backed by Curios. */
public interface ICurioSlot {

  default String getId() {
    return this.getSlotContext().identifier();
  }

  ICurioSlotExtension getSlotExtension();

  SlotContext getSlotContext();
}
