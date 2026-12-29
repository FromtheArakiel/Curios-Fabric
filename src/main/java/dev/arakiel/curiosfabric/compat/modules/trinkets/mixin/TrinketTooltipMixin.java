package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.compat.modules.trinkets.TrinketsCompat;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses Trinkets' native slot tooltip for items whose slots are represented by CuriosFabric.
 */
@Mixin(targets = "eu.pb4.trinkets.impl.ItemStackTooltipUtil", remap = false)
public abstract class TrinketTooltipMixin {

  @Inject(method = "getTooltip", at = @At("HEAD"), cancellable = true, remap = false)
  private static void curiosfabric$suppressBridgedTooltip(
      ItemStack stack,
      TooltipDisplay display,
      Player player,
      Consumer<Component> consumer,
      CallbackInfo callback) {
    if (player != null
        && !TrinketsCompat.slotsFor(stack, player, CuriosFabricConstants.IS_CLIENT).isEmpty()) {
      callback.cancel();
    }
  }
}
