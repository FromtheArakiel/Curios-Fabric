package dev.arakiel.curiosfabric.api.common.inventory;

import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.common.inventory.ItemStackHandler;
import java.util.Objects;
import net.minecraft.world.item.ItemStack;

/** Loader-neutral resource snapshot over a dynamic Curios stack handler. */
public class CuriosResourceHandler extends ItemStackHandler {

  final IDynamicStackHandler curioStacks;

  public CuriosResourceHandler(IDynamicStackHandler curioStacks) {
    super(curioStacks.getSlots());
    this.curioStacks = curioStacks;
    for (int i = 0; i < curioStacks.getSlots(); i++) {
      this.stacks.set(i, curioStacks.getStackInSlot(i));
    }
  }

  @Override
  protected int getStackLimit(int index, ItemStack stack) {
    Objects.checkIndex(index, this.getSlots());
    return this.curioStacks.getSlotLimit(index);
  }

  @Override
  public boolean isItemValid(int index, ItemStack stack) {
    Objects.checkIndex(index, this.getSlots());
    return this.curioStacks.isItemValid(index, stack);
  }

  @Override
  protected void onContentsChanged(int index, ItemStack previousContents) {
    Objects.checkIndex(index, this.getSlots());
    this.curioStacks.setStackInSlot(index, this.stacks.get(index));
    this.curioStacks.setPreviousStackInSlot(index, previousContents.copy());
  }
}
