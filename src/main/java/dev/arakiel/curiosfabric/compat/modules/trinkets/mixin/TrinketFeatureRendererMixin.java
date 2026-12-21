package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import eu.pb4.trinkets.impl.client.render.TrinketEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes CuriosFabric the single renderer owner for players while preserving other entities. */
@Mixin(targets = "eu.pb4.trinkets.impl.client.render.TrinketRenderLayer",
    remap = false)
public abstract class TrinketFeatureRendererMixin {

  @Inject(method = "extract", at = @At("HEAD"), cancellable = true, remap = false)
  private void curiosfabric$useCuriosLayerForPlayers(
      LivingEntity entity,
      LivingEntityRenderState renderState,
      float partialTick,
      TrinketEntityRenderState trinketState,
      CallbackInfo callback) {
    if (entity instanceof Player) {
      callback.cancel();
    }
  }
}
