package dev.arakiel.curiosfabric.common.capability;

import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;

/**
 * Bridges an item implemented as {@link ICurioItem} to the {@link ICurio} contract.
 */
public class ItemizedCurioCapability implements ICurio {

  private final ItemStack stack;
  private final ICurioItem curioItem;

  public ItemizedCurioCapability(ICurioItem curioItem, ItemStack stack) {
    this.curioItem = curioItem;
    this.stack = stack;
  }

  @Override
  public ItemStack getStack() {
    return this.stack;
  }

  @Override
  public void curioTick(SlotContext slotContext) {
    this.curioItem.curioTick(slotContext, this.stack);
  }

  @Override
  public void onEquip(SlotContext slotContext, ItemStack prevStack) {
    this.curioItem.onEquip(slotContext, prevStack, this.stack);
  }

  @Override
  public void onUnequip(SlotContext slotContext, ItemStack newStack) {
    this.curioItem.onUnequip(slotContext, newStack, this.stack);
  }

  @Override
  public boolean canEquip(SlotContext slotContext) {
    return this.curioItem.canEquip(slotContext, this.stack);
  }

  @Override
  public boolean canUnequip(SlotContext slotContext) {
    return this.curioItem.canUnequip(slotContext, this.stack);
  }

  @Override
  public List<Component> getSlotsTooltip(List<Component> tooltips) {
    return this.curioItem.getSlotsTooltip(tooltips, this.stack);
  }

  @Override
  public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext,
                                                                       UUID uuid) {
    return this.curioItem.getAttributeModifiers(slotContext, uuid, this.stack);
  }

  @Override
  public void onEquipFromUse(SlotContext slotContext) {
    this.curioItem.onEquipFromUse(slotContext, this.stack);
  }

  @Nonnull
  @Override
  public SoundInfo getEquipSound(SlotContext slotContext) {
    return this.curioItem.getEquipSound(slotContext, this.stack);
  }

  @Override
  public boolean canEquipFromUse(SlotContext slotContext) {
    return this.curioItem.canEquipFromUse(slotContext, this.stack);
  }

  @Override
  public void curioBreak(SlotContext slotContext) {
    this.curioItem.curioBreak(slotContext, this.stack);
  }

  @Override
  public boolean canSync(SlotContext slotContext) {
    return this.curioItem.canSync(slotContext, this.stack);
  }

  @Nonnull
  @Override
  public CompoundTag writeSyncData(SlotContext slotContext) {
    return this.curioItem.writeSyncData(slotContext, this.stack);
  }

  @Override
  public void readSyncData(SlotContext slotContext, CompoundTag compound) {
    this.curioItem.readSyncData(slotContext, compound, this.stack);
  }

  @Nonnull
  @Override
  public DropRule getDropRule(SlotContext slotContext, DamageSource source, int lootingLevel,
                              boolean recentlyHit) {
    return this.curioItem.getDropRule(slotContext, source, lootingLevel, recentlyHit, this.stack);
  }

  @Override
  public List<Component> getAttributesTooltip(List<Component> tooltips) {
    return this.curioItem.getAttributesTooltip(tooltips, this.stack);
  }

  @Override
  public int getFortuneLevel(SlotContext slotContext, @Nullable LootContext lootContext) {
    return this.curioItem.getFortuneLevel(slotContext, lootContext, this.stack);
  }

  @Override
  public int getLootingLevel(SlotContext slotContext, DamageSource source, LivingEntity target,
                             int baseLooting) {
    return this.curioItem.getLootingLevel(slotContext, source, target, baseLooting, this.stack);
  }

  @Override
  public boolean makesPiglinsNeutral(SlotContext slotContext) {
    return this.curioItem.makesPiglinsNeutral(slotContext, this.stack);
  }

  @Override
  public boolean canWalkOnPowderedSnow(SlotContext slotContext) {
    return this.curioItem.canWalkOnPowderedSnow(slotContext, this.stack);
  }

  @Override
  public boolean isEnderMask(SlotContext slotContext, EnderMan enderMan) {
    return this.curioItem.isEnderMask(slotContext, enderMan, this.stack);
  }
}
