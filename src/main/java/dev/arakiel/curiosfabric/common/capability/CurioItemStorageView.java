package dev.arakiel.curiosfabric.common.capability;

import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.type.inventory.IItemHandler;
import dev.arakiel.gemini.capability.ItemStorageView;

/** Gemini's generic transfer view over the component-backed equipped-curio handler. */
final class CurioItemStorageView implements ItemStorageView {

  private final IItemHandler delegate;

  CurioItemStorageView(IItemHandler delegate) {
    this.delegate = delegate;
  }

  @Override
  public int slots() {
    return this.delegate.getSlots();
  }

  @Override
  public ItemStack getSlot(int slot) {
    return this.delegate.getStackInSlot(slot);
  }

  @Override
  public int slotLimit(int slot) {
    return this.delegate.getSlotLimit(slot);
  }

  @Override
  public boolean isValid(int slot, ItemStack stack) {
    return this.delegate.isItemValid(slot, stack);
  }

  @Override
  public ItemStack insert(int slot, ItemStack stack, boolean simulate) {
    return this.delegate.insertItem(slot, stack, simulate);
  }

  @Override
  public ItemStack extract(int slot, int amount, boolean simulate) {
    return this.delegate.extractItem(slot, amount, simulate);
  }
}
