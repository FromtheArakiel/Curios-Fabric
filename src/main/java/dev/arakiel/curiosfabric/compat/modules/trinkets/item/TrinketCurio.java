package dev.arakiel.curiosfabric.compat.modules.trinkets.item;

import com.google.common.collect.Multimap;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.common.DropRule;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

/** Fallback {@link ICurioItem} for Trinkets stacks without a dedicated adapter. */
public enum TrinketCurio implements ICurioItem {
  INSTANCE;

  private static final TrinketItemAdapter ADAPTER = new TrinketItemAdapter();

  @Override
  public void curioTick(SlotContext context, ItemStack stack) {
    ADAPTER.curioTick(context, stack);
  }

  @Override
  public void onEquip(SlotContext context, ItemStack previousStack, ItemStack stack) {
    ADAPTER.onEquip(context, previousStack, stack);
  }

  @Override
  public void onStateChange(
      SlotContext context, ItemStack previousStack, ItemStack currentStack) {
    ADAPTER.onStateChange(context, previousStack, currentStack);
  }

  @Override
  public void onUnequip(SlotContext context, ItemStack newStack, ItemStack stack) {
    ADAPTER.onUnequip(context, newStack, stack);
  }

  @Override
  public boolean canEquip(SlotContext context, ItemStack stack) {
    return ADAPTER.canEquip(context, stack);
  }

  @Override
  public boolean canUnequip(SlotContext context, ItemStack stack) {
    return ADAPTER.canUnequip(context, stack);
  }

  @Override
  public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
    return ADAPTER.canEquipFromUse(context, stack);
  }

  @Override
  public ICurio.SoundInfo getEquipSound(SlotContext context, ItemStack stack) {
    return ADAPTER.getEquipSound(context, stack);
  }

  @Override
  public void curioBreak(SlotContext context, ItemStack stack) {
    ADAPTER.curioBreak(context, stack);
  }

  @Override
  public DropRule getDropRule(
      SlotContext context, DamageSource source, boolean recentlyHit, ItemStack stack) {
    return ADAPTER.getDropRule(context, source, recentlyHit, stack);
  }

  @Override
  public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(
      SlotContext context, Identifier id, ItemStack stack) {
    return ADAPTER.getAttributeModifiers(context, id, stack);
  }

  @Override
  public boolean hasCurioCapability(ItemStack stack) {
    return true;
  }
}
