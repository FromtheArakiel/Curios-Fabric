package dev.arakiel.curiosfabric.compat.modules.trinkets.runtime;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.compat.modules.trinkets.TrinketsCompat;
import dev.arakiel.curiosfabric.compat.shared.detection.CompatTargets;
import dev.arakiel.gemini.integration.GeminiIntegration;
import eu.pb4.trinkets.api.SlotGroup;
import eu.pb4.trinkets.api.TrinketAttachment;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketsApi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

/** Strongly typed Trinkets 4 runtime views backed directly by Curios inventory handlers. */
@GeminiIntegration("trinkets")
public final class TrinketsRuntimeIntegration {

  private static volatile boolean active;
  private static final Map<LivingEntity, TrinketAttachment> ATTACHMENTS =
      Collections.synchronizedMap(new WeakHashMap<>());

  public void apply() {
    active = true;
  }

  public static boolean isAvailable() {
    return active || CompatTargets.isTrinketsLoaded();
  }

  public static void clearAttachments() {
    ATTACHMENTS.clear();
  }

  public static TrinketAttachment attachment(LivingEntity entity) {
    ICuriosItemHandler inventory = CuriosApi.getCuriosInventory(entity).orElse(null);
    return attachment(entity, inventory);
  }

  public static TrinketAttachment attachment(
      LivingEntity entity, @Nullable ICuriosItemHandler inventory) {
    if (!isAvailable() || inventory == null) {
      return new BridgedTrinketAttachment(entity, null);
    }
    synchronized (ATTACHMENTS) {
      TrinketAttachment cached = ATTACHMENTS.get(entity);
      if (cached instanceof BridgedTrinketAttachment bridged
          && bridged.matches(inventory)) {
        return bridged;
      }
      BridgedTrinketAttachment rebuilt =
          new BridgedTrinketAttachment(entity, inventory);
      ATTACHMENTS.put(entity, rebuilt);
      return rebuilt;
    }
  }

  @Nullable
  public static TrinketSlotAccess slotAccess(
      LivingEntity entity, String curiosSlot, int index, boolean cosmetic) {
    if (entity == null || !isAvailable()) {
      return null;
    }
    boolean client = entity.level() != null
        ? entity.level().isClientSide() : CuriosFabricConstants.IS_CLIENT;
    String path = TrinketsCompat.trinketsPathOf(curiosSlot, client);
    if (path == null) {
      return null;
    }
    return attachment(entity).getSlotAccess(path, index, cosmetic);
  }

  private static final class BridgedTrinketAttachment implements TrinketAttachment {

    private final LivingEntity entity;
    private final boolean client;
    private final ICuriosItemHandler sourceHandler;
    private final Map<String, ICurioStacksHandler> sourceHandlers;
    private final Map<String, SlotGroup> groups;
    private final Map<String, TrinketInventory> inventories;
    private final Map<String, Map<String, TrinketInventory>> legacyInventory;

    private BridgedTrinketAttachment(
        LivingEntity entity, @Nullable ICuriosItemHandler handler) {
      this.entity = entity;
      this.client = entity.level() != null
          ? entity.level().isClientSide() : CuriosFabricConstants.IS_CLIENT;
      this.sourceHandler = handler;
      this.sourceHandlers = handler == null
          ? Map.of() : new LinkedHashMap<>(handler.getCurios());
      Map<String, SlotGroup> resolvedGroups =
          new LinkedHashMap<>(TrinketsCompat.groupsFor(entity.getType(), this.client));
      Map<String, TrinketInventory> resolvedInventories = new LinkedHashMap<>();
      Map<String, Map<String, TrinketInventory>> legacy = new LinkedHashMap<>();

      if (handler != null) {
        handler.getCurios().forEach((identifier, stacks) -> {
          String path = TrinketsCompat.trinketsPathOf(identifier, this.client);
          if (path == null) {
            return;
          }
          eu.pb4.trinkets.api.SlotType slotType =
              TrinketsCompat.apiSlotTypeForPath(path, this.client);
          if (slotType == null) {
            return;
          }
          BridgedTrinketInventory inventory =
              new BridgedTrinketInventory(this, slotType, stacks);
          resolvedInventories.putIfAbsent(slotType.getId(), inventory);
          int separator = path.indexOf('/');
          if (separator > 0 && separator < path.length() - 1) {
            legacy.computeIfAbsent(
                    path.substring(0, separator), ignored -> new LinkedHashMap<>())
                .put(path.substring(separator + 1), inventory);
          }
        });
      }

      this.groups = Collections.unmodifiableMap(resolvedGroups);
      this.inventories = Collections.unmodifiableMap(resolvedInventories);
      Map<String, Map<String, TrinketInventory>> frozenLegacy = new LinkedHashMap<>();
      legacy.forEach((group, slots) ->
          frozenLegacy.put(group, Collections.unmodifiableMap(slots)));
      this.legacyInventory = Collections.unmodifiableMap(frozenLegacy);
    }

