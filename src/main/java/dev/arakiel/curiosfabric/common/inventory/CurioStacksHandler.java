package dev.arakiel.curiosfabric.common.inventory;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.EnumUtils;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.event.CurioChangeEvent;
import dev.arakiel.curiosfabric.api.event.SlotModifiersUpdatedEvent;
import dev.arakiel.curiosfabric.api.event.CuriosEventBus;
import dev.arakiel.curiosfabric.api.type.ICuriosMenu;
import dev.arakiel.curiosfabric.api.common.DropRule;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.common.CuriosFabricRegistry;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncActiveState;

public class CurioStacksHandler implements ICurioStacksHandler {

  private static final Identifier STORED_SLOT_SIZE_ID =
      Identifier.fromNamespaceAndPath(CuriosApi.MODID, "neoforge");

  private final ICuriosItemHandler itemHandler;
  private final String identifier;
  private final Map<Identifier, AttributeModifier> modifiers = new HashMap<>();
  private final Map<Identifier, AttributeModifier> persistentModifiers = new HashMap<>();
  private final Map<Identifier, AttributeModifier> cachedModifiers = new HashMap<>();
  private final Multimap<AttributeModifier.Operation, AttributeModifier> modifiersByOperation =
      HashMultimap.create();

  private int baseSize;
  private final IDynamicStackHandler stackHandler;
  private final IDynamicStackHandler cosmeticStackHandler;
  private boolean visible;
  private boolean cosmetic;
  private boolean canToggleRender;
  private DropRule dropRule;
  private boolean update;
  private NonNullList<Boolean> renderHandler;
  private NonNullList<Boolean> activeStates;
  private NonNullList<Boolean> previousActiveStates;

  private int clearCacheTick = -1;

  public CurioStacksHandler(ICuriosItemHandler itemHandler, String identifier) {
    this(itemHandler, identifier, 1, true, false, true, DropRule.DEFAULT);
  }

  public CurioStacksHandler(
      ICuriosItemHandler itemHandler,
      String identifier,
      int size,
      boolean visible,
      boolean cosmetic,
      boolean canToggleRender,
      DropRule dropRule) {
    this.baseSize = size;
    this.visible = visible;
    this.cosmetic = cosmetic;
    this.itemHandler = itemHandler;
    this.identifier = identifier;
    this.canToggleRender = canToggleRender;
    this.dropRule = dropRule;
    this.renderHandler = NonNullList.withSize(size, true);
    this.activeStates = NonNullList.withSize(size, true);
    this.previousActiveStates = NonNullList.withSize(size, true);
    this.stackHandler =
        new DynamicStackHandler(
            size,
            (index) ->
                new SlotContext(
                    identifier,
                    itemHandler.getWearer(),
                    index,
                    false,
                    this.getRenders().get(index)));
    this.cosmeticStackHandler =
        new DynamicStackHandler(
            size,
            (index) ->
                new SlotContext(
                    identifier,
                    itemHandler.getWearer(),
                    index,
                    true,
                    this.getRenders().get(index)));
  }

  @Override
  public IDynamicStackHandler getStacks() {
    this.update();
    return this.stackHandler;
  }

  @Override
  public IDynamicStackHandler getCosmeticStacks() {
    this.update();
    return this.cosmeticStackHandler;
  }

  @Override
  public NonNullList<Boolean> getRenders() {
    this.update();
    return this.renderHandler;
  }

  @Override
  public NonNullList<Boolean> getActiveStates() {
    this.update();
    return this.activeStates;
  }

  @Override
  public void updateActiveState(int index) {
    this.update();
    LivingEntity livingEntity = this.itemHandler.getWearer();

    if (livingEntity != null && !livingEntity.level().isClientSide()) {

      if (this.activeStates.size() <= index) {
        return;
      }
      boolean current = this.activeStates.get(index);
      boolean previous = this.previousActiveStates.get(index);

      if (current == previous) {
        return;
      }

      if (!previous) {
        activateSlot(index);
      } else {
        deactivateSlot(index);
      }
    }
  }

