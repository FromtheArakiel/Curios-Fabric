package dev.arakiel.curiosfabric.compat.modules.neoforgecurios.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.compat.modules.neoforgecurios.api.NeoforgeCuriosApiFacade;
import top.theillusivec4.curios.api.type.util.ICuriosHelper;
import top.theillusivec4.curios.api.type.util.IIconHelper;
import top.theillusivec4.curios.api.type.util.ISlotHelper;

/** Lazily installs the real foreign static API services before third-party callers observe null. */
@Mixin(targets = "top.theillusivec4.curios.api.CuriosApi", remap = false)
public class NeoforgeCuriosApiServicesMixin {

  @Shadow
  private static ICuriosHelper curiosHelper;

  @Shadow
  private static ISlotHelper slotHelper;

  @Shadow
  private static IIconHelper iconHelper;

  @Inject(method = "getCuriosHelper", at = @At("RETURN"), cancellable = true, remap = false)
  private static void curiosfabric$getCuriosHelper(
      CallbackInfoReturnable<ICuriosHelper> result) {
    if (curiosHelper == null) {
      curiosHelper = (ICuriosHelper) NeoforgeCuriosApiFacade.createForeignCuriosHelper();
    }
    if (curiosHelper != null) {
      result.setReturnValue(curiosHelper);
    }
  }

  @Inject(method = "getSlotHelper", at = @At("RETURN"), cancellable = true, remap = false)
  private static void curiosfabric$getSlotHelper(
      CallbackInfoReturnable<ISlotHelper> result) {
    if (slotHelper == null) {
      slotHelper = (ISlotHelper) NeoforgeCuriosApiFacade.createForeignSlotHelper();
    }
    if (slotHelper != null) {
      result.setReturnValue(slotHelper);
    }
  }

  @Inject(method = "getIconHelper", at = @At("RETURN"), cancellable = true, remap = false)
  private static void curiosfabric$getIconHelper(
      CallbackInfoReturnable<IIconHelper> result) {
    if (!CuriosFabricConstants.IS_CLIENT) {
      return;
    }
    if (iconHelper == null) {
      iconHelper = (IIconHelper) NeoforgeCuriosApiFacade.createForeignIconHelper();
    }
    if (iconHelper != null) {
      result.setReturnValue(iconHelper);
    }
  }
}
