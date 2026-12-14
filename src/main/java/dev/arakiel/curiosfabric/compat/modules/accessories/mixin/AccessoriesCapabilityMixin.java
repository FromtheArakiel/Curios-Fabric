package dev.arakiel.curiosfabric.compat.modules.accessories.mixin;

import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.compat.modules.accessories.api.AccessoriesCapabilityFacade;
import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Wraps the initialized Accessories capability in the CuriosFabric inventory view.
 *
 * <p>The original lookup must run first so Accessories creates and initializes its real Holder
 * attachment. Replacing the capability at HEAD left that attachment null.</p>
 */
@Mixin(AccessoriesCapability.class)
public interface AccessoriesCapabilityMixin {

  @Inject(method = "get", at = @At("RETURN"), cancellable = true)
  private static void curiosfabric$useCuriosFabricInventory(
      LivingEntity entity, CallbackInfoReturnable<AccessoriesCapability> callback) {
    AccessoriesCapability upstream = callback.getReturnValue();
    if (entity != null
        && upstream != null
        && !(upstream instanceof AccessoriesCapabilityFacade)
        && CuriosApi.getCuriosInventory(entity).isPresent()) {
      callback.setReturnValue(AccessoriesCapabilityFacade.of(entity, upstream));
    }
  }
}
