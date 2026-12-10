package dev.arakiel.curiosfabric.common.inventory;

import java.util.function.Function;
import javax.annotation.Nonnull;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.event.CurioEquipEvent;
import dev.arakiel.curiosfabric.api.event.CurioUnequipEvent;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.common.event.CuriosEventBus;
import dev.arakiel.curiosfabric.common.event.EventResult;

public class DynamicStackHandler extends ItemStackHandler implements IDynamicStackHandler {

  protected NonNullList<ItemStack> previousStacks;
  protected Function<Integer, SlotContext> ctxBuilder;

  public DynamicStackHandler(int size, Function<Integer, SlotContext> ctxBuilder) {
    super(size);
    this.previousStacks = NonNullList.withSize(size, ItemStack.EMPTY);
    this.ctxBuilder = ctxBuilder;
  }

  @Override
  public void setPreviousStackInSlot(int slot, @Nonnull ItemStack stack) {
    this.validateSlotIndex(slot);
    this.previousStacks.set(slot, stack);
    this.onContentsChanged(slot);
  }

  @Nonnull
  @Override
  public ItemStack getPreviousStackInSlot(int slot) {
    this.validateSlotIndex(slot);
    return this.previousStacks.get(slot);
  }

  @Override
  public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
    SlotContext context = this.ctxBuilder.apply(slot);
    CurioEquipEvent event = new CurioEquipEvent(stack, context);
    CuriosEventBus.post(event);
    EventResult result = event.getResult();
    if (result == EventResult.DENY) {
      return false;
    }
    return result == EventResult.ALLOW
        || CuriosApi.isStackValid(context, stack)
        && CuriosApi.getCurio(stack).map(curio -> curio.canEquip(context)).orElse(true)
        && super.isItemValid(slot, stack);
  }

  @Nonnull
  @Override
  public ItemStack extractItem(int slot, int amount, boolean simulate) {
    ItemStack existing = this.stacks.get(slot);
    SlotContext context = this.ctxBuilder.apply(slot);
    CurioUnequipEvent event = new CurioUnequipEvent(existing, context);
    CuriosEventBus.post(event);
    EventResult result = event.getResult();
    if (result == EventResult.DENY) {
      return ItemStack.EMPTY;
    }
    boolean creative = context.entity() instanceof Player player && player.isCreative();
    if (result != EventResult.ALLOW
        && (!existing.isEmpty() && !creative && EnchantmentHelper.hasBindingCurse(existing)
            || !CuriosApi.getCurio(existing)
                .map(curio -> curio.canUnequip(context)).orElse(true))) {
      return ItemStack.EMPTY;
    }
    return super.extractItem(slot, amount, simulate);
  }

  @Override
  public void grow(int amount) {
    this.stacks = resize(this.stacks.size() + amount, this.stacks);
    this.previousStacks = resize(this.previousStacks.size() + amount, this.previousStacks);
  }

  @Override
  public void shrink(int amount) {
    this.stacks = resize(this.stacks.size() - amount, this.stacks);
    this.previousStacks = resize(this.previousStacks.size() - amount, this.previousStacks);
  }

  private static NonNullList<ItemStack> resize(int size, NonNullList<ItemStack> stacks) {
    NonNullList<ItemStack> result =
        NonNullList.withSize(Math.max(0, size), ItemStack.EMPTY);
    for (int index = 0; index < result.size() && index < stacks.size(); index++) {
      result.set(index, stacks.get(index));
    }
    return result;
  }
}
