package dev.arakiel.curiosfabric.api.client;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import dev.arakiel.curiosfabric.client.render.CuriosRendererService;

public class CuriosRendererRegistry {

  /**
   * Registers a renderer to an item.
   * <br>
   * This should be called from the client entry point of a mod
   *
   * @param item     The item to check for
   * @param renderer The supplier renderer to invoke for the item in the registry
   */
  public static void register(Item item, Supplier<ICurioRenderer> renderer) {
    CuriosRendererService.register(item, renderer);
  }

  /**
   * Returns the renderer associated with the item, or an empty optional if none is found.
   *
   * @param item The item to check for
   * @return An optional renderer value associated with the item
   */
  public static Optional<ICurioRenderer> getRenderer(Item item) {
    return CuriosRendererService.get(item);
  }

  /**
   * Loads the renderers into the registry. For internal use only.
   * <br>
   * Renderers are also resolved lazily by {@link #getRenderer(Item)} so that mods which register
   * after the Curios client entry point still work.
   */
  public static void load() {
    CuriosRendererService.load();
  }
}
