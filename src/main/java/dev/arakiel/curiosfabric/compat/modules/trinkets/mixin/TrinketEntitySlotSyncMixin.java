package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops Trinkets from broadcasting its own slot state after data reloads. */
@Mixin(targets = "eu.pb4.trinkets.impl.data.EntitySlotLoader", remap = false)
public abstract class TrinketEntitySlotSyncMixin {

  @Inject(
      method = "sync(Lnet/minecraft/server/level/ServerPlayer;)V",
      at = @At("HEAD"),
      cancellable = true,
      remap = false)
  private static void curiosfabric$disableSinglePlayerSync(CallbackInfo callback) {
    callback.cancel();
  }

  @Inject(
      method = "sync(Ljava/util/List;)V",
      at = @At("HEAD"),
      cancellable = true,
      remap = false)
  private static void curiosfabric$disablePlayerListSync(CallbackInfo callback) {
    callback.cancel();
  }
}
