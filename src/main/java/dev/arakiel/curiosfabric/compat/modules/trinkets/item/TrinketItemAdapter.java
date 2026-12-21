package dev.arakiel.curiosfabric.compat.modules.trinkets.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.common.DropRule;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.compat.modules.trinkets.TrinketsCompat;
import dev.arakiel.curiosfabric.compat.modules.trinkets.runtime.TrinketsRuntimeIntegration;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketSlotUtils;
import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.api.callback.TrinketCallback;
import eu.pb4.trinkets.api.component.TrinketsAttributeModifiersComponent;
import eu.pb4.trinkets.api.component.TrinketDataComponents;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Runs Trinkets 4 item callbacks and components inside a Curios slot.
 *
 * <p>Trinkets 4 moved item behavior from item subclasses to {@link TrinketCallback} and data
 * components. This adapter retains the same Curios lifecycle semantics while delegating every
 * decision to those public upstream hooks.</p>
 */
public class TrinketItemAdapter implements ICurioItem {

  private static final Map<Item, Optional<TrinketItemAdapter>> CACHE =
      new ConcurrentHashMap<>();
  private static final TrinketItemAdapter SHARED = new TrinketItemAdapter();

  public TrinketItemAdapter() {
  }

  public static Optional<TrinketItemAdapter> of(Item item) {
    return CACHE.computeIfAbsent(item, key ->
        TrinketsCompat.isTrinketItem(key)
            ? Optional.of(SHARED) : Optional.empty());
  }

  public static boolean isTrinket(Item item) {
    return of(item).isPresent();
  }

  public static void clearCache() {
    CACHE.clear();
  }

  @Override
  public void curioTick(SlotContext context, ItemStack stack) {
    TrinketSlotAccess access = access(context);
    if (access == null || context.entity() == null) {
      return;
    }
    try {
      TrinketCallback.getCallback(stack)
          .tick(stack, access, context.entity());
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets tick callback failed for {}", stack.getItem(), throwable);
    }
  }

  @Override
  public void onEquip(SlotContext context, ItemStack previousStack, ItemStack stack) {
    TrinketLifecycleCallbacks.onEquip(context, previousStack, stack);
  }

  @Override
  public void onStateChange(
      SlotContext context, ItemStack previousStack, ItemStack currentStack) {
    TrinketLifecycleCallbacks.onStateChange(context, previousStack, currentStack);
  }

  @Override
  public void onUnequip(SlotContext context, ItemStack newStack, ItemStack stack) {
    TrinketLifecycleCallbacks.onUnequip(context, stack, newStack);
  }

  @Override
  public boolean canEquip(SlotContext context, ItemStack stack) {
    TrinketSlotAccess access = access(context);
    if (access == null || context.entity() == null) {
      return true;
    }
    try {
      return TrinketSlotUtils.isEquipable(access, stack);
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets equip check failed for {}", stack.getItem(), throwable);
      return false;
    }
  }

  @Override
  public boolean canUnequip(SlotContext context, ItemStack stack) {
    TrinketSlotAccess access = access(context);
    if (access == null || context.entity() == null) {
      return true;
    }
    try {
      return TrinketSlotUtils.mayPickup(access, stack);
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets unequip check failed for {}", stack.getItem(), throwable);
      return false;
    }
  }

  @Override
  public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
    if (context.entity() == null) {
      return false;
    }
    try {
      return TrinketCallback.getCallback(stack)
          .canEquipFromUse(stack, context.entity());
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets use-equip check failed for {}", stack.getItem(), throwable);
      return false;
    }
  }

  @Override
  public ICurio.SoundInfo getEquipSound(SlotContext context, ItemStack stack) {
    try {
      Holder<SoundEvent> sound = TrinketCallback.getCallback(stack)
          .getEquipSound(stack, access(context), context.entity());
      if (sound != null) {
        return new ICurio.SoundInfo(sound.value(), 1.0F, 1.0F);
      }
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets equip sound failed for {}", stack.getItem(), throwable);
    }
    return ICurioItem.super.getEquipSound(context, stack);
  }

  @Override
  public void curioBreak(SlotContext context, ItemStack stack) {
    TrinketSlotAccess access = access(context);
    if (access == null || context.entity() == null) {
      return;
    }
    try {
      TrinketCallback.getCallback(stack)
          .onBreak(stack, access, context.entity());
      TrinketsApi.onTrinketBroken(stack, access, context.entity());
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets break callback failed for {}", stack.getItem(), throwable);
    }
  }

  @Override
  public DropRule getDropRule(
      SlotContext context, DamageSource source, boolean recentlyHit, ItemStack stack) {
    TrinketSlotAccess access = access(context);
    if (access == null || context.entity() == null) {
      return DropRule.DEFAULT;
    }
    try {
      return TrinketDropRules.toCurios(
          TrinketsApi.getDropRule(stack, access, context.entity(), recentlyHit));
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Bridged Trinkets drop callback failed for {}", stack.getItem(), throwable);
      return DropRule.DEFAULT;
    }
  }

  @Override
  public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(
      SlotContext context, Identifier id, ItemStack stack) {
    Multimap<Holder<Attribute>, AttributeModifier> result = LinkedHashMultimap.create();
    TrinketSlotAccess access = access(context);
    boolean client = context.entity() != null && context.entity().level() != null
        && context.entity().level().isClientSide();
    String path = TrinketsCompat.trinketsPathOf(context.identifier(), client);
    TrinketsAttributeModifiersComponent component =
        stack.get(TrinketDataComponents.ATTRIBUTE_MODIFIERS);
    if (component != null) {
      if (access != null) component.forEach(access, result::put);
      else component.modifiers().stream()
          .filter(entry -> entry.slot().isEmpty() || entry.slot().get().equals(path))
          .forEach(entry -> result.put(entry.attribute(), entry.modifier()));
    }
    if (access != null && context.entity() != null) {
      TrinketCallback.getCallback(stack).forEachTrinketModifier(
          stack, access, context.entity(), id, result::put);
    }
    return result;
  }

  @Override
  public boolean hasCurioCapability(ItemStack stack) {
    return true;
  }

  private static TrinketSlotAccess access(SlotContext context) {
    return context == null || context.entity() == null
        ? null
        : TrinketsRuntimeIntegration.slotAccess(
            context.entity(), context.identifier(), context.index(), context.cosmetic());
  }
}
