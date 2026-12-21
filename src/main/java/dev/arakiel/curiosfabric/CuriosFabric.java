package dev.arakiel.curiosfabric;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.CuriosCapability;
import dev.arakiel.curiosfabric.api.event.CuriosEventBus;
import dev.arakiel.curiosfabric.api.extensions.RegisterCuriosExtensionsEvent;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.CuriosFabricConfig;
import dev.arakiel.curiosfabric.common.CuriosFabricRegistry;
import dev.arakiel.curiosfabric.common.data.CuriosEntityManager;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.event.CuriosFabricEventHandler;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;
import dev.arakiel.curiosfabric.common.extension.CuriosEntrypoint;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.slottype.CuriosSlotTypeRegistry;
import dev.arakiel.curiosfabric.server.command.CurioArgumentType;
import dev.arakiel.curiosfabric.server.command.CuriosFabricCommand;
import dev.arakiel.curiosfabric.server.command.CuriosSelectorOptions;
import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.server.ServerLifecycleEvent;
import dev.arakiel.gemini.integration.GeminiIntegrations;

/** Mod initialization for Curios Fabric core. */
public class CuriosFabric implements ModInitializer {

  public static final String MOD_ID = CuriosFabricConstants.MOD_ID;

  @Override
  public void onInitialize() {
    GeminiEvents.init();
    CuriosCapability.register();
    CuriosFabricRegistry.init();
    CuriosFabricConfig.load();
    CurioExtensions.initialize(false);

    CuriosSlotTypeRegistry.buildEntrypointSlots();
    postExtensionsEvent();
    CuriosSelectorOptions.register();

    CuriosFabricEventHandler.register();
    NetworkHandler.register();

    GeminiEvents.listen(ServerLifecycleEvent.class, event -> {
      if (event.getStage() == ServerLifecycleEvent.Stage.STARTING) {
        CurioExtensions.refresh("server_starting", false);
        Set<String> slotIds = new HashSet<>();
        for (ISlotType value : CuriosSlotManager.SERVER.getSlots().values()) {
          slotIds.add(value.getIdentifier());
        }
        CurioArgumentType.slotIds = slotIds;
      } else if (event.getStage() == ServerLifecycleEvent.Stage.STARTED) {
        CurioExtensions.refresh("server_started", false);
        refreshCommandSlotIds();
      } else if (event.getStage() == ServerLifecycleEvent.Stage.STOPPED) {
        CurioExtensions.invalidate(false, "server_stop");
      }
    });

    ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, manager, success) -> {
      if (success) {
        refreshExternalExtensions("end_data_pack_reload", false);
        refreshCommandSlotIds();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
          CuriosApi.getCuriosInventory(player).ifPresent(handler -> handler.loadDatapacks());
        }
      }
    });

    CommandRegistrationCallback.EVENT.register(
        (dispatcher, registry, environment) ->
            CuriosFabricCommand.register(dispatcher, registry));

    CuriosSlotManager.SERVER = new CuriosSlotManager();
    CuriosEntityManager.SERVER = new CuriosEntityManager();
    ResourceLoader loader = ResourceLoader.get(PackType.SERVER_DATA);
    loader.registerReloadListener(CuriosSlotManager.ID, CuriosSlotManager.SERVER);
    loader.registerReloadListener(CuriosEntityManager.ID, CuriosEntityManager.SERVER);
    loader.addListenerOrdering(CuriosSlotManager.ID, CuriosEntityManager.ID);

    Identifier postReloadId = Identifier.fromNamespaceAndPath(MOD_ID, "post_reload");
    loader.registerReloadListener(postReloadId, new SimpleReloadListener<Void>() {
      @Override
      protected Void prepare(PreparableReloadListener.SharedState state) {
        return null;
      }

      @Override
      protected void apply(Void ignored, PreparableReloadListener.SharedState state) {
        CuriosFabricEventHandler.dirtyTags = true;
        refreshExternalExtensions("data_pack_reload", false);
      }
    });
    loader.addListenerOrdering(CuriosEntityManager.ID, postReloadId);
    for (Identifier dependency : CurioExtensions.resourceDependencies()) {
      loader.addListenerOrdering(dependency, postReloadId);
    }
  }

  private static void refreshExternalExtensions(String reason, boolean authoritative) {
    CuriosSlotTypeRegistry.buildEntrypointSlots();
    CurioExtensions.refresh(reason, authoritative);
  }

  private static void refreshCommandSlotIds() {
    CurioArgumentType.slotIds =
        new HashSet<>(CuriosSlotManager.SERVER.getSlots().keySet());
  }

  private static void postExtensionsEvent() {
    RegisterCuriosExtensionsEvent event = new RegisterCuriosExtensionsEvent();
    for (EntrypointContainer<CuriosEntrypoint> container : FabricLoader.getInstance()
        .getEntrypointContainers("curiosfabric", CuriosEntrypoint.class)) {
      try {
        container.getEntrypoint().registerExtensions(event);
      } catch (Throwable throwable) {
        CuriosFabricConstants.LOG.error("Failed to read the curios entrypoint of {}",
            container.getProvider().getMetadata().getId(), throwable);
      }
    }
    CuriosEventBus.post(event);
  }

  public static String itemCacheKey(ItemStack stack) {
    return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()
        + (!stack.getComponents().isEmpty()
            ? stack.getComponents().stream().map(TypedDataComponent::toString)
                .reduce((first, second) -> first + second)
            : "");
  }

  public static boolean isModLoaded(String modId) {
    return GeminiIntegrations.isModLoaded(modId);
  }
}
