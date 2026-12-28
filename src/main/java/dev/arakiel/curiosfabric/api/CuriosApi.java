package dev.arakiel.curiosfabric.api;

import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.common.runtime.CuriosInventoryService;
import dev.arakiel.curiosfabric.common.runtime.CuriosItemService;
import dev.arakiel.curiosfabric.common.runtime.CuriosQueryService;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Public entry point of the Curios API. */
public final class CuriosApi {

  public static void registerCurio(Item item, ICurioItem curio) {
    CuriosItemService.register(item, curio);
  }

  public static Optional<ICurio> getCurio(ItemStack stack) {
    return CuriosItemService.resolve(stack);
  }

  public static ICurio getCurioOrNull(ItemStack stack) {
    return getCurio(stack).orElse(null);
  }

  public static Optional<ICuriosItemHandler> getCuriosInventory(LivingEntity entity) {
    return CuriosInventoryService.get(entity);
  }

  public static ICuriosItemHandler getCuriosInventoryOrNull(LivingEntity entity) {
    return getCuriosInventory(entity).orElse(null);
  }

  public static boolean isStackValid(SlotContext slotContext, ItemStack stack) {
    return CuriosQueryService.isStackValid(slotContext, stack);
  }

  public static Identifier getSlotId(SlotContext slotContext) {
    return CuriosInventoryService.slotId(slotContext);
  }

  public static void broadcastCurioBreakEvent(SlotContext slotContext) {
    CuriosInventoryService.broadcastBreak(slotContext);
  }
}
