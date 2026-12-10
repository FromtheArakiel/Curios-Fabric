package dev.arakiel.curiosfabric.api.type.util;

import com.google.common.collect.Multimap;
import java.util.List;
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
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.common.inventory.IItemHandlerModifiable;

@Deprecated(since = "1.20.1", forRemoval = true)
public interface ICuriosHelper {

  Optional<ICurio> getCurio(ItemStack stack);

  Optional<ICuriosItemHandler> getCuriosHandler(LivingEntity livingEntity);

  Set<String> getCurioTags(Item item);

  Optional<IItemHandlerModifiable> getEquippedCurios(LivingEntity livingEntity);

  void setEquippedCurio(@Nonnull LivingEntity livingEntity, String identifier, int index,
                        ItemStack stack);

  Optional<SlotResult> findFirstCurio(@Nonnull LivingEntity livingEntity, Item item);

  Optional<SlotResult> findFirstCurio(@Nonnull LivingEntity livingEntity,
                                      Predicate<ItemStack> filter);

  List<SlotResult> findCurios(@Nonnull LivingEntity livingEntity, Item item);

  List<SlotResult> findCurios(@Nonnull LivingEntity livingEntity, Predicate<ItemStack> filter);

  List<SlotResult> findCurios(@Nonnull LivingEntity livingEntity, String... identifiers);

  Optional<SlotResult> findCurio(@Nonnull LivingEntity livingEntity, String identifier, int index);

  Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                               ItemStack stack);

  void addSlotModifier(Multimap<Attribute, AttributeModifier> map, String identifier, UUID uuid,
                       double amount, Operation operation);

  void addSlotModifier(ItemStack stack, String identifier, String name, UUID uuid, double amount,
                       Operation operation, String slot);

  void addModifier(ItemStack stack, Attribute attribute, String name, UUID uuid, double amount,
                   Operation operation, String slot);

  boolean isStackValid(SlotContext slotContext, ItemStack stack);

  @Nonnull
  @Deprecated(forRemoval = true)
  Optional<ImmutableTriple<String, Integer, ItemStack>> findEquippedCurio(
      Item item, @Nonnull LivingEntity livingEntity);

  @Nonnull
  @Deprecated(forRemoval = true)
  Optional<ImmutableTriple<String, Integer, ItemStack>> findEquippedCurio(
      Predicate<ItemStack> filter, @Nonnull LivingEntity livingEntity);

  void onBrokenCurio(String identifier, int index, LivingEntity entity);

  void onBrokenCurio(SlotContext slotContext);

  void setBrokenCurioConsumer(Consumer<SlotContext> consumer);

  void setBrokenCurioConsumer(TriConsumer<String, Integer, LivingEntity> consumer);

  Multimap<Attribute, AttributeModifier> getAttributeModifiers(String identifier,
                                                               ItemStack stack);
}
