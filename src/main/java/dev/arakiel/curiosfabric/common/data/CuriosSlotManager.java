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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.stream.Collectors;
import javax.annotation.Nonnull;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import org.apache.commons.lang3.EnumUtils;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import dev.arakiel.curiosfabric.api.common.DropRule;
import dev.arakiel.curiosfabric.common.CuriosFabricConfig;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;
import dev.arakiel.curiosfabric.common.extension.SlotDataDirectory;
import dev.arakiel.curiosfabric.common.util.CuriosConditions;
import dev.arakiel.curiosfabric.common.slottype.CuriosSlotTypeRegistry;
import dev.arakiel.curiosfabric.common.slottype.SlotType;
import dev.arakiel.curiosfabric.common.slottype.SlotTypeMetadata;

public class CuriosSlotManager extends SimpleReloadListener<Void> {

  /** The id under which this listener is registered with the Fabric resource loader. */
  public static final Identifier ID =
      Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "slots");

  public static CuriosSlotManager SERVER = new CuriosSlotManager();
  public static CuriosSlotManager CLIENT = new CuriosSlotManager();
  private Map<String, ISlotType> slots = ImmutableMap.of();
  private Set<String> configSlots = ImmutableSet.of();
  private Map<String, Identifier> icons = ImmutableMap.of();
  private Map<String, Set<String>> idToMods = ImmutableMap.of();

  public CuriosSlotManager() {
  }

  /** CuriosFabric-owned data plus slot directories contributed by compatibility bridges. */
  private static List<DataDirectory> directories() {
    List<DataDirectory> result = new ArrayList<>();
    result.add(new DataDirectory(
        CuriosFabricConstants.MOD_ID + "/slots", SlotSource.CURIOSFABRIC, false));
    for (SlotDataDirectory directory : CurioExtensions.slotDataDirectories()) {
      if (directory.path().endsWith("/slots")
          && result.stream().noneMatch(value -> value.path().equals(directory.path()))) {
        result.add(new DataDirectory(
            directory.path(), directory.source(), directory.nativeMapping()));
      }
    }
    return List.copyOf(result);
  }

  private static String externalSlotId(String namespace, String path) {
    return namespace.toLowerCase(java.util.Locale.ROOT) + "_" + path;
  }

  /** Reads a JSON file of the foreign data layout, which the superclass does not hand over. */
  private static JsonElement readJson(IoSupplier<InputStream> supplier) {

    try (Reader reader = new InputStreamReader(supplier.get(), StandardCharsets.UTF_8)) {
      return JsonParser.parseReader(reader);
    } catch (Exception exception) {
      CuriosFabricConstants.LOG.error("Failed to read a curio slot data file", exception);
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
    CuriosSlotTypeRegistry.buildEntrypointSlots();
    Map<String, SlotType.Builder> map = new HashMap<>();
    Map<String, ImmutableSet.Builder<String>> modMap = new HashMap<>();
    Map<Identifier, JsonElement> sorted = new LinkedHashMap<>();
    Map<Identifier, SlotSource> sourceMap = new HashMap<>();
    Map<Identifier, Boolean> nativeMap = new HashMap<>();
    for (DataDirectory directory : directories()) {
      Map<Identifier, Resource> resources = pResourceManager.listResources(directory.path(),
          resource -> resource.getPath().endsWith(".json"));
      CuriosFabricConstants.LOG.info(
          "Found {} slot resources in {}", resources.size(), directory.path());
      resources.forEach((resourceLocation, resource) -> {
            String path = resourceLocation.getPath();
            Identifier slot = Identifier.fromNamespaceAndPath(
                resourceLocation.getNamespace(),
                path.substring(directory.path().length() + 1,
                    path.length() - ".json".length()));
            JsonElement element = readJson(resource::open);
            if (element != null) {
              sorted.put(slot, element);
              sourceMap.put(slot, directory.source());
              nativeMap.put(slot, directory.nativeMapping());
            }
          });
    }

    for (Map.Entry<Identifier, JsonElement> entry : sorted.entrySet()) {
      Identifier resourcelocation = entry.getKey();

      if (resourcelocation.getNamespace().equals(CuriosFabricConstants.MOD_ID)) {

        try {
          String id = resourcelocation.getPath();
          SlotSource source = sourceMap.getOrDefault(
              resourcelocation, SlotSource.CURIOSFABRIC);
          String nativeId = nativeMap.getOrDefault(resourcelocation, false)
              ? CurioExtensions.nativeMappedId(source, id).orElse(null) : null;
          final String mappingId = nativeId == null ? id : nativeId;
          final String slotId = nativeId == null
              ? (source == SlotSource.CURIOSFABRIC
                  ? id : source.id() + "_"
                      + externalSlotId(resourcelocation.getNamespace(), id))
              : nativeId;

          if (!CuriosConditions.matches(entry.getValue().getAsJsonObject())) {
            CuriosFabricConstants.LOG.debug("Skipping loading slot {} as its conditions were not met",
                resourcelocation);
            continue;
          }
          SlotType.Builder builder =
              map.computeIfAbsent(slotId, (k) -> new SlotType.Builder(slotId));
          builder.mappingIdentifier(mappingId);
          builder.sourceIfAbsent(source);
          fromJson(builder, GsonHelper.convertToJsonObject(entry.getValue(), "top element"));
          modMap.computeIfAbsent(slotId, (k) -> ImmutableSet.builder())
              .add(resourcelocation.getNamespace());
        } catch (IllegalArgumentException | JsonParseException e) {
          CuriosFabricConstants.LOG.error("Parsing error loading curio slot {}", resourcelocation, e);
        }
      }
    }

    // CuriosFabric entrypoint slot registrations
    for (Map.Entry<String, SlotType.Builder> entry : CuriosSlotTypeRegistry.getEntrypointBuilders()
        .entrySet()) {
      SlotType.Builder builder =
          map.computeIfAbsent(entry.getKey(), (k) -> new SlotType.Builder(entry.getKey()));
      builder.sourceIfAbsent(SlotSource.CURIOSFABRIC);
      builder.apply(entry.getValue());
    }

    for (Map.Entry<String, Set<String>> entry : CuriosSlotTypeRegistry.getIdsToMods().entrySet()) {
      modMap.computeIfAbsent(entry.getKey(), (k) -> ImmutableSet.builder())
          .addAll(entry.getValue());
    }

    for (Map.Entry<Identifier, JsonElement> entry : sorted.entrySet()) {
      Identifier resourcelocation = entry.getKey();

      if (resourcelocation.getPath().startsWith("_") ||
          resourcelocation.getNamespace().equals(CuriosFabricConstants.MOD_ID)) {
        continue;
      }

      try {
        String id = resourcelocation.getPath();
        SlotSource source = sourceMap.getOrDefault(
            resourcelocation, SlotSource.CURIOSFABRIC);
        String nativeId = nativeMap.getOrDefault(resourcelocation, false)
            ? CurioExtensions.nativeMappedId(source, id).orElse(null) : null;
        final String mappingId = nativeId == null ? id : nativeId;
        final String slotId = nativeId == null
            ? (source == SlotSource.CURIOSFABRIC
                ? id : source.id() + "_"
                    + externalSlotId(resourcelocation.getNamespace(), id))
            : nativeId;

        if (!CuriosConditions.matches(entry.getValue().getAsJsonObject())) {
          CuriosFabricConstants.LOG.debug("Skipping loading slot {} as its conditions were not met",
              resourcelocation);
          continue;
        }
        SlotType.Builder builder =
            map.computeIfAbsent(slotId, (k) -> new SlotType.Builder(slotId));
        builder.mappingIdentifier(mappingId);
        builder.sourceIfAbsent(source);
        fromJson(builder, GsonHelper.convertToJsonObject(entry.getValue(), "top element"));
          modMap.computeIfAbsent(slotId, (k) -> ImmutableSet.builder())
            .add(resourcelocation.getNamespace());
      } catch (IllegalArgumentException | JsonParseException e) {
        CuriosFabricConstants.LOG.error("Parsing error loading curio slot {}", resourcelocation, e);
      }
    }

    try {
      Set<String> configs = fromConfig(map);
      this.configSlots = ImmutableSet.copyOf(configs);

      for (String id : configs) {
        modMap.computeIfAbsent(id, (k) -> ImmutableSet.builder()).add("config");
      }
    } catch (IllegalArgumentException e) {
      CuriosFabricConstants.LOG.error("Config parsing error", e);
    }
    this.slots = map.entrySet().stream()
        .collect(ImmutableMap.toImmutableMap(Map.Entry::getKey, entry -> entry.getValue().build()));
    this.idToMods = modMap.entrySet().stream()
        .collect(ImmutableMap.toImmutableMap(Map.Entry::getKey, entry -> entry.getValue().build()));
    CuriosFabricConstants.LOG.info("Loaded {} curio slots ({})", map.size(),
        Arrays.stream(SlotSource.values())
            .map(source -> source.id() + "=" + this.slots.values().stream()
                .filter(slot -> SlotTypeMetadata.source(slot) == source)
                .count())
            .collect(Collectors.joining(", ")));
  }

  public Map<String, ISlotType> getSlots() {
    return this.slots;
  }

  /** Adds a slot definition supplied inline by an entity data file. */
  public void mergeSlot(ISlotType slot) {
    Map<String, ISlotType> updated = new LinkedHashMap<>(this.slots);
    updated.put(slot.getIdentifier(), slot);
    this.slots = ImmutableMap.copyOf(updated);
  }

  /** Adds dynamically discovered compatibility slots without replacing data-defined slots. */
  public void mergeSlots(Map<String, ISlotType> additions) {
    mergeSlots(additions, null);
  }

  /**
   * Adds dynamically discovered compatibility slots and records their source for diagnostics.
   */
  public void mergeSlots(Map<String, ISlotType> additions, String sourceModId) {
    if (additions.isEmpty()) {
      return;
    }
    Map<String, ISlotType> merged = new LinkedHashMap<>(this.slots);
    Set<String> added = new HashSet<>();
    additions.forEach((id, slot) -> {
      if (!merged.containsKey(id)) {
        merged.put(id, slot);
        added.add(id);
      }
    });
    this.slots = ImmutableMap.copyOf(merged);
    if (sourceModId == null || added.isEmpty()) {
      return;
    }
    Map<String, Set<String>> addedSources = new LinkedHashMap<>();
    for (String id : added) {
      addedSources.put(id, Set.of(sourceModId));
    }
    mergeSlotSources(addedSources);
  }

  /** Records the provider mods for dynamically discovered slot types. */
  public void mergeSlotSources(Map<String, Set<String>> sources) {
    if (sources.isEmpty()) {
      return;
    }
    Map<String, Set<String>> mergedSources = new LinkedHashMap<>();
    this.idToMods.forEach((id, owners) ->
        mergedSources.put(id, new HashSet<>(owners)));
    sources.forEach((id, owners) ->
        mergedSources.computeIfAbsent(id, ignored -> new HashSet<>()).addAll(owners));
    this.idToMods = mergedSources.entrySet().stream()
        .collect(ImmutableMap.toImmutableMap(Map.Entry::getKey,
            entry -> ImmutableSet.copyOf(entry.getValue())));
  }

  /**
   * Removes stale dynamically-contributed slots while preserving data-pack and config slots.
   *
   * @param retainedIds final slot ids present in the authoritative snapshot
   * @param bridgeOwners bridge ids whose dynamic contributions may be removed
   */
  public void retainDynamicSlots(Set<String> retainedIds, Set<String> bridgeOwners) {
    Map<String, ISlotType> retainedSlots = new LinkedHashMap<>(this.slots);
    Map<String, Set<String>> retainedOwners = new LinkedHashMap<>();
    retainedSlots.keySet().removeIf(id -> {
      Set<String> owners = this.idToMods.getOrDefault(id, Set.of());
      return !retainedIds.contains(id)
          && owners.stream().anyMatch(bridgeOwners::contains);
    });
    this.idToMods.forEach((id, owners) -> {
      if (retainedSlots.containsKey(id)) {
        retainedOwners.put(id, new HashSet<>(owners));
      }
    });
    this.slots = ImmutableMap.copyOf(retainedSlots);
    this.idToMods = retainedOwners.entrySet().stream()
        .collect(ImmutableMap.toImmutableMap(
            Map.Entry::getKey, entry -> ImmutableSet.copyOf(entry.getValue())));
  }

  public Optional<ISlotType> getSlot(String id) {
    return Optional.ofNullable(this.slots.get(id));
  }

  /** Resolves a data-pack slot reference to its unique slot instance key. */
  public Optional<ISlotType> resolveSlot(String id) {
    ISlotType exact = this.slots.get(id);
    if (exact != null) {
      return Optional.of(exact);
    }
    Identifier location = Identifier.tryParse(id);
    if (location != null) {
      String externalSuffix = externalSlotId(location.getNamespace(), location.getPath());
      for (ISlotType slot : this.slots.values()) {
        if (slot.getIdentifier().endsWith(externalSuffix)) {
          return Optional.of(slot);
        }
      }
      for (SlotSource source : SlotSource.values()) {
        String nativeId = CurioExtensions.nativeMappedId(source, location.getPath())
            .orElse(null);
        if (nativeId != null && this.slots.containsKey(nativeId)) {
          return Optional.of(this.slots.get(nativeId));
        }
      }
    }
    return this.slots.values().stream()
        .filter(slot -> SlotTypeMetadata.mappingId(slot).equals(id))
        .findFirst();
  }

  public static ListTag getSyncPacket() {
    ListTag tag = new ListTag();

    for (Map.Entry<String, ISlotType> entry : SERVER.slots.entrySet()) {
      tag.add(SlotTypeMetadata.writeNbt(entry.getValue()));
    }
    return tag;
  }

  public static void applySyncPacket(ListTag tag) {
    ImmutableMap.Builder<String, ISlotType> map = ImmutableMap.builder();

    for (Tag tag1 : tag) {

      if (tag1 instanceof CompoundTag slotType) {
        ISlotType type = SlotType.from(slotType);
        map.put(type.getIdentifier(), type);
      }
    }
    CLIENT.slots = map.build();
  }

  public void setIcons(Map<String, Identifier> icons) {
    this.icons = ImmutableMap.copyOf(icons);
  }

  public Set<String> getConfigSlots() {
    return this.configSlots;
  }

  public Map<String, Identifier> getIcons() {
    return this.icons;
  }

  public Identifier getIcon(String identifier) {
    return this.icons.getOrDefault(identifier,
        Identifier.fromNamespaceAndPath(
            dev.arakiel.curiosfabric.CuriosFabricConstants.MOD_ID, "slot/empty_curio_slot"));
  }

  public Map<String, Set<String>> getModsFromSlots() {
    return this.idToMods;
  }

  public static Set<String> fromConfig(Map<String, SlotType.Builder> map)
      throws IllegalArgumentException {
    List<Map<String, String>> parsed = new ArrayList<>();
    List<? extends String> list = CuriosFabricConfig.COMMON.value().slots;
    Set<String> results = new HashSet<>();

    for (String s : list) {
      StringTokenizer tokenizer = new StringTokenizer(s, ";");
      Map<String, String> subMap = new HashMap<>();

      while (tokenizer.hasMoreTokens()) {
        String token = tokenizer.nextToken();
        String[] keyValue = token.split("=");
        subMap.put(keyValue[0], keyValue[1]);
      }

      if (subMap.containsKey("id")) {
        parsed.add(subMap);
      } else {
        throw new IllegalArgumentException(
            "Cannot load config entry " + s + " due to missing id field");
      }
    }

    for (Map<String, String> entry : parsed) {
      String id = entry.get("id");
      SlotType.Builder builder = map.computeIfAbsent(id, (k) -> new SlotType.Builder(id));
      Integer size = entry.containsKey("size") ? Integer.parseInt(entry.get("size")) : null;

      if (size != null && size < 0) {
        throw new IllegalArgumentException("Size cannot be less than 0!");
      }
      String operation = entry.getOrDefault("operation", "SET");

      if (!operation.equals("SET") && !operation.equals("ADD") && !operation.equals("REMOVE")) {
        throw new IllegalArgumentException(operation + " is not a valid operation!");
      }
      String dropRule = entry.getOrDefault("drop_rule", "");

      if (!dropRule.isEmpty() && !EnumUtils.isValidEnum(DropRule.class, dropRule)) {
        throw new IllegalArgumentException(dropRule + " is not a valid drop rule!");
      }
      results.add(id);
      boolean replace = true;
      Integer order = entry.containsKey("order") ? Integer.parseInt(entry.get("order")) : null;
      String icon = entry.getOrDefault("icon", "");
      Boolean toggle =
          entry.containsKey("render_toggle") ? Boolean.parseBoolean(entry.get("render_toggle")) :
              null;
      Boolean cosmetic =
          entry.containsKey("add_cosmetic") ? Boolean.parseBoolean(entry.get("add_cosmetic")) :
              null;
      Boolean nativeGui =
          entry.containsKey("use_native_gui") ? Boolean.parseBoolean(entry.get("use_native_gui")) :
              null;

      if (order != null) {
        builder.order(order, replace);
      }

      if (!icon.isEmpty()) {
        builder.icon(Identifier.parse(icon));
      }

      if (!dropRule.isEmpty()) {
        builder.dropRule(dropRule);
      }

      if (size != null) {
        builder.size(size, operation, replace);
      }

      if (cosmetic != null) {
        builder.hasCosmetic(cosmetic, replace);
      }

      if (nativeGui != null) {
        builder.useNativeGui(nativeGui, replace);
      }

      if (toggle != null) {
        builder.renderToggle(toggle, replace);
      }
    }
    return results;
  }

  public static void fromJson(SlotType.Builder builder, JsonObject jsonObject)
      throws IllegalArgumentException, JsonParseException {
    Integer jsonSize = jsonObject.has("size") ? GsonHelper.getAsInt(jsonObject, "size") : null;

    if (jsonSize != null && jsonSize < 0) {
      throw new IllegalArgumentException("Size cannot be less than 0!");
    }
    String operation = GsonHelper.getAsString(jsonObject, "operation", "SET");

    if (!operation.equals("SET") && !operation.equals("ADD") && !operation.equals("REMOVE")) {
      throw new IllegalArgumentException(operation + " is not a valid operation!");
    }
    String jsonDropRule = GsonHelper.getAsString(jsonObject, "drop_rule", "");

    if (!jsonDropRule.isEmpty() && !EnumUtils.isValidEnum(DropRule.class, jsonDropRule)) {
      throw new IllegalArgumentException(jsonDropRule + " is not a valid drop rule!");
    }
    boolean replace = GsonHelper.getAsBoolean(jsonObject, "replace", false);
    Integer jsonOrder = jsonObject.has("order") ? GsonHelper.getAsInt(jsonObject, "order") : null;
    String jsonIcon = GsonHelper.getAsString(jsonObject, "icon", "");
    Boolean jsonToggle =
        jsonObject.has("render_toggle") ? GsonHelper.getAsBoolean(jsonObject, "render_toggle") :
            null;
    Boolean jsonCosmetic =
        jsonObject.has("add_cosmetic") ? GsonHelper.getAsBoolean(jsonObject, "add_cosmetic") : null;
    Boolean jsonNative =
        jsonObject.has("use_native_gui") ? GsonHelper.getAsBoolean(jsonObject, "use_native_gui") :
            null;
    JsonArray jsonSlotResultPredicate = jsonObject.has("validators") ?
        GsonHelper.getAsJsonArray(jsonObject, "validators") : null;

    if (jsonOrder != null) {
      builder.order(jsonOrder, replace);
    }

    if (!jsonIcon.isEmpty()) {
      builder.icon(Identifier.parse(jsonIcon));
    }

    if (!jsonDropRule.isEmpty()) {
      builder.dropRule(jsonDropRule);
    }

    if (jsonSize != null) {
      builder.size(jsonSize, operation, replace);
    }

    if (jsonCosmetic != null) {
      builder.hasCosmetic(jsonCosmetic, replace);
    }

    if (jsonNative != null) {
      builder.useNativeGui(jsonNative, replace);
    }

    if (jsonToggle != null) {
      builder.renderToggle(jsonToggle, replace);
    }

    if (jsonSlotResultPredicate != null) {

      for (JsonElement jsonElement : jsonSlotResultPredicate) {
        builder.validator(Identifier.parse(jsonElement.getAsString()));
      }
    }
    JsonArray entities = jsonObject.has("entities")
        ? GsonHelper.getAsJsonArray(jsonObject, "entities") : null;
    if (entities != null) {
      for (JsonElement element : entities) {
        String value = element.getAsString();
        if (value.startsWith("#")) {
          var tag = net.minecraft.tags.TagKey.create(
              net.minecraft.core.registries.Registries.ENTITY_TYPE,
              Identifier.parse(value.substring(1)));
          net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
              .getTagOrEmpty(tag)
              .forEach(holder -> builder.entity(holder.value()));
        } else {
          net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
              .getOptional(Identifier.parse(value))
              .ifPresent(builder::entity);
        }
      }
    }
  }

  private record DataDirectory(String path, SlotSource source, boolean nativeMapping) {
  }
}
