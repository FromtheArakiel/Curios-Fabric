package dev.arakiel.curiosfabric.api;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nonnull;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagFile;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.data.IEntitiesData;
import dev.arakiel.curiosfabric.api.type.data.ISlotData;
import dev.arakiel.curiosfabric.common.data.EntitiesData;
import dev.arakiel.curiosfabric.common.data.SlotData;

/**
 * Basic data generator for curios slots and entities.
 *
 * <p>The Neoforge edition took an {@code ExistingFileHelper} from Neoforge's data generator API.
 * Fabric's data generation is built on vanilla's {@link PackOutput} only, so the helper parameter
 * was dropped. {@code FabricDataOutput} extends {@link PackOutput}, so this provider can be used
 * from a Fabric data generator unchanged.</p>
 */
public abstract class CuriosDataProvider implements DataProvider {
  private final PackOutput.PathProvider entitiesPathProvider;
  private final PackOutput.PathProvider slotsPathProvider;
  private final PackOutput.PathProvider itemTagsPathProvider;
  private final CompletableFuture<HolderLookup.Provider> registries;
  private final String modId;
  private final Map<String, ISlotData> slotBuilders = new HashMap<>();
  private final Map<String, IEntitiesData> entitiesBuilders = new HashMap<>();
  private final Map<TagKey<Item>, TagBuilder> itemTagBuilders = new HashMap<>();

  public CuriosDataProvider(String modId, PackOutput output,
                            CompletableFuture<HolderLookup.Provider> registries) {
    this.modId = modId;
    this.entitiesPathProvider =
        output.createPathProvider(PackOutput.Target.DATA_PACK, "curiosfabric/entities");
    this.slotsPathProvider =
        output.createPathProvider(PackOutput.Target.DATA_PACK, "curiosfabric/slots");
    this.itemTagsPathProvider = output.createRegistryTagsPathProvider(Registries.ITEM);
    this.registries = registries;
  }

  public abstract void generate(HolderLookup.Provider registries);

  @Nonnull
  public CompletableFuture<?> run(@Nonnull CachedOutput pOutput) {
    return this.registries.thenCompose((registryProvider) -> {
      List<CompletableFuture<?>> list = new ArrayList<>();
      this.generate(registryProvider);
      DynamicOps<JsonElement> dynamicOps =
          registryProvider.createSerializationContext(JsonOps.INSTANCE);
      this.slotBuilders.forEach((slot, slotBuilder) -> {
        Path path =
            this.slotsPathProvider.json(Identifier.fromNamespaceAndPath(this.modId, slot));
        list.add(CompletableFuture.supplyAsync(() ->
            ISlotData.Entry.CODEC.encodeStart(dynamicOps, slotBuilder.build())
                .getOrThrow(message -> new RuntimeException(
                    "Failed to encode %s: %s".formatted(path, message))))
            .thenComposeAsync(encoded -> DataProvider.saveStable(pOutput, encoded, path)));
      });
      this.entitiesBuilders.forEach((entities, entitiesBuilder) -> {
        Path path = this.entitiesPathProvider.json(
            Identifier.fromNamespaceAndPath(this.modId, entities));
        list.add(CompletableFuture.supplyAsync(() ->
            IEntitiesData.Entry.CODEC.encodeStart(dynamicOps, entitiesBuilder.build())
                .getOrThrow(message -> new RuntimeException(
                    "Failed to encode %s: %s".formatted(path, message))))
            .thenComposeAsync(encoded -> DataProvider.saveStable(pOutput, encoded, path)));
      });
      this.itemTagBuilders.forEach((tagKey, builder) -> {
        Path path = this.itemTagsPathProvider.json(tagKey.location());
        TagFile file = new TagFile(builder.build(), builder.shouldReplace());
        list.add(DataProvider.saveStable(pOutput, TagFile.CODEC, file, path));
      });
      return CompletableFuture.allOf(list.toArray(CompletableFuture[]::new));
    });
  }

  public final ISlotData createSlot(String id) {
    return this.slotBuilders.computeIfAbsent(id, CuriosDataProvider::createSlotData);
  }

  public final ISlotData getSlot(String id) {
    return this.slotBuilders.getOrDefault(id, createSlotData(id));
  }

  public final ISlotData copySlot(String id, String copyId) {

    if (id.equals(copyId)) {
      return createSlot(id);
    }
    return this.slotBuilders.computeIfAbsent(id, key -> {
      ISlotData source = this.slotBuilders.get(copyId);
      if (source instanceof SlotData slotData) {
        return slotData.copy(id);
      }
      return createSlotData(id);
    });
  }

  public final IEntitiesData createEntities(String id) {
    return this.entitiesBuilders.computeIfAbsent(id, (k) -> createEntitiesData());
  }

  public final IEntitiesData copyEntities(String id, String copyId) {

    if (id.equals(copyId)) {
      return createEntities(id);
    }
    return this.entitiesBuilders.computeIfAbsent(id, key -> {
      IEntitiesData source = this.entitiesBuilders.get(copyId);
      return source instanceof EntitiesData entitiesData
          ? entitiesData.copy()
          : createEntitiesData();
    });
  }

  public final TagAppender<Item> tag(TagKey<Item> tag) {
    return tagAppender(tag);
  }

  public final TagAppender<Item> tag(String id) {
    return this.tag(TagKey.create(
        Registries.ITEM,
        Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, id)));
  }

  public final TagAppender<Item> tag(ISlotData slot) {
    return this.tag(slot.getId());
  }

  private TagAppender<Item> tagAppender(TagKey<Item> tag) {
    TagBuilder builder = this.itemTagBuilders.computeIfAbsent(tag, ignored -> TagBuilder.create());
    return TagAppender.forBuilder(builder);
  }

  @Nonnull
  public final String getName() {
    return "Curios for " + this.modId;
  }

  private static ISlotData createSlotData(String id) {
    return new SlotData(id);
  }

  private static IEntitiesData createEntitiesData() {
    return new EntitiesData();
  }
}
