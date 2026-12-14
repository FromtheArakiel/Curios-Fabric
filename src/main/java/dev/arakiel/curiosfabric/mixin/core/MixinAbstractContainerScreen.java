package dev.arakiel.curiosfabric.mixin.core;

import dev.arakiel.curiosfabric.client.gui.CurioSlotIcons;
import dev.arakiel.curiosfabric.common.inventory.CurioSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Renders plain-PNG Curios slot icons that are not present in the block texture atlas. */
@Mixin(AbstractContainerScreen.class)
public abstract class MixinAbstractContainerScreen {

  @Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true)
  private void curiosfabric$renderEmptySlotIcon(
      GuiGraphics graphics, Slot slot, CallbackInfo callback) {
    if (!(slot instanceof CurioSlot) || !slot.getItem().isEmpty()) {
      return;
    }

    graphics.pose().pushPose();
    graphics.pose().translate(0.0F, 0.0F, 100.0F);
    boolean rendered = CurioSlotIcons.render(
        graphics, Minecraft.getInstance(), slot);
    graphics.pose().popPose();
    if (rendered) {
      callback.cancel();
    }
  }
}
