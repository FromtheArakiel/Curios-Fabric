package dev.arakiel.curiosfabric.compat.modules.trinkets;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.common.DropRule;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import dev.arakiel.curiosfabric.common.slottype.SlotType;
import dev.arakiel.curiosfabric.compat.modules.trinkets.discovery.TrinketsNativeMappings;
import dev.arakiel.curiosfabric.compat.modules.trinkets.item.TrinketCurio;
import dev.arakiel.curiosfabric.compat.modules.trinkets.item.TrinketItemAdapter;
import dev.arakiel.curiosfabric.compat.modules.trinkets.mixin.TrinketGroupDataAccessor;
import dev.arakiel.curiosfabric.compat.modules.trinkets.mixin.TrinketSlotDataAccessor;
import dev.arakiel.curiosfabric.compat.modules.trinkets.mixin.TrinketSlotLoaderAccessor;
import dev.arakiel.curiosfabric.compat.modules.trinkets.runtime.TrinketsRuntimeIntegration;
import dev.arakiel.curiosfabric.compat.shared.detection.CompatTargets;
import eu.pb4.trinkets.api.SlotGroup;
import eu.pb4.trinkets.api.TrinketAttachment;
import eu.pb4.trinkets.api.TrinketDropRule;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketSlotUtils;
import eu.pb4.trinkets.api.component.TrinketDataComponents;
import eu.pb4.trinkets.api.component.TrinketEquippable;
import eu.pb4.trinkets.impl.data.EntitySlotLoader;
import eu.pb4.trinkets.impl.data.SlotLoader;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Dynamic Trinkets 4 bridge.
 *
 * <p>Trinkets now exposes its slots through {@link EntitySlotLoader} and stores item behavior in
 * data components and callbacks. The bridge mirrors those definitions into Curios while retaining
 * the original API objects so renderers, predicates and third-party mods observe the same slot
 * model.</p>
 */
public final class TrinketsCompat {

  public static final String MOD_ID = "trinkets";

