package dev.arakiel.curiosfabric.client.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class TabSystemSeparationTest {

  private static String source(String relativePath) throws Exception {
    return Files.readString(Path.of(relativePath), StandardCharsets.UTF_8);
  }

  @Test
  void legacyCuriosScreenIsNotAGeminiTabHost() throws Exception {
    String legacy = source(
        "src/main/java/dev/arakiel/curiosfabric/client/gui/CuriosScreen.java");
    assertFalse(legacy.contains("implements RecipeUpdateListener, ICuriosScreen, TabScreen"));

    String tabRegistration = source(
        "src/main/java/dev/arakiel/curiosfabric/client/tab/CuriosTabClient.java");
    assertTrue(tabRegistration.contains(
        "selectedWhen(context -> context.screen() instanceof CuriosTabScreen)"));
    assertFalse(tabRegistration.contains("context.screen() instanceof CuriosScreen"));
  }

  @Test
  void tabScreenUsesTheL2ListBackgroundWithoutThePlayerModel() throws Exception {
    String tabScreen = source(
        "src/main/java/dev/arakiel/curiosfabric/client/gui/CuriosTabScreen.java");
    assertFalse(tabScreen.contains("renderEntityInInventoryFollowsMouse"));
    assertTrue(tabScreen.contains("CuriosGuiTextures.tabBackground(this.menu.rows())"));
    assertTrue(tabScreen.contains("CurioSlotIcons.render"));
  }

  @Test
  void inventoryHandoffOnlyTargetsTheIndependentTabMenu() throws Exception {
    String navigation = source(
        "src/main/java/dev/arakiel/curiosfabric/client/gui/CuriosTabNavigationEvents.java");
    assertTrue(navigation.contains("containerMenu instanceof CuriosTabMenu"));
    assertFalse(navigation.contains("ICuriosMenu"));
  }

  @Test
  void syncedSlotLayoutChangesRebuildTheCurrentTabMenuInPlace() throws Exception {
    String packets = source(
        "src/main/java/dev/arakiel/curiosfabric/common/network/client/CuriosFabricClientPackets.java");
    String menu = source(
        "src/main/java/dev/arakiel/curiosfabric/common/inventory/container/CuriosTabMenu.java");
    String screen = source(
        "src/main/java/dev/arakiel/curiosfabric/client/gui/CuriosTabScreen.java");
    assertTrue(packets.contains("screen.syncLayout()"));
    assertFalse(packets.contains("mc.setScreen(null)"));
    assertTrue(menu.contains("implements ICuriosMenu"));
    assertTrue(menu.contains("public void resetSlots()"));
    assertFalse(screen.contains("this.rebuildWidgets()"));
    assertTrue(screen.contains("this.removeOwnedWidgets()"));
    assertTrue(screen.contains("ownedWidgets"));
  }

  @Test
  void tabMenuDoesNotCreateHiddenInventorySlots() throws Exception {
    String menu = source(
        "src/main/java/dev/arakiel/curiosfabric/common/inventory/container/CuriosTabMenu.java");
    assertFalse(menu.contains("-10000"));
    assertFalse(menu.contains("MAIN_INVENTORY_SLOTS"));
  }

  @Test
  void tabSlotsReuseTheRenderToggleButtonAndTooltipGeometry() throws Exception {
    String tabScreen = source(
        "src/main/java/dev/arakiel/curiosfabric/client/gui/CuriosTabScreen.java");
    assertTrue(tabScreen.contains("new RenderButton("));
    assertTrue(tabScreen.contains("new CPacketToggleRender("));
    assertTrue(tabScreen.contains("hoveredSlot instanceof CurioSlot"));
    assertTrue(tabScreen.contains("gui.curiosfabric.toggle"));
    assertTrue(tabScreen.contains("graphics.setTooltipForNextFrame("));
    assertTrue(tabScreen.contains("menu.getCarried().isEmpty()"));
    assertTrue(tabScreen.contains("super.extractTooltip(graphics, mouseX, mouseY)"));
  }

  @Test
  void listPagingUsesTheL2ButtonGeometry() throws Exception {
    String tabScreen = source(
        "src/main/java/dev/arakiel/curiosfabric/client/gui/CuriosTabScreen.java");
    assertTrue(tabScreen.contains("CuriosTabLayout.previousPageButtonX(this.font.width(this.title))"));
    assertTrue(tabScreen.contains("CuriosTabLayout.nextPageButtonX(this.font.width(this.title))"));
    assertTrue(tabScreen.contains("new CuriosPageButton("));
    assertTrue(tabScreen.contains("previous.setAvailable("));
    assertTrue(tabScreen.contains("next.setAvailable("));

    String pageButton = source(
        "src/main/java/dev/arakiel/curiosfabric/client/gui/CuriosPageButton.java");
    assertTrue(pageButton.contains("CuriosTabLayout.PAGE_BUTTON_WIDTH"));
    assertTrue(pageButton.contains("CuriosTabLayout.PAGE_BUTTON_HEIGHT"));
    assertTrue(pageButton.contains("CuriosGuiTextures.pageButton("));
    assertTrue(pageButton.contains("pageTooltip"));
  }

  @Test
  void tabRegistrationIsFullyGatedByClientConfig() throws Exception {
    String client = source(
        "src/main/java/dev/arakiel/curiosfabric/CuriosFabricClient.java");
    assertTrue(client.contains("if (CuriosFabricClientConfig.CLIENT.value().enableTab)"));
    assertTrue(client.contains("CuriosTabClient.register()"));
    assertTrue(client.contains("CuriosTabNavigationEvents.register()"));
  }
}
