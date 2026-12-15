package dev.arakiel.curiosfabric.compat;

import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.common.extension.CurioExtension;
import dev.arakiel.curiosfabric.common.extension.SlotDataDirectory;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeInvalidationReason;
import dev.arakiel.curiosfabric.compat.modules.neoforgecurios.api.NeoforgeCuriosApiFacade;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Adapts the compatibility engine to the core-owned extension contract. */
public final class CurioCompatExtension implements CurioExtension {

  @Override
  public void refresh(boolean client, String reason, boolean authoritative) {
    if (client) {
      CompatibilityRuntime.refreshClient(reason, authoritative);
    } else {
      CompatibilityRuntime.refresh(reason, authoritative);
    }
  }

  @Override
  public void invalidate(boolean client, String reason) {
    if (client) {
      CompatibilityRuntime.invalidateClient();
    } else {
      CompatibilityRuntime.invalidate(BridgeInvalidationReason.SERVER_STOP);
    }
  }

  @Override
  public void mirrorTags(
      Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags, boolean client) {
    CompatibilityRuntime.mirrorTags(tags, client);
  }

  @Override
  public List<SlotDataDirectory> slotDataDirectories() {
    return CompatibilityRuntime.slotDataDirectories();
  }

  @Override
  public boolean isSlotNamespace(String namespace) {
    return CompatibilityRuntime.isSlotNamespace(namespace);
  }

  @Override
  public Optional<String> nativeMappedId(SlotSource source, String upstreamId) {
    return CompatibilityRuntime.nativeMappedId(source, upstreamId);
  }

  @Override
  public String translationKey(String slotId, String mappingId, SlotSource source) {
    return CompatibilityRuntime.translationKey(slotId, mappingId, source);
  }

  @Override
  public String modifierTranslationKey(
      String slotId, String mappingId, SlotSource source) {
    return CompatibilityRuntime.modifierTranslationKey(slotId, mappingId, source);
  }

  @Override
  public Set<String> slotsForItem(ItemStack stack, LivingEntity entity, boolean client) {
    return entity == null
        ? CompatibilityRuntime.slotsForItem(stack, client)
        : CompatibilityRuntime.slotsForItem(stack, entity, client);
  }

  @Override
  public boolean matchesItemSlot(String slotId, ItemStack stack, LivingEntity entity,
                                 boolean client) {
    return entity == null
        ? CompatibilityRuntime.matchesItemSlot(slotId, stack, client)
        : CompatibilityRuntime.matchesItemSlot(slotId, stack, entity, client);
  }

  @Override
  public Optional<ICurioItem> resolveItemBehavior(ItemStack stack) {
    return CompatibilityRuntime.resolveItemBehavior(stack);
  }

  @Override
  public boolean render(ISlotType slotType, ItemStack stack, SlotContext context,
                        Object[] arguments) {
    return CompatibilityRuntime.render(slotType, stack, context, arguments);
  }

  @Override
  public Collection<ResourceLocation> resourceDependencies() {
    return CompatibilityRuntime.resourceDependencies();
  }

  @Override
  public void iconsUpdated(Map<String, ResourceLocation> icons) {
    NeoforgeCuriosApiFacade.updateForeignIcons(icons);
  }
}
