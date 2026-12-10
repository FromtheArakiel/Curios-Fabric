package dev.arakiel.curiosfabric.api.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.common.event.EventResult;

public class CurioUnequipEvent {

  private final SlotContext slotContext;
  private final ItemStack stack;
  private EventResult result = EventResult.DEFAULT;

  public CurioUnequipEvent(ItemStack stack, SlotContext slotContext) {
    this.slotContext = slotContext;
    this.stack = stack;
  }

  public LivingEntity getEntity() {
    return this.slotContext.entity();
  }

  public SlotContext getSlotContext() {
    return this.slotContext;
  }

  public ItemStack getStack() {
    return this.stack;
  }

  public EventResult getResult() {
    return this.result;
  }

  public void setResult(EventResult result) {
    this.result = result;
  }
}
