package dev.arakiel.curiosfabric.common.extension;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Core-owned extension registry. An empty registry is a fully supported native-only state. */
public final class CurioExtensions {

  private static volatile List<CurioExtension> extensions;

  private CurioExtensions() {
  }

  private static List<CurioExtension> all() {
    List<CurioExtension> current = extensions;
    if (current == null) {
      synchronized (CurioExtensions.class) {
        current = extensions;
        if (current == null) {
          current = load();
          extensions = current;
        }
      }
    }
    return current;
  }

  private static List<CurioExtension> load() {
    List<CurioExtension> loaded = new ArrayList<>();
    try {
      ServiceLoader.load(CurioExtensionProvider.class,
              CurioExtensions.class.getClassLoader())
          .stream()
          .forEach(provider -> {
            try {
              CurioExtension extension = provider.get().create();
              if (extension != null) {
                loaded.add(extension);
              }
            } catch (Throwable throwable) {
              CuriosFabricConstants.LOG.error(
                  "Unable to create CuriosFabric compatibility extension", throwable);
            }
          });
    } catch (ServiceConfigurationError throwable) {
      CuriosFabricConstants.LOG.error(
          "Unable to discover CuriosFabric compatibility extensions", throwable);
    }
    return List.copyOf(loaded);
  }

  public static void initialize(boolean client) {
    all().forEach(extension -> safely(() -> extension.initialize(client)));
  }

  public static void refresh(String reason, boolean authoritative) {
    refresh(false, reason, authoritative);
  }

  public static void refresh(boolean client, String reason, boolean authoritative) {
    all().forEach(extension ->
        safely(() -> extension.refresh(client, reason, authoritative)));
  }

  public static void invalidate(boolean client, String reason) {
    all().forEach(extension -> safely(() -> extension.invalidate(client, reason)));
  }

  public static void mirrorTags(
      Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags, boolean client) {
    all().forEach(extension -> safely(() -> extension.mirrorTags(tags, client)));
  }

  public static List<SlotDataDirectory> slotDataDirectories() {
    List<SlotDataDirectory> result = new ArrayList<>();
    all().forEach(extension -> safely(() -> result.addAll(extension.slotDataDirectories())));
    return List.copyOf(result);
  }

  public static boolean isSlotNamespace(String namespace) {
    return all().stream().anyMatch(extension ->
        safelyValue(() -> extension.isSlotNamespace(namespace), false));
  }

  public static Optional<String> nativeMappedId(SlotSource source, String upstreamId) {
    for (CurioExtension extension : all()) {
      Optional<String> mapped =
          safelyValue(() -> extension.nativeMappedId(source, upstreamId), Optional.empty());
      if (mapped.isPresent()) {
        return mapped;
      }
    }
    return Optional.empty();
  }

  public static String translationKey(String slotId, String mappingId, SlotSource source) {
    for (CurioExtension extension : all()) {
      String key = safelyValue(
          () -> extension.translationKey(slotId, mappingId, source), null);
      if (key != null && !key.isBlank()) {
        return key;
      }
    }
    return source.translationKey(mappingId)
        .orElse("curiosfabric.identifier." + mappingId);
  }

  public static String modifierTranslationKey(
      String slotId, String mappingId, SlotSource source) {
    if (source == SlotSource.CURIOSFABRIC) {
      return null;
    }
    for (CurioExtension extension : all()) {
      String key = safelyValue(
          () -> extension.modifierTranslationKey(slotId, mappingId, source), null);
      if (key != null && !key.isBlank()) {
        return key;
      }
    }
    return null;
  }

  public static Set<String> slotsForItem(ItemStack stack, LivingEntity entity, boolean client) {
    Set<String> result = new LinkedHashSet<>();
    all().forEach(extension -> safely(() ->
        result.addAll(extension.slotsForItem(stack, entity, client))));
    return Collections.unmodifiableSet(result);
  }

  public static boolean matchesItemSlot(String slotId, ItemStack stack, LivingEntity entity,
                                        boolean client) {
    return all().stream().anyMatch(extension ->
        safelyValue(() -> extension.matchesItemSlot(slotId, stack, entity, client), false));
  }

  public static Optional<ICurioItem> resolveItemBehavior(ItemStack stack) {
    for (CurioExtension extension : all()) {
      Optional<ICurioItem> behavior =
          safelyValue(() -> extension.resolveItemBehavior(stack), Optional.empty());
      if (behavior.isPresent()) {
        return behavior;
      }
    }
    return Optional.empty();
  }

  public static boolean render(ISlotType slotType, ItemStack stack, SlotContext context,
                               Object[] arguments) {
    return all().stream().anyMatch(extension ->
        safelyValue(() -> extension.render(slotType, stack, context, arguments), false));
  }

  public static Collection<ResourceLocation> resourceDependencies() {
    Set<ResourceLocation> result = new LinkedHashSet<>();
    all().forEach(extension -> safely(() -> result.addAll(extension.resourceDependencies())));
    return List.copyOf(result);
  }

  public static void iconsUpdated(Map<String, ResourceLocation> icons) {
    all().forEach(extension -> safely(() -> extension.iconsUpdated(icons)));
  }

  private static void safely(ThrowingAction action) {
    try {
      action.run();
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.error(
          "CuriosFabric compatibility extension failed", throwable);
    }
  }

  private static <T> T safelyValue(ThrowingSupplier<T> supplier, T fallback) {
    try {
      return supplier.get();
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.error(
          "CuriosFabric compatibility extension query failed", throwable);
      return fallback;
    }
  }

  @FunctionalInterface
  private interface ThrowingAction {
    void run() throws Throwable;
  }

  @FunctionalInterface
  private interface ThrowingSupplier<T> {
    T get() throws Throwable;
  }
}
