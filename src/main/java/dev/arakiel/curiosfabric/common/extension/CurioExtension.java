package dev.arakiel.curiosfabric.common.extension;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;

/** Core-owned extension contract for optional external accessory providers. */
public interface CurioExtension {

  default void initialize(boolean client) {
  }

  default void refresh(boolean client, String reason, boolean authoritative) {
  }

  default void invalidate(boolean client, String reason) {
  }

  default void mirrorTags(Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags,
                          boolean client) {
  }

  default List<SlotDataDirectory> slotDataDirectories() {
    return List.of();
  }

  default boolean isSlotNamespace(String namespace) {
    return false;
  }

  default Optional<String> nativeMappedId(SlotSource source, String upstreamId) {
    return Optional.empty();
  }

  default String translationKey(String slotId, String mappingId, SlotSource source) {
    return null;
  }

  /**
   * Returns a legacy source-owned key for an equipped-slot header, when the mod providing the
   * slot supplies one (for example {@code curios.modifiers.aether_gloves}).
   */
  default String modifierTranslationKey(String slotId, String mappingId, SlotSource source) {
    return null;
  }

  default Set<String> slotsForItem(ItemStack stack, LivingEntity entity, boolean client) {
    return Set.of();
  }

  default boolean matchesItemSlot(String slotId, ItemStack stack, LivingEntity entity,
                                  boolean client) {
    return false;
  }

  default Optional<ICurioItem> resolveItemBehavior(ItemStack stack) {
    return Optional.empty();
  }

  default boolean render(ISlotType slotType, ItemStack stack, SlotContext context,
                         Object[] arguments) {
    return false;
  }

  default Collection<ResourceLocation> resourceDependencies() {
    return List.of();
  }

  default void iconsUpdated(Map<String, ResourceLocation> icons) {
  }
}
