package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import dev.arakiel.curiosfabric.compat.modules.trinkets.api.TrinketsApiFacade;
import eu.pb4.trinkets.api.TrinketAttachment;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Redirects Trinkets attachment lookup to the Curios-backed live view. */
@Mixin(targets = "eu.pb4.trinkets.api.TrinketsApi", remap = false)
public class TrinketsApiMixin {

  @Inject(method = "getAttachment", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$getAttachment(
      LivingEntity entity, CallbackInfoReturnable<TrinketAttachment> callback) {
    if (entity == null) {
      return;
    }
    TrinketAttachment bridged = TrinketsApiFacade.attachment(entity);
    if (bridged != null) {
      callback.setReturnValue(bridged);
    }
  }
}
