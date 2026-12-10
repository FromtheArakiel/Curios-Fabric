package dev.arakiel.curiosfabric.client.gui;

import javax.annotation.Nonnull;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.client.CPacketToggleCosmetics;

public class CosmeticButton extends ImageButton {

  private static final ResourceLocation OFF =
      new ResourceLocation(CuriosApi.MODID, "textures/gui/curios/cosmetic_off.png");
  private static final ResourceLocation OFF_HIGHLIGHTED =
      new ResourceLocation(CuriosApi.MODID, "textures/gui/curios/cosmetic_off_highlighted.png");
  private static final ResourceLocation ON =
      new ResourceLocation(CuriosApi.MODID, "textures/gui/curios/cosmetic_on.png");
  private static final ResourceLocation ON_HIGHLIGHTED =
      new ResourceLocation(CuriosApi.MODID, "textures/gui/curios/cosmetic_on_highlighted.png");

  private final CuriosScreen parentGui;

  CosmeticButton(CuriosScreen parentGui, int xIn, int yIn, int widthIn, int heightIn) {
    super(xIn, yIn, widthIn, heightIn, 0, 0, 0, OFF, 256, 256,
        (button) -> {
          parentGui.getMenu().toggleCosmetics();
          NetworkHandler.sendToServer(
              new CPacketToggleCosmetics(parentGui.getMenu().containerId));
        });
    this.parentGui = parentGui;
    this.setTooltip(Tooltip.create(Component.translatable("gui.curiosfabric.toggle.cosmetics")));
  }

  @Override
  public void renderWidget(@Nonnull GuiGraphics guiGraphics, int x, int y, float partialTicks) {
    this.setX(this.parentGui.leftPos - 27);
    this.setY(this.parentGui.topPos - 18);
    ResourceLocation texture =
        texture(this.parentGui.getMenu().isViewingCosmetics, this.isHoveredOrFocused());
    guiGraphics.blit(texture, this.getX(), this.getY(), 0.0F, 0.0F, this.width, this.height,
        this.width, this.height);
  }

  static ResourceLocation texture(boolean enabled, boolean hovered) {
    if (enabled) {
      return hovered ? ON_HIGHLIGHTED : ON;
    }
    return hovered ? OFF_HIGHLIGHTED : OFF;
  }
}
