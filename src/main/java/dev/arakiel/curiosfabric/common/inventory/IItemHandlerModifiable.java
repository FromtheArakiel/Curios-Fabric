package dev.arakiel.curiosfabric.common.inventory;

import net.minecraft.world.item.ItemStack;

public interface IItemHandlerModifiable extends IItemHandler {

  void setStackInSlot(int slot, ItemStack stack);
}
