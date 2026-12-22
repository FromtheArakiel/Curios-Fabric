package dev.arakiel.curiosfabric.client;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import dev.arakiel.curiosfabric.common.slottype.SlotTypeMetadata;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;

/** Resolves slot names through the language namespace of their source implementation. */
public final class SlotLanguage {

  private static final Set<String> REPORTED_MISSING_KEYS = ConcurrentHashMap.newKeySet();

  private SlotLanguage() {
  }

  public static String name(String slotId) {
    Optional<ISlotType> slot = findSlot(slotId);
    String key = translationKey(slotId, slot);
    reportIfMissing(slotId, key, slot);
    return I18n.get(key);
  }

  public static MutableComponent displayName(String slotId) {
    Optional<ISlotType> slot = findSlot(slotId);
    String key = translationKey(slotId, slot);
    reportIfMissing(slotId, key, slot);
    return Component.translatable(key);
  }

  /**
   * Returns the header for an item's activated attribute modifiers.
   *
   * <p>Native and conventionally mapped slots keep their CuriosFabric header. Bridged slots may
   * provide a source-owned legacy header first. If no upstream header exists, the generic
   * CuriosFabric template receives the already-resolved slot display name.</p>
   */
  public static MutableComponent modifierHeader(String slotId) {
    Optional<ISlotType> slot = findSlot(slotId);
    String key = modifierTranslationKey(slotId, slot, Language.getInstance()::has);
    if (key != null) {
      return Component.translatable(key);
    }
    return Component.translatable("curiosfabric.modifiers.slot", displayName(slotId));
  }

  static String modifierTranslationKey(
      String slotId, Optional<ISlotType> slot, Predicate<String> exists) {
    String identifier = slot.map(SlotTypeMetadata::mappingId).orElse(slotId);
    String ownKey = CuriosFabricConstants.MOD_ID + ".modifiers." + identifier;
    if (exists.test(ownKey)) {
      return ownKey;
    }
    if (slot.isEmpty()) {
      return null;
    }
    ISlotType type = slot.get();
    String upstreamKey = CurioExtensions.modifierTranslationKey(
        type.getIdentifier(),
        SlotTypeMetadata.mappingId(type),
        SlotTypeMetadata.source(type));
    return upstreamKey != null && exists.test(upstreamKey) ? upstreamKey : null;
  }

  /**
   * Returns the theoretical language key for the slot's source.
   *
   * <p>No cross-source fallback is attempted: a missing translation intentionally renders as the
   * raw key, matching vanilla's missing-language behaviour.</p>
   */
  public static String translationKey(String slotId) {
    return translationKey(slotId, findSlot(slotId));
  }

  private static String translationKey(String slotId, Optional<ISlotType> slot) {
    return slot.map(SlotLanguage::theoreticalKey)
        .orElseGet(() -> theoreticalKey(slotId, null));
  }

  static String theoreticalKey(ISlotType slot) {
    return CurioExtensions.translationKey(
        slot.getIdentifier(),
        SlotTypeMetadata.mappingId(slot),
        SlotTypeMetadata.source(slot));
  }

  static String theoreticalKey(String slotId, SlotSource source) {
    SlotSource effective = source == null ? SlotSource.CURIOSFABRIC : source;
    return CurioExtensions.translationKey(slotId, slotId, effective);
  }

  private static Optional<ISlotType> findSlot(String slotId) {
    Optional<ISlotType> exact = CuriosSlotManager.CLIENT.getSlot(slotId);
    if (exact.isPresent()) {
      return exact;
    }
    return CuriosSlotManager.CLIENT.getSlots().values().stream()
        .filter(slot -> SlotTypeMetadata.mappingId(slot).equals(slotId))
        .findFirst();
  }

  private static void reportIfMissing(String slotId, String key, Optional<ISlotType> slot) {
    if (!Language.getInstance().has(key) && REPORTED_MISSING_KEYS.add(key)) {
      SlotSource source = slot.map(SlotTypeMetadata::source).orElse(null);
      CuriosFabricConstants.LOG.warn("Missing slot translation key {} for slot {} (source {})",
          key, slotId, source == null ? "unknown" : source.id());
    }
  }
}
