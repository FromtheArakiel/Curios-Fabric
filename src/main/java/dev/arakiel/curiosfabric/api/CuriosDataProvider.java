package dev.arakiel.curiosfabric.api;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nonnull;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import dev.arakiel.curiosfabric.api.type.data.IEntitiesData;
import dev.arakiel.curiosfabric.api.type.data.ISlotData;
import dev.arakiel.curiosfabric.common.data.EntitiesData;
import dev.arakiel.curiosfabric.common.data.SlotData;

public abstract class CuriosDataProvider implements DataProvider {

  private final PackOutput.PathProvider entitiesPathProvider;
  private final PackOutput.PathProvider slotsPathProvider;
  private final CompletableFuture<HolderLookup.Provider> registries;
  private final String modId;
  private final Map<String, ISlotData> slotBuilders = new HashMap<>();
  private final Map<String, IEntitiesData> entitiesBuilders = new HashMap<>();

  public CuriosDataProvider(String modId, PackOutput output,
                            CompletableFuture<HolderLookup.Provider> registries) {
    this.modId = modId;
    this.entitiesPathProvider =
        output.createPathProvider(PackOutput.Target.DATA_PACK, "curiosfabric/entities");
    this.slotsPathProvider =
        output.createPathProvider(PackOutput.Target.DATA_PACK, "curiosfabric/slots");
    this.registries = registries;
  }

  public abstract void generate(HolderLookup.Provider registries);

  @Nonnull
  @Override
  public CompletableFuture<?> run(@Nonnull CachedOutput output) {
    return this.registries.thenCompose(provider -> {
      List<CompletableFuture<?>> futures = new ArrayList<>();
      this.generate(provider);
      this.slotBuilders.forEach((slot, builder) -> {
        Path path = this.slotsPathProvider.json(
            new ResourceLocation(this.modId, slot));
        futures.add(DataProvider.saveStable(output, builder.serialize(), path));
      });
      this.entitiesBuilders.forEach((entities, builder) -> {
        Path path = this.entitiesPathProvider.json(
            new ResourceLocation(this.modId, entities));
        futures.add(DataProvider.saveStable(output, builder.serialize(), path));
      });
      return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    });
  }

  public final ISlotData createSlot(String id) {
    return this.slotBuilders.computeIfAbsent(id, key -> createSlotData());
  }

  public final ISlotData copySlot(String id, String copyId) {
    return id.equals(copyId) ? this.createSlot(id)
        : this.slotBuilders.computeIfAbsent(id,
            key -> this.slotBuilders.getOrDefault(copyId, createSlotData()));
  }

  public final IEntitiesData createEntities(String id) {
    return this.entitiesBuilders.computeIfAbsent(id, key -> createEntitiesData());
  }

  public final IEntitiesData copyEntities(String id, String copyId) {
    return id.equals(copyId) ? this.createEntities(id)
        : this.entitiesBuilders.computeIfAbsent(id,
            key -> this.entitiesBuilders.getOrDefault(copyId, createEntitiesData()));
  }

  @Nonnull
  @Override
  public final String getName() {
    return "Curios for " + this.modId;
  }

  private static ISlotData createSlotData() {
    return new SlotData();
  }

  private static IEntitiesData createEntitiesData() {
    return new EntitiesData();
  }
}
