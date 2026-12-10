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
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.EnumUtils;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.event.CurioChangeEvent;
import dev.arakiel.curiosfabric.common.event.CuriosEventBus;
import dev.arakiel.curiosfabric.api.event.SlotModifiersUpdatedEvent;
import dev.arakiel.curiosfabric.api.type.ICuriosMenu;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.common.CuriosFabricRegistry;

public class CurioStacksHandler implements ICurioStacksHandler {

  private static final UUID LEGACY_UUID =
      UUID.fromString("0b0eabbd-4220-4e9f-bafb-34100da2bd7e");
  private final ICuriosItemHandler itemHandler;
  private final String identifier;
  private final Map<UUID, AttributeModifier> modifiers = new HashMap<>();
  private final Set<AttributeModifier> persistentModifiers = new HashSet<>();
  private final Set<AttributeModifier> cachedModifiers = new HashSet<>();
  private final Multimap<Operation, AttributeModifier> modifiersByOperation =
      HashMultimap.create();
  private int baseSize;
  private final IDynamicStackHandler stackHandler;
  private final IDynamicStackHandler cosmeticStackHandler;
  private boolean visible;
  private boolean cosmetic;
  private boolean canToggleRender;
  private ICurio.DropRule dropRule;
  private boolean update;
  private NonNullList<Boolean> renderHandler;

  public CurioStacksHandler(ICuriosItemHandler itemHandler, String identifier) {
    this(itemHandler, identifier, 1, true, false, true, ICurio.DropRule.DEFAULT);
  }

