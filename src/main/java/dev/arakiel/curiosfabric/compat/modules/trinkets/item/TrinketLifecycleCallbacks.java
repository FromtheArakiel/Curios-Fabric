package dev.arakiel.curiosfabric.compat.modules.trinkets.item;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.compat.modules.trinkets.runtime.TrinketsRuntimeIntegration;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.callback.TrinketCallback;
import eu.pb4.trinkets.api.event.TrinketEquipCallback;
import eu.pb4.trinkets.api.event.TrinketUnequipCallback;
import net.minecraft.world.item.ItemStack;

/** Re-emits Trinkets callbacks and global lifecycle events for Curios-owned stacks. */
final class TrinketLifecycleCallbacks {

  private TrinketLifecycleCallbacks() {
  }

  static void onEquip(SlotContext context, ItemStack stack) {
    TrinketSlotAccess access = access(context);
    if (access == null || context.entity() == null) {
      return;
    }
    try {
      TrinketCallback.getCallback(stack)
          .onEquip(stack, access, context.entity());
      TrinketEquipCallback.EVENT.invoker()
          .onEquip(stack, access, context.entity());
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets equip callback failed for {}", stack.getItem(), throwable);
    }
  }

  static void onUnequip(SlotContext context, ItemStack stack) {
    TrinketSlotAccess access = access(context);
    if (access == null || context.entity() == null) {
      return;
    }
    try {
      TrinketCallback.getCallback(stack)
          .onUnequip(stack, access, context.entity());
      TrinketUnequipCallback.EVENT.invoker()
          .onUnequip(stack, access, context.entity());
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets unequip callback failed for {}", stack.getItem(), throwable);
    }
  }

  static void onStateChange(
      SlotContext context, ItemStack previousStack, ItemStack currentStack) {
    TrinketSlotAccess access = access(context);
    if (access == null || context.entity() == null) {
      return;
    }
    try {
      TrinketCallback.getCallback(currentStack).onEquippedStackChanged(
          previousStack, currentStack, access, context.entity());
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets stack-change callback failed for {}",
          currentStack.getItem(), throwable);
    }
  }

  private static TrinketSlotAccess access(SlotContext context) {
    return context == null || context.entity() == null
        ? null
        : TrinketsRuntimeIntegration.slotAccess(
            context.entity(), context.identifier(), context.index(), context.cosmetic());
  }
}
