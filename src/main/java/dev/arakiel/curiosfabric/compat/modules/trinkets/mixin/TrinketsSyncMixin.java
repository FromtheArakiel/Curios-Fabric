package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops Trinkets' own inventory synchronization.
 *
 * <p>Trinkets sync code casts the public attachment back to its concrete
 * {@code LivingEntityTrinketAttachment}, while this bridge deliberately returns a Curios-backed
 * {@code TrinketAttachment}. Curios already owns inventory synchronization and the Trinkets UI is
 * disabled, so the upstream sync must not run.</p>
 */
@Mixin(targets = "eu.pb4.trinkets.impl.TrinketsMain", remap = false)
public abstract class TrinketsSyncMixin {

  @Inject(
      method = "syncSlots(Lnet/minecraft/server/level/ServerPlayer;Z)V",
      at = @At("HEAD"),
      cancellable = true,
      remap = false)
  private static void curiosfabric$disableInventorySync(CallbackInfo callback) {
    callback.cancel();
  }
}
