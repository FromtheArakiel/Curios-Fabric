package dev.arakiel.curiosfabric.api.type.inventory;

import javax.annotation.Nonnull;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.common.inventory.IItemHandlerModifiable;

public interface IDynamicStackHandler extends IItemHandlerModifiable {

  void setStackInSlot(int slot, @Nonnull ItemStack stack);

  @Nonnull
  ItemStack getStackInSlot(int slot);

  void setPreviousStackInSlot(int slot, @Nonnull ItemStack stack);

  ItemStack getPreviousStackInSlot(int slot);

  int getSlots();

  void grow(int amount);

  void shrink(int amount);

  CompoundTag serializeNBT();

  void deserializeNBT(CompoundTag nbt);
}
