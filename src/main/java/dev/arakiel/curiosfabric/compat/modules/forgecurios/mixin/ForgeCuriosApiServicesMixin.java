package dev.arakiel.curiosfabric.compat.modules.forgecurios.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.compat.modules.forgecurios.api.ForgeCuriosApiFacade;

/** Lazily installs the real foreign static API services before third-party callers observe null. */
@Mixin(targets = "top.theillusivec4.curios.api.CuriosApi", remap = false)
public class ForgeCuriosApiServicesMixin {

  @Shadow
  private static Object curiosHelper;

  @Shadow
  private static Object slotHelper;

  @Shadow
  private static Object iconHelper;

  @Inject(method = "getCuriosHelper", at = @At("RETURN"), cancellable = true, remap = false)
  private static void curiosfabric$getCuriosHelper(CallbackInfoReturnable<Object> result) {
    if (curiosHelper == null) {
      curiosHelper = ForgeCuriosApiFacade.createForeignCuriosHelper();
    }
    if (curiosHelper != null) {
      result.setReturnValue(curiosHelper);
    }
  }

  @Inject(method = "getSlotHelper", at = @At("RETURN"), cancellable = true, remap = false)
  private static void curiosfabric$getSlotHelper(CallbackInfoReturnable<Object> result) {
    if (slotHelper == null) {
      slotHelper = ForgeCuriosApiFacade.createForeignSlotHelper();
    }
    if (slotHelper != null) {
      result.setReturnValue(slotHelper);
    }
  }

  @Inject(method = "getIconHelper", at = @At("RETURN"), cancellable = true, remap = false)
  private static void curiosfabric$getIconHelper(CallbackInfoReturnable<Object> result) {
    if (!CuriosFabricConstants.IS_CLIENT) {
      return;
    }
    if (iconHelper == null) {
      iconHelper = ForgeCuriosApiFacade.createForeignIconHelper();
    }
    if (iconHelper != null) {
      result.setReturnValue(iconHelper);
    }
  }
}