  private void deactivateSlot(int index) {
    this.previousActiveStates.set(index, false);
    LivingEntity livingEntity = this.itemHandler.getWearer();
    NetworkHandler.sendToTrackingAndSelf(livingEntity, new SPacketSyncActiveState(
        livingEntity.getId(), identifier, index, false));
    NonNullList<Boolean> renderStates = this.getRenders();
    SlotContext slotContext =
        new SlotContext(
            identifier,
            livingEntity,
            index,
            false,
            renderStates.size() > index && renderStates.get(index));
    IDynamicStackHandler stacks = this.getStacks();
    ItemStack stack = stacks.getStackInSlot(index);
    CuriosEventBus.post(
        new CurioChangeEvent.Item(livingEntity, identifier, index, stack, ItemStack.EMPTY));
    Identifier id = CuriosApi.getSlotId(slotContext);
    AttributeMap attributeMap = livingEntity.getAttributes();

    if (!stack.isEmpty()) {
      Multimap<Holder<Attribute>, AttributeModifier> map =
          CuriosApi.getAttributeModifiers(slotContext, id, stack);
      Multimap<String, AttributeModifier> slots = HashMultimap.create();
      Set<Holder<Attribute>> toRemove = new HashSet<>();

      for (Holder<Attribute> attribute : map.keySet()) {

        if (attribute.value() instanceof SlotAttribute wrapper) {
          slots.putAll(wrapper.getIdentifier(), map.get(attribute));
          toRemove.add(attribute);
        }
      }

      for (Holder<Attribute> attribute : toRemove) {
        map.removeAll(attribute);
      }
      map.forEach(
          (key, value) -> {
            AttributeInstance attInst = attributeMap.getInstance(key);

            if (attInst != null) {
              attInst.removeModifier(value);
            }
          });
      this.itemHandler.removeSlotModifiers(slots);
      CuriosApi.getCurio(stack).ifPresent(curio -> curio.onUnequip(slotContext, stack));
    }
  }

  private void activateSlot(int index) {
    this.previousActiveStates.set(index, true);
    LivingEntity livingEntity = this.itemHandler.getWearer();
    NetworkHandler.sendToTrackingAndSelf(
        livingEntity,
        new SPacketSyncActiveState(livingEntity.getId(), identifier, index, true));
    NonNullList<Boolean> renderStates = this.getRenders();
    SlotContext slotContext =
        new SlotContext(
            identifier,
            livingEntity,
            index,
            false,
            renderStates.size() > index && renderStates.get(index));
    IDynamicStackHandler stacks = this.getStacks();
    ItemStack stack = stacks.getStackInSlot(index);
    CuriosEventBus.post(
        new CurioChangeEvent.Item(livingEntity, identifier, index, ItemStack.EMPTY, stack));
    Identifier id = CuriosApi.getSlotId(slotContext);
    AttributeMap attributeMap = livingEntity.getAttributes();

    if (!stack.isEmpty()) {
      Multimap<Holder<Attribute>, AttributeModifier> map =
          CuriosApi.getAttributeModifiers(slotContext, id, stack);
      Multimap<String, AttributeModifier> slots = HashMultimap.create();
      Set<Holder<Attribute>> toRemove = new HashSet<>();

      for (Holder<Attribute> attribute : map.keySet()) {

        if (attribute.value() instanceof SlotAttribute wrapper) {
          slots.putAll(wrapper.getIdentifier(), map.get(attribute));
          toRemove.add(attribute);
        }
      }

      for (Holder<Attribute> attribute : toRemove) {
        map.removeAll(attribute);
      }
      map.forEach(
          (key, value) -> {
            AttributeInstance attInst = attributeMap.getInstance(key);

            if (attInst != null) {
              attInst.addOrUpdateTransientModifier(value);
            }
          });
      this.itemHandler.addTransientSlotModifiers(slots);
      CuriosApi.getCurio(stack).ifPresent(curio -> curio.onEquip(slotContext, ItemStack.EMPTY));

      if (livingEntity instanceof ServerPlayer) {
        CuriosFabricRegistry.EQUIP_TRIGGER
            .get()
            .trigger(slotContext, (ServerPlayer) livingEntity, stack);
      }
    }
  }

