package dev.arakiel.curiosfabric.common;

import com.google.common.collect.Multimap;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.apache.logging.log4j.util.TriConsumer;
import org.jetbrains.annotations.NotNull;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.api.type.util.ICuriosHelper;
import dev.arakiel.curiosfabric.common.inventory.IItemHandlerModifiable;
import dev.arakiel.curiosfabric.common.runtime.CuriosAttributeService;
import dev.arakiel.curiosfabric.common.runtime.CuriosInventoryService;
import dev.arakiel.curiosfabric.common.runtime.CuriosItemService;
import dev.arakiel.curiosfabric.common.runtime.CuriosQueryService;

public class CuriosHelper implements ICuriosHelper {

  @Override
  public Optional<ICurio> getCurio(ItemStack stack) {
    return CuriosItemService.resolve(stack);
  }

  @Override
  public Optional<ICuriosItemHandler> getCuriosHandler(
      @Nonnull final LivingEntity livingEntity) {
    return CuriosInventoryService.get(livingEntity);
  }

  @Override
  public Set<String> getCurioTags(Item item) {
    return CuriosQueryService.getItemStackSlots(
        item.getDefaultInstance(), CuriosFabricConstants.IS_CLIENT).keySet();
  }

  @Override
  public Optional<IItemHandlerModifiable> getEquippedCurios(LivingEntity livingEntity) {
    return CuriosInventoryService.get(livingEntity)
        .map(ICuriosItemHandler::getEquippedCurios);
  }

  @Override
  public void setEquippedCurio(@NotNull LivingEntity livingEntity, String identifier, int index,
                               ItemStack stack) {
    CuriosInventoryService.get(livingEntity)
        .ifPresent(inv -> inv.setEquippedCurio(identifier, index, stack));
  }

  @Override
  public Optional<SlotResult> findFirstCurio(@Nonnull LivingEntity livingEntity, Item item) {
    return findFirstCurio(livingEntity, stack -> stack.getItem() == item);
  }

  @Override
  public Optional<SlotResult> findFirstCurio(@Nonnull LivingEntity livingEntity,
                                             Predicate<ItemStack> filter) {
    return CuriosInventoryService.get(livingEntity).map(inv -> inv.findFirstCurio(filter))
        .orElse(Optional.empty());
  }

  @Override
  public List<SlotResult> findCurios(@Nonnull LivingEntity livingEntity, Item item) {
    return findCurios(livingEntity, (stack) -> stack.getItem() == item);
  }

  @Override
  public List<SlotResult> findCurios(@Nonnull LivingEntity livingEntity,
                                     Predicate<ItemStack> filter) {
    return CuriosInventoryService.get(livingEntity).map(inv -> inv.findCurios(filter))
        .orElse(Collections.emptyList());
  }

  @Override
  public List<SlotResult> findCurios(@NotNull LivingEntity livingEntity, String... identifiers) {
    return CuriosInventoryService.get(livingEntity).map(inv -> inv.findCurios(identifiers))
        .orElse(Collections.emptyList());
  }

  @Override
  public Optional<SlotResult> findCurio(@Nonnull LivingEntity livingEntity,
                                        String identifier, int index) {
    return CuriosInventoryService.get(livingEntity).map(inv -> inv.findCurio(identifier, index))
        .orElse(Optional.empty());
  }

  @Nonnull
  @Override
  public Optional<ImmutableTriple<String, Integer, ItemStack>> findEquippedCurio(Item item,
                                                                                 @Nonnull
                                                                                 final LivingEntity livingEntity) {
    return findEquippedCurio((stack) -> stack.getItem() == item, livingEntity);
  }

  @Nonnull
  @Override
  public Optional<ImmutableTriple<String, Integer, ItemStack>> findEquippedCurio(
      Predicate<ItemStack> filter, @Nonnull final LivingEntity livingEntity) {

    ImmutableTriple<String, Integer, ItemStack> result = getCuriosHandler(livingEntity)
        .map(handler -> {
          Map<String, ICurioStacksHandler> curios = handler.getCurios();

          for (String id : curios.keySet()) {
            ICurioStacksHandler stacksHandler = curios.get(id);
            IDynamicStackHandler stackHandler = stacksHandler.getStacks();
            for (int i = 0; i < stackHandler.getSlots(); i++) {

              ItemStack stack = stackHandler.getStackInSlot(i);

              if (!stack.isEmpty() && filter.test(stack)) {
                return new ImmutableTriple<>(id, i, stack);
              }
            }
          }
          return new ImmutableTriple<>("", 0, ItemStack.EMPTY);
        }).orElse(new ImmutableTriple<>("", 0, ItemStack.EMPTY));

    return result.getLeft().isEmpty() ? Optional.empty() : Optional.of(result);
  }

  @Override
  public Multimap<Attribute, AttributeModifier> getAttributeModifiers(String identifier,
                                                                       ItemStack stack) {
    return this.getAttributeModifiers(new SlotContext(identifier, null, 0, false, true),
        UUID.randomUUID(), stack);
  }

  @Override
  public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext,
                                                                       UUID uuid,
                                                                       ItemStack stack) {
    return CuriosAttributeService.getModifiers(slotContext, uuid, stack);
  }

  @Override
  public void addSlotModifier(Multimap<Attribute, AttributeModifier> map, String identifier,
                              UUID uuid, double amount, Operation operation) {
    CuriosAttributeService.addSlotModifier(map, identifier, uuid, amount, operation);
  }

  @Override
  public void addSlotModifier(ItemStack stack, String identifier, String name, UUID uuid,
                              double amount, Operation operation, String slot) {
    this.addModifier(stack, SlotAttribute.getOrCreate(identifier), name, uuid, amount, operation,
        slot);
  }

  @Override
  public void addModifier(ItemStack stack, Attribute attribute, String name, UUID uuid,
                          double amount, Operation operation, String slot) {
    CuriosAttributeService.addModifier(stack, attribute, name, uuid, amount, operation, slot);
  }

  @Override
  public boolean isStackValid(SlotContext slotContext, ItemStack stack) {
    return CuriosQueryService.isStackValid(slotContext, stack);
  }

  @Override
  public void onBrokenCurio(SlotContext slotContext) {
    CuriosInventoryService.broadcastBreak(slotContext);
  }

  @Override
  public void setBrokenCurioConsumer(Consumer<SlotContext> consumer) {
  }

  @Override
  public void onBrokenCurio(String id, int index, LivingEntity damager) {
    CuriosInventoryService.broadcastBreak(
        new SlotContext(id, damager, index, false, true));
  }

  @Override
  public void setBrokenCurioConsumer(TriConsumer<String, Integer, LivingEntity> consumer) {
  }

  @Deprecated(forRemoval = true)
  public static class SlotAttributeWrapper extends SlotAttribute {

    public final String identifier;

    public SlotAttributeWrapper(String identifier) {
      super(identifier);
      this.identifier = identifier;
    }
  }
}
