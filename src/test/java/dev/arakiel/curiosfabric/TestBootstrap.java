package dev.arakiel.curiosfabric;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;

/** Minimal Minecraft registry bootstrap for standalone JUnit runs. */
public final class TestBootstrap {

  private static boolean initialized;

  private TestBootstrap() {
  }

  public static synchronized void bootStrap() {
    if (initialized) {
      return;
    }
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
    DataComponentMap defaultComponents = DataComponentMap.builder()
        .set(DataComponents.MAX_STACK_SIZE, 64)
        .build();
    BuiltInRegistries.ITEM.listElements().forEach(holder -> {
      if (!holder.areComponentsBound() && holder.value() != Items.ENDER_PEARL) {
        holder.bindComponents(defaultComponents);
      }
    });
    Items.ENDER_PEARL.builtInRegistryHolder().bindComponents(
        DataComponentMap.builder()
            .set(DataComponents.MAX_STACK_SIZE, 16)
            .build());
    initialized = true;
  }
}