  @Override
  public boolean canToggleRendering() {
    return this.canToggleRender;
  }

  @Override
  public DropRule getDropRule() {
    return this.dropRule;
  }

  @Override
  public int getSlots() {
    this.update();
    return this.stackHandler.getSlots();
  }

  @Override
  public int getBaseSize() {
    return this.baseSize;
  }

  public int getSizeShift() {
    return 0;
  }

  @Override
  public boolean isVisible() {
    return this.visible;
  }

  @Override
  public boolean hasCosmetic() {
    return this.cosmetic;
  }

  public void grow(int amount) {
    amount = Math.max(0, amount);

    if (amount > 0) {
      this.addNeoforgeChange(amount);
    }
  }

  public void shrink(int amount) {
    amount = Math.max(0, amount);

    if (amount > 0) {
      this.addNeoforgeChange(Math.min(this.getSlots(), amount) * -1);
    }
  }

  private void addNeoforgeChange(int shift) {
    AttributeModifier mod = this.getModifiers().get(STORED_SLOT_SIZE_ID);
    int current = mod != null ? (int) mod.amount() : 0;
    current += shift;
    AttributeModifier newModifier =
        new AttributeModifier(STORED_SLOT_SIZE_ID, current, AttributeModifier.Operation.ADD_VALUE);
    this.modifiers.put(newModifier.id(), newModifier);
    Collection<AttributeModifier> modifiers = this.getModifiersByOperation(newModifier.operation());
    List<AttributeModifier> ops = new ArrayList<>(modifiers);

    for (AttributeModifier op : ops) {

      if (op.id().equals(newModifier.id())) {
        modifiers.remove(op);
      }
    }
    modifiers.add(newModifier);
    this.persistentModifiers.remove(newModifier.id());
    this.persistentModifiers.put(newModifier.id(), newModifier);
    this.flagUpdate();
  }

  @Override
  public CompoundTag serializeNBT() {
    CompoundTag compoundNBT = new CompoundTag();
    compoundNBT.putInt("SavedBaseSize", this.baseSize);
    compoundNBT.put(
        "Stacks", this.stackHandler.serializeNBT(this.itemHandler.getWearer().registryAccess()));
    compoundNBT.put(
        "Cosmetics",
        this.cosmeticStackHandler.serializeNBT(this.itemHandler.getWearer().registryAccess()));

    ListTag nbtTagList = new ListTag();

    for (int i = 0; i < this.renderHandler.size(); i++) {
      CompoundTag tag = new CompoundTag();
      tag.putInt("Slot", i);
      tag.putBoolean("Render", this.renderHandler.get(i));
      nbtTagList.add(tag);
    }
    CompoundTag nbt = new CompoundTag();
    nbt.put("Renders", nbtTagList);
    nbt.putInt("Size", this.renderHandler.size());
    compoundNBT.put("Renders", nbt);
    nbtTagList = new ListTag();

    for (int i = 0; i < this.activeStates.size(); i++) {
      CompoundTag tag = new CompoundTag();
      tag.putInt("Slot", i);
      tag.putBoolean("ActiveState", this.activeStates.get(i));
      nbtTagList.add(tag);
    }
    nbt = new CompoundTag();
    nbt.put("ActiveStates", nbtTagList);
    nbt.putInt("Size", this.activeStates.size());
    compoundNBT.put("ActiveStates", nbt);
    compoundNBT.putBoolean("HasCosmetic", this.cosmetic);
    compoundNBT.putBoolean("Visible", this.visible);
    compoundNBT.putBoolean("RenderToggle", this.canToggleRender);
    compoundNBT.putString("DropRule", this.dropRule.toString());

    if (!this.persistentModifiers.isEmpty()) {
      ListTag list = new ListTag();

      for (AttributeModifier attributeModifier : this.persistentModifiers.values()) {
        list.add(saveModifier(attributeModifier));
      }
      compoundNBT.put("PersistentModifiers", list);
    }

    if (!this.modifiers.isEmpty()) {
      ListTag list = new ListTag();
      this.modifiers.forEach(
          (uuid, modifier) -> {
            if (!this.persistentModifiers.containsKey(modifier.id())) {
              list.add(saveModifier(modifier));
            }
          });
      compoundNBT.put("CachedModifiers", list);
    }
    return compoundNBT;
  }

