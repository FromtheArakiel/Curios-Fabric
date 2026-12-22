package dev.arakiel.curiosfabric.client.gui;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nonnull;
import com.mojang.datafixers.util.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.client.ICuriosScreen;
import dev.arakiel.curiosfabric.client.CuriosFabricClientConfig;
import dev.arakiel.curiosfabric.client.CuriosFabricClientConfig.ButtonCorner;
import dev.arakiel.curiosfabric.client.CuriosFabricClientConfig.Client;
import dev.arakiel.curiosfabric.client.KeyRegistry;
import dev.arakiel.curiosfabric.common.inventory.CosmeticCurioSlot;
import dev.arakiel.curiosfabric.common.inventory.CurioSlot;
import dev.arakiel.curiosfabric.common.inventory.container.CuriosContainer;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.client.CPacketPage;
import dev.arakiel.curiosfabric.common.network.client.CPacketToggleCosmetics;
import dev.arakiel.curiosfabric.common.network.client.CPacketToggleRender;

public class CuriosScreen extends AbstractRecipeBookScreen<CuriosContainer>
    implements ICuriosScreen {

  static final Identifier CURIO_INVENTORY = CuriosGuiTextures.INVENTORY;

  private final List<AbstractWidget> ownedWidgets = new ArrayList<>();
  private final List<RenderButton> renderButtons = new ArrayList<>();
  private CuriosButton buttonCurios;
  private PageButton nextPage;
  private PageButton prevPage;
  private boolean buttonClicked;
  private boolean isRenderButtonHovered;
  public int panelWidth;
  private static int scrollCooldown;

  public CuriosScreen(CuriosContainer menu, Inventory inventory, Component title) {
    super(menu, new CraftingRecipeBookComponent(menu), inventory, title);
  }

  public static Pair<Integer, Integer> getButtonOffset(boolean isCreative) {
    Client client = CuriosFabricClientConfig.CLIENT.value();
    ButtonCorner corner = client.buttonCorner;
    int x = corner.getXoffset() + client.buttonXOffset;
    int y = corner.getYoffset() + client.buttonYOffset;
    if (isCreative) {
      x = corner.getCreativeXoffset() + client.creativeButtonXOffset;
      y = corner.getCreativeYoffset() + client.creativeButtonYOffset;
    }
    return new Pair<>(x, y);
  }

  @Override
  protected void init() {
    super.init();
    if (this.minecraft == null) {
      return;
    }
    this.panelWidth = this.menu.panelWidth;
    Pair<Integer, Integer> offsets = getButtonOffset(false);
    this.buttonCurios = new CuriosButton(
        this,
        this.leftPos + offsets.getFirst() - 2,
        this.height / 2 + offsets.getSecond() - 2,
        10,
        10,
        CuriosButton.BIG);
    if (CuriosFabricClientConfig.CLIENT.value().enableButton) {
      this.addRenderableWidget(this.buttonCurios);
    }
    this.updateRenderButtons();
  }

  @Override
  protected net.minecraft.client.gui.navigation.ScreenPosition getRecipeBookButtonPosition() {
    return new net.minecraft.client.gui.navigation.ScreenPosition(
        this.leftPos + 104, this.height / 2 - 22);
  }

  @Override
  protected void onRecipeBookButtonClick() {
    this.buttonClicked = true;
  }

  public void updateRenderButtons() {
    for (AbstractWidget widget : this.ownedWidgets) {
      this.removeWidget(widget);
    }
    this.ownedWidgets.clear();
    this.renderButtons.clear();
    this.panelWidth = this.menu.panelWidth;

    if (this.menu.totalPages > 1) {
      this.nextPage = new PageButton(
          this, this.leftPos + 17, this.topPos + 2, 11, 12, PageButton.Type.NEXT);
      this.prevPage = new PageButton(
          this, this.leftPos + 17, this.topPos + 2, 11, 12, PageButton.Type.PREVIOUS);
      this.addOwnedWidget(this.nextPage);
      this.addOwnedWidget(this.prevPage);
    }

    for (Slot slot : this.menu.slots) {
      if (slot instanceof CurioSlot curioSlot
          && !(slot instanceof CosmeticCurioSlot)
          && curioSlot.canToggleRender()) {
        RenderButton button = new RenderButton(
            curioSlot,
            this.leftPos + slot.x + 12,
            this.topPos + slot.y - 1,
            8,
            8,
            75,
            0,
            CURIO_INVENTORY,
            ignored -> NetworkHandler.sendToServer(new CPacketToggleRender(
                curioSlot.getIdentifier(), curioSlot.getSlotIndex())));
        this.renderButtons.add(button);
        this.addOwnedWidget(button);
      }
    }
  }

  private void addOwnedWidget(AbstractWidget widget) {
    this.ownedWidgets.add(widget);
    this.addRenderableWidget(widget);
  }

  @Override
  public void extractRenderState(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                 float partialTick) {
    this.isRenderButtonHovered = false;
    for (RenderButton button : this.renderButtons) {
      if (button.isHovered()) {
        this.isRenderButtonHovered = true;
        break;
      }
    }

    super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    for (RenderButton button : this.renderButtons) {
      button.renderButtonOverlay(graphics, mouseX, mouseY, partialTick);
    }
  }

  @Override
  protected void extractLabels(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    graphics.text(this.font, this.title, 97, 6, 4210752, false);
  }

  @Override
  public void extractBackground(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                float partialTick) {
    super.extractBackground(graphics, mouseX, mouseY, partialTick);
    Minecraft minecraft = this.minecraft;
    if (minecraft == null || minecraft.player == null) {
      return;
    }
    if (scrollCooldown > 0 && minecraft.player.tickCount % 5 == 0) {
      scrollCooldown--;
    }
    this.panelWidth = this.menu.panelWidth;
    int left = this.leftPos;
    int top = this.topPos;
    graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_LOCATION, left, top,
        0.0F, 0.0F, 176, this.imageHeight, 256, 256);
    InventoryScreen.extractEntityInInventoryFollowsMouse(
        graphics,
        left + 26,
        top + 8,
        left + 75,
        top + 78,
        30,
        0.0625F,
        mouseX,
        mouseY,
        minecraft.player);

    CuriosApi.getCuriosInventory(minecraft.player).ifPresent(handler -> {
      int xOffset = -33;
      int yOffset = top;
      boolean pageOffset = this.menu.totalPages > 1;
      if (this.menu.hasCosmetics) {
        drawTexture(graphics, CURIO_INVENTORY, left + xOffset + 2, yOffset - 23,
            32, 0, 28, 24);
        WidgetSprites sprites = this.menu.isViewingCosmetics
            ? CosmeticButton.ON : CosmeticButton.OFF;
        graphics.blitSprite(
            RenderPipelines.GUI_TEXTURED,
            sprites.get(true, isHoveringCosmeticButton(mouseX, mouseY)),
            left + xOffset + 6,
            yOffset - 18,
            20,
            17);
      }

      List<Integer> grid = this.menu.grid;
      xOffset -= (grid.size() - 1) * 18;
      for (int index = 0; index < grid.size(); index++) {
        int rows = grid.getFirst();
        int upperHeight = 7 + rows * 18 + (pageOffset ? 8 : 0);
        int textureX = 91 + (index == 0 ? 0 : 7);
        drawTexture(graphics, CURIO_INVENTORY, left + xOffset, yOffset,
            textureX, 0, 25, upperHeight);
        drawTexture(graphics, CURIO_INVENTORY, left + xOffset, yOffset + upperHeight,
            textureX, 159, 25, 7);
        if (grid.size() == 1) {
          drawTexture(graphics, CURIO_INVENTORY, left + xOffset + 7, yOffset,
              textureX + 7, 0, 25, upperHeight);
          drawTexture(graphics, CURIO_INVENTORY, left + xOffset + 7, yOffset + upperHeight,
              textureX + 7, 159, 25, 7);
        }
        xOffset += index == 0 ? 25 : 18;
      }
      xOffset -= grid.size() * 18;
      if (pageOffset) {
        yOffset += 8;
      }
      for (int rows : grid) {
        drawTexture(graphics, CURIO_INVENTORY, left + xOffset, yOffset + 7,
            7, 7, 18, rows * 18);
        xOffset += 18;
      }
      for (Slot slot : this.menu.slots) {
        if (slot instanceof CurioSlot curioSlot && curioSlot.isCosmetic()) {
          drawTexture(graphics, CURIO_INVENTORY,
              left + slot.x - 1, top + slot.y - 1, 32, 50, 18, 18);
        }
      }
    });
  }

  private static void drawTexture(GuiGraphicsExtractor graphics, Identifier texture,
                                  int x, int y, int u, int v, int width, int height) {
    graphics.blit(
        RenderPipelines.GUI_TEXTURED,
        texture,
        x,
        y,
        u,
        v,
        width,
        height,
        256,
        256);
  }

  @Override
  protected void extractSlot(@Nonnull GuiGraphicsExtractor graphics, Slot slot, int mouseX,
                             int mouseY) {
    if (!(slot instanceof CurioSlot curioSlot)) {
      super.extractSlot(graphics, slot, mouseX, mouseY);
      return;
    }
    ItemStack stack = curioSlot.getSlotExtension()
        .getDisplayStack(curioSlot.getSlotContext(), slot.getItem());
    if (stack.isEmpty()) {
      if (slot.isActive()) {
        CurioSlotIcons.render(graphics, this.minecraft, slot);
      }
      return;
    }
    graphics.item(stack, slot.x, slot.y);
    graphics.itemDecorations(this.font, stack, slot.x, slot.y);
  }

  @Override
  protected void extractTooltip(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    Minecraft minecraft = this.minecraft;
    if (minecraft == null || minecraft.player == null
        || !minecraft.player.inventoryMenu.getCarried().isEmpty()) {
      super.extractTooltip(graphics, mouseX, mouseY);
      return;
    }
    if (this.isRenderButtonHovered) {
      graphics.setTooltipForNextFrame(
          Component.translatable("gui.curiosfabric.toggle"), mouseX, mouseY);
      return;
    }
    if (!(this.hoveredSlot instanceof CurioSlot curioSlot)) {
      super.extractTooltip(graphics, mouseX, mouseY);
      return;
    }

    ItemStack stack = curioSlot.getSlotExtension()
        .getDisplayStack(curioSlot.getSlotContext(), this.hoveredSlot.getItem());
    if (stack.isEmpty()) {
      List<Component> tooltip = new ArrayList<>(
          curioSlot.getSlotExtension().getSlotTooltip(
              curioSlot.getSlotContext(),
              minecraft.options.advancedItemTooltips
                  ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL));
      if (tooltip.isEmpty()) {
        tooltip.add(Component.literal(curioSlot.getSlotName()));
      }
      if (!curioSlot.isActiveState()) {
        tooltip.add(Component.translatable("curiosfabric.tooltip.inactive")
            .withStyle(ChatFormatting.RED));
      }
      graphics.setComponentTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
      return;
    }

    List<Component> tooltip = new ArrayList<>(
        Screen.getTooltipFromItem(minecraft, stack));
    if (!curioSlot.isActiveState()) {
      tooltip.add(Component.empty());
      tooltip.add(Component.translatable("curiosfabric.tooltip.inactive")
          .withStyle(ChatFormatting.RED));
    }
    graphics.setTooltipForNextFrame(
        this.font, tooltip, stack.getTooltipImage(), mouseX, mouseY);
  }

  @Override
  public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
    if (super.keyPressed(event)) {
      return true;
    }
    if (KeyRegistry.openCurios.matches(event)) {
      if (this.minecraft != null && this.minecraft.player != null) {
        this.minecraft.player.closeContainer();
      }
      return true;
    }
    return false;
  }

  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (event.button() == 0 && this.menu.hasCosmetics
        && isHoveringCosmeticButton(event.x(), event.y())) {
      this.menu.toggleCosmetics();
      NetworkHandler.sendToServer(new CPacketToggleCosmetics(this.menu.containerId));
      return true;
    }
    return super.mouseClicked(event, doubleClick);
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent event) {
    if (this.buttonClicked) {
      this.buttonClicked = false;
      return true;
    }
    return super.mouseReleased(event);
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount,
                               double verticalAmount) {
    if (this.menu.totalPages > 1
        && mouseX < this.leftPos
        && mouseX > this.leftPos - this.panelWidth
        && mouseY > this.topPos
        && mouseY < this.topPos + this.imageHeight
        && scrollCooldown <= 0) {
      NetworkHandler.sendToServer(
          new CPacketPage(this.menu.containerId, verticalAmount == -1));
      scrollCooldown = 2;
    }
    return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
  }

  private boolean isHoveringCosmeticButton(double mouseX, double mouseY) {
    int x = this.leftPos - 31;
    int y = this.topPos - 23;
    return mouseX >= x && mouseX < x + 28 && mouseY >= y && mouseY < y + 24;
  }

  @Override
  protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop) {
    if (this.panelWidth > 0
        && mouseX >= this.leftPos - this.panelWidth
        && mouseX < this.leftPos
        && mouseY >= this.topPos
        && mouseY < this.topPos + this.imageHeight) {
      return false;
    }
    return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop);
  }

  @Override
  protected void slotClicked(Slot slot, int slotId, int mouseButton, ContainerInput input) {
    super.slotClicked(slot, slotId, mouseButton, input);
  }
}
