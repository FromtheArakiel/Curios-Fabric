package dev.arakiel.curiosfabric.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import dev.arakiel.curiosfabric.api.type.data.ISlotData;
import dev.arakiel.curiosfabric.TestBootstrap;

class CuriosDataProviderTest {

  @BeforeAll
  static void setup() {
    TestBootstrap.bootStrap();
  }

  @Test
  void generatesNativeDataPathsAndKeepsCopiedSlotBuildersIndependent(
      @TempDir Path outputDirectory) {
    PackOutput output = new PackOutput(outputDirectory);
    CuriosDataProvider provider = new CuriosDataProvider(
        "testmod", output, CompletableFuture.completedFuture(RegistryAccess.EMPTY)) {
      @Override
      public void generate(net.minecraft.core.HolderLookup.Provider registries) {
        ISlotData ring = this.createSlot("ring").size(2);
        ISlotData copied = this.copySlot("copied_ring", "ring").size(5);
        this.tag("ring").add(BuiltInRegistries.ITEM.getResourceKey(Items.GOLD_INGOT).orElseThrow());
        this.tag(copied).add(BuiltInRegistries.ITEM.getResourceKey(Items.APPLE).orElseThrow());
        assertEquals(2, ring.serialize(registries).get("size").getAsInt());
        assertEquals(5, copied.serialize(registries).get("size").getAsInt());
        assertEquals("copied_ring", this.getSlot("copied_ring").getId());
        assertEquals("missing", this.getSlot("missing").getId());
      }
    };

    CachedOutput outputProvider = (path, data, hash) -> {
      Files.createDirectories(path.getParent());
      Files.write(path, data);
    };
    provider.run(outputProvider).join();

    assertTrue(Files.exists(
        outputDirectory.resolve("data/testmod/curiosfabric/slots/ring.json")));
    assertTrue(Files.exists(
        outputDirectory.resolve("data/testmod/curiosfabric/slots/copied_ring.json")));
    assertTrue(Files.exists(output.createRegistryTagsPathProvider(
        net.minecraft.core.registries.Registries.ITEM)
        .json(CuriosTags.createItemTag("ring").location())));
  }
}