  @Override
  public void deserializeNBT(CompoundTag nbt) {

    if (nbt.contains("SavedBaseSize")) {
      this.baseSize = nbt.getIntOr("SavedBaseSize", this.baseSize);
    }

    if (nbt.contains("Stacks")) {
      this.stackHandler.deserializeNBT(
          this.itemHandler.getWearer().registryAccess(), nbt.getCompoundOrEmpty("Stacks"));
    }

    if (nbt.contains("Cosmetics")) {
      this.cosmeticStackHandler.deserializeNBT(
          this.itemHandler.getWearer().registryAccess(), nbt.getCompoundOrEmpty("Cosmetics"));
    }

    if (nbt.contains("Renders")) {
      CompoundTag tag = nbt.getCompoundOrEmpty("Renders");
      this.renderHandler =
          NonNullList.withSize(
              tag.getIntOr("Size", this.stackHandler.getSlots()),
              true);
      ListTag tagList = tag.getListOrEmpty("Renders");

      for (int i = 0; i < tagList.size(); i++) {
        CompoundTag tags = tagList.getCompoundOrEmpty(i);
        int slot = tags.getIntOr("Slot", -1);

        if (slot >= 0 && slot < this.renderHandler.size()) {
          this.renderHandler.set(slot, tags.getBooleanOr("Render", false));
        }
      }
    }

    if (nbt.contains("ActiveStates")) {
      CompoundTag tag = nbt.getCompoundOrEmpty("ActiveStates");
      this.activeStates = NonNullList.withSize(
          tag.getIntOr("Size", this.stackHandler.getSlots()),
          true);
      this.previousActiveStates = NonNullList.withSize(
          tag.getIntOr("Size", this.stackHandler.getSlots()),
          true);
      ListTag tagList = tag.getListOrEmpty("ActiveStates");

      for (int i = 0; i < tagList.size(); i++) {
        CompoundTag tags = tagList.getCompoundOrEmpty(i);
        int slot = tags.getIntOr("Slot", -1);

        if (slot >= 0 && slot < this.activeStates.size()) {
          this.activeStates.set(slot, tags.getBooleanOr("ActiveState", false));
          this.previousActiveStates.set(slot, tags.getBooleanOr("ActiveState", false));
        }
      }
    }

    if (nbt.contains("SizeShift")) {
      int sizeShift = nbt.getIntOr("SizeShift", 0);

      if (sizeShift != 0) {
        this.addNeoforgeChange(sizeShift);
      }
    }
    this.cosmetic = nbt.getBooleanOr("HasCosmetic", this.cosmetic);
    this.visible = nbt.getBooleanOr("Visible", this.visible);
    this.canToggleRender =
        nbt.getBooleanOr("RenderToggle", this.canToggleRender);

    if (nbt.contains("DropRule")) {
      this.dropRule =
          EnumUtils.getEnum(DropRule.class, nbt.getStringOr("DropRule", ""), this.dropRule);
    }

    if (nbt.contains("PersistentModifiers")) {
      ListTag list = nbt.getListOrEmpty("PersistentModifiers");

      for (int i = 0; i < list.size(); ++i) {
        AttributeModifier attributeModifier = loadModifier(list.getCompoundOrEmpty(i));

        if (attributeModifier != null) {
          this.addPermanentModifier(attributeModifier);
        }
      }
    }

    if (nbt.contains("CachedModifiers")) {
      ListTag list = nbt.getListOrEmpty("CachedModifiers");

      for (int i = 0; i < list.size(); ++i) {
        AttributeModifier attributeModifier = loadModifier(list.getCompoundOrEmpty(i));

        if (attributeModifier != null) {
          this.cachedModifiers.put(attributeModifier.id(), attributeModifier);
          this.addTransientModifier(attributeModifier);
        }
      }
    }
    this.update();
  }

