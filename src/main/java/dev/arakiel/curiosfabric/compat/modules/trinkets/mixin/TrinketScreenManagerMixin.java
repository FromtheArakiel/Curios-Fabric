package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Disables Trinkets' inventory UI while retaining its public slot and attachment APIs. */
@Mixin(targets = "eu.pb4.trinkets.impl.client.TrinketScreenManager",
    remap = false)
public class TrinketScreenManagerMixin {

  @Inject(method = "init", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$noInit(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(method = "close", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$noClose(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(method = "removeSelections", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$noSelections(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(method = "update", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$noUpdate(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$noTick(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(method = "drawForeground", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$noForeground(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$noBackground(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(method = "isClickInsideTrinketBounds", at = @At("HEAD"),
      cancellable = true, remap = false)
  private static void curiosfabric$noClickBounds(
      CallbackInfoReturnable<Boolean> callback) {
    callback.setReturnValue(false);
  }

  @Inject(method = "tryUpdateTrinketsSlot", at = @At("HEAD"),
      cancellable = true, remap = false)
  private static void curiosfabric$noSlotUpdate(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(method = "handleModifiedSlotClick", at = @At("HEAD"),
      cancellable = true, remap = false)
  private static void curiosfabric$noModifiedSlotClick(
      CallbackInfoReturnable<Boolean> callback) {
    callback.setReturnValue(false);
  }
}
