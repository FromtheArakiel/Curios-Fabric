package dev.arakiel.curiosfabric.client.gui;

import javax.annotation.Nonnull;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import dev.arakiel.curiosfabric.common.inventory.CurioSlot;

public class RenderButton extends ImageButton {
  public static final WidgetSprites BUTTON_SPRITES = new WidgetSprites(
      Identifier.withDefaultNamespace("recipe_book/filter_enabled"),
      Identifier.withDefaultNamespace("recipe_book/filter_enabled_highlighted")
  );
  private final Identifier resourceLocation;
  private final int yTexStart;
  private final int xTexStart;
  private final CurioSlot slot;

  public RenderButton(CurioSlot slot, int xIn, int yIn, int widthIn, int heightIn, int xTexStartIn,
                      int yTexStartIn, Identifier resourceLocationIn,
                      OnPress onPressIn) {
    super(xIn, yIn, widthIn, heightIn, BUTTON_SPRITES, onPressIn);
    this.resourceLocation = resourceLocationIn;
    this.yTexStart = yTexStartIn;
    this.xTexStart = xTexStartIn;
    this.slot = slot;
  }

  @Override
  public void extractContents(@Nonnull GuiGraphicsExtractor guiGraphics,
                              int mouseX, int mouseY, float partialTicks) {
  }

  public void renderButtonOverlay(@Nonnull GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
                                  float partialTicks) {
    int j = this.xTexStart;

    if (!slot.getRenderStatus()) {
      j += 8;
    }
    guiGraphics.blit(
        RenderPipelines.GUI_TEXTURED,
        this.resourceLocation,
        this.getX(),
        this.getY(),
        j,
        this.yTexStart,
        this.width,
        this.height,
        256,
        256);
  }
}