  @Override
  public String getIdentifier() {
    return this.identifier;
  }

  public CompoundTag getSyncTag() {
    CompoundTag compoundNBT = new CompoundTag();
    compoundNBT.put(
        "Stacks", this.stackHandler.serializeNBT(this.itemHandler.getWearer().registryAccess()));
    compoundNBT.put(
        "Cosmetics",
        this.cosmeticStackHandler.serializeNBT(this.itemHandler.getWearer().registryAccess()));

    ListTag nbtTagList = new ListTag();

    for (int i = 0; i < this.renderHandler.size(); i++) {
      CompoundTag tag = new CompoundTag();
      tag.putInt("Slot", i);
      tag.putBoolean("Render", this.renderHandler.get(i));
      nbtTagList.add(tag);
    }
    CompoundTag nbt = new CompoundTag();
    nbt.put("Renders", nbtTagList);
    nbt.putInt("Size", this.renderHandler.size());
    compoundNBT.put("Renders", nbt);
    nbtTagList = new ListTag();

    for (int i = 0; i < this.activeStates.size(); i++) {
      CompoundTag tag = new CompoundTag();
      tag.putInt("Slot", i);
      tag.putBoolean("ActiveState", this.activeStates.get(i));
      nbtTagList.add(tag);
    }
    nbt = new CompoundTag();
    nbt.put("ActiveStates", nbtTagList);
    nbt.putInt("Size", this.activeStates.size());
    compoundNBT.put("ActiveStates", nbt);
    compoundNBT.putBoolean("HasCosmetic", this.cosmetic);
    compoundNBT.putBoolean("Visible", this.visible);
    compoundNBT.putBoolean("RenderToggle", this.canToggleRender);
    compoundNBT.putString("DropRule", this.dropRule.toString());
    compoundNBT.putInt("BaseSize", this.baseSize);

    if (!this.modifiers.isEmpty()) {
      ListTag list = new ListTag();

      for (Map.Entry<Identifier, AttributeModifier> modifier : this.modifiers.entrySet()) {
        list.add(saveModifier(modifier.getValue()));
      }
      compoundNBT.put("Modifiers", list);
    }
    return compoundNBT;
  }