    private boolean matches(ICuriosItemHandler handler) {
      if (this.sourceHandler != handler) {
        return false;
      }
      Map<String, ICurioStacksHandler> current = handler.getCurios();
      if (!current.keySet().equals(this.sourceHandlers.keySet())) {
        return false;
      }
      for (Map.Entry<String, ICurioStacksHandler> entry : current.entrySet()) {
        if (this.sourceHandlers.get(entry.getKey()) != entry.getValue()) {
          return false;
        }
      }
      return true;
    }

    @Override
    public LivingEntity getEntity() {
      return this.entity;
    }

    @Override
    public Map<String, SlotGroup> getGroups() {
      return this.groups;
    }

    @Override
    public Map<String, Map<String, TrinketInventory>> getInventory() {
      return this.legacyInventory;
    }

    @Override
    public Map<String, TrinketInventory> getInventories() {
      return this.inventories;
    }

    @Override
    public TrinketInventory getInventory(String slotTypeId) {
      return this.inventories.get(slotTypeId);
    }

    @Override
    public TrinketSlotAccess getSlotAccess(
        String slotTypeId, int index, boolean cosmetic) {
      TrinketInventory inventory = getInventory(slotTypeId);
      if (inventory == null) {
        return null;
      }
      return cosmetic
          ? inventory.getCosmeticSlotAccess(index)
          : inventory.getSlotAccess(index);
    }

    @Override
    public boolean isEquipped(Predicate<ItemStack> filter, boolean includeInactive) {
      for (TrinketInventory inventory : this.inventories.values()) {
        for (int index = 0; index < inventory.getContainerSize(); index++) {
          ItemStack stack = inventory.getItem(index);
          if (stack.isEmpty() || !filter.test(stack)) {
            continue;
          }
          TrinketSlotAccess access = inventory.getSlotAccess(index);
          if (access != null
              && (!includeInactive
                  || TrinketsApi.canApplyEffects(stack, access, this.entity))) {
            return true;
          }
        }
      }
      return false;
    }

    @Override
    public List<TrinketSlotAccess> equipped(
        Predicate<ItemStack> filter, boolean includeInactive) {
      List<TrinketSlotAccess> result = new ArrayList<>();
      forEach((access, stack) -> {
        if (!stack.isEmpty() && filter.test(stack)
            && (!includeInactive
                || TrinketsApi.canApplyEffects(stack, access, this.entity))) {
          result.add(access);
        }
      });
      return result;
    }

    @Override
    public Optional<TrinketSlotAccess> findFirst(
        Predicate<ItemStack> filter, boolean includeInactive) {
      for (TrinketInventory inventory : this.inventories.values()) {
        for (int index = 0; index < inventory.getContainerSize(); index++) {
          ItemStack stack = inventory.getItem(index);
          if (stack.isEmpty() || !filter.test(stack)) {
            continue;
          }
          TrinketSlotAccess access = inventory.getSlotAccess(index);
          if (access != null
              && (!includeInactive
                  || TrinketsApi.canApplyEffects(stack, access, this.entity))) {
            return Optional.of(access);
          }
        }
      }
      return Optional.empty();
    }

