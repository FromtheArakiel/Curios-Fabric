package dev.arakiel.curiosfabric.mixin.core;

import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.arakiel.curiosfabric.common.event.CuriosFabricEventHandler;

/**
 * Mirrors Neoforge's {@code EnderManAngerEvent}: a worn curio can act as an ender mask and stop the
 * enderman from getting angry.
 */
@Mixin(Enderman.class)
public class MixinEnderMan {

  @Inject(method = "isBeingStaredBy", at = @At("HEAD"), cancellable = true)
  private void curios$isEnderMask(Player player, CallbackInfoReturnable<Boolean> cir) {

    if (CuriosFabricEventHandler.hasEnderMask(player, (Enderman) (Object) this)) {
      cir.setReturnValue(false);
    }
  }
}