  public void applySyncTag(CompoundTag tag) {

    if (tag.contains("BaseSize")) {
      this.baseSize = tag.getIntOr("BaseSize", this.baseSize);
    }

    if (tag.contains("Stacks")) {
      this.stackHandler.deserializeNBT(
          this.itemHandler.getWearer().registryAccess(), tag.getCompoundOrEmpty("Stacks"));
    }

    if (tag.contains("Cosmetics")) {
      this.cosmeticStackHandler.deserializeNBT(
          this.itemHandler.getWearer().registryAccess(), tag.getCompoundOrEmpty("Cosmetics"));
    }

    if (tag.contains("Renders")) {
      CompoundTag compoundNBT = tag.getCompoundOrEmpty("Renders");
      this.renderHandler =
          NonNullList.withSize(
              compoundNBT.getIntOr("Size", this.stackHandler.getSlots()),
              true);
      ListTag tagList = compoundNBT.getListOrEmpty("Renders");

      for (int i = 0; i < tagList.size(); i++) {
        CompoundTag tags = tagList.getCompoundOrEmpty(i);
        int slot = tags.getIntOr("Slot", -1);

        if (slot >= 0 && slot < this.renderHandler.size()) {
          this.renderHandler.set(slot, tags.getBooleanOr("Render", false));
        }
      }
    }

    if (tag.contains("ActiveStates")) {
      CompoundTag compoundNBT = tag.getCompoundOrEmpty("ActiveStates");
      this.activeStates = NonNullList.withSize(
          compoundNBT.getIntOr("Size", this.stackHandler.getSlots()), true);
      this.previousActiveStates = NonNullList.withSize(
          compoundNBT.getIntOr("Size", this.stackHandler.getSlots()), true);
      ListTag tagList = compoundNBT.getListOrEmpty("ActiveStates");

      for (int i = 0; i < tagList.size(); i++) {
        CompoundTag tags = tagList.getCompoundOrEmpty(i);
        int slot = tags.getIntOr("Slot", -1);

        if (slot >= 0 && slot < this.activeStates.size()) {
          this.activeStates.set(slot, tags.getBooleanOr("ActiveState", false));
          this.previousActiveStates.set(slot, tags.getBooleanOr("ActiveState", false));
        }
      }
    }

    if (tag.contains("SizeShift")) {
      int sizeShift = tag.getIntOr("SizeShift", 0);

      if (sizeShift != 0) {
        this.addNeoforgeChange(sizeShift);
      }
    }
    this.cosmetic = tag.getBooleanOr("HasCosmetic", this.cosmetic);
    this.visible = tag.getBooleanOr("Visible", this.visible);
    this.canToggleRender =
        tag.getBooleanOr("RenderToggle", this.canToggleRender);

    if (tag.contains("DropRule")) {
      this.dropRule =
          EnumUtils.getEnum(DropRule.class, tag.getStringOr("DropRule", ""), this.dropRule);
    }
    this.modifiers.clear();
    this.persistentModifiers.clear();
    this.modifiersByOperation.clear();

    if (tag.contains("Modifiers")) {
      ListTag list = tag.getListOrEmpty("Modifiers");

      for (int i = 0; i < list.size(); ++i) {
        AttributeModifier attributeModifier = loadModifier(list.getCompoundOrEmpty(i));

        if (attributeModifier != null) {
          this.addTransientModifier(attributeModifier);
        }
      }
    }
    this.flagUpdate();
    this.update();
  }

  @Override
  public void copyModifiers(ICurioStacksHandler other) {
    this.modifiers.clear();
    this.cachedModifiers.clear();
    this.modifiersByOperation.clear();
    this.persistentModifiers.clear();
    other.getModifiers().forEach((uuid, modifier) -> this.addTransientModifier(modifier));

    for (AttributeModifier cachedModifier : other.getCachedModifiers()) {
      this.cachedModifiers.put(cachedModifier.id(), cachedModifier);
    }

    for (AttributeModifier persistentModifier : other.getPermanentModifiers()) {
      this.addPermanentModifier(persistentModifier);
    }
    this.update();
  }

  public Map<Identifier, AttributeModifier> getModifiers() {
    return this.modifiers;
  }

  @Override
  public Set<AttributeModifier> getPermanentModifiers() {
    return new HashSet<>(this.persistentModifiers.values());
  }

  @Override
  public Set<AttributeModifier> getCachedModifiers() {
    return new HashSet<>(this.cachedModifiers.values());
  }

  public Collection<AttributeModifier> getModifiersByOperation(
      AttributeModifier.Operation operation) {
    return this.modifiersByOperation.get(operation);
  }

