package dev.arakiel.curiosfabric.common.capability;

import com.google.common.cache.Cache;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import dev.arakiel.curiosfabric.CuriosFabric;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IItemHandlerModifiable;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.common.inventory.CombinedInvWrapper;
import dev.arakiel.curiosfabric.common.inventory.ItemStackHandler;
import dev.arakiel.curiosfabric.common.slottype.SlotTypeMetadata;
import dev.arakiel.gemini.component.GeminiComponents;
import dev.arakiel.gemini.util.GeminiItems;

public class CurioInventoryCapability implements ICuriosItemHandler {

  final CurioInventory curioInventory;
  final LivingEntity livingEntity;

  public CurioInventoryCapability(final LivingEntity livingEntity) {
    this.livingEntity = livingEntity;
    this.curioInventory = GeminiComponents.get(CurioInventory.KEY, livingEntity);

    if (this.curioInventory.markDeserialized) {
      this.reset();
    } else if (this.curioInventory.curiosItemHandler == null
        || this.curioInventory.curiosItemHandler.getWearer() != livingEntity) {
      this.curioInventory.init(this);
    }
  }

  @Override
  public void reset() {

    // The entity may not be attached to a level yet while its data is still being read, in which
    // case the slot lookup has nothing to work with. The reset is retried on the next access.
    if (this.livingEntity.level() == null) {
      return;
    }
    this.curioInventory.init(this);
  }

  @Override
  public int getSlots() {
    int totalSlots = 0;

    for (ICurioStacksHandler stacks : this.curioInventory.asMap().values()) {
      totalSlots += stacks.getSlots();
    }
    return totalSlots;
  }

  @Override
  public int getVisibleSlots() {
    int totalSlots = 0;

    for (ICurioStacksHandler stacks : this.curioInventory.asMap().values()) {

      if (stacks.isVisible()) {
        totalSlots += stacks.getSlots();
      }
    }
    return totalSlots;
  }

  @Override
  public Optional<ICurioStacksHandler> getStacksHandler(String identifier) {
    ICurioStacksHandler exact = this.curioInventory.asMap().get(identifier);
    if (exact != null) {
      return Optional.of(exact);
    }
    for (Map.Entry<String, ICurioStacksHandler> entry : this.curioInventory.asMap().entrySet()) {
      ISlotType slot = CuriosApi.getSlot(entry.getKey(), this.livingEntity.level()).orElse(null);
      if (slot != null && SlotTypeMetadata.mappingId(slot).equals(identifier)) {
        return Optional.of(entry.getValue());
      }
    }
    return Optional.empty();
  }

  @Override
  public IItemHandlerModifiable getEquippedCurios() {
    Map<String, ICurioStacksHandler> curios = this.getCurios();
    IItemHandlerModifiable[] itemHandlers = new IItemHandlerModifiable[curios.size()];
    int index = 0;

    for (ICurioStacksHandler stacksHandler : curios.values()) {

      if (index < itemHandlers.length) {
        itemHandlers[index] = stacksHandler.getStacks();
        index++;
      }
    }
    return new CombinedInvWrapper(itemHandlers);
  }

  @Override
  public void setEquippedCurio(String identifier, int index, ItemStack stack) {
    Map<String, ICurioStacksHandler> curios = this.getCurios();
    ICurioStacksHandler stacksHandler = curios.get(identifier);

    if (stacksHandler != null) {
      IDynamicStackHandler stackHandler = stacksHandler.getStacks();

      if (index < stackHandler.getSlots()) {
        stackHandler.setStackInSlot(index, stack);
      }
    }
  }

  @Override
  public Optional<SlotResult> findFirstCurio(Item item) {
    return findFirstCurio(
        stack -> stack.getItem() == item, CuriosFabric.itemCacheKey(item.getDefaultInstance()));
  }

