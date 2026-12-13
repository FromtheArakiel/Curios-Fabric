package dev.arakiel.curiosfabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.client.CuriosRendererRegistry;
import dev.arakiel.curiosfabric.client.ClientEventHandler;
import dev.arakiel.curiosfabric.client.CuriosFabricClientConfig;
import dev.arakiel.curiosfabric.client.IconHelper;
import dev.arakiel.curiosfabric.client.KeyRegistry;
import dev.arakiel.curiosfabric.client.gui.CuriosScreen;
import dev.arakiel.curiosfabric.client.gui.CuriosTabNavigationEvents;
import dev.arakiel.curiosfabric.client.gui.CuriosTabScreen;
import dev.arakiel.curiosfabric.client.gui.GuiEventHandler;
import dev.arakiel.curiosfabric.client.render.CuriosLayer;
import dev.arakiel.curiosfabric.client.tab.CuriosTabClient;
import dev.arakiel.curiosfabric.common.CuriosFabricRegistry;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;

/**
 * Client entry point of the Fabric build.
 *
 * <p>Mirrors the Neoforge {@code ClientProxy}: key bindings, the curio menu screen, the client event
 * handlers and the player render layer. The render layer is added through Fabric's
 * {@code LivingEntityFeatureRendererRegistrationCallback} instead of the Neoforge renderer event.</p>
 */
public class CuriosFabricClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    CuriosFabricClientConfig.load();
    CurioExtensions.initialize(true);
    CuriosApi.setIconHelper(new IconHelper());

    KeyBindingHelper.registerKeyBinding(KeyRegistry.openCurios);
    ClientEventHandler.register();
    GuiEventHandler.register();
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> CurioExtensions.invalidate(true, "client_disconnect"));
    LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
        (entityType, entityRenderer, registrationHelper, context) -> {
          if (entityRenderer instanceof PlayerRenderer playerRenderer) {
            //noinspection unchecked,rawtypes
            registrationHelper.register(new CuriosLayer<>(playerRenderer));
          }
        });

    CuriosRendererRegistry.load();
    MenuScreens.register(CuriosFabricRegistry.CURIO_MENU.get(), CuriosScreen::new);
    MenuScreens.register(CuriosFabricRegistry.CURIO_TAB_MENU.get(), CuriosTabScreen::new);
    if (CuriosFabricClientConfig.CLIENT.value().enableTab) {
      CuriosTabClient.register();
      CuriosTabNavigationEvents.register();
    }
  }
}