  public void addTransientModifier(AttributeModifier modifier) {
    this.modifiers.put(modifier.id(), modifier);
    this.getModifiersByOperation(modifier.operation()).add(modifier);
    this.flagUpdate();
  }

  public void addPermanentModifier(AttributeModifier modifier) {
    this.addTransientModifier(modifier);
    this.persistentModifiers.put(modifier.id(), modifier);
  }

  public void removeModifier(Identifier id) {
    AttributeModifier modifier = this.modifiers.remove(id);

    if (modifier != null) {
      this.persistentModifiers.remove(modifier.id(), modifier);
      Collection<AttributeModifier> modifiers = this.getModifiersByOperation(modifier.operation());
      List<AttributeModifier> ops = new ArrayList<>(modifiers);

      for (AttributeModifier op : ops) {

        if (op.id().equals(id)) {
          modifiers.remove(op);
        }
      }
      this.flagUpdate();
    }
  }

  private void flagUpdate() {
    this.update = true;

    if (this.itemHandler != null) {
      this.itemHandler.getUpdatingInventories().remove(this);
      this.itemHandler.getUpdatingInventories().add(this);
    }
  }

  public void clearModifiers() {
    Set<Identifier> ids = new HashSet<>(this.modifiers.keySet());

    for (Identifier id : ids) {
      this.removeModifier(id);
    }
  }

  public void clearCachedModifiers() {

    for (AttributeModifier cachedModifier : this.cachedModifiers.values()) {
      this.removeModifier(cachedModifier.id());
    }
    this.cachedModifiers.clear();
    this.flagUpdate();

    if (this.itemHandler != null
        && this.itemHandler.getWearer() instanceof LivingEntity livingEntity) {
      this.clearCacheTick = livingEntity.tickCount;
    } else {
      this.clearCacheTick = -1;
    }
  }

  public void update() {

    if (this.update) {

      if (this.itemHandler == null
          || !(this.itemHandler.getWearer() instanceof LivingEntity livingEntity)
          || this.clearCacheTick == livingEntity.tickCount) {
        return;
      }
      this.update = false;
      double baseSize = this.baseSize;

      for (AttributeModifier mod :
          this.getModifiersByOperation(AttributeModifier.Operation.ADD_VALUE)) {
        baseSize += mod.amount();
      }
      double size = baseSize;

      for (AttributeModifier mod :
          this.getModifiersByOperation(AttributeModifier.Operation.ADD_MULTIPLIED_BASE)) {
        size += this.baseSize * mod.amount();
      }

      for (AttributeModifier mod :
          this.getModifiersByOperation(AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)) {
        size *= mod.amount();
      }

      size = Math.max(0, size);

      if (size != this.getSlots()) {
        this.resize((int) size);

        if (this.itemHandler != null && this.itemHandler.getWearer() != null) {
          CuriosEventBus.post(
              new SlotModifiersUpdatedEvent(this.itemHandler.getWearer(), Set.of(this.identifier)));

          if (this.itemHandler.getWearer() instanceof Player player
              && player.containerMenu instanceof ICuriosMenu curiosMenu) {
            curiosMenu.resetSlots();
          }
        }
      }
    }
  }

