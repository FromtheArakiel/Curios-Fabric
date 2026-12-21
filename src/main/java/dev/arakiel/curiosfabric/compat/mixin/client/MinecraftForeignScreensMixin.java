package dev.arakiel.curiosfabric.compat.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.arakiel.curiosfabric.compat.shared.detection.CompatTargets;

/**
 * Bans the accessory UI of the other implementations: this mod is the only accessory screen in the
 * installation.
 *
 * <p>Doing it at {@code Minecraft#setScreen} means a foreign Trinkets screen can never open, no
 * matter which key binding or button tries it, and without linking against the optional mod.</p>
 */
@Mixin(Minecraft.class)
public class MinecraftForeignScreensMixin {

  @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$banForeignAccessoryScreens(Screen screen, CallbackInfo ci) {

    if (screen != null && CompatTargets.isForeignAccessoryScreen(screen.getClass().getName())) {
      ci.cancel();
    }
  }
}
