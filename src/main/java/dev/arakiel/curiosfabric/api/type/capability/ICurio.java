package dev.arakiel.curiosfabric.api.type.capability;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.phys.Vec3;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.platform.Services;

public interface ICurio {

  ItemStack getStack();

  default void curioTick(SlotContext slotContext) {
    this.curioTick(slotContext.identifier(), slotContext.index(), slotContext.entity());
  }

  default void onEquip(SlotContext slotContext, ItemStack prevStack) {
    this.onEquip(slotContext.identifier(), slotContext.index(), slotContext.entity());
  }

  default void onUnequip(SlotContext slotContext, ItemStack newStack) {
    this.onUnequip(slotContext.identifier(), slotContext.index(), slotContext.entity());
  }

  default boolean canEquip(SlotContext slotContext) {
    return true;
  }

  default boolean canUnequip(SlotContext slotContext) {
    return true;
  }

  default List<Component> getSlotsTooltip(List<Component> tooltips) {
    return this.getTagsTooltip(tooltips);
  }

  default Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext,
                                                                       UUID uuid) {
    return this.getAttributeModifiers(slotContext.identifier());
  }

  default void onEquipFromUse(SlotContext slotContext) {
    this.playRightClickEquipSound(slotContext.entity());
  }

  @Nonnull
  default SoundInfo getEquipSound(SlotContext slotContext) {
    return new SoundInfo(SoundEvents.ARMOR_EQUIP_GENERIC, 1.0F, 1.0F);
  }

  default boolean canEquipFromUse(SlotContext slotContext) {
    return this.canRightClickEquip();
  }

  default void curioBreak(SlotContext slotContext) {
    this.curioBreak(this.getStack(), slotContext.entity());
  }

  default boolean canSync(SlotContext slotContext) {
    return this.canSync(slotContext.identifier(), slotContext.index(), slotContext.entity());
  }

  @Nullable
  default CompoundTag writeSyncData(SlotContext slotContext) {
    return this.writeSyncData();
  }

  default void readSyncData(SlotContext slotContext, CompoundTag compound) {
    this.readSyncData(compound);
  }

  @Nonnull
  default DropRule getDropRule(SlotContext slotContext, DamageSource source, int lootingLevel,
                               boolean recentlyHit) {
    return this.getDropRule(slotContext.entity());
  }

  default List<Component> getAttributesTooltip(List<Component> tooltips) {
    return this.showAttributesTooltip("") ? tooltips : new ArrayList<>();
  }

  default int getFortuneLevel(SlotContext slotContext, @Nullable LootContext lootContext) {
    return this.getFortuneBonus(slotContext.identifier(), slotContext.entity(), this.getStack(),
        slotContext.index());
  }

  default int getLootingLevel(SlotContext slotContext, DamageSource source, LivingEntity target,
                              int baseLooting) {
    return this.getLootingBonus(slotContext.identifier(), slotContext.entity(), this.getStack(),
        slotContext.index());
  }

  default boolean makesPiglinsNeutral(SlotContext slotContext) {
    return Services.CURIOS.makesPiglinsNeutral(this.getStack(), slotContext.entity());
  }

  default boolean canWalkOnPowderedSnow(SlotContext slotContext) {
    return Services.CURIOS.canWalkOnPowderedSnow(this.getStack(), slotContext.entity());
  }

  default boolean isEnderMask(SlotContext slotContext, EnderMan enderMan) {
    return slotContext.entity() instanceof Player player
        && Services.CURIOS.isEnderMask(this.getStack(), player, enderMan);
  }

  static void playBreakAnimation(ItemStack stack, LivingEntity livingEntity) {
    if (stack.isEmpty()) {
      return;
    }
    if (!livingEntity.isSilent()) {
      livingEntity.level().playLocalSound(livingEntity.getX(), livingEntity.getY(),
          livingEntity.getZ(), SoundEvents.ITEM_BREAK, livingEntity.getSoundSource(), 0.8F,
          0.8F + livingEntity.level().random.nextFloat() * 0.4F, false);
    }
    for (int i = 0; i < 5; i++) {
      Vec3 motion = new Vec3((livingEntity.getRandom().nextFloat() - 0.5D) * 0.1D,
          Math.random() * 0.1D + 0.1D, 0.0D);
      motion = motion.xRot(-livingEntity.getXRot() * ((float) Math.PI / 180.0F));
      motion = motion.yRot(-livingEntity.getYRot() * ((float) Math.PI / 180.0F));
      double yMotion = -livingEntity.getRandom().nextFloat() * 0.6D - 0.3D;
      Vec3 position = new Vec3((livingEntity.getRandom().nextFloat() - 0.5D) * 0.3D,
          yMotion, 0.6D);
      position = position.xRot(-livingEntity.getXRot() * ((float) Math.PI / 180.0F));
      position = position.yRot(-livingEntity.getYRot() * ((float) Math.PI / 180.0F));
      position = position.add(livingEntity.getX(),
          livingEntity.getY() + livingEntity.getEyeHeight(), livingEntity.getZ());
      livingEntity.level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, stack),
          position.x, position.y, position.z, motion.x, motion.y + 0.05D, motion.z);
    }
  }

  @Deprecated(forRemoval = true)
  default void curioTick(String identifier, int index, LivingEntity livingEntity) {
  }

  @Deprecated(forRemoval = true)
  default void curioAnimate(String identifier, int index, LivingEntity livingEntity) {
  }

  @Deprecated(forRemoval = true)
  default void curioBreak(ItemStack stack, LivingEntity livingEntity) {
    playBreakAnimation(stack, livingEntity);
  }

  @Deprecated(forRemoval = true)
  default void onEquip(String identifier, int index, LivingEntity livingEntity) {
  }

  @Deprecated(forRemoval = true)
  default void onUnequip(String identifier, int index, LivingEntity livingEntity) {
  }

  @Deprecated(forRemoval = true)
  default boolean canEquip(String identifier, LivingEntity livingEntity) {
    return true;
  }

  @Deprecated(forRemoval = true)
  default boolean canUnequip(String identifier, LivingEntity livingEntity) {
    return true;
  }

  @Deprecated(forRemoval = true)
  default List<Component> getTagsTooltip(List<Component> tooltips) {
    return tooltips;
  }

  @Deprecated(forRemoval = true)
  default int getFortuneBonus(String identifier, LivingEntity livingEntity, ItemStack curio,
                              int index) {
    return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, curio);
  }

  @Deprecated(forRemoval = true)
  default int getLootingBonus(String identifier, LivingEntity livingEntity, ItemStack curio,
                              int index) {
    return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MOB_LOOTING, curio);
  }

  @Deprecated(forRemoval = true)
  default boolean showAttributesTooltip(String identifier) {
    return true;
  }

  @Nonnull
  @Deprecated(forRemoval = true)
  default DropRule getDropRule(LivingEntity livingEntity) {
    return DropRule.DEFAULT;
  }

  @Deprecated(forRemoval = true)
  default boolean canSync(String identifier, int index, LivingEntity livingEntity) {
    return false;
  }

  @Deprecated(forRemoval = true)
  @Nullable
  default CompoundTag writeSyncData() {
    return new CompoundTag();
  }

  @Deprecated(forRemoval = true)
  default void readSyncData(CompoundTag compound) {
  }

  @Deprecated(forRemoval = true)
  default boolean canRightClickEquip() {
    return false;
  }

  @Deprecated(forRemoval = true)
  default void playRightClickEquipSound(LivingEntity livingEntity) {
    SoundInfo sound = this.getEquipSound(new SlotContext("", livingEntity, 0, false, true));
    livingEntity.level().playSound(null, livingEntity.blockPosition(), sound.soundEvent(),
        livingEntity.getSoundSource(), sound.volume(), sound.pitch());
  }

  @Deprecated(forRemoval = true)
  default Multimap<Attribute, AttributeModifier> getAttributeModifiers(String identifier) {
    return HashMultimap.create();
  }

  enum DropRule {
    DEFAULT,
    ALWAYS_DROP,
    ALWAYS_KEEP,
    DESTROY
  }

  record SoundInfo(SoundEvent soundEvent, float volume, float pitch) {

    @Deprecated(forRemoval = true, since = "1.20.1")
    public SoundEvent getSoundEvent() {
      return this.soundEvent;
    }

    @Deprecated(forRemoval = true, since = "1.20.1")
    public float getVolume() {
      return this.volume;
    }

    @Deprecated(forRemoval = true, since = "1.20.1")
    public float getPitch() {
      return this.pitch;
    }
  }
}
