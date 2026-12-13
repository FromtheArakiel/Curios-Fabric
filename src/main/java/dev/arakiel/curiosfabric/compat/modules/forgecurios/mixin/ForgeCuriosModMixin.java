package dev.arakiel.curiosfabric.compat.modules.forgecurios.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import dev.arakiel.curiosfabric.compat.CompatibilityRuntime;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeRefreshReason;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeSide;
import dev.arakiel.curiosfabric.compat.modules.forgecurios.api.ForgeCuriosApiFacade;

/**
 * Neutralizes the Forge edition of Curios.
 *
 * <p>Its mod constructor cannot be cancelled (Mixin rejects cancellable constructor injections, and
 * that mistake used to crash Kilt setups), so every registration step it performs is cancelled
 * individually instead: registry bootstrap, capabilities, network, setup, server hooks and
 * commands. The client side is handled by {@link ForgeCuriosClientMixin}. What remains is its API
 * stub layer, which is exactly what we want: Forge mods keep resolving CuriosApi and
 * {@link ForgeCuriosApiHooksMixin} makes those calls answer with this mod's data.</p>
 */
@Mixin(targets = "top.theillusivec4.curios.Curios")
public class ForgeCuriosModMixin {

  @Inject(method = "registerCaps", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$noCaps(CallbackInfo ci) {
    CuriosFabricConstants.LOG.info("Curios (Fabric) took over the accessory system: disabled the "
        + "Forge Curios capability registration");
    ci.cancel();
  }

  @Inject(method = "registerPayloadHandler", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$noNetwork(CallbackInfo ci) {
    ci.cancel();
  }

  @Inject(method = "setup", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$noSetup(CallbackInfo ci) {
    ForgeCuriosApiFacade.ensureForeignCuriosHelper();
    CuriosFabricConstants.LOG.info("Curios (Fabric) took over the accessory system: disabled the "
        + "Forge Curios setup");
    ci.cancel();
  }

  @Inject(method = "process", at = @At("TAIL"))
  private void curiosfabric$captureImcSlots(CallbackInfo ci) {
    CompatibilityRuntime.refreshSource(
        SlotSource.FORGE_CURIOS, BridgeSide.SERVER,
        BridgeRefreshReason.INIT, false);
  }

  @Inject(method = "serverAboutToStart", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$noServerStart(CallbackInfo ci) {
    ForgeCuriosApiFacade.refreshForeignSlotHelper(false);
    ci.cancel();
  }

  @Inject(method = "serverStopped", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$noServerStop(CallbackInfo ci) {
    ForgeCuriosApiFacade.clearForeignSlotHelper();
    ci.cancel();
  }

  @Inject(method = "registerCommands", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$noCommands(CallbackInfo ci) {
    ci.cancel();
  }

  @Inject(method = "reload", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$noReload(CallbackInfo ci) {
    ci.cancel();
  }
}