  private void resize(int newSize) {
    int currentSize = this.getSlots();

    if (currentSize != newSize) {
      int change = newSize - currentSize;

      if (currentSize > newSize) {
        change = change * -1;
        this.loseStacks(this.stackHandler, identifier, change, false);
        this.loseStacks(this.cosmeticStackHandler, identifier, change, true);
        this.stackHandler.shrink(change);
        this.cosmeticStackHandler.shrink(change);
        NonNullList<Boolean> newList = NonNullList.withSize(Math.max(0, newSize), true);

        for (int i = 0; i < newList.size() && i < this.renderHandler.size(); i++) {
          newList.set(i, renderHandler.get(i));
        }
        this.renderHandler = newList;
        newList = NonNullList.withSize(Math.max(0, newSize), true);

        for (int i = 0; i < newList.size() && i < this.activeStates.size(); i++) {
          newList.set(i, this.activeStates.get(i));
        }
        this.activeStates = newList;
        this.previousActiveStates = NonNullList.create();

        for (int i = 0; i < this.activeStates.size(); i++) {
          this.previousActiveStates.add(i, this.activeStates.get(i));
        }
      } else {
        this.stackHandler.grow(change);
        this.cosmeticStackHandler.grow(change);
        NonNullList<Boolean> newList = NonNullList.withSize(Math.max(0, newSize), true);

        for (int i = 0; i < newList.size() && i < this.renderHandler.size(); i++) {
          newList.set(i, renderHandler.get(i));
        }
        this.renderHandler = newList;
        newList = NonNullList.withSize(Math.max(0, newSize), true);

        for (int i = 0; i < newList.size() && i < this.activeStates.size(); i++) {
          newList.set(i, this.activeStates.get(i));
        }
        this.activeStates = newList;
        this.previousActiveStates = NonNullList.create();

        for (int i = 0; i < this.activeStates.size(); i++) {
          this.previousActiveStates.add(i, this.activeStates.get(i));
        }
      }
    }
  }

  private void loseStacks(IDynamicStackHandler stackHandler, String identifier, int amount,
                          boolean cosmetic) {

    if (this.itemHandler == null) {
      return;
    }
    List<ItemStack> drops = new ArrayList<>();

    for (int i = Math.max(0, stackHandler.getSlots() - amount);
         i >= 0 && i < stackHandler.getSlots();
         i++) {
      ItemStack stack = stackHandler.getStackInSlot(i);
      LivingEntity entity = this.itemHandler.getWearer();
      SlotContext slotContext =
          new SlotContext(identifier, entity, i, cosmetic, this.visible);

      if (!stack.isEmpty()) {
        drops.add(stack.copy());
        if (!cosmetic) {
          Identifier id = CuriosApi.getSlotId(slotContext);
          Multimap<Holder<Attribute>, AttributeModifier> map =
              CuriosApi.getAttributeModifiers(slotContext, id, stack);
          Multimap<String, AttributeModifier> slots = HashMultimap.create();
          Set<Holder<Attribute>> toRemove = new HashSet<>();
          AttributeMap attributeMap = entity.getAttributes();

          for (Holder<Attribute> attribute : map.keySet()) {

            if (attribute.value() instanceof SlotAttribute wrapper) {
              slots.putAll(wrapper.getIdentifier(), map.get(attribute));
              toRemove.add(attribute);
            }
          }

          for (Holder<Attribute> attribute : toRemove) {
            map.removeAll(attribute);
          }

          map.forEach(
              (key, value) -> {
                AttributeInstance attInst = attributeMap.getInstance(key);

                if (attInst != null) {
                  attInst.removeModifier(value);
                }
              });
          this.itemHandler.removeSlotModifiers(slots);
          CuriosApi.getCurio(stack)
              .ifPresent(curio -> curio.onUnequip(slotContext, ItemStack.EMPTY));
        }
      }
      stackHandler.setStackInSlot(i, ItemStack.EMPTY);
      stackHandler.setPreviousStackInSlot(i, ItemStack.EMPTY);
    }
    drops.forEach(this.itemHandler::loseInvalidStack);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    CurioStacksHandler that = (CurioStacksHandler) o;
    return identifier.equals(that.identifier);
  }

  @Override
  public int hashCode() {
    return Objects.hash(identifier);
  }
  private static CompoundTag saveModifier(AttributeModifier modifier) {
    CompoundTag tag = new CompoundTag();
    tag.store("Modifier", AttributeModifier.CODEC, modifier);
    return tag;
  }

  private static AttributeModifier loadModifier(CompoundTag tag) {
    return tag.read("Modifier", AttributeModifier.CODEC).orElse(null);
  }

}
