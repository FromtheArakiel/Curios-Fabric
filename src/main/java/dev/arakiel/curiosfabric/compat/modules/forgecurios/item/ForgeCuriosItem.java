package dev.arakiel.curiosfabric.compat.modules.forgecurios.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.compat.modules.forgecurios.ForgeCuriosCompat;
import dev.arakiel.curiosfabric.common.slottype.SlotMetadata;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

/**
 * {@link ICurioItem} used for items that were written against the Forge edition and only carry the
 * Forge {@code #curios:<slot>} item tag.
 *
 * <p>Everything but the slot validity keeps the Curios defaults, which is what the Forge edition
 * did for items that did not implement {@code ICurioItem} themselves.</p>
 */
public class ForgeCuriosItem implements ICurioItem {

  private final Set<String> slotIds;

  public ForgeCuriosItem(String slotId) {
    this(Set.of(slotId));
  }

  public ForgeCuriosItem(Set<String> slotIds) {
    this.slotIds = Set.copyOf(slotIds);
  }

  public String slotId() {
    return slotIds.iterator().next();
  }

  @Override
  public boolean canEquip(SlotContext slotContext, ItemStack stack) {
    boolean client = slotContext.entity() != null && slotContext.entity().level() != null
        && slotContext.entity().level().isClientSide();
    ISlotType slot = CuriosApi.getSlot(slotContext.identifier(), client).orElse(null);
    String mappingId = slot == null ? slotContext.identifier() : SlotMetadata.mappingIdentifier(slot);
    return slotIds.contains(mappingId)
        && ForgeCuriosCompat.isForgeCuriosItemFor(mappingId, stack);
  }

  @Override
  public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
    return canEquip(slotContext, stack);
  }

  @Override
  public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
      SlotContext slotContext, UUID uuid, ItemStack stack) {
    return LinkedHashMultimap.create();
  }
}
