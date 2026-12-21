package dev.arakiel.curiosfabric.server.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.commands.arguments.selector.options.EntitySelectorOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;

public class CuriosSelectorOptions {

  public static void register() {
    EntitySelectorOptions.register("curios", CuriosSelectorOptions::curioArgument,
        entitySelectorParser -> true,
        Component.translatable("argument.entity.options.curios.description"));
  }

  private static void curioArgument(EntitySelectorParser parser) throws CommandSyntaxException {
    StringReader reader = parser.getReader();
    boolean invert = parser.shouldInvertValue();
    CompoundTag compoundtag = TagParser.parseCompoundAsArgument(reader);
    ListTag listTag = compoundtag.getListOrEmpty("slot");
    Set<String> slots = new HashSet<>();

    for (int i = 0; i < listTag.size(); i++) {
      slots.add(listTag.getStringOr(i, ""));
    }
    listTag = compoundtag.getListOrEmpty("index");
    int min = 0;
    int max = -1;

    if (listTag.size() == 2) {
      min = Math.max(0, listTag.getIntOr(0, 0));
      max = Math.max(min + 1, listTag.getIntOr(1, 0));
    }
    CompoundTag stack =
        compoundtag.contains("item") ? compoundtag.getCompoundOrEmpty("item") : new CompoundTag();
    boolean exclusive = compoundtag.getBooleanOr("exclusive", false);
    int finalMin = min;
    int finalMax = max;
    parser.addPredicate(
        entity -> matches(entity, slots, finalMin, finalMax, stack, invert, exclusive));
  }

  private static boolean matches(Entity entity, Set<String> slots, int min, int max,
                                 CompoundTag inputStack, boolean invert, boolean exclusive) {
    if (entity instanceof LivingEntity livingEntity) {
      ItemStack stack = inputStack.isEmpty()
          ? ItemStack.EMPTY
          : ItemStack.CODEC.parse(NbtOps.INSTANCE, inputStack).result().orElse(ItemStack.EMPTY);

      if (!stack.isEmpty()) {
        stack.setCount(Math.max(1, stack.getCount()));
      }
      return CuriosApi.getCuriosInventory(livingEntity).map(handler -> {
        Map<String, ICurioStacksHandler> curios = handler.getCurios();

        if (!stack.isEmpty()) {

          if (exclusive) {
            return hasOnlyItem(curios, slots, min, max, stack, invert);
          } else {
            return hasItem(curios, slots, min, max, stack, invert);
          }
        } else if (!slots.isEmpty()) {

          if (exclusive) {
            return hasOnlySlot(curios, slots, max, invert);
          } else {
            return hasSlot(curios, slots, max, invert);
          }
        }
        return true;
      }).orElse(false);
    } else {
      return false;
    }
  }

  private static boolean hasOnlySlot(Map<String, ICurioStacksHandler> curios, Set<String> slots,
                                     int max, boolean invert) {

    boolean foundSlot = false;

    if (invert) {

      for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {

        if (matches(slots, max, entry.getKey(), entry.getValue())) {
          foundSlot = true;
        } else if (foundSlot) {
          return true;
        }
      }
      return false;
    } else {

      for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {

        if (matches(slots, max, entry.getKey(), entry.getValue())) {
          foundSlot = true;
        } else if (foundSlot) {
          return false;
        }
      }
      return foundSlot;
    }
  }

  private static boolean hasSlot(Map<String, ICurioStacksHandler> curios, Set<String> slots,
                                 int max, boolean invert) {

    for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {

      if (matches(slots, max, entry.getKey(), entry.getValue())) {
        return !invert;
      }
    }
    return invert;
  }

  private static boolean matches(Set<String> slots, int max, String id,
                                 ICurioStacksHandler stacks) {
    int size = stacks.getSlots();
    return slots.contains(id) && size > 0 && (max == -1 || size >= max);
  }

  private static boolean hasOnlyItem(Map<String, ICurioStacksHandler> curios, Set<String> slots,
                                     int min, int max, ItemStack stack, boolean invert) {

    boolean foundItem = false;

    if (invert) {

      for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {

        if (slots.isEmpty() || slots.contains(entry.getKey())) {
          ICurioStacksHandler stacks = entry.getValue();
          int limit = max == -1 ? stacks.getSlots() : Math.min(stacks.getSlots(), max);

          for (int i = min; i < limit; i++) {
            ItemStack current = stacks.getStacks().getStackInSlot(i);

            if (ItemStack.matches(current, stack)) {
              foundItem = true;
            } else if (foundItem) {
              return true;
            }
          }
        }
      }
      return false;
    } else {

      for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {

        if (slots.isEmpty() || slots.contains(entry.getKey())) {
          ICurioStacksHandler stacks = entry.getValue();
          int limit = max == -1 ? stacks.getSlots() : Math.min(stacks.getSlots(), max);

          for (int i = min; i < limit; i++) {
            ItemStack current = stacks.getStacks().getStackInSlot(i);

            if (ItemStack.matches(current, stack)) {
              foundItem = true;
            } else if (foundItem) {
              return false;
            }
          }
        }
      }
      return foundItem;
    }
  }

  private static boolean hasItem(Map<String, ICurioStacksHandler> curios, Set<String> slots,
                                 int min, int max, ItemStack stack, boolean invert) {

    for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {

      if (slots.isEmpty() || slots.contains(entry.getKey())) {
        ICurioStacksHandler stacks = entry.getValue();
        int limit = max == -1 ? stacks.getSlots() : Math.min(stacks.getSlots(), max);

        for (int i = min; i < limit; i++) {
          ItemStack current = stacks.getStacks().getStackInSlot(i);

          if (ItemStack.matches(current, stack)) {
            return !invert;
          }
        }
      }
    }
    return invert;
  }
}
