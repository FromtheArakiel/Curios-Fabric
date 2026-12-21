package dev.arakiel.curiosfabric.client.render;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import dev.arakiel.curiosfabric.api.client.ICurioRenderer;

/** Client-side renderer registry implementation. */
public final class CuriosRendererService {

  private static final Map<Item, Supplier<ICurioRenderer>> FACTORIES = new ConcurrentHashMap<>();
  private static final Map<Item, ICurioRenderer> RENDERERS = new ConcurrentHashMap<>();

  private CuriosRendererService() {
  }

  public static void register(Item item, Supplier<ICurioRenderer> renderer) {
    FACTORIES.put(item, renderer);
    RENDERERS.remove(item);
  }

  public static Optional<ICurioRenderer> get(Item item) {
    ICurioRenderer renderer = RENDERERS.get(item);
    if (renderer == null) {
      Supplier<ICurioRenderer> supplier = FACTORIES.get(item);
      if (supplier != null) {
        renderer = supplier.get();
        RENDERERS.put(item, renderer);
      }
    }
    return Optional.ofNullable(renderer);
  }

  public static void load() {
    FACTORIES.forEach((item, supplier) -> RENDERERS.put(item, supplier.get()));
  }
}