  private static final Identifier FALLBACK_ICON =
      Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "slot/empty_curio_slot");
  private static final Set<Identifier> DEFAULT_VALIDATORS =
      Set.of(Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "tag"));
  private static final Map<String, TagKey<Item>> TAG_CACHE = new ConcurrentHashMap<>();

  private static final State CLIENT_STATE = new State();
  private static final State SERVER_STATE = new State();

  private TrinketsCompat() {
  }

  public static boolean isLoaded() {
    return CompatTargets.isTrinketsLoaded();
  }

  public static void register() {
    register(CuriosFabricConstants.IS_CLIENT, "unspecified", false);
  }

  public static void register(String reason, boolean authoritative) {
    register(CuriosFabricConstants.IS_CLIENT, reason, authoritative);
  }

  public static void register(boolean client, String reason, boolean authoritative) {
    if (!isLoaded()) {
      invalidate(client);
      CuriosFabricConstants.LOG.debug(
          "Trinkets bridge refresh [{}] skipped because Trinkets is not loaded", reason);
      return;
    }

    State state = state(client);
    synchronized (state) {
      Snapshot previous = state.snapshot;
      Discovery discovered = discoverEntitySlots(client);
      Map<String, TrinketSlot> allSlots =
          mergeGlobalSlots(previous.slotsByPath(), discovered.slotsByPath(), authoritative);
      Map<EntityType<?>, Map<String, TrinketSlot>> byEntity =
          mergeSlots(previous.slotsByEntity(), discovered.slotsByEntity(), authoritative);
      Map<EntityType<?>, Map<String, SlotGroup>> groupsByEntity =
          mergeGroups(previous.groupsByEntity(), discovered.groupsByEntity(), authoritative);

      Map<String, String> reverse = new HashMap<>();
      for (TrinketSlot slot : allSlots.values()) {
        reverse.putIfAbsent(slot.curiosId(), slot.path());
      }
      state.snapshot = new Snapshot(
          Map.copyOf(allSlots),
          freezeEntities(byEntity),
          freezeEntityMaps(groupsByEntity),
          Map.copyOf(reverse));
      state.initialized = true;
      TrinketsRuntimeIntegration.clearAttachments();
      TrinketItemAdapter.clearCache();

      if (!allSlots.isEmpty()) {
        CuriosFabricConstants.LOG.info(
            "Discovered {} Trinkets slot definitions across {} entity types during {}",
            allSlots.size(), byEntity.size(), reason);
      } else {
        CuriosFabricConstants.LOG.info(
            "Trinkets slot discovery produced no slots side={} reason={}",
            client ? "client" : "server", reason);
      }
      CuriosFabricConstants.LOG.debug(
          "Trinkets bridge [{}] side={} mode={} paths={}",
          reason, client ? "client" : "server",
          authoritative ? "replace" : "merge", allSlots.keySet());
    }
  }

  public static void invalidate() {
    invalidate(CuriosFabricConstants.IS_CLIENT);
  }

  public static void invalidate(boolean client) {
    State state = state(client);
    synchronized (state) {
      state.snapshot = Snapshot.empty();
      state.initialized = false;
    }
    TrinketsRuntimeIntegration.clearAttachments();
    TrinketItemAdapter.clearCache();
  }

  public static boolean hasDiscoveredSlots() {
    return !state(CuriosFabricConstants.IS_CLIENT).snapshot.slotsByPath().isEmpty();
  }

  public static boolean hasDiscoveredSlots(boolean client) {
    return !state(client).snapshot.slotsByPath().isEmpty();
  }

  public static Collection<TrinketSlot> slots(boolean client) {
    ensureSlots(client);
    return List.copyOf(state(client).snapshot.slotsByPath().values());
  }

  @Nullable
  static TrinketSlot slotByPath(String path, boolean client) {
    ensureSlots(client);
    return state(client).snapshot.slotsByPath().get(path);
  }

  @Nullable
  static TrinketSlot slotByCuriosId(String curiosId, boolean client) {
    ensureSlots(client);
    String path = state(client).snapshot.pathByCuriosSlot().get(curiosId);
    return path == null ? null : state(client).snapshot.slotsByPath().get(path);
  }

  public static eu.pb4.trinkets.api.SlotType apiSlotTypeForPath(
      String path, boolean client) {
    TrinketSlot slot = slotByPath(path, client);
    return slot == null ? null : slot.apiType();
  }

  public static eu.pb4.trinkets.api.SlotType apiSlotType(
      String curiosSlot, boolean client) {
    TrinketSlot slot = slotByCuriosId(curiosSlot, client);
    return slot == null ? null : slot.apiType();
  }

  static Collection<eu.pb4.trinkets.api.SlotType> apiSlotTypes(boolean client) {
    ensureSlots(client);
    return state(client).snapshot.slotsByPath().values().stream()
        .map(TrinketSlot::apiType)
        .toList();
  }

  public static Map<String, SlotGroup> groupsFor(
      EntityType<?> type, boolean client) {
    ensureSlots(client);
    return state(client).snapshot.groupsByEntity().getOrDefault(type, Map.of());
  }

  public static Map<String, SlotGroup> groupsFor(
      LivingEntity entity, boolean client) {
    return entity == null ? Map.of() : groupsFor(entity.getType(), client);
  }

  public static boolean isTrinketFor(ItemStack stack, String path) {
    return isTrinketFor(stack, path, null, CuriosFabricConstants.IS_CLIENT);
  }

  public static boolean isTrinketFor(
      ItemStack stack, String path, @Nullable LivingEntity entity, boolean client) {
    if (!isLoaded() || stack.isEmpty()) {
      return false;
    }
    TrinketSlot slot = slotByPath(path, client);
    if (slot == null) {
      return false;
    }
    if (entity != null) {
      TrinketSlotAccess access = TrinketsRuntimeIntegration.slotAccess(
          entity, slot.curiosId(), 0, false);
      if (access != null) {
        try {
          return TrinketSlotUtils.isSlotCompatible(access, stack);
        } catch (Throwable throwable) {
          CuriosFabricConstants.LOG.debug(
              "Trinkets slot compatibility failed for {}", path, throwable);
        }
      }
    }
    return matchesWithoutContext(stack, slot);
  }

  public static Set<String> slotsFor(ItemStack stack) {
    return slotsFor(stack, CuriosFabricConstants.IS_CLIENT);
  }

  public static Set<String> slotsFor(ItemStack stack, boolean client) {
    return slotsFor(stack, null, client);
  }

  public static Set<String> slotsFor(
      ItemStack stack, @Nullable LivingEntity entity, boolean client) {
    if (!isLoaded() || stack.isEmpty()) {
      return Set.of();
    }
    ensureSlots(client);
    Set<String> result = new LinkedHashSet<>();
    TrinketAttachment attachment = entity == null
        ? null : TrinketsRuntimeIntegration.attachment(entity);
    for (TrinketSlot slot : state(client).snapshot.slotsByPath().values()) {
      boolean matches;
      if (attachment != null) {
        TrinketSlotAccess access =
            attachment.getSlotAccess(slot.path(), 0, false);
        matches = access != null && TrinketSlotUtils.isSlotCompatible(access, stack);
      } else {
        matches = matchesWithoutContext(stack, slot);
      }
      if (matches) {
        result.add(slot.mappingId());
      }
    }
    return Collections.unmodifiableSet(result);
  }

  public static boolean isOriginalTrinketItem(
      ItemStack stack, @Nullable LivingEntity entity, boolean client) {
    if (!isLoaded() || stack.isEmpty()) {
      return false;
    }
    return !slotsFor(stack, entity, client).isEmpty()
        || stack.get(TrinketDataComponents.EQUIPMENT) != null
        || stack.get(TrinketDataComponents.ATTRIBUTE_MODIFIERS) != null;
  }

  public static boolean isTrinketItem(Item item) {
    if (!isLoaded() || item == null) {
      return false;
    }
    ItemStack stack = new ItemStack(item);
    if (stack.get(TrinketDataComponents.EQUIPMENT) != null
        || stack.get(TrinketDataComponents.ATTRIBUTE_MODIFIERS) != null) {
      return true;
    }
    return !slotsFor(stack, CuriosFabricConstants.IS_CLIENT).isEmpty()
        || !slotsFor(stack, !CuriosFabricConstants.IS_CLIENT).isEmpty();
  }

  public static Optional<ICurioItem> lookup(ItemStack stack) {
    return isOriginalTrinketItem(stack, null, CuriosFabricConstants.IS_CLIENT)
        ? Optional.of(TrinketCurio.INSTANCE) : Optional.empty();
  }

  public static String curiosSlotOf(String trinketsPath) {
    return curiosSlotOf(trinketsPath, CuriosFabricConstants.IS_CLIENT);
  }

  public static String curiosSlotOf(String trinketsPath, boolean client) {
    TrinketSlot slot = slotByPath(trinketsPath, client);
    return slot == null ? null : slot.curiosId();
  }

  public static String trinketsPathOf(String curiosSlot) {
    return trinketsPathOf(curiosSlot, CuriosFabricConstants.IS_CLIENT);
  }

  public static String trinketsPathOf(String curiosSlot, boolean client) {
    ensureSlots(client);
    return state(client).snapshot.pathByCuriosSlot().get(curiosSlot);
  }

  public static String rendererFallbackSlot(String curiosSlot, boolean client) {
    String path = trinketsPathOf(curiosSlot, client);
    return path == null ? null : rendererFallbackSlotForPath(path);
  }

  static String rendererFallbackSlotForPath(String path) {
    if (path == null) {
      return null;
    }
    return switch (path) {
      case "head/hat" -> "hat";
      case "head/face" -> "face";
      case "chest/necklace" -> "necklace";
      case "hand/ring", "offhand/ring" -> "ring";
      case "hand/glove", "offhand/glove" -> "glove";
      case "feet/shoes", "feet/aglet" -> "shoes";
      case "legs/belt" -> "belt";
      case "chest/back", "chest/cape" -> "back";
      default -> null;
    };
  }

  public static Map<EntityType<?>, Set<String>> entitySlotIds(boolean client) {
    ensureSlots(client);
    Map<EntityType<?>, Set<String>> result = new LinkedHashMap<>();
    state(client).snapshot.slotsByEntity().forEach((type, slots) -> {
      Set<String> ids = new LinkedHashSet<>();
      slots.values().forEach(slot -> ids.add(slot.curiosId()));
      result.put(type, Set.copyOf(ids));
    });
    return result;
  }

  public static Optional<String> translationKeyFor(String curiosSlot) {
    if (!isLoaded()) {
      return Optional.empty();
    }
    String path = trinketsPathOf(curiosSlot);
    return path == null ? Optional.empty() : Optional.of(translationKeyForPath(path));
  }

  static String translationKeyForPath(String path) {
    return "trinkets.slot." + path.replace('/', '.');
  }

  static ISlotType createSlotType(TrinketSlot descriptor) {
    SlotType.Builder builder = new SlotType.Builder(descriptor.curiosId())
        .mappingIdentifier(descriptor.mappingId())
        .source(descriptor.nativeSlot() ? SlotSource.CURIOSFABRIC : SlotSource.TRINKETS)
        .order(descriptor.order(), true)
        .size(descriptor.amount(), "SET", true)
        .useNativeGui(true, true)
        .hasCosmetic(false, true)
        .renderToggle(true, true)
        .dropRule(descriptor.dropRule());
    if (descriptor.icon() != null) {
      builder.icon(descriptor.icon());
    }
    DEFAULT_VALIDATORS.forEach(builder::validator);
    return builder.build();
  }

  static void ensureSlots(boolean client) {
    if (isLoaded() && !state(client).initialized) {
      register(client, "lazy", false);
    }
  }

  private static boolean matchesWithoutContext(ItemStack stack, TrinketSlot slot) {
    if (stack.is(tagFor(slot.path()))
        || stack.is(curiosTagFor(slot.mappingId()))) {
      return true;
    }
    TrinketEquippable equippable = stack.get(TrinketDataComponents.EQUIPMENT);
    if (equippable == null) {
      return false;
    }
    List<String> allowed = equippable.allowedSlots();
    if (allowed.isEmpty()) {
      return false;
    }
    return allowed.contains(slot.path())
        || allowed.contains(slot.apiType().name())
        || allowed.contains("*");
  }

  private static Discovery discoverEntitySlots(boolean client) {
    EntitySlotLoader loader = client ? EntitySlotLoader.CLIENT : EntitySlotLoader.SERVER;
    Map<String, TrinketSlot> slotsByPath = new LinkedHashMap<>();
    Map<EntityType<?>, Map<String, TrinketSlot>> slotsByEntity = new LinkedHashMap<>();
    Map<EntityType<?>, Map<String, SlotGroup>> groupsByEntity = new LinkedHashMap<>();

    if (SlotLoader.INSTANCE instanceof TrinketSlotLoaderAccessor slotLoader) {
      for (Map.Entry<String, Object> groupEntry :
          slotLoader.curiosfabric$getLoadedSlots().entrySet()) {
        if (!(groupEntry.getValue() instanceof TrinketGroupDataAccessor group)) {
          continue;
        }
        for (Map.Entry<String, Object> slotEntry :
            group.curiosfabric$getSlots().entrySet()) {
          if (slotEntry.getValue() instanceof TrinketSlotDataAccessor slotData) {
            eu.pb4.trinkets.api.SlotType apiType =
                slotData.curiosfabric$create(groupEntry.getKey(), slotEntry.getKey());
            TrinketSlot slot = toTrinketSlot(apiType);
            slotsByPath.put(slot.path(), slot);
          }
        }
      }
    }

    for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
      Map<String, SlotGroup> groups = loader.getEntityGroups(entityType);
      if (groups == null || groups.isEmpty()) {
        continue;
      }
      Map<String, TrinketSlot> slots = new LinkedHashMap<>();
      Map<String, SlotGroup> copiedGroups = new LinkedHashMap<>();
      for (Map.Entry<String, SlotGroup> groupEntry : groups.entrySet()) {
        SlotGroup group = groupEntry.getValue();
        if (group == null) {
          continue;
        }
        copiedGroups.put(groupEntry.getKey(), group);
        for (eu.pb4.trinkets.api.SlotType apiType : group.slots().values()) {
          TrinketSlot slot = slotsByPath.computeIfAbsent(
              pathOf(apiType, group), ignored -> toTrinketSlot(apiType));
          slots.put(slot.path(), slot);
          slotsByPath.putIfAbsent(slot.path(), slot);
        }
      }
      if (!slots.isEmpty()) {
        slotsByEntity.put(entityType, slots);
        groupsByEntity.put(entityType, copiedGroups);
      }
    }
    return new Discovery(slotsByPath, slotsByEntity, groupsByEntity);
  }

  private static TrinketSlot toTrinketSlot(eu.pb4.trinkets.api.SlotType apiType) {
    String path = pathOf(apiType, null);
    String nativeId = TrinketsNativeMappings.nativeId(path);
    String mappingId = nativeId != null
        ? nativeId : TrinketsNativeMappings.appendedMappingId(path);
    String curiosId = nativeId != null ? nativeId : instanceId(path);
    Identifier icon = apiType.icon();
    return new TrinketSlot(
        path,
        curiosId,
        mappingId,
        nativeId != null,
        apiType.order(),
        Math.max(1, apiType.amount()),
        icon == null ? FALLBACK_ICON : normalizeIcon(icon),
        apiType,
        toCurios(apiType.dropRule()));
  }

  private static String pathOf(
      eu.pb4.trinkets.api.SlotType apiType, @Nullable SlotGroup group) {
    String path = apiType.getId();
    if (path != null && !path.isBlank()) {
      return path;
    }
    return (group == null ? apiType.group() : group.name()) + "/" + apiType.name();
  }

  private static Map<String, TrinketSlot> mergeGlobalSlots(
      Map<String, TrinketSlot> previous,
      Map<String, TrinketSlot> discovered,
      boolean authoritative) {
    Map<String, TrinketSlot> result = new LinkedHashMap<>();
    if (!authoritative) {
      result.putAll(previous);
    }
    result.putAll(discovered);
    return result;
  }

  private static Map<EntityType<?>, Map<String, TrinketSlot>> mergeSlots(
      Map<EntityType<?>, Map<String, TrinketSlot>> previous,
      Map<EntityType<?>, Map<String, TrinketSlot>> discovered,
      boolean authoritative) {
    Map<EntityType<?>, Map<String, TrinketSlot>> result = new LinkedHashMap<>();
    if (!authoritative) {
      previous.forEach((type, slots) ->
          result.put(type, new LinkedHashMap<>(slots)));
    }
    discovered.forEach((type, slots) ->
        result.computeIfAbsent(type, ignored -> new LinkedHashMap<>()).putAll(slots));
    return result;
  }

  private static Map<EntityType<?>, Map<String, SlotGroup>> mergeGroups(
      Map<EntityType<?>, Map<String, SlotGroup>> previous,
      Map<EntityType<?>, Map<String, SlotGroup>> discovered,
      boolean authoritative) {
    Map<EntityType<?>, Map<String, SlotGroup>> result = new LinkedHashMap<>();
    if (!authoritative) {
      previous.forEach((type, groups) ->
          result.put(type, new LinkedHashMap<>(groups)));
    }
    discovered.forEach((type, groups) ->
        result.computeIfAbsent(type, ignored -> new LinkedHashMap<>()).putAll(groups));
    return result;
  }

  private static Map<EntityType<?>, Map<String, TrinketSlot>> freezeEntities(
      Map<EntityType<?>, Map<String, TrinketSlot>> source) {
    Map<EntityType<?>, Map<String, TrinketSlot>> result = new LinkedHashMap<>();
    source.forEach((type, slots) -> result.put(type, Map.copyOf(slots)));
    return Map.copyOf(result);
  }

  private static <T> Map<EntityType<?>, Map<String, T>> freezeEntityMaps(
      Map<EntityType<?>, Map<String, T>> source) {
    Map<EntityType<?>, Map<String, T>> result = new LinkedHashMap<>();
    source.forEach((type, values) -> result.put(type, Map.copyOf(values)));
    return Map.copyOf(result);
  }

  private static String instanceId(String path) {
    String normalized = path.toLowerCase(Locale.ROOT)
        .replaceAll("[^a-z0-9_]", "_")
        .replaceAll("_+", "_")
        .replaceAll("^_+|_+$", "");
    return ("trinkets_" + normalized).replaceAll("_+", "_");
  }

  static Identifier normalizeIcon(Identifier icon) {
    String path = icon.getPath();
    if (path.startsWith("textures/") && path.endsWith(".png")) {
      return Identifier.fromNamespaceAndPath(icon.getNamespace(),
          path.substring("textures/".length(), path.length() - ".png".length()));
    }
    return icon;
  }

  private static DropRule toCurios(TrinketDropRule rule) {
    if (rule == null) {
      return DropRule.DEFAULT;
    }
    return switch (rule) {
      case KEEP -> DropRule.ALWAYS_KEEP;
      case DROP -> DropRule.ALWAYS_DROP;
      case DESTROY -> DropRule.DESTROY;
      case DEFAULT -> DropRule.DEFAULT;
    };
  }

  private static TagKey<Item> tagFor(String trinketsPath) {
    return TAG_CACHE.computeIfAbsent(trinketsPath, path -> TagKey.create(
        Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, path)));
  }

  private static TagKey<Item> curiosTagFor(String slotId) {
    return TagKey.create(Registries.ITEM,
        Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, slotId));
  }

  private static State state(boolean client) {
    return client ? CLIENT_STATE : SERVER_STATE;
  }

  private static final class State {
    private volatile Snapshot snapshot = Snapshot.empty();
    private volatile boolean initialized;
  }

  record TrinketSlot(
      String path,
      String curiosId,
      String mappingId,
      boolean nativeSlot,
      int order,
      int amount,
      @Nullable Identifier icon,
      eu.pb4.trinkets.api.SlotType apiType,
      DropRule dropRule) {
  }

  private record Discovery(
      Map<String, TrinketSlot> slotsByPath,
      Map<EntityType<?>, Map<String, TrinketSlot>> slotsByEntity,
      Map<EntityType<?>, Map<String, SlotGroup>> groupsByEntity) {
  }

  private record Snapshot(
      Map<String, TrinketSlot> slotsByPath,
      Map<EntityType<?>, Map<String, TrinketSlot>> slotsByEntity,
      Map<EntityType<?>, Map<String, SlotGroup>> groupsByEntity,
      Map<String, String> pathByCuriosSlot) {

    private static Snapshot empty() {
      return new Snapshot(Map.of(), Map.of(), Map.of(), Map.of());
    }
  }
}
