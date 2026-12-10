package dev.arakiel.curiosfabric.common.inventory;

import javax.annotation.Nonnull;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public class ItemStackHandler implements IItemHandlerModifiable {

  protected NonNullList<ItemStack> stacks;

  public ItemStackHandler() {
    this(1);
  }

  public ItemStackHandler(int size) {
    this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
  }

  public ItemStackHandler(NonNullList<ItemStack> stacks) {
    this.stacks = stacks;
  }

  public void setSize(int size) {
    this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
  }

  public NonNullList<ItemStack> getStacks() {
    return this.stacks;
  }

  @Override
  public int getSlots() {
    return this.stacks.size();
  }

  @Nonnull
  @Override
  public ItemStack getStackInSlot(int slot) {
    this.validateSlotIndex(slot);
    return this.stacks.get(slot);
  }

  @Nonnull
  @Override
  public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
    if (stack.isEmpty() || !this.isItemValid(slot, stack)) {
      return stack;
    }
    this.validateSlotIndex(slot);
    ItemStack existing = this.stacks.get(slot);
    int limit = this.getStackLimit(slot, stack);
    if (!existing.isEmpty()) {
      if (!ItemStack.isSameItemSameTags(stack, existing)) {
        return stack;
      }
      limit -= existing.getCount();
    }
    if (limit <= 0) {
      return stack;
    }
    boolean reachedLimit = stack.getCount() > limit;
    if (!simulate) {
      if (existing.isEmpty()) {
        this.stacks.set(slot, reachedLimit ? copyWithCount(stack, limit) : stack);
      } else {
        existing.grow(reachedLimit ? limit : stack.getCount());
      }
      this.onContentsChanged(slot);
    }
    return reachedLimit ? copyWithCount(stack, stack.getCount() - limit) : ItemStack.EMPTY;
  }

  @Nonnull
  @Override
  public ItemStack extractItem(int slot, int amount, boolean simulate) {
    if (amount == 0) {
      return ItemStack.EMPTY;
    }
    this.validateSlotIndex(slot);
    ItemStack existing = this.stacks.get(slot);
    if (existing.isEmpty()) {
      return ItemStack.EMPTY;
    }
    int toExtract = Math.min(amount, existing.getMaxStackSize());
    if (existing.getCount() <= toExtract) {
      if (!simulate) {
        this.stacks.set(slot, ItemStack.EMPTY);
        this.onContentsChanged(slot);
        return existing;
      }
      return existing.copy();
    }
    if (!simulate) {
      this.stacks.set(slot, copyWithCount(existing, existing.getCount() - toExtract));
      this.onContentsChanged(slot);
    }
    return copyWithCount(existing, toExtract);
  }

  @Override
  public int getSlotLimit(int slot) {
    return 64;
  }

  protected int getStackLimit(int slot, @Nonnull ItemStack stack) {
    return Math.min(this.getSlotLimit(slot), stack.getMaxStackSize());
  }

  @Override
  public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
    return true;
  }

  @Override
  public void setStackInSlot(int slot, @Nonnull ItemStack stack) {
    this.validateSlotIndex(slot);
    if (ItemStack.matches(this.stacks.get(slot), stack)) {
      return;
    }
    this.stacks.set(slot, stack);
    this.onContentsChanged(slot);
  }

  protected void validateSlotIndex(int slot) {
    if (slot < 0 || slot >= this.stacks.size()) {
      throw new RuntimeException(
          "Slot " + slot + " not in valid range - [0," + this.stacks.size() + ")");
    }
  }

  protected void onContentsChanged(int slot) {
  }

  protected void onLoad() {
  }

  private static ItemStack copyWithCount(ItemStack stack, int count) {
    ItemStack copy = stack.copy();
    copy.setCount(count);
    return copy;
  }

  public CompoundTag serializeNBT() {
    ListTag items = new ListTag();
    for (int index = 0; index < this.stacks.size(); index++) {
      if (!this.stacks.get(index).isEmpty()) {
        CompoundTag itemTag = new CompoundTag();
        itemTag.putInt("Slot", index);
        this.stacks.get(index).save(itemTag);
        items.add(itemTag);
      }
    }
    CompoundTag result = new CompoundTag();
    result.put("Items", items);
    result.putInt("Size", this.stacks.size());
    return result;
  }

  public void deserializeNBT(CompoundTag nbt) {
    this.setSize(nbt.contains("Size", Tag.TAG_INT) ? nbt.getInt("Size") : this.stacks.size());
    ListTag items = nbt.getList("Items", Tag.TAG_COMPOUND);
    for (int index = 0; index < items.size(); index++) {
      CompoundTag itemTag = items.getCompound(index);
      int slot = itemTag.getInt("Slot");
      if (slot >= 0 && slot < this.stacks.size()) {
        this.stacks.set(slot, ItemStack.of(itemTag));
      }
    }
    this.onLoad();
  }
}
