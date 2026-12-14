package dev.arakiel.curiosfabric.compat.modules.accessories.mixin;

import io.wispforest.accessories.Accessories;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents Accessories from registering its 8x8 inventory button. */
@Mixin(Screen.class)
public abstract class AccessoriesButtonRegistrationMixin {

  @Inject(method = "addRenderableWidget", at = @At("HEAD"), cancellable = true)
  private <T extends GuiEventListener & Renderable & NarratableEntry> void curiosfabric$skipButton(
      T widget, CallbackInfoReturnable<T> callback) {
    if (widget instanceof Button button
        && Component.translatable(Accessories.translation("open.screen"))
            .equals(button.getMessage())) {
      callback.setReturnValue(widget);
    }
  }
}