  @Override
  public Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter) {
    return findFirstCurio(filter, "");
  }

  @Override
  public Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter, String cacheKey) {
    return findFirstCurio(filter, false, cacheKey);
  }

  @Override
  public Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter, boolean includeInactive,
                                             String cacheKey) {
    // Check cached value first
    long gameTime = this.livingEntity.level().getGameTime();
    Cache<String, Pair<Long, Optional<SlotResult>>> cache = this.curioInventory.firstCurioCache;

    if (!cacheKey.isEmpty()) {
      Pair<Long, Optional<SlotResult>> cached = cache.getIfPresent(cacheKey);

      if (cached != null && cached.getFirst() == gameTime) {
        return cached.getSecond();
      }
    }
    Map<String, ICurioStacksHandler> curios = this.getCurios();

    for (String id : curios.keySet()) {
      ICurioStacksHandler stacksHandler = curios.get(id);
      IDynamicStackHandler stackHandler = stacksHandler.getStacks();
      NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();

      for (int i = 0; i < stackHandler.getSlots(); i++) {

        if (!includeInactive && activeStates.size() > i && !activeStates.get(i)) {
          continue;
        }
        ItemStack stack = stackHandler.getStackInSlot(i);

        if (!stack.isEmpty() && filter.test(stack)) {
          NonNullList<Boolean> renderStates = stacksHandler.getRenders();
          var ret =
              Optional.of(
                  new SlotResult(
                      new SlotContext(
                          id,
                          this.livingEntity,
                          i,
                          false,
                          renderStates.size() > i && renderStates.get(i)),
                      stack));
          cache.put(cacheKey, Pair.of(gameTime, ret));
          return ret;
        }
      }
    }
    cache.put(cacheKey, Pair.of(gameTime, Optional.empty()));
    return Optional.empty();
  }

  @Override
  public List<SlotResult> findCurios(Item item) {
    return findCurios(stack -> stack.getItem() == item, false,
                      CuriosFabric.itemCacheKey(item.getDefaultInstance()));
  }

  @Override
  public List<SlotResult> findCurios(Predicate<ItemStack> filter) {
    return findCurios(filter, false, "");
  }

  @Override
  public List<SlotResult> findCurios(Predicate<ItemStack> filter, boolean includeInactive,
                                     String cacheKey) {
    // Check cached value first
    long gameTime = this.livingEntity.level().getGameTime();
    Cache<String, Pair<Long, List<SlotResult>>> cache = this.curioInventory.findCuriosCache;

    if (!cacheKey.isEmpty()) {
      Pair<Long, List<SlotResult>> cached = cache.getIfPresent(cacheKey);

      if (cached != null && cached.getFirst() == gameTime) {
        return cached.getSecond();
      }
    }
    List<SlotResult> result = new ArrayList<>();
    Map<String, ICurioStacksHandler> curios = this.getCurios();

    for (String id : curios.keySet()) {
      ICurioStacksHandler stacksHandler = curios.get(id);
      IDynamicStackHandler stackHandler = stacksHandler.getStacks();
      NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();

      for (int i = 0; i < stackHandler.getSlots(); i++) {

        if (!includeInactive && activeStates.size() > i && !activeStates.get(i)) {
          continue;
        }
        ItemStack stack = stackHandler.getStackInSlot(i);

        if (!stack.isEmpty() && filter.test(stack)) {
          NonNullList<Boolean> renderStates = stacksHandler.getRenders();
          result.add(
              new SlotResult(
                  new SlotContext(
                      id,
                      this.livingEntity,
                      i,
                      false,
                      renderStates.size() > i && renderStates.get(i)),
                  stack));
        }
      }
    }
    cache.put(cacheKey, Pair.of(gameTime, result));
    return result;
  }

  @Override
  public List<SlotResult> findCurios(String... identifiers) {
    return this.findCurios(false, identifiers);
  }

  @Override
  public List<SlotResult> findCurios(boolean includeInactive, String... identifiers) {
    List<SlotResult> result = new ArrayList<>();
    Set<String> ids = new HashSet<>(List.of(identifiers));
    Map<String, ICurioStacksHandler> curios = this.getCurios();

    for (String id : curios.keySet()) {

      if (ids.contains(id)) {
        ICurioStacksHandler stacksHandler = curios.get(id);
        IDynamicStackHandler stackHandler = stacksHandler.getStacks();
        NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();

        for (int i = 0; i < stackHandler.getSlots(); i++) {

          if (!includeInactive && activeStates.size() > i && !activeStates.get(i)) {
            continue;
          }
          ItemStack stack = stackHandler.getStackInSlot(i);

          if (!stack.isEmpty()) {
            NonNullList<Boolean> renderStates = stacksHandler.getRenders();
            result.add(
                new SlotResult(
                    new SlotContext(
                        id,
                        this.livingEntity,
                        i,
                        false,
                        renderStates.size() > i && renderStates.get(i)),
                    stack));
          }
        }
      }
    }
    return result;
  }

  @Override
  public Optional<SlotResult> findCurio(String identifier, int index) {
    return this.findCurio(identifier, index, false);
  }

  @Override
  public Optional<SlotResult> findCurio(String identifier, int index, boolean includeInactive) {
    Map<String, ICurioStacksHandler> curios = this.getCurios();
    ICurioStacksHandler stacksHandler = curios.get(identifier);

    if (stacksHandler != null) {
      IDynamicStackHandler stackHandler = stacksHandler.getStacks();
      NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();

      if (index < stackHandler.getSlots()) {

        if (!includeInactive && activeStates.size() > index && !activeStates.get(index)) {
          return Optional.empty();
        }
        ItemStack stack = stackHandler.getStackInSlot(index);

        if (!stack.isEmpty()) {
          NonNullList<Boolean> renderStates = stacksHandler.getRenders();
          return Optional.of(
              new SlotResult(
                  new SlotContext(
                      identifier,
                      this.livingEntity,
                      index,
                      false,
                      renderStates.size() > index && renderStates.get(index)),
                  stack));
        }
      }
    }
    return Optional.empty();
  }

  @Override
  public Map<String, ICurioStacksHandler> getCurios() {
    return Collections.unmodifiableMap(this.curioInventory.asMap());
  }

  @Override
  public void setCurios(Map<String, ICurioStacksHandler> curios) {
    this.curioInventory.replace(curios);
  }


  @Nullable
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

    if (this.livingEntity == null || this.livingEntity.level() == null
        || this.livingEntity.level().isClientSide()) {
      if (this.livingEntity != null && this.livingEntity.level() != null) {
        this.curioInventory.invalidStacks = NonNullList.create();
      }
      return;
    }
    if (this.livingEntity != null && !this.curioInventory.invalidStacks.isEmpty()) {

      if (this.livingEntity instanceof Player player) {
        this.curioInventory.invalidStacks.forEach(
            drop -> GeminiItems.give(player, drop));
      } else {
        this.curioInventory.invalidStacks.forEach(
            drop -> {
              ItemEntity ent = this.livingEntity.level() instanceof
                  net.minecraft.server.level.ServerLevel serverLevel
                  ? this.livingEntity.spawnAtLocation(serverLevel, drop, 1.0F)
                  : null;
              RandomSource rand = this.livingEntity.getRandom();

              if (ent != null) {
                ent.setDeltaMovement(
                    ent.getDeltaMovement()
                        .add(
                            (rand.nextFloat() - rand.nextFloat()) * 0.1F,
                            rand.nextFloat() * 0.05F,
                            (rand.nextFloat() - rand.nextFloat()) * 0.1F));
              }
            });
      }
      this.curioInventory.invalidStacks = NonNullList.create();
    }
  }

  @Override
  public int getFortuneLevel(@Nullable LootContext lootContext) {
    int fortuneLevel = 0;
    for (Map.Entry<String, ICurioStacksHandler> entry : getCurios().entrySet()) {
      IDynamicStackHandler stacks = entry.getValue().getStacks();

      for (int i = 0; i < stacks.getSlots(); i++) {
        final int index = i;
        fortuneLevel +=
            CuriosApi.getCurio(stacks.getStackInSlot(i))
                .map(
                    curio -> {
                      NonNullList<Boolean> renderStates = entry.getValue().getRenders();
                      return curio.getFortuneLevel(
                          new SlotContext(
                              entry.getKey(),
                              this.livingEntity,
                              index,
                              false,
                              renderStates.size() > index && renderStates.get(index)),
                          lootContext);
                    })
                .orElse(0);
      }
    }
    return fortuneLevel;
  }

  @Override
  public int getLootingLevel(@Nullable LootContext lootContext) {
    int lootingLevel = 0;
    for (Map.Entry<String, ICurioStacksHandler> entry : getCurios().entrySet()) {
      IDynamicStackHandler stacks = entry.getValue().getStacks();

      for (int i = 0; i < stacks.getSlots(); i++) {
        final int index = i;
        lootingLevel +=
            CuriosApi.getCurio(stacks.getStackInSlot(i))
                .map(
                    curio -> {
                      NonNullList<Boolean> renderStates = entry.getValue().getRenders();
                      return curio.getLootingLevel(
                          new SlotContext(
                              entry.getKey(),
                              this.livingEntity,
                              index,
                              false,
                              renderStates.size() > index && renderStates.get(index)),
                          lootContext);
                    })
                .orElse(0);
      }
    }
    return lootingLevel;
  }

  @Override
  public ListTag saveInventory(boolean clear) {
    ListTag taglist = new ListTag();

    for (Map.Entry<String, ICurioStacksHandler> entry : this.curioInventory.asMap().entrySet()) {
      CompoundTag tag = new CompoundTag();
      ICurioStacksHandler stacksHandler = entry.getValue();
      IDynamicStackHandler stacks = stacksHandler.getStacks();
      IDynamicStackHandler cosmetics = stacksHandler.getCosmeticStacks();
      tag.put("Stacks", stacks.serializeNBT(this.livingEntity.level().registryAccess()));
      tag.put("Cosmetics", cosmetics.serializeNBT(this.livingEntity.level().registryAccess()));
      tag.putString("Identifier", entry.getKey());
      taglist.add(tag);

      if (clear) {

        for (int i = 0; i < stacks.getSlots(); i++) {
          stacks.setStackInSlot(i, ItemStack.EMPTY);
        }

        for (int i = 0; i < cosmetics.getSlots(); i++) {
          cosmetics.setStackInSlot(i, ItemStack.EMPTY);
        }
      }
    }
    return taglist;
  }

  @Override
  public void loadInventory(ListTag data) {

    if (data != null) {

      for (int i = 0; i < data.size(); i++) {
        CompoundTag tag = data.getCompoundOrEmpty(i);
        String identifier = tag.getStringOr("Identifier", "");
        ICurioStacksHandler stacksHandler = this.curioInventory.asMap().get(identifier);

        if (stacksHandler != null) {
          CompoundTag stacksData = tag.getCompoundOrEmpty("Stacks");
          ItemStackHandler loaded = new ItemStackHandler();
          IDynamicStackHandler stacks = stacksHandler.getStacks();

          if (!stacksData.isEmpty()) {
            loaded.deserializeNBT(this.livingEntity.level().registryAccess(), stacksData);
            loadStacks(stacksHandler, loaded, stacks);
          }
          stacksData = tag.getCompoundOrEmpty("Cosmetics");

          if (!stacksData.isEmpty()) {
            loaded.deserializeNBT(this.livingEntity.level().registryAccess(), stacksData);
            stacks = stacksHandler.getCosmeticStacks();
            loadStacks(stacksHandler, loaded, stacks);
          }
        }
      }
    }
  }

  @Override
  public Set<ICurioStacksHandler> getUpdatingInventories() {
    return this.curioInventory.updates;
  }

  @Override
  public void addTransientSlotModifier(
      String slot, Identifier id, double amount, AttributeModifier.Operation operation) {
    Multimap<String, AttributeModifier> map = LinkedHashMultimap.create();
    map.put(slot, new AttributeModifier(id, amount, operation));
    this.addTransientSlotModifiers(map);
  }

  @Override
  public void addTransientSlotModifiers(Multimap<String, AttributeModifier> modifiers) {

    for (Map.Entry<String, Collection<AttributeModifier>> entry : modifiers.asMap().entrySet()) {
      String id = entry.getKey();

      for (AttributeModifier attributeModifier : entry.getValue()) {
        ICurioStacksHandler stacksHandler = this.curioInventory.asMap().get(id);

        if (stacksHandler != null) {
          stacksHandler.addTransientModifier(attributeModifier);
        }
      }
    }
  }

  @Override
  public void addPermanentSlotModifier(
      String slot, Identifier id, double amount, AttributeModifier.Operation operation) {
    Multimap<String, AttributeModifier> map = LinkedHashMultimap.create();
    map.put(slot, new AttributeModifier(id, amount, operation));
    this.addPermanentSlotModifiers(map);
  }

  @Override
  public void addPermanentSlotModifiers(Multimap<String, AttributeModifier> modifiers) {

    for (Map.Entry<String, Collection<AttributeModifier>> entry : modifiers.asMap().entrySet()) {
      String id = entry.getKey();

      for (AttributeModifier attributeModifier : entry.getValue()) {
        ICurioStacksHandler stacksHandler = this.curioInventory.asMap().get(id);

        if (stacksHandler != null) {
          stacksHandler.addPermanentModifier(attributeModifier);
        }
      }
    }
  }

  @Override
  public void removeSlotModifier(String slot, Identifier id) {
    Multimap<String, AttributeModifier> map = LinkedHashMultimap.create();
    map.put(slot, new AttributeModifier(id, 0, AttributeModifier.Operation.ADD_VALUE));
    this.removeSlotModifiers(map);
  }

  @Override
  public void removeSlotModifiers(Multimap<String, AttributeModifier> modifiers) {

    for (Map.Entry<String, Collection<AttributeModifier>> entry : modifiers.asMap().entrySet()) {
      String id = entry.getKey();

      for (AttributeModifier attributeModifier : entry.getValue()) {
        ICurioStacksHandler stacksHandler = this.curioInventory.asMap().get(id);

        if (stacksHandler != null) {
          stacksHandler.removeModifier(attributeModifier.id());
        }
      }
    }
  }

  @Override
  public void clearSlotModifiers() {

    for (Map.Entry<String, ICurioStacksHandler> entry : this.curioInventory.asMap().entrySet()) {
      entry.getValue().clearModifiers();
    }
  }

  @Override
  public void clearCachedSlotModifiers() {
    Multimap<String, AttributeModifier> slots = HashMultimap.create();
    boolean flag = false;
    Map<String, ICurioStacksHandler> inv = this.curioInventory.asMap();

    for (Map.Entry<String, ICurioStacksHandler> entry : inv.entrySet()) {
      ICurioStacksHandler stacksHandler = entry.getValue();
      Set<AttributeModifier> modifiers = stacksHandler.getCachedModifiers();

      if (!modifiers.isEmpty()) {
        flag = true;
        break;
      }
    }

    if (flag) {

      for (Map.Entry<String, ICurioStacksHandler> entry : inv.entrySet()) {
        ICurioStacksHandler stacksHandler = entry.getValue();
        IDynamicStackHandler stacks = stacksHandler.getStacks();
        NonNullList<Boolean> renderStates = stacksHandler.getRenders();
        String id = entry.getKey();

        for (int i = 0; i < stacks.getSlots(); i++) {
          ItemStack stack = stacks.getStackInSlot(i);

          if (!stack.isEmpty()) {
            SlotContext slotContext =
                new SlotContext(
                    id, this.getWearer(), i, false, renderStates.size() > i && renderStates.get(i));
            Multimap<Holder<Attribute>, AttributeModifier> map =
                CuriosApi.getAttributeModifiers(
                    slotContext, CuriosApi.getSlotId(slotContext), stack);

            for (Holder<Attribute> attribute : map.keySet()) {

              if (attribute.value() instanceof SlotAttribute wrapper) {
                slots.putAll(wrapper.getIdentifier(), map.get(attribute));
              }
            }
          }
        }
      }
    }

    for (Map.Entry<String, Collection<AttributeModifier>> entry : slots.asMap().entrySet()) {
      String id = entry.getKey();
      ICurioStacksHandler stacksHandler = this.curioInventory.asMap().get(id);

      if (stacksHandler != null) {

        for (AttributeModifier attributeModifier : entry.getValue()) {
          stacksHandler.getCachedModifiers().remove(attributeModifier);
        }
        stacksHandler.clearCachedModifiers();
      }
    }
  }

  @Override
  public Multimap<String, AttributeModifier> getModifiers() {
    Multimap<String, AttributeModifier> result = HashMultimap.create();

    for (Map.Entry<String, ICurioStacksHandler> entry : this.curioInventory.asMap().entrySet()) {
      result.putAll(entry.getKey(), entry.getValue().getModifiers().values());
    }
    return result;
  }

  private void loadStacks(
      ICurioStacksHandler stacksHandler, ItemStackHandler loaded, IDynamicStackHandler stacks) {

    for (int j = 0; j < stacksHandler.getSlots() && j < loaded.getSlots(); j++) {
      ItemStack stack = stacks.getStackInSlot(j);
      ItemStack loadedStack = loaded.getStackInSlot(j);

      if (!loadedStack.isEmpty()) {
        if (!stack.isEmpty()) {
          this.loseInvalidStack(stack);
        }
        stacks.setStackInSlot(j, loadedStack);
      }
    }
  }

  @Override
  public void loadDatapacks() {
    if (this.livingEntity.level() == null) {
      return;
    }
    CompoundTag snapshot =
        this.curioInventory.serializeNBT(this.livingEntity.level().registryAccess());
    this.curioInventory.deserializeNBT(
        this.livingEntity.level().registryAccess(), snapshot);
    this.reset();
  }

  @Override
  public Tag writeTag() {
    return this.curioInventory.serializeNBT(this.livingEntity.level().registryAccess());
  }

  @Override
  public void readTag(Tag nbt) {

    if (nbt instanceof CompoundTag tag) {
      this.curioInventory.deserializeNBT(this.livingEntity.level().registryAccess(), tag);
      this.reset();
    }
  }
}
