package dev.arakiel.curiosfabric.common.inventory.container;

import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.type.ICuriosMenu;
import dev.arakiel.curiosfabric.common.CuriosFabricRegistry;
import dev.arakiel.curiosfabric.common.inventory.CurioEquipTargeting;
import dev.arakiel.curiosfabric.common.inventory.CurioSlot;
import dev.arakiel.curiosfabric.common.inventory.CuriosVisibleSlots;
import java.util.List;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Independent 54-slot Curios list opened by the Gemini tab. */
public class CuriosTabMenu extends AbstractContainerMenu implements ICuriosMenu {

  private final Player player;
  private List<CuriosVisibleSlots.Entry> allSlots = List.of();
  private int currentPage;
  private int totalPages;
  private int rows;
  private int layoutRevision;

  public CuriosTabMenu(int containerId, Inventory playerInventory, int requestedPage) {
    super(CuriosFabricRegistry.CURIO_TAB_MENU.get(), containerId);
    this.player = playerInventory.player;
    this.rebuildSlots(requestedPage);
  }

  private void rebuildSlots(int requestedPage) {
    this.rebuildSlots(CuriosVisibleSlots.collect(this.player), requestedPage);
  }

  private void rebuildSlots(
      List<CuriosVisibleSlots.Entry> discovered, int requestedPage) {
    this.allSlots = discovered;
    this.totalPages = CuriosTabLayout.pageCount(allSlots.size());
    this.currentPage = Math.max(0, Math.min(requestedPage, totalPages - 1));
    List<CuriosVisibleSlots.Entry> pageEntries =
        CuriosVisibleSlots.page(allSlots, currentPage);
    this.rows = CuriosTabLayout.rows(pageEntries.size());
    this.resetQuickCraft();
    this.slots.clear();
    this.lastSlots.clear();
    this.remoteSlots.clear();

    int playerInventoryY = CuriosTabLayout.playerInventoryY(rows);
    for (int row = 0; row < 3; row++) {
      for (int column = 0; column < CuriosTabLayout.COLUMNS; column++) {
        addSlot(new Slot(player.getInventory(), 9 + row * CuriosTabLayout.COLUMNS + column,
            CuriosTabLayout.SLOT_START_X + column * CuriosTabLayout.SLOT_SPACING,
            playerInventoryY + row * CuriosTabLayout.SLOT_SPACING));
      }
    }

    int hotbarY = CuriosTabLayout.playerHotbarY(rows);
    for (int column = 0; column < CuriosTabLayout.COLUMNS; column++) {
      addSlot(new Slot(player.getInventory(), column,
          CuriosTabLayout.SLOT_START_X + column * CuriosTabLayout.SLOT_SPACING, hotbarY));
    }

    for (int pageIndex = 0; pageIndex < pageEntries.size(); pageIndex++) {
      CuriosVisibleSlots.Entry entry = pageEntries.get(pageIndex);
      int column = pageIndex % CuriosTabLayout.COLUMNS;
      int row = pageIndex / CuriosTabLayout.COLUMNS;
      addSlot(new CurioSlot(
          player,
          entry.stacks(),
          entry.index(),
          entry.identifier(),
          CuriosTabLayout.SLOT_START_X + column * CuriosTabLayout.SLOT_SPACING,
          CuriosTabLayout.SLOT_START_Y + row * CuriosTabLayout.SLOT_SPACING,
          entry.stacksHandler().getRenders(),
          entry.stacksHandler().getActiveStates(),
          entry.stacksHandler().canToggleRendering(),
          false,
          false));
    }
    this.layoutRevision++;
  }

  @Override
  public void resetSlots() {
    List<CuriosVisibleSlots.Entry> discovered =
        CuriosVisibleSlots.collect(this.player);
    if (CuriosVisibleSlots.sameLayout(this.allSlots, discovered)) {
      return;
    }
    this.rebuildSlots(discovered, this.currentPage);
  }

  public int currentPage() {
    return currentPage;
  }

  public int totalPages() {
    return totalPages;
  }

  public int rows() {
    return rows;
  }

  public int layoutRevision() {
    return layoutRevision;
  }

  @Nonnull
  @Override
  public ItemStack quickMoveStack(@Nonnull Player player, int index) {
    if (index < 0 || index >= slots.size()) {
      return ItemStack.EMPTY;
    }
    Slot slot = slots.get(index);
    if (!slot.hasItem()) {
      return ItemStack.EMPTY;
    }

    ItemStack stack = slot.getItem();
    ItemStack original = stack.copy();
    if (index < CuriosTabLayout.PLAYER_INVENTORY_SLOTS) {
      if (!moveToCurioSlots(stack)) {
        return ItemStack.EMPTY;
      }
    } else if (!moveItemStackTo(
        stack, 0, CuriosTabLayout.PLAYER_INVENTORY_SLOTS, true)) {
      return ItemStack.EMPTY;
    }

    if (stack.isEmpty()) {
      slot.set(ItemStack.EMPTY);
    } else {
      slot.setChanged();
    }
    if (stack.getCount() == original.getCount()) {
      return ItemStack.EMPTY;
    }
    slot.onTake(player, stack);
    return original;
  }

  private boolean moveToCurioSlots(ItemStack stack) {
    var selected = CurioEquipTargeting.selectQuickMoveTarget(
        this.allSlots,
        CuriosVisibleSlots.Entry::identifier,
        entry -> this.canMergeInto(entry, stack),
        entry -> entry.stacks().getStackInSlot(entry.index()).isEmpty()
            && entry.stacks().isItemValid(entry.index(), stack));
    if (selected.isEmpty()) {
      return false;
    }

    CuriosVisibleSlots.Entry target = selected.get();
    ItemStack remainder = target.stacks().insertItem(target.index(), stack.copy(), false);
    int moved = stack.getCount() - remainder.getCount();
    if (moved <= 0) {
      return false;
    }
    stack.setCount(remainder.getCount());
    return true;
  }

  private boolean canMergeInto(CuriosVisibleSlots.Entry entry, ItemStack stack) {
    ItemStack existing = entry.stacks().getStackInSlot(entry.index());
    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(stack, existing)
        || !entry.stacks().isItemValid(entry.index(), stack)) {
      return false;
    }
    int maxSize = Math.min(entry.stacks().getSlotLimit(entry.index()),
        stack.getMaxStackSize());
    return existing.getCount() < maxSize;
  }

  @Override
  public boolean stillValid(@Nonnull Player player) {
    return player == this.player && player.isAlive()
        && CuriosApi.getCuriosInventory(player).isPresent();
  }
}
