package dev.arakiel.curiosfabric.api.common.inventory;

import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IItemHandler;

/**
 * Loader-neutral item transfer view over a dynamic Curios stack handler.
 */
public class CuriosResourceHandler implements IItemHandler {

  private final IDynamicStackHandler curioStacks;

  public CuriosResourceHandler(IDynamicStackHandler curioStacks) {
    this.curioStacks = curioStacks;
  }

  @Override
  public int getSlots() {
    return this.curioStacks.getSlots();
  }

  @Override
  public ItemStack getStackInSlot(int slot) {
    return this.curioStacks.getStackInSlot(slot);
  }

  @Override
  public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
    return this.curioStacks.insertItem(slot, stack, simulate);
  }

  @Override
  public ItemStack extractItem(int slot, int amount, boolean simulate) {
    return this.curioStacks.extractItem(slot, amount, simulate);
  }

  @Override
  public int getSlotLimit(int slot) {
    return this.curioStacks.getSlotLimit(slot);
  }

  @Override
  public boolean isItemValid(int slot, ItemStack stack) {
    return this.curioStacks.isItemValid(slot, stack);
  }
}
