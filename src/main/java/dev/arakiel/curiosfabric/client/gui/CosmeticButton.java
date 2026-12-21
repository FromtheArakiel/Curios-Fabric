package dev.arakiel.curiosfabric.client.gui;

import javax.annotation.Nonnull;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.client.CPacketToggleCosmetics;

public class CosmeticButton extends ImageButton {

  public static final WidgetSprites OFF =
      new WidgetSprites(
          Identifier.fromNamespaceAndPath(
              dev.arakiel.curiosfabric.CuriosFabricConstants.MOD_ID, "cosmetic_off"),
          Identifier.fromNamespaceAndPath(
              dev.arakiel.curiosfabric.CuriosFabricConstants.MOD_ID,
              "cosmetic_off_highlighted"));
  public static final WidgetSprites ON =
      new WidgetSprites(
          Identifier.fromNamespaceAndPath(
              dev.arakiel.curiosfabric.CuriosFabricConstants.MOD_ID, "cosmetic_on"),
          Identifier.fromNamespaceAndPath(
              dev.arakiel.curiosfabric.CuriosFabricConstants.MOD_ID,
              "cosmetic_on_highlighted"));

  private final CuriosScreen parentGui;

  CosmeticButton(CuriosScreen parentGui, int xIn, int yIn, int widthIn, int heightIn) {
    super(xIn, yIn, widthIn, heightIn, OFF,
        (button) -> {
          parentGui.getMenu().toggleCosmetics();
          NetworkHandler.sendToServer(
              new CPacketToggleCosmetics(parentGui.getMenu().containerId));
        });
    this.parentGui = parentGui;
    this.setTooltip(Tooltip.create(Component.translatable("gui.curiosfabric.toggle.cosmetics")));
  }

  @Override
  public void extractContents(@Nonnull GuiGraphicsExtractor guiGraphics,
                              int x, int y, float partialTicks) {
    WidgetSprites sprites1;

    if (this.parentGui.getMenu().isViewingCosmetics) {
      sprites1 = ON;
    } else {
      sprites1 = OFF;
    }
    this.setX(this.parentGui.leftPos - 27);
    this.setY(this.parentGui.topPos - 18);
    Identifier resourcelocation = sprites1.get(this.isActive(), this.isHoveredOrFocused());
    guiGraphics.blitSprite(
        RenderPipelines.GUI_TEXTURED,
        resourcelocation,
        this.getX(),
        this.getY(),
        this.width,
        this.height);
  }
}
