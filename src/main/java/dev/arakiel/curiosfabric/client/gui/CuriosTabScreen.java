package dev.arakiel.curiosfabric.client.gui;

import dev.arakiel.curiosfabric.client.KeyRegistry;
import dev.arakiel.curiosfabric.common.inventory.CurioSlot;
import dev.arakiel.curiosfabric.common.inventory.container.CuriosTabLayout;
import dev.arakiel.curiosfabric.common.inventory.container.CuriosTabMenu;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.client.CPacketToggleRender;
import dev.arakiel.gemini.tab.TabScreen;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nonnull;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class CuriosTabScreen extends AbstractContainerScreen<CuriosTabMenu>
    implements TabScreen {

  private final List<RenderButton> renderButtons = new ArrayList<>();
  private final List<AbstractWidget> ownedWidgets = new ArrayList<>();
  private boolean isRenderButtonHovered;
  private int layoutRevision;
  private int currentImageHeight;

  public CuriosTabScreen(CuriosTabMenu menu, Inventory inventory, Component title) {
    super(
        menu,
        inventory,
        title,
        CuriosTabLayout.IMAGE_WIDTH,
        CuriosTabLayout.imageHeight(menu.rows()));
    this.currentImageHeight = CuriosTabLayout.imageHeight(menu.rows());
    this.inventoryLabelY = CuriosTabLayout.playerInventoryLabelY(menu.rows());
    this.layoutRevision = menu.layoutRevision();
  }

  public void syncLayout() {
    if (this.layoutRevision == this.menu.layoutRevision()) {
      return;
    }
    this.layoutRevision = this.menu.layoutRevision();
    this.currentImageHeight = CuriosTabLayout.imageHeight(this.menu.rows());
    this.inventoryLabelY = CuriosTabLayout.playerInventoryLabelY(this.menu.rows());
    this.hoveredSlot = null;
    this.rebuildCuriosWidgets();
  }

  @Override
  protected void init() {
    this.rebuildCuriosWidgets();
  }

  private void rebuildCuriosWidgets() {
    int previousTop = this.topPos;
    this.removeOwnedWidgets();
    super.init();
    this.leftPos = (this.width - CuriosTabLayout.IMAGE_WIDTH) / 2;
    this.topPos = Math.max(28, (this.height - this.currentImageHeight) / 2);
    int shift = this.topPos - previousTop;
    if (shift != 0) {
      for (GuiEventListener child : this.children()) {
        if (child instanceof AbstractWidget widget) {
          widget.setY(widget.getY() + shift);
        }
      }
    }

    int buttonY = this.topPos + CuriosTabLayout.PAGE_BUTTON_Y;
    Component pageTooltip = Component.translatable(
        "gui.curiosfabric.page", this.menu.currentPage() + 1, this.menu.totalPages());
    CuriosPageButton previous = new CuriosPageButton(
        this.leftPos + CuriosTabLayout.previousPageButtonX(this.font.width(this.title)),
        buttonY,
        false,
        pageTooltip,
        button -> CuriosScreenNavigator.openTab(
            this.minecraft.player, this.menu.currentPage() - 1));
    previous.setAvailable(this.menu.currentPage() > 0);
    this.addOwnedWidget(previous);

    CuriosPageButton next = new CuriosPageButton(
        this.leftPos + CuriosTabLayout.nextPageButtonX(this.font.width(this.title)),
        buttonY,
        true,
        pageTooltip,
        button -> CuriosScreenNavigator.openTab(
            this.minecraft.player, this.menu.currentPage() + 1));
    next.setAvailable(this.menu.currentPage() < this.menu.totalPages() - 1);
    this.addOwnedWidget(next);

    for (Slot slot : this.menu.slots) {
      if (slot instanceof CurioSlot curioSlot && curioSlot.canToggleRender()) {
        RenderButton renderButton = new RenderButton(
            curioSlot,
            this.leftPos + slot.x + 12,
            this.topPos + slot.y - 1,
            8,
            8,
            75,
            0,
            CuriosGuiTextures.INVENTORY,
            ignored -> NetworkHandler.sendToServer(new CPacketToggleRender(
                curioSlot.getIdentifier(), curioSlot.getSlotIndex())));
        this.renderButtons.add(renderButton);
        this.addOwnedWidget(renderButton);
      }
    }
  }

  private void removeOwnedWidgets() {
    for (AbstractWidget widget : this.ownedWidgets) {
      this.removeWidget(widget);
    }
    this.ownedWidgets.clear();
    this.renderButtons.clear();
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
  public void extractBackground(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                float partialTick) {
    super.extractBackground(graphics, mouseX, mouseY, partialTick);
    var background = CuriosGuiTextures.tabBackground(this.menu.rows());
    drawTexture(
        graphics,
        background,
        this.leftPos,
        this.topPos,
        0,
        0,
        CuriosTabLayout.IMAGE_WIDTH,
        this.currentImageHeight);
    for (Slot slot : this.menu.slots) {
      if (slot instanceof CurioSlot) {
        drawTexture(
            graphics,
            background,
            this.leftPos + slot.x - 1,
            this.topPos + slot.y - 1,
            176,
            0,
            18,
            18);
      }
    }
  }

  private static void drawTexture(GuiGraphicsExtractor graphics, net.minecraft.resources.Identifier id,
                                  int x, int y, int u, int v, int width, int height) {
    graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, width, height, 256, 256);
  }

  @Override
  protected void extractLabels(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    super.extractLabels(graphics, mouseX, mouseY);
  }

  @Override
  protected void extractSlot(@Nonnull GuiGraphicsExtractor graphics, Slot slot, int mouseX,
                             int mouseY) {
    if (slot instanceof CurioSlot curioSlot && slot.getItem().isEmpty()) {
      CurioSlotIcons.render(graphics, this.minecraft, slot);
      return;
    }
    if (slot instanceof CurioSlot curioSlot) {
      ItemStack stack = curioSlot.getSlotExtension()
          .getDisplayStack(curioSlot.getSlotContext(), slot.getItem());
      if (stack.isEmpty()) {
        CurioSlotIcons.render(graphics, this.minecraft, slot);
      } else {
        graphics.item(stack, slot.x, slot.y);
        graphics.itemDecorations(this.font, stack, slot.x, slot.y);
      }
      return;
    }
    super.extractSlot(graphics, slot, mouseX, mouseY);
  }

  @Override
  protected void extractTooltip(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    if (!this.menu.getCarried().isEmpty()) {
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
              this.minecraft.options.advancedItemTooltips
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
        Screen.getTooltipFromItem(this.minecraft, stack));
    if (!curioSlot.isActiveState()) {
      tooltip.add(Component.translatable("curiosfabric.tooltip.inactive")
          .withStyle(ChatFormatting.RED));
    }
    graphics.setTooltipForNextFrame(
        this.font, tooltip, stack.getTooltipImage(), mouseX, mouseY);
  }

  @Override
  public boolean keyPressed(@Nonnull KeyEvent event) {
    if (KeyRegistry.openCurios.matches(event)) {
      if (this.minecraft != null && this.minecraft.player != null) {
        this.minecraft.player.closeContainer();
      }
      return true;
    }
    return super.keyPressed(event);
  }
}
