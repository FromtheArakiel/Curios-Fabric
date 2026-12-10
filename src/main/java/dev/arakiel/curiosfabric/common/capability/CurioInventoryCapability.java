package dev.arakiel.curiosfabric.common.capability;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.common.inventory.CombinedInvWrapper;
import dev.arakiel.curiosfabric.common.inventory.IItemHandlerModifiable;
import dev.arakiel.curiosfabric.common.inventory.ItemStackHandler;
import dev.arakiel.gemini.component.GeminiComponents;
import dev.arakiel.gemini.util.GeminiItems;

/**
 * Gemini-backed implementation of the Forge Curios 1.20.1 inventory contract.
 */
public class CurioInventoryCapability implements ICuriosItemHandler {

  private final CurioInventory curioInventory;
  private final LivingEntity livingEntity;

  public CurioInventoryCapability(LivingEntity livingEntity) {
    this.livingEntity = livingEntity;
    this.curioInventory = GeminiComponents.get(CurioInventory.KEY, livingEntity);
    if (this.curioInventory.markDeserialized) {
      this.reset();
    }
  }

  @Override
  public void reset() {
    if (this.livingEntity.level() != null) {
      this.curioInventory.init(this);
    }
  }

  @Override
  public int getSlots() {
    int slots = 0;
    for (ICurioStacksHandler handler : this.curioInventory.asMap().values()) {
      slots += handler.getSlots();
    }
    return slots;
  }

  @Override
  public int getVisibleSlots() {
    int slots = 0;
    for (ICurioStacksHandler handler : this.curioInventory.asMap().values()) {
      if (handler.isVisible()) {
        slots += handler.getSlots();
      }
    }
    return slots;
  }

  @Override
  public Optional<ICurioStacksHandler> getStacksHandler(String identifier) {
    return Optional.ofNullable(this.curioInventory.asMap().get(identifier));
  }

  @Override
  public IItemHandlerModifiable getEquippedCurios() {
    Map<String, ICurioStacksHandler> curios = this.getCurios();
    IItemHandlerModifiable[] handlers = new IItemHandlerModifiable[curios.size()];
    int index = 0;
    for (ICurioStacksHandler handler : curios.values()) {
      handlers[index++] = handler.getStacks();
    }
    return new CombinedInvWrapper(handlers);
  }

  @Override
  public void setEquippedCurio(String identifier, int index, ItemStack stack) {
    ICurioStacksHandler handler = this.curioInventory.asMap().get(identifier);
    if (handler != null && index < handler.getStacks().getSlots()) {
      handler.getStacks().setStackInSlot(index, stack);
    }
  }

  @Override
  public Optional<SlotResult> findFirstCurio(Item item) {
    return this.findFirstCurio(stack -> stack.getItem() == item);
  }

