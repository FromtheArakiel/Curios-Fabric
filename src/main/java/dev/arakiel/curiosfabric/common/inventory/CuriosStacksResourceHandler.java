package dev.arakiel.curiosfabric.common.inventory;

import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.event.CurioCanEquipEvent;
import dev.arakiel.curiosfabric.api.event.CurioCanUnequipEvent;
import dev.arakiel.curiosfabric.api.event.CuriosEventBus;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import java.util.Objects;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Loader-neutral resource handler backing a Curios slot type. */
public class CuriosStacksResourceHandler extends ItemStackHandler
    implements IDynamicStackHandler {

  protected final ISlotType slotType;
  protected final @Nullable LivingEntity livingEntity;
  protected NonNullList<Boolean> renderable;
  protected NonNullList<Boolean> active;
  protected NonNullList<ItemStack> previousStacks;
  protected NonNullList<Boolean> previousActive;
  protected final boolean isCosmetic;

  public CuriosStacksResourceHandler(
      ISlotType slotType, @Nullable LivingEntity livingEntity, boolean isCosmetic) {
    this(slotType, livingEntity, isCosmetic,
        NonNullList.withSize(slotType.getSize(), ItemStack.EMPTY));
  }

  public CuriosStacksResourceHandler(
      ISlotType slotType,
      @Nullable LivingEntity livingEntity,
      boolean isCosmetic,
      NonNullList<ItemStack> stacks) {
    super(stacks);
    this.slotType = Objects.requireNonNull(slotType, "slotType");
    this.livingEntity = livingEntity;
    this.isCosmetic = isCosmetic;
    int size = slotType.getSize();
    this.renderable = NonNullList.withSize(size, true);
    this.active = NonNullList.withSize(size, true);
    this.previousActive = NonNullList.withSize(size, true);
    this.previousStacks = NonNullList.withSize(size, ItemStack.EMPTY);
  }

  public void setSize(int size) {
    if (size < 0) {
      throw new IllegalArgumentException("size must not be negative");
    }
    int currentSize = this.getSlots();
    if (currentSize == size) {
      return;
    }
    NonNullList<ItemStack> resizedStacks = NonNullList.withSize(size, ItemStack.EMPTY);
    NonNullList<ItemStack> resizedPrevious = NonNullList.withSize(size, ItemStack.EMPTY);
    NonNullList<Boolean> resizedRenders = NonNullList.withSize(size, true);
    NonNullList<Boolean> resizedActives = NonNullList.withSize(size, true);
    NonNullList<Boolean> resizedPreviousActives = NonNullList.withSize(size, true);
    for (int i = 0; i < size && i < currentSize; i++) {
      resizedStacks.set(i, this.stacks.get(i));
      resizedPrevious.set(i, this.previousStacks.get(i));
      resizedRenders.set(i, this.renderable.get(i));
      resizedActives.set(i, this.active.get(i));
      resizedPreviousActives.set(i, this.previousActive.get(i));
    }
    this.stacks = resizedStacks;
    this.previousStacks = resizedPrevious;
    this.renderable = resizedRenders;
    this.active = resizedActives;
    this.previousActive = resizedPreviousActives;
  }

  public SlotContext getSlotContext(int index) {
    return new SlotContext(
        this.slotType.getId(),
        this.livingEntity,
        index,
        this.isCosmetic,
        this.isRendering(index));
  }

  public boolean isRendering(int index) {
    Objects.checkIndex(index, this.getSlots());
    return this.renderable.get(index);
  }

  public NonNullList<Boolean> getRenders() {
    return this.renderable;
  }

  public boolean isActive(int index) {
    Objects.checkIndex(index, this.getSlots());
    return this.active.get(index);
  }

  public NonNullList<Boolean> getActiveStates() {
    return this.active;
  }

  public NonNullList<Boolean> getPreviousActive() {
    return this.previousActive;
  }

  @Override
  public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
    SlotContext context = this.getSlotContext(slot);
    boolean originalResult = CuriosApi.isStackValid(context, stack)
        && CuriosApi.getCurio(stack)
            .map(curio -> curio.canEquip(context))
            .orElse(true);
    CurioCanEquipEvent event = new CurioCanEquipEvent(stack, context, originalResult);
    CuriosEventBus.post(event);
    TriState result = event.getEquipResult();
    return result == TriState.DEFAULT && originalResult || result == TriState.TRUE;
  }

  @Override
  public @Nonnull ItemStack extractItem(int slot, int amount, boolean simulate) {
    ItemStack existing = this.stacks.get(slot);
    SlotContext context = this.getSlotContext(slot);
    boolean creative = context.entity() instanceof Player player && player.isCreative();
    boolean originalResult =
        existing.isEmpty()
            || creative
            || !EnchantmentHelper.has(existing, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)
                && CuriosApi.getCurio(existing)
                    .map(curio -> curio.canUnequip(context))
                    .orElse(true);
    CurioCanUnequipEvent event =
        new CurioCanUnequipEvent(existing, context, originalResult);
    CuriosEventBus.post(event);
    TriState result = event.getUnequipResult();
    if ((result != TriState.DEFAULT || !originalResult) && result != TriState.TRUE) {
      return ItemStack.EMPTY;
    }
    return super.extractItem(slot, amount, simulate);
  }

  @Override
  public void setStackInSlot(int slot, @Nonnull ItemStack stack) {
    this.validateSlotIndex(slot);
    ItemStack oldContents = this.stacks.set(slot, stack);
    this.onContentsChanged(slot, oldContents);
  }

  @Override
  public void setPreviousStackInSlot(int slot, @Nonnull ItemStack stack) {
    Objects.checkIndex(slot, this.getSlots());
    this.previousStacks.set(slot, stack);
  }

  @Override
  public ItemStack getPreviousStackInSlot(int slot) {
    Objects.checkIndex(slot, this.getSlots());
    return this.previousStacks.get(slot);
  }

  @Override
  public int getSlots() {
    return this.stacks.size();
  }

  @Override
  public void grow(int amount) {
    this.setSize(this.getSlots() + amount);
  }

  @Override
  public void shrink(int amount) {
    this.setSize(Math.max(0, this.getSlots() - amount));
  }
}