  public CurioStacksHandler(ICuriosItemHandler itemHandler, String identifier, int size,
                            boolean visible, boolean cosmetic, boolean canToggleRender,
                            ICurio.DropRule dropRule) {
    this.baseSize = size;
    this.visible = visible;
    this.cosmetic = cosmetic;
    this.itemHandler = itemHandler;
    this.identifier = identifier;
    this.canToggleRender = canToggleRender;
    this.dropRule = dropRule;
    this.renderHandler = NonNullList.withSize(size, true);
    this.stackHandler = new DynamicStackHandler(size,
        index -> new SlotContext(identifier, itemHandler.getWearer(), index, false,
            this.getRenders().get(index)));
    this.cosmeticStackHandler = new DynamicStackHandler(size,
        index -> new SlotContext(identifier, itemHandler.getWearer(), index, true,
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
  public boolean canToggleRendering() {
    return this.canToggleRender;
  }

  @Override
  public ICurio.DropRule getDropRule() {
    return this.dropRule;
  }

  @Override
  public int getSlots() {
    this.update();
    return this.stackHandler.getSlots();
  }

  @Override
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

  @Override
  public void grow(int amount) {
    if (amount > 0) {
      this.addLegacyChange(amount);
    }
  }

  @Override
  public void shrink(int amount) {
    if (amount > 0) {
      this.addLegacyChange(-Math.min(this.getSlots(), amount));
    }
  }

  private void addLegacyChange(int change) {
    AttributeModifier old = this.modifiers.get(LEGACY_UUID);
    int amount = (old == null ? 0 : (int) old.getAmount()) + change;
    AttributeModifier modifier =
        new AttributeModifier(LEGACY_UUID, "legacy", amount, Operation.ADDITION);
    this.modifiers.put(modifier.getId(), modifier);
    this.getModifiersByOperation(modifier.getOperation()).remove(modifier);
    this.getModifiersByOperation(modifier.getOperation()).add(modifier);
    this.persistentModifiers.remove(modifier);
    this.persistentModifiers.add(modifier);
    this.flagUpdate();
  }

  @Override
  public CompoundTag serializeNBT() {
    CompoundTag tag = new CompoundTag();
    tag.putInt("SavedBaseSize", this.baseSize);
    tag.put("Stacks", this.stackHandler.serializeNBT());
    tag.put("Cosmetics", this.cosmeticStackHandler.serializeNBT());
    tag.put("Renders", this.saveRenders());
    tag.putBoolean("HasCosmetic", this.cosmetic);
    tag.putBoolean("Visible", this.visible);
    tag.putBoolean("RenderToggle", this.canToggleRender);
    tag.putString("DropRule", this.dropRule.toString());
    if (!this.persistentModifiers.isEmpty()) {
      ListTag list = new ListTag();
      this.persistentModifiers.forEach(modifier -> list.add(modifier.save()));
      tag.put("PersistentModifiers", list);
    }
    if (!this.modifiers.isEmpty()) {
      ListTag list = new ListTag();
      this.modifiers.forEach((uuid, modifier) -> {
        if (!this.persistentModifiers.contains(modifier)) {
          list.add(modifier.save());
        }
      });
      tag.put("CachedModifiers", list);
    }
    return tag;
  }

  @Override
  public void deserializeNBT(CompoundTag tag) {
    if (tag.contains("SavedBaseSize")) {
      this.baseSize = tag.getInt("SavedBaseSize");
    }
    if (tag.contains("Stacks")) {
      this.stackHandler.deserializeNBT(tag.getCompound("Stacks"));
    }
    if (tag.contains("Cosmetics")) {
      this.cosmeticStackHandler.deserializeNBT(tag.getCompound("Cosmetics"));
    }
    if (tag.contains("Renders")) {
      this.loadRenders(tag.getCompound("Renders"));
    }
    if (tag.contains("SizeShift")) {
      int shift = tag.getInt("SizeShift");
      if (shift != 0) {
        this.addLegacyChange(shift);
      }
    }
    this.cosmetic = tag.contains("HasCosmetic") ? tag.getBoolean("HasCosmetic") : this.cosmetic;
    this.visible = tag.contains("Visible") ? tag.getBoolean("Visible") : this.visible;
    this.canToggleRender = tag.contains("RenderToggle")
        ? tag.getBoolean("RenderToggle") : this.canToggleRender;
    if (tag.contains("DropRule")) {
      this.dropRule = EnumUtils.getEnum(ICurio.DropRule.class, tag.getString("DropRule"),
          this.dropRule);
    }
    if (tag.contains("PersistentModifiers", Tag.TAG_LIST)) {
      ListTag list = tag.getList("PersistentModifiers", Tag.TAG_COMPOUND);
      for (int index = 0; index < list.size(); index++) {
        AttributeModifier modifier = AttributeModifier.load(list.getCompound(index));
        if (modifier != null) {
          this.addPermanentModifier(modifier);
        }
      }
    }
    if (tag.contains("CachedModifiers", Tag.TAG_LIST)) {
      ListTag list = tag.getList("CachedModifiers", Tag.TAG_COMPOUND);
      for (int index = 0; index < list.size(); index++) {
        AttributeModifier modifier = AttributeModifier.load(list.getCompound(index));
        if (modifier != null) {
          this.cachedModifiers.add(modifier);
          this.addTransientModifier(modifier);
        }
      }
    }
    this.update();
  }

  private CompoundTag saveRenders() {
    ListTag list = new ListTag();
    for (int index = 0; index < this.renderHandler.size(); index++) {
      CompoundTag entry = new CompoundTag();
      entry.putInt("Slot", index);
      entry.putBoolean("Render", this.renderHandler.get(index));
      list.add(entry);
    }
    CompoundTag result = new CompoundTag();
    result.put("Renders", list);
    result.putInt("Size", this.renderHandler.size());
    return result;
  }

  private void loadRenders(CompoundTag tag) {
    this.renderHandler = NonNullList.withSize(
        tag.contains("Size", Tag.TAG_INT) ? tag.getInt("Size") : this.stackHandler.getSlots(),
        true);
    ListTag list = tag.getList("Renders", Tag.TAG_COMPOUND);
    for (int index = 0; index < list.size(); index++) {
      CompoundTag entry = list.getCompound(index);
      int slot = entry.getInt("Slot");
      if (slot >= 0 && slot < this.renderHandler.size()) {
        this.renderHandler.set(slot, entry.getBoolean("Render"));
      }
    }
  }

  @Override
  public String getIdentifier() {
    return this.identifier;
  }

  @Override
  public CompoundTag getSyncTag() {
    CompoundTag tag = new CompoundTag();
    tag.put("Stacks", this.stackHandler.serializeNBT());
    tag.put("Cosmetics", this.cosmeticStackHandler.serializeNBT());
    tag.put("Renders", this.saveRenders());
    tag.putBoolean("HasCosmetic", this.cosmetic);
    tag.putBoolean("Visible", this.visible);
    tag.putBoolean("RenderToggle", this.canToggleRender);
    tag.putString("DropRule", this.dropRule.toString());
    tag.putInt("BaseSize", this.baseSize);
    if (!this.modifiers.isEmpty()) {
      ListTag list = new ListTag();
      this.modifiers.values().forEach(modifier -> list.add(modifier.save()));
      tag.put("Modifiers", list);
    }
    return tag;
  }

  @Override
  public void applySyncTag(CompoundTag tag) {
    if (tag.contains("BaseSize")) {
      this.baseSize = tag.getInt("BaseSize");
    }
    if (tag.contains("Stacks")) {
      this.stackHandler.deserializeNBT(tag.getCompound("Stacks"));
    }
    if (tag.contains("Cosmetics")) {
      this.cosmeticStackHandler.deserializeNBT(tag.getCompound("Cosmetics"));
    }
    if (tag.contains("Renders")) {
      this.loadRenders(tag.getCompound("Renders"));
    }
    this.cosmetic = tag.contains("HasCosmetic") ? tag.getBoolean("HasCosmetic") : this.cosmetic;
    this.visible = tag.contains("Visible") ? tag.getBoolean("Visible") : this.visible;
    this.canToggleRender = tag.contains("RenderToggle")
        ? tag.getBoolean("RenderToggle") : this.canToggleRender;
    if (tag.contains("DropRule")) {
      this.dropRule = EnumUtils.getEnum(ICurio.DropRule.class, tag.getString("DropRule"),
          this.dropRule);
    }
    this.modifiers.clear();
    this.persistentModifiers.clear();
    this.modifiersByOperation.clear();
    if (tag.contains("Modifiers", Tag.TAG_LIST)) {
      ListTag list = tag.getList("Modifiers", Tag.TAG_COMPOUND);
      for (int index = 0; index < list.size(); index++) {
        AttributeModifier modifier = AttributeModifier.load(list.getCompound(index));
        if (modifier != null) {
          this.addTransientModifier(modifier);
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
    this.cachedModifiers.addAll(other.getCachedModifiers());
    this.persistentModifiers.addAll(other.getPermanentModifiers());
    this.update();
  }

  @Override
  public Map<UUID, AttributeModifier> getModifiers() {
    return this.modifiers;
  }

  @Override
  public Set<AttributeModifier> getPermanentModifiers() {
    return this.persistentModifiers;
  }

  @Override
  public Set<AttributeModifier> getCachedModifiers() {
    return this.cachedModifiers;
  }

  @Override
  public Collection<AttributeModifier> getModifiersByOperation(Operation operation) {
    return this.modifiersByOperation.get(operation);
  }

  @Override
  public void addTransientModifier(AttributeModifier modifier) {
    this.modifiers.put(modifier.getId(), modifier);
    this.getModifiersByOperation(modifier.getOperation()).add(modifier);
    this.flagUpdate();
  }

  @Override
  public void addPermanentModifier(AttributeModifier modifier) {
    this.addTransientModifier(modifier);
    this.persistentModifiers.add(modifier);
  }

  @Override
  public void removeModifier(UUID uuid) {
    AttributeModifier modifier = this.modifiers.remove(uuid);
    if (modifier != null) {
      this.persistentModifiers.remove(modifier);
      this.getModifiersByOperation(modifier.getOperation()).remove(modifier);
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

  @Override
  public void clearModifiers() {
    for (UUID uuid : new HashSet<>(this.modifiers.keySet())) {
      this.removeModifier(uuid);
    }
  }

  @Override
  public void clearCachedModifiers() {
    for (AttributeModifier modifier : this.cachedModifiers) {
      this.removeModifier(modifier.getId());
    }
    this.cachedModifiers.clear();
    this.flagUpdate();
  }

  @Override
  public void update() {
    if (!this.update) {
      return;
    }
    this.update = false;
    double base = this.baseSize;
    for (AttributeModifier modifier : this.getModifiersByOperation(Operation.ADDITION)) {
      base += modifier.getAmount();
    }
    double size = base;
    for (AttributeModifier modifier : this.getModifiersByOperation(Operation.MULTIPLY_BASE)) {
      size += this.baseSize * modifier.getAmount();
    }
    for (AttributeModifier modifier : this.getModifiersByOperation(Operation.MULTIPLY_TOTAL)) {
      size *= modifier.getAmount();
    }
    size = Math.max(0.0D, size);
    if ((int) size != this.getSlots()) {
      this.resize((int) size);
      if (this.itemHandler != null && this.itemHandler.getWearer() != null) {
        CuriosEventBus.post(new SlotModifiersUpdatedEvent(this.itemHandler.getWearer(),
            Set.of(this.identifier)));
        if (this.itemHandler.getWearer() instanceof Player player
            && player.containerMenu instanceof ICuriosMenu menu) {
          menu.resetSlots();
        }
      }
    }
  }

  private void resize(int newSize) {
    int current = this.getSlots();
    if (newSize < current) {
      int amount = current - newSize;
      this.loseStacks(this.stackHandler, amount);
      this.stackHandler.shrink(amount);
      this.cosmeticStackHandler.shrink(amount);
    } else if (newSize > current) {
      int amount = newSize - current;
      this.stackHandler.grow(amount);
      this.cosmeticStackHandler.grow(amount);
    } else {
      return;
    }
    NonNullList<Boolean> resized = NonNullList.withSize(newSize, true);
    for (int index = 0; index < resized.size() && index < this.renderHandler.size(); index++) {
      resized.set(index, this.renderHandler.get(index));
    }
    this.renderHandler = resized;
  }

  private void loseStacks(IDynamicStackHandler stacks, int amount) {
    if (this.itemHandler == null) {
      return;
    }
    List<ItemStack> drops = new ArrayList<>();
    for (int index = Math.max(0, stacks.getSlots() - amount);
         index < stacks.getSlots(); index++) {
      ItemStack stack = stacks.getStackInSlot(index);
      drops.add(stack.copy());
      LivingEntity entity = this.itemHandler.getWearer();
      SlotContext context = new SlotContext(this.identifier, entity, index, false, this.visible);
      if (!stack.isEmpty()) {
        UUID uuid = CuriosApi.getSlotUuid(context);
        Multimap<Attribute, AttributeModifier> modifiers =
            CuriosApi.getAttributeModifiers(context, uuid, stack);
        Multimap<String, AttributeModifier> slotModifiers = HashMultimap.create();
        Set<Attribute> slotAttributes = new HashSet<>();
        for (Attribute attribute : modifiers.keySet()) {
          if (attribute instanceof SlotAttribute slotAttribute) {
            slotModifiers.putAll(slotAttribute.getIdentifier(), modifiers.get(attribute));
            slotAttributes.add(attribute);
          }
        }
        for (Attribute attribute : slotAttributes) {
          modifiers.removeAll(attribute);
        }
        AttributeMap attributeMap = entity.getAttributes();
        modifiers.forEach((attribute, modifier) -> {
          AttributeInstance instance = attributeMap.getInstance(attribute);
          if (instance != null) {
            instance.removeModifier(modifier);
          }
        });
        this.itemHandler.removeSlotModifiers(slotModifiers);
        CuriosApi.getCurio(stack).ifPresent(curio -> curio.onUnequip(context, ItemStack.EMPTY));
      }
      stacks.setStackInSlot(index, ItemStack.EMPTY);
    }
    drops.forEach(this.itemHandler::loseInvalidStack);
  }

  @Override
  public boolean equals(Object other) {
    return this == other || other != null && this.getClass() == other.getClass()
        && this.identifier.equals(((CurioStacksHandler) other).identifier);
  }

  @Override
  public int hashCode() {
    return Objects.hash(this.identifier);
  }
}
