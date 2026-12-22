package dev.arakiel.curiosfabric.common.data;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nonnull;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import java.util.List;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;
import dev.arakiel.curiosfabric.common.extension.SlotDataDirectory;
import dev.arakiel.curiosfabric.common.util.CuriosConditions;

public class CuriosEntityManager extends SimpleReloadListener<Void> {

  /** The id under which this listener is registered with the Fabric resource loader. */
  public static final Identifier ID =
      Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "entities");

  public static CuriosEntityManager SERVER = new CuriosEntityManager();
  public static CuriosEntityManager CLIENT = new CuriosEntityManager();
  private Map<EntityType<?>, Map<String, ISlotType>> entitySlots = ImmutableMap.of();
  private Map<String, Set<String>> idToMods = ImmutableMap.of();

  public CuriosEntityManager() {
  }

  /** CuriosFabric-owned data plus entity directories contributed by compatibility bridges. */
  private static List<String> directories() {
    List<String> result = new java.util.ArrayList<>();
    result.add(CuriosFabricConstants.MOD_ID + "/entities");
    for (SlotDataDirectory directory : CurioExtensions.slotDataDirectories()) {
      if (directory.path().endsWith("/entities") && !result.contains(directory.path())) {
        result.add(directory.path());
      }
    }
    return List.copyOf(result);
  }

  /** Reads a JSON file of the foreign data layout, which the superclass does not hand over. */
  private static JsonElement readJson(IoSupplier<InputStream> supplier) {

    try (Reader reader = new InputStreamReader(supplier.get(), StandardCharsets.UTF_8)) {
      return JsonParser.parseReader(reader);
    } catch (Exception exception) {
      CuriosFabricConstants.LOG.error("Failed to read a curio entity data file", exception);
      return null;
    }
  }

  @Override
  protected Void prepare(@Nonnull PreparableReloadListener.SharedState state) {
    return null;
  }

  @Override
  protected void apply(Void ignored, @Nonnull PreparableReloadListener.SharedState state) {
    this.apply(state.resourceManager());
  }

  private void apply(@Nonnull ResourceManager pResourceManager) {
    Map<EntityType<?>, ImmutableMap.Builder<String, ISlotType>> map = new HashMap<>();
    Map<String, ImmutableSet.Builder<String>> modMap = new HashMap<>();
    Map<Identifier, JsonElement> sorted = new LinkedHashMap<>();
    pResourceManager.listPacks().forEach(packResources -> {
      Set<String> namespaces = packResources.getNamespaces(PackType.SERVER_DATA);

      for (String namespace : namespaces) {

        for (String directory : directories()) {
          packResources.listResources(PackType.SERVER_DATA, namespace, directory,
              (resourceLocation, inputStreamIoSupplier) -> {
                String path = resourceLocation.getPath();
                Identifier rl = Identifier.fromNamespaceAndPath(namespace,
                    path.substring(directory.length() + 1, path.length() - ".json".length()));
                JsonElement el = readJson(inputStreamIoSupplier);

                if (el != null) {
                  sorted.put(rl, el);
                }
              });
        }
      }
    });

    for (Map.Entry<Identifier, JsonElement> entry : sorted.entrySet()) {
      Identifier resourcelocation = entry.getKey();

      if (resourcelocation.getPath().startsWith("_")) {
        continue;
      }

      try {
        JsonObject jsonObject = GsonHelper.convertToJsonObject(entry.getValue(), "top element");

        for (Map.Entry<EntityType<?>, Map<String, ISlotType>> entry1 : getSlotsForEntities(
            jsonObject, resourcelocation).entrySet()) {

          if (GsonHelper.getAsBoolean(jsonObject, "replace", false)) {
            ImmutableMap.Builder<String, ISlotType> builder = ImmutableMap.builder();
            builder.putAll(entry1.getValue());
            map.put(entry1.getKey(), builder);
          } else {
            map.computeIfAbsent(entry1.getKey(), (k) -> ImmutableMap.builder())
                .putAll(entry1.getValue());
          }
          modMap.computeIfAbsent(resourcelocation.getPath(), (k) -> ImmutableSet.builder())
              .add(resourcelocation.getNamespace());
        }
      } catch (IllegalArgumentException | JsonParseException e) {
        CuriosFabricConstants.LOG.error("Parsing error loading curio entity {}", resourcelocation, e);
      }
    }
    Map<String, ISlotType> configSlots = new HashMap<>();

    for (String configSlot : CuriosSlotManager.SERVER.getConfigSlots()) {
      CuriosSlotManager.SERVER.resolveSlot(configSlot)
          .ifPresentOrElse(slot -> configSlots.put(slot.getIdentifier(), slot),
              () -> CuriosFabricConstants.LOG.error("{} is not a registered slot type!", configSlot));
    }
    map.computeIfAbsent(EntityTypes.PLAYER, (k) -> ImmutableMap.builder()).putAll(configSlots);
    this.entitySlots = map.entrySet().stream().collect(
        ImmutableMap.toImmutableMap(Map.Entry::getKey,
            (entry) -> entry.getValue().buildKeepingLast()));
    this.idToMods = modMap.entrySet().stream()
        .collect(ImmutableMap.toImmutableMap(Map.Entry::getKey, entry -> entry.getValue().build()));
    CuriosFabricConstants.LOG.info("Loaded {} curio entities", map.size());
  }

  public static ListTag getSyncPacket() {
    ListTag tag = new ListTag();

    for (Map.Entry<EntityType<?>, Map<String, ISlotType>> entry : SERVER.entitySlots.entrySet()) {
      Identifier rl = BuiltInRegistries.ENTITY_TYPE.getKey(entry.getKey());

      CompoundTag entity = new CompoundTag();
      entity.putString("Entity", rl.toString());
      ListTag tag1 = new ListTag();

      for (Map.Entry<String, ISlotType> val : entry.getValue().entrySet()) {
        tag1.add(StringTag.valueOf(val.getKey()));
      }
      entity.put("Slots", tag1);
      tag.add(entity);
    }
    return tag;
  }

  public static void applySyncPacket(ListTag tag) {
    Map<EntityType<?>, ImmutableMap.Builder<String, ISlotType>> map = new HashMap<>();

    for (Tag tag1 : tag) {

      if (tag1 instanceof CompoundTag entity) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(
            Identifier.parse(entity.getStringOr("Entity", ""))).orElse(null);

        if (type != null) {
          ListTag slots = entity.getListOrEmpty("Slots");

          for (Tag slot : slots) {

            if (slot instanceof StringTag stringTag) {
              String id = stringTag.value();
              CuriosSlotManager.CLIENT.getSlot(id).ifPresent(
                  slotType -> map.computeIfAbsent(type, (k) -> ImmutableMap.builder())
                      .put(id, slotType));
            }
          }
        }
      }
    }
    CLIENT.entitySlots = map.entrySet().stream().collect(
        ImmutableMap.toImmutableMap(Map.Entry::getKey, (entry) -> entry.getValue().build()));
  }

  private static Map<EntityType<?>, Map<String, ISlotType>> getSlotsForEntities(
      JsonObject jsonObject, Identifier resourceLocation) {
    Map<EntityType<?>, Map<String, ISlotType>> map = new HashMap<>();

    if (!CuriosConditions.matches(jsonObject)) {
      CuriosFabricConstants.LOG.debug("Skipping loading entity file {} as its conditions were not met",
          resourceLocation);
      return map;
    }
    JsonArray jsonEntities = GsonHelper.getAsJsonArray(jsonObject, "entities", new JsonArray());
    Set<EntityType<?>> toAdd = new HashSet<>();

    for (JsonElement jsonEntity : jsonEntities) {
      String entity = jsonEntity.getAsString();

      if (entity.startsWith("#")) {
        for (Holder<EntityType<?>> entityTypeHolder :
            BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(
                TagKey.create(Registries.ENTITY_TYPE,
                    Identifier.parse(entity.substring(1))))) {
          toAdd.add(entityTypeHolder.value());
        }
      } else {
        EntityType<?> type =
            BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(entity)).orElse(null);

        if (type != null) {
          toAdd.add(type);
        } else {
          CuriosFabricConstants.LOG.error("{} is not a registered entity type!", entity);
        }
      }
    }
    JsonArray jsonSlots = GsonHelper.getAsJsonArray(jsonObject, "slots", new JsonArray());
    Map<String, ISlotType> slots = new HashMap<>();

    for (JsonElement jsonSlot : jsonSlots) {
      if (jsonSlot.isJsonPrimitive()) {
        String id = jsonSlot.getAsString();
        CuriosSlotManager.SERVER.resolveSlot(id)
            .ifPresentOrElse(slot -> slots.put(slot.getIdentifier(), slot),
                () -> CuriosFabricConstants.LOG.error(
                    "{} is not a registered slot type!", id));
        continue;
      }
      if (!jsonSlot.isJsonObject()) {
        continue;
      }
      JsonObject inline = jsonSlot.getAsJsonObject();
      boolean create = GsonHelper.getAsBoolean(inline, "create", true);
      JsonObject slotJson = GsonHelper.getAsJsonObject(inline, "slot");
      String id = GsonHelper.getAsString(slotJson, "id");
      ISlotType slot = CuriosSlotManager.SERVER.resolveSlot(id).orElse(null);
      if (slot == null && create) {
        dev.arakiel.curiosfabric.common.slottype.SlotType.Builder builder =
            new dev.arakiel.curiosfabric.common.slottype.SlotType.Builder(id);
        try {
          CuriosSlotManager.fromJson(builder, slotJson);
          slot = builder.build();
          CuriosSlotManager.SERVER.mergeSlot(slot);
        } catch (IllegalArgumentException | JsonParseException exception) {
          CuriosFabricConstants.LOG.error(
              "Failed to create inline curio slot {} from {}", id, resourceLocation, exception);
        }
      }
      if (slot != null) {
        slots.put(slot.getIdentifier(), slot);
      } else {
        CuriosFabricConstants.LOG.error("{} is not a registered slot type!", id);
      }
    }

    for (EntityType<?> entityType : toAdd) {
      map.computeIfAbsent(entityType, (k) -> new HashMap<>()).putAll(slots);
    }
    return map;
  }

  public Map<String, ISlotType> getEntitySlots(EntityType<?> type) {

    if (this.entitySlots.containsKey(type)) {
      return this.entitySlots.get(type);
    }
    return ImmutableMap.of();
  }

  /** Adds dynamically discovered entity-to-slot assignments. */
  public void mergeEntitySlots(Map<EntityType<?>, Map<String, ISlotType>> additions) {
    if (additions.isEmpty()) {
      return;
    }
    Map<EntityType<?>, Map<String, ISlotType>> merged = new HashMap<>(this.entitySlots);
    additions.forEach((entityType, slots) -> {
      Map<String, ISlotType> entitySlots =
          new LinkedHashMap<>(merged.getOrDefault(entityType, Map.of()));
      slots.forEach(entitySlots::putIfAbsent);
      merged.put(entityType, ImmutableMap.copyOf(entitySlots));
    });
    this.entitySlots = ImmutableMap.copyOf(merged);
  }

  /** Drops entity assignments whose slot type no longer exists in the authoritative slot table. */
  public void retainSlots(Set<String> retainedSlotIds) {
    Map<EntityType<?>, Map<String, ISlotType>> retained = new HashMap<>();
    this.entitySlots.forEach((entityType, slots) -> {
      Map<String, ISlotType> filtered = new LinkedHashMap<>();
      slots.forEach((id, slot) -> {
        if (retainedSlotIds.contains(id)) {
          filtered.put(id, slot);
        }
      });
      if (!filtered.isEmpty()) {
        retained.put(entityType, ImmutableMap.copyOf(filtered));
      }
    });
    this.entitySlots = ImmutableMap.copyOf(retained);
  }

  public Map<String, Set<String>> getModsFromSlots() {
    return ImmutableMap.copyOf(idToMods);
  }
}
