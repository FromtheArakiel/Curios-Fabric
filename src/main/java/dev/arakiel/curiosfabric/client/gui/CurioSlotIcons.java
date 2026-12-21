package dev.arakiel.curiosfabric.client.gui;

import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;

/** Resolves both atlas sprites and plain PNG icons used by Curios slot types. */
public final class CurioSlotIcons {

  private CurioSlotIcons() {
  }

  public static boolean render(@Nonnull GuiGraphicsExtractor graphics, @Nonnull Minecraft minecraft,
                               @Nonnull Slot slot) {
    Identifier icon = slot.getNoItemIcon();
    if (icon == null) {
      return false;
    }
    graphics.blitSprite(
        RenderPipelines.GUI_TEXTURED,
        icon,
        slot.x,
        slot.y,
        16,
        16);
    return true;
  }
}