    @Override
    public void forEach(BiConsumer<TrinketSlotAccess, ItemStack> consumer) {
      for (TrinketInventory inventory : this.inventories.values()) {
        for (int index = 0; index < inventory.getContainerSize(); index++) {
          TrinketSlotAccess access = inventory.getSlotAccess(index);
          if (access != null) {
            consumer.accept(access, inventory.getItem(index));
          }
        }
      }
    }

    @Override
    public void forEachWhileTrue(
        BiPredicate<TrinketSlotAccess, ItemStack> consumer) {
      for (TrinketInventory inventory : this.inventories.values()) {
        for (int index = 0; index < inventory.getContainerSize(); index++) {
          TrinketSlotAccess access = inventory.getSlotAccess(index);
          if (access == null || !consumer.test(access, inventory.getItem(index))) {
            return;
          }
        }
      }
    }

    @Override
    public void forEach(Consumer<TrinketSlotAccess> consumer) {
      forEach((access, ignored) -> consumer.accept(access));
    }

    @Override
    public void forEachWhileTrue(Predicate<TrinketSlotAccess> consumer) {
      forEachWhileTrue((access, ignored) -> consumer.test(access));
    }

    @Override
    public boolean canApplyEffects(ItemStack stack, TrinketSlotAccess access) {
      return TrinketsApi.canApplyEffects(stack, access, this.entity);
    }

    @Override
    public void forEachVisible(BiConsumer<TrinketSlotAccess, ItemStack> consumer) {
      forEach((access, stack) -> {
        if (access.isVisible()) {
          consumer.accept(access, stack);
        }
      });
    }

    @Override
    public void forEachDroppable(
        BiConsumer<TrinketSlotAccess, ItemStack> consumer, boolean includeKept) {
      forEach((access, stack) -> {
        if (stack.isEmpty()) {
          return;
        }
        if (!includeKept && TrinketsApi.getDropRule(
            stack, access, this.entity, false)
            == eu.pb4.trinkets.api.TrinketDropRule.KEEP) {
          return;
        }
        consumer.accept(access, stack);
      });
    }

    @Override
    public void forEachDroppable(BiConsumer<TrinketSlotAccess, ItemStack> consumer) {
      forEachDroppable(consumer, false);
    }

    @Override
    public List<Tuple<TrinketSlotAccess, ItemStack>> getEquipped(
        Predicate<ItemStack> filter, boolean includeInactive) {
      List<Tuple<TrinketSlotAccess, ItemStack>> result = new ArrayList<>();
      forEach((access, stack) -> {
        if (!stack.isEmpty() && filter.test(stack)
            && (!includeInactive
                || TrinketsApi.canApplyEffects(stack, access, this.entity))) {
          result.add(new Tuple<>(access, stack));
        }
      });
      return result;
    }
  }

  private static final class BridgedTrinketInventory implements TrinketInventory {

    private final BridgedTrinketAttachment attachment;
    private final eu.pb4.trinkets.api.SlotType slotType;
    private final ICurioStacksHandler handler;
    private final IDynamicStackHandler stacks;
    private final IDynamicStackHandler cosmetics;

    private BridgedTrinketInventory(
        BridgedTrinketAttachment attachment,
        eu.pb4.trinkets.api.SlotType slotType,
        ICurioStacksHandler handler) {
      this.attachment = attachment;
      this.slotType = slotType;
      this.handler = handler;
      this.stacks = handler.getStacks();
      this.cosmetics = handler.getCosmeticStacks();
    }

    @Override
    public eu.pb4.trinkets.api.SlotType slotType() {
      return this.slotType;
    }

    @Override
    public TrinketSlotAccess getSlotAccess(int index) {
      return isValidSlot(index)
          ? new TrinketSlotAccess(this, index, false) : null;
    }

