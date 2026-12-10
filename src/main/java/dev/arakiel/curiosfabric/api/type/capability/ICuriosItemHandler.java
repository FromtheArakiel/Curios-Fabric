package dev.arakiel.curiosfabric.api.type.capability;

import com.google.common.collect.Multimap;
import com.mojang.logging.LogUtils;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Tuple;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import org.slf4j.Logger;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.common.inventory.IItemHandlerModifiable;

public interface ICuriosItemHandler {

  Logger LOGGER = LogUtils.getLogger();

  Map<String, ICurioStacksHandler> getCurios();

  void setCurios(Map<String, ICurioStacksHandler> curios);

  int getSlots();

  default int getVisibleSlots() {
    return this.getSlots();
  }

  void reset();

  Optional<ICurioStacksHandler> getStacksHandler(String identifier);

  IItemHandlerModifiable getEquippedCurios();

  void setEquippedCurio(String identifier, int index, ItemStack stack);

  default boolean isEquipped(Item item) {
    return this.findFirstCurio(item).isPresent();
  }

  default boolean isEquipped(Predicate<ItemStack> filter) {
    return this.findFirstCurio(filter).isPresent();
  }

  Optional<SlotResult> findFirstCurio(Item item);

  Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter);

  List<SlotResult> findCurios(Item item);

  List<SlotResult> findCurios(Predicate<ItemStack> filter);

  List<SlotResult> findCurios(String... identifiers);

  Optional<SlotResult> findCurio(String identifier, int index);

  LivingEntity getWearer();

  void loseInvalidStack(ItemStack stack);

  void handleInvalidStacks();

  int getFortuneLevel(@Nullable LootContext lootContext);

  int getLootingLevel(DamageSource source, LivingEntity target, int baseLooting);

  ListTag saveInventory(boolean clear);

  default ListTag saveInventory(boolean clear, Predicate<ItemStack> filter) {
    return this.saveInventory(clear);
  }

  default ListTag saveInventory(boolean clear, BiPredicate<ItemStack, SlotContext> filter) {
    return this.saveInventory(clear);
  }

  void loadInventory(ListTag data);

  Set<ICurioStacksHandler> getUpdatingInventories();

  default void addTransientSlotModifier(String slot, UUID uuid, String name, double amount,
                                        Operation operation) {
    LOGGER.error("Missing method implementation!");
  }

  void addTransientSlotModifiers(Multimap<String, AttributeModifier> modifiers);

  default void addPermanentSlotModifier(String slot, UUID uuid, String name, double amount,
                                        Operation operation) {
    LOGGER.error("Missing method implementation!");
  }

  void addPermanentSlotModifiers(Multimap<String, AttributeModifier> modifiers);

  default void removeSlotModifier(String slot, UUID uuid) {
    LOGGER.error("Missing method implementation!");
  }

  void removeSlotModifiers(Multimap<String, AttributeModifier> modifiers);

  void clearSlotModifiers();

  Multimap<String, AttributeModifier> getModifiers();

  Tag writeTag();

  void readTag(Tag tag);

  void clearCachedSlotModifiers();

  @Deprecated(forRemoval = true)
  default Set<String> getLockedSlots() {
    return new HashSet<>();
  }

  @Deprecated(forRemoval = true)
  default void unlockSlotType(String identifier, int amount, boolean visible, boolean cosmetic) {
    this.growSlotType(identifier, amount);
  }

  @Deprecated(forRemoval = true)
  default void lockSlotType(String identifier) {
    this.shrinkSlotType(identifier, 1);
  }

  @Deprecated(forRemoval = true)
  default void processSlots() {
  }

  @Deprecated(forRemoval = true)
  default int getFortuneBonus() {
    return 0;
  }

  @Deprecated(forRemoval = true)
  default int getLootingBonus() {
    return 0;
  }

  @Deprecated(forRemoval = true)
  default void setEnchantmentBonuses(Tuple<Integer, Integer> bonuses) {
  }

  @Deprecated(forRemoval = true)
  void growSlotType(String identifier, int amount);

  @Deprecated(forRemoval = true)
  void shrinkSlotType(String identifier, int amount);
}
