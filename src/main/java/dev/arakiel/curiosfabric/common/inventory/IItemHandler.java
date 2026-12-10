package dev.arakiel.curiosfabric.common.inventory;

import net.minecraft.world.item.ItemStack;

/**
 * Loader-independent item handler contract used internally on Fabric.
 */
public interface IItemHandler {

  int getSlots();

  ItemStack getStackInSlot(int slot);

  ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

  ItemStack extractItem(int slot, int amount, boolean simulate);

  int getSlotLimit(int slot);

  boolean isItemValid(int slot, ItemStack stack);
}