    @Override
    public TrinketSlotAccess getOrCreateSlotAccess(int index) {
      return new TrinketSlotAccess(this, index, false);
    }

    @Override
    public TrinketSlotAccess getCosmeticSlotAccess(int index) {
      return hasCosmeticItems() && isValidSlot(index)
          ? new TrinketSlotAccess(this, index, true) : null;
    }

    @Override
    public TrinketSlotAccess getOrCreateCosmeticSlotAccess(int index) {
      return new TrinketSlotAccess(this, index, true);
    }

    @Override
    public ItemStack getCosmeticItem(int index) {
      return isValidCosmeticSlot(index)
          ? this.cosmetics.getStackInSlot(index) : ItemStack.EMPTY;
    }

    @Override
    public boolean setCosmeticItem(int index, ItemStack stack) {
      if (!this.handler.hasCosmetic() || index < 0 || index >= this.cosmetics.getSlots()) {
        return false;
      }
      this.cosmetics.setStackInSlot(index, stack.copy());
      return true;
    }

    @Override
    public boolean hasCosmeticItems() {
      return this.handler.hasCosmetic() && this.cosmetics.getSlots() > 0;
    }

    @Override
    public boolean isValidSlot(int index) {
      return index >= 0 && index < this.stacks.getSlots();
    }

    private boolean isValidCosmeticSlot(int index) {
      return this.handler.hasCosmetic()
          && index >= 0 && index < this.cosmetics.getSlots();
    }

    @Override
    public TrinketAttachment getAttachment() {
      return this.attachment;
    }

    @Override
    public boolean isVisible(int index) {
      return this.handler.isVisible()
          && index >= 0
          && index < this.handler.getRenders().size()
          && this.handler.getRenders().get(index);
    }

    @Override
    public void updateSlotCount() {
    }

    @Override
    public void addSlotCountModifier(AttributeModifier modifier) {
      this.handler.addTransientModifier(modifier);
    }

    @Override
    public void removeSlotCountModifier(Identifier id) {
      this.handler.removeModifier(id);
    }

    @Override
    public AttributeModifier getSlotCountModifier(Identifier id) {
      return this.handler.getModifiers().get(id);
    }

    @Override
    public void copyFrom(TrinketInventory other) {
      int count = Math.min(getContainerSize(), other.getContainerSize());
      for (int index = 0; index < count; index++) {
        setItem(index, other.getItem(index).copy());
      }
    }

    @Override
    public int getContainerSize() {
      return this.stacks.getSlots();
    }

    @Override
    public boolean isEmpty() {
      for (int index = 0; index < this.stacks.getSlots(); index++) {
        if (!this.stacks.getStackInSlot(index).isEmpty()) {
          return false;
        }
      }
      return true;
    }

    @Override
    public ItemStack getItem(int index) {
      return isValidSlot(index)
          ? this.stacks.getStackInSlot(index) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int index, int amount) {
      return isValidSlot(index)
          ? this.stacks.extractItem(index, amount, false) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
      if (!isValidSlot(index)) {
        return ItemStack.EMPTY;
      }
      ItemStack stack = this.stacks.getStackInSlot(index);
      return stack.isEmpty()
          ? ItemStack.EMPTY
          : this.stacks.extractItem(index, stack.getCount(), false);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
      if (isValidSlot(index)) {
        this.stacks.setStackInSlot(index, stack.copy());
      }
    }

    @Override
    public int getMaxStackSize() {
      return Math.max(1, this.slotType.maxStackSize());
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
      return player == this.attachment.getEntity();
    }

    @Override
    public void clearContent() {
      for (int index = 0; index < this.stacks.getSlots(); index++) {
        this.stacks.setStackInSlot(index, ItemStack.EMPTY);
      }
      if (this.handler.hasCosmetic()) {
        for (int index = 0; index < this.cosmetics.getSlots(); index++) {
          this.cosmetics.setStackInSlot(index, ItemStack.EMPTY);
        }
      }
    }
  }
}
