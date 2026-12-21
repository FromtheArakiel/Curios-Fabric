package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps Trinkets from adding its own dynamic slots to the vanilla inventory menu. */
@Mixin(value = InventoryMenu.class, priority = 2000)
public abstract class TrinketPlayerScreenHandlerMixin {

  @Inject(method = "trinkets$updateTrinketSlots(Z)V", at = @At("HEAD"),
      cancellable = true, remap = false)
  private void curiosfabric$keepVanillaPlayerMenu(
      boolean slotsChanged, CallbackInfo callback) {
    callback.cancel();
  }
}
