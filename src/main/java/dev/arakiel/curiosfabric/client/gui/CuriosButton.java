package dev.arakiel.curiosfabric.client.gui;

import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.client.ICuriosScreen;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.client.CPacketOpenCurios;
import dev.arakiel.curiosfabric.common.network.client.CPacketOpenVanilla;

public class CuriosButton extends ImageButton {

  public static final TextureSet BIG =
      new TextureSet(new ResourceLocation(CuriosApi.MODID,
          "textures/gui/curios/button.png"), new ResourceLocation(CuriosApi.MODID,
          "textures/gui/curios/button_highlighted.png"));
  public static final TextureSet SMALL =
      new TextureSet(new ResourceLocation(CuriosApi.MODID,
          "textures/gui/curios/button_small.png"), new ResourceLocation(CuriosApi.MODID,
          "textures/gui/curios/button_small_highlighted.png"));
  private final AbstractContainerScreen<?> parentGui;
  private final TextureSet textures;

  CuriosButton(AbstractContainerScreen<?> parentGui, int xIn, int yIn, int widthIn, int heightIn,
               TextureSet textures) {
    super(xIn, yIn, widthIn, heightIn, 0, 0, 0, textures.normal(), 256, 256,
        (button) -> {
          Minecraft mc = Minecraft.getInstance();

          if (mc.player != null) {
            ItemStack stack = mc.player.containerMenu.getCarried();
            mc.player.containerMenu.setCarried(ItemStack.EMPTY);

            if (parentGui instanceof ICuriosScreen) {
              InventoryScreen inventory = new InventoryScreen(mc.player);
              mc.setScreen(inventory);
              mc.player.containerMenu.setCarried(stack);
              NetworkHandler.sendToServer(new CPacketOpenVanilla(stack));
            } else {

              if (parentGui instanceof InventoryScreen inventory) {
                RecipeBookComponent recipeBookGui = inventory.getRecipeBookComponent();

                if (recipeBookGui.isVisible()) {
                  recipeBookGui.toggleVisibility();
                }
              }
              NetworkHandler.sendToServer(new CPacketOpenCurios(stack));
            }
          }
        });
    this.parentGui = parentGui;
    this.textures = textures;
  }

  @Override
  public void renderWidget(@Nonnull GuiGraphics guiGraphics, int mouseX, int mouseY,
                           float partialTicks) {
    Tuple<Integer, Integer> offsets =
        CuriosScreen.getButtonOffset(parentGui instanceof CreativeModeInventoryScreen);
    this.setX(parentGui.leftPos + offsets.getA() + 2);
    int yOffset = parentGui instanceof CreativeModeInventoryScreen ? 70 : 85;
    this.setY(parentGui.topPos + offsets.getB() + yOffset);

    if (parentGui instanceof CreativeModeInventoryScreen gui) {
      boolean isInventoryTab = gui.isInventoryOpen();
      this.active = isInventoryTab;

      if (!isInventoryTab) {
        return;
      }
    }
    ResourceLocation texture =
        this.isHoveredOrFocused() ? this.textures.highlighted() : this.textures.normal();
    guiGraphics.blit(texture, this.getX(), this.getY(), 0.0F, 0.0F, this.width, this.height,
        this.width, this.height);
  }

  public record TextureSet(ResourceLocation normal, ResourceLocation highlighted) {
  }
}