  @Override
  public Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter) {
    for (Map.Entry<String, ICurioStacksHandler> entry : this.getCurios().entrySet()) {
      IDynamicStackHandler stacks = entry.getValue().getStacks();
      for (int index = 0; index < stacks.getSlots(); index++) {
        ItemStack stack = stacks.getStackInSlot(index);
        if (!stack.isEmpty() && filter.test(stack)) {
          return Optional.of(this.createResult(entry.getKey(), index, stack,
              entry.getValue().getRenders()));
        }
      }
    }
    return Optional.empty();
  }

  @Override
  public List<SlotResult> findCurios(Item item) {
    return this.findCurios(stack -> stack.getItem() == item);
  }

  @Override
  public List<SlotResult> findCurios(Predicate<ItemStack> filter) {
    List<SlotResult> result = new ArrayList<>();
    for (Map.Entry<String, ICurioStacksHandler> entry : this.getCurios().entrySet()) {
      IDynamicStackHandler stacks = entry.getValue().getStacks();
      for (int index = 0; index < stacks.getSlots(); index++) {
        ItemStack stack = stacks.getStackInSlot(index);
        if (!stack.isEmpty() && filter.test(stack)) {
          result.add(this.createResult(entry.getKey(), index, stack,
              entry.getValue().getRenders()));
        }
      }
    }
    return result;
  }

  @Override
  public List<SlotResult> findCurios(String... identifiers) {
    Set<String> ids = new HashSet<>(List.of(identifiers));
    List<SlotResult> result = new ArrayList<>();
    for (Map.Entry<String, ICurioStacksHandler> entry : this.getCurios().entrySet()) {
      if (!ids.contains(entry.getKey())) {
        continue;
      }
      IDynamicStackHandler stacks = entry.getValue().getStacks();
      for (int index = 0; index < stacks.getSlots(); index++) {
        ItemStack stack = stacks.getStackInSlot(index);
        if (!stack.isEmpty()) {
          result.add(this.createResult(entry.getKey(), index, stack,
              entry.getValue().getRenders()));
        }
      }
    }
    return result;
  }

  @Override
  public Optional<SlotResult> findCurio(String identifier, int index) {
    ICurioStacksHandler handler = this.curioInventory.asMap().get(identifier);
    if (handler != null) {
      IDynamicStackHandler stacks = handler.getStacks();
      if (index >= 0 && index < stacks.getSlots()) {
        ItemStack stack = stacks.getStackInSlot(index);
        if (!stack.isEmpty()) {
          return Optional.of(this.createResult(identifier, index, stack, handler.getRenders()));
        }
      }
    }
    return Optional.empty();
  }

  private SlotResult createResult(String identifier, int index, ItemStack stack,
                                  NonNullList<Boolean> renders) {
    return new SlotResult(new SlotContext(identifier, this.livingEntity, index, false,
        renders.size() > index && renders.get(index)), stack);
  }

  @Override
  public Map<String, ICurioStacksHandler> getCurios() {
    return Collections.unmodifiableMap(this.curioInventory.asMap());
  }

  @Override
  public void setCurios(Map<String, ICurioStacksHandler> curios) {
    this.curioInventory.replace(curios);
  }

  @Override
  public void growSlotType(String identifier, int amount) {
    if (amount > 0) {
      this.getStacksHandler(identifier).ifPresent(handler -> handler.grow(amount));
    }
  }

  @Override
  public void shrinkSlotType(String identifier, int amount) {
    if (amount > 0) {
      this.getStacksHandler(identifier).ifPresent(handler -> handler.shrink(amount));
    }
  }

  @Override
  public LivingEntity getWearer() {
    return this.livingEntity;
  }

  @Override
  public void loseInvalidStack(ItemStack stack) {
    this.curioInventory.invalidStacks.add(stack);
  }

  @Override
  public void handleInvalidStacks() {
    if (this.livingEntity.level() == null || this.curioInventory.invalidStacks.isEmpty()) {
      return;
    }
    if (this.livingEntity instanceof Player player) {
      this.curioInventory.invalidStacks.forEach(stack -> GeminiItems.give(player, stack));
    } else {
      for (ItemStack stack : this.curioInventory.invalidStacks) {
        ItemEntity entity = this.livingEntity.spawnAtLocation(stack, 1.0F);
        RandomSource random = this.livingEntity.getRandom();
        if (entity != null) {
          entity.setDeltaMovement(entity.getDeltaMovement().add(
              (random.nextFloat() - random.nextFloat()) * 0.1F,
              random.nextFloat() * 0.05F,
              (random.nextFloat() - random.nextFloat()) * 0.1F));
        }
      }
    }
    this.curioInventory.invalidStacks = NonNullList.create();
  }

  @Override
  public int getFortuneLevel(@Nullable LootContext lootContext) {
    int fortune = 0;
    for (Map.Entry<String, ICurioStacksHandler> entry : this.getCurios().entrySet()) {
      IDynamicStackHandler stacks = entry.getValue().getStacks();
      for (int index = 0; index < stacks.getSlots(); index++) {
        ItemStack stack = stacks.getStackInSlot(index);
        SlotContext slotContext =
            this.createResult(entry.getKey(), index, stack, entry.getValue().getRenders())
                .slotContext();
        fortune += CuriosApi.getCurio(stack).map(curio -> curio.getFortuneLevel(
            slotContext, lootContext)).orElse(0);
      }
    }
    return fortune;
  }

  @Override
  public int getLootingLevel(DamageSource source, LivingEntity target, int baseLooting) {
    int looting = 0;
    for (Map.Entry<String, ICurioStacksHandler> entry : this.getCurios().entrySet()) {
      IDynamicStackHandler stacks = entry.getValue().getStacks();
      for (int index = 0; index < stacks.getSlots(); index++) {
        ItemStack stack = stacks.getStackInSlot(index);
        SlotContext slotContext =
            this.createResult(entry.getKey(), index, stack, entry.getValue().getRenders())
                .slotContext();
        looting += CuriosApi.getCurio(stack).map(curio -> curio.getLootingLevel(
            slotContext, source, target, baseLooting)).orElse(0);
      }
    }
    return looting;
  }

  @Override
  public ListTag saveInventory(boolean clear) {
    return this.saveInventory(clear, stack -> true);
  }

  @Override
  public ListTag saveInventory(boolean clear, Predicate<ItemStack> filter) {
    return this.saveInventory(clear, (stack, context) -> filter.test(stack));
  }

  @Override
  public ListTag saveInventory(boolean clear,
                               BiPredicate<ItemStack, SlotContext> filter) {
    ListTag result = new ListTag();
    for (Map.Entry<String, ICurioStacksHandler> entry : this.getCurios().entrySet()) {
      ICurioStacksHandler handler = entry.getValue();
      CompoundTag tag = new CompoundTag();
      tag.put("Stacks", this.saveStacks(entry.getKey(), false, handler.getRenders(),
          handler.getStacks(), filter, clear));
      tag.put("Cosmetics", this.saveStacks(entry.getKey(), true, handler.getRenders(),
          handler.getCosmeticStacks(), filter, clear));
      tag.putString("Identifier", entry.getKey());
      Map<UUID, AttributeModifier> modifiers = handler.getModifiers();
      if (!modifiers.isEmpty()) {
        ListTag modifierList = new ListTag();
        modifiers.forEach((uuid, modifier) -> {
          if (!handler.getPermanentModifiers().contains(modifier)) {
            modifierList.add(modifier.save());
          }
        });
        tag.put("Modifiers", modifierList);
      }
      result.add(tag);
    }
    return result;
  }

  private CompoundTag saveStacks(String identifier, boolean cosmetic,
                                 NonNullList<Boolean> renders, IDynamicStackHandler stacks,
                                 BiPredicate<ItemStack, SlotContext> filter, boolean clear) {
    ListTag items = new ListTag();
    for (int index = 0; index < stacks.getSlots(); index++) {
      ItemStack stack = stacks.getStackInSlot(index);
      SlotContext context = new SlotContext(identifier, this.livingEntity, index, cosmetic,
          renders.size() > index && renders.get(index));
      if (!stack.isEmpty() && filter.test(stack, context)) {
        CompoundTag itemTag = new CompoundTag();
        itemTag.putByte("Slot", (byte) index);
        stack.save(itemTag);
        items.add(itemTag);
        if (clear) {
          stacks.setStackInSlot(index, ItemStack.EMPTY);
        }
      }
    }
    CompoundTag result = new CompoundTag();
    result.put("Items", items);
    result.putInt("Size", stacks.getSlots());
    return result;
  }

  @Override
  public void loadInventory(ListTag data) {
    if (data == null) {
      return;
    }
    for (int index = 0; index < data.size(); index++) {
      CompoundTag tag = data.getCompound(index);
      String identifier = tag.getString("Identifier");
      ICurioStacksHandler handler = this.curioInventory.asMap().get(identifier);
      if (handler != null && tag.contains("Modifiers", Tag.TAG_LIST)) {
        ListTag modifiers = tag.getList("Modifiers", Tag.TAG_COMPOUND);
        for (int modifierIndex = 0; modifierIndex < modifiers.size(); modifierIndex++) {
          AttributeModifier modifier =
              AttributeModifier.load(modifiers.getCompound(modifierIndex));
          if (modifier != null) {
            handler.getCachedModifiers().add(modifier);
            handler.addTransientModifier(modifier);
          }
        }
      }
      ItemStackHandler loaded = new ItemStackHandler();
      CompoundTag stacks = tag.getCompound("Stacks");
      if (!stacks.isEmpty()) {
        loaded.deserializeNBT(stacks);
        if (handler != null) {
          this.loadStacks(handler, loaded, handler.getStacks());
        } else {
          this.loseLoadedStacks(loaded);
        }
      }
      CompoundTag cosmetics = tag.getCompound("Cosmetics");
      if (!cosmetics.isEmpty()) {
        loaded.deserializeNBT(cosmetics);
        if (handler != null) {
          this.loadStacks(handler, loaded, handler.getCosmeticStacks());
        } else {
          this.loseLoadedStacks(loaded);
        }
      }
    }
  }

  @Override
  public Set<ICurioStacksHandler> getUpdatingInventories() {
    return this.curioInventory.updates;
  }

  @Override
  public void addTransientSlotModifier(String slot, UUID uuid, String name, double amount,
                                       Operation operation) {
    Multimap<String, AttributeModifier> map = LinkedHashMultimap.create();
    map.put(slot, new AttributeModifier(uuid, name, amount, operation));
    this.addTransientSlotModifiers(map);
  }

  @Override
  public void addTransientSlotModifiers(Multimap<String, AttributeModifier> modifiers) {
    for (Map.Entry<String, Collection<AttributeModifier>> entry : modifiers.asMap().entrySet()) {
      ICurioStacksHandler handler = this.curioInventory.asMap().get(entry.getKey());
      if (handler != null) {
        entry.getValue().forEach(handler::addTransientModifier);
      }
    }
  }

  @Override
  public void addPermanentSlotModifier(String slot, UUID uuid, String name, double amount,
                                       Operation operation) {
    Multimap<String, AttributeModifier> map = LinkedHashMultimap.create();
    map.put(slot, new AttributeModifier(uuid, name, amount, operation));
    this.addPermanentSlotModifiers(map);
  }

  @Override
  public void addPermanentSlotModifiers(Multimap<String, AttributeModifier> modifiers) {
    for (Map.Entry<String, Collection<AttributeModifier>> entry : modifiers.asMap().entrySet()) {
      ICurioStacksHandler handler = this.curioInventory.asMap().get(entry.getKey());
      if (handler != null) {
        entry.getValue().forEach(handler::addPermanentModifier);
      }
    }
  }

  @Override
  public void removeSlotModifier(String slot, UUID uuid) {
    Multimap<String, AttributeModifier> map = LinkedHashMultimap.create();
    map.put(slot, new AttributeModifier(uuid, "", 0.0D, Operation.ADDITION));
    this.removeSlotModifiers(map);
  }

  @Override
  public void removeSlotModifiers(Multimap<String, AttributeModifier> modifiers) {
    for (Map.Entry<String, Collection<AttributeModifier>> entry : modifiers.asMap().entrySet()) {
      ICurioStacksHandler handler = this.curioInventory.asMap().get(entry.getKey());
      if (handler != null) {
        entry.getValue().forEach(modifier -> handler.removeModifier(modifier.getId()));
      }
    }
  }

  @Override
  public void clearSlotModifiers() {
    this.curioInventory.asMap().values().forEach(ICurioStacksHandler::clearModifiers);
  }

  @Override
  public Multimap<String, AttributeModifier> getModifiers() {
    Multimap<String, AttributeModifier> result = HashMultimap.create();
    this.curioInventory.asMap().forEach(
        (id, handler) -> result.putAll(id, handler.getModifiers().values()));
    return result;
  }

  @Override
  public void clearCachedSlotModifiers() {
    Multimap<String, AttributeModifier> slotModifiers = HashMultimap.create();
    for (Map.Entry<String, ICurioStacksHandler> entry : this.curioInventory.asMap().entrySet()) {
      ICurioStacksHandler handler = entry.getValue();
      if (handler.getCachedModifiers().isEmpty()) {
        continue;
      }
      IDynamicStackHandler stacks = handler.getStacks();
      NonNullList<Boolean> renders = handler.getRenders();
      for (int index = 0; index < stacks.getSlots(); index++) {
        ItemStack stack = stacks.getStackInSlot(index);
        if (stack.isEmpty()) {
          continue;
        }
        SlotResult result = this.createResult(entry.getKey(), index, stack, renders);
        Multimap<Attribute, AttributeModifier> modifiers =
            CuriosApi.getAttributeModifiers(result.slotContext(),
                CuriosApi.getSlotUuid(result.slotContext()), stack);
        modifiers.forEach((attribute, modifier) -> {
          if (attribute instanceof SlotAttribute slotAttribute) {
            slotModifiers.put(slotAttribute.getIdentifier(), modifier);
          }
        });
      }
    }
    slotModifiers.asMap().forEach((id, modifiers) -> {
      ICurioStacksHandler handler = this.curioInventory.asMap().get((String) id);
      if (handler != null) {
        modifiers.forEach(handler.getCachedModifiers()::remove);
        handler.clearCachedModifiers();
      }
    });
  }

  private void loadStacks(ICurioStacksHandler handler, ItemStackHandler loaded,
                          IDynamicStackHandler target) {
    int index = 0;
    while (index < handler.getSlots() && index < loaded.getSlots()) {
      ItemStack current = target.getStackInSlot(index);
      ItemStack loadedStack = loaded.getStackInSlot(index);
      if (!loadedStack.isEmpty()) {
        if (current.isEmpty()) {
          target.setStackInSlot(index, loadedStack);
        } else {
          this.loseInvalidStack(loadedStack);
        }
      }
      index++;
    }
    while (index < loaded.getSlots()) {
      this.loseInvalidStack(loaded.getStackInSlot(index));
      index++;
    }
  }

  private void loseLoadedStacks(ItemStackHandler loaded) {
    for (int index = 0; index < loaded.getSlots(); index++) {
      ItemStack stack = loaded.getStackInSlot(index);
      if (!stack.isEmpty()) {
        this.loseInvalidStack(stack);
      }
    }
  }

  @Override
  public Tag writeTag() {
    return this.curioInventory.serializeNBT(this.livingEntity.level().registryAccess());
  }

  @Override
  public void readTag(Tag tag) {
    if (tag instanceof CompoundTag compoundTag) {
      this.curioInventory.deserializeNBT(this.livingEntity.level().registryAccess(), compoundTag);
      this.reset();
    }
  }
}
