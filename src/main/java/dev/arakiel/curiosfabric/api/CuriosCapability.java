package dev.arakiel.curiosfabric.api;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;

/**
 * Stable capability identifiers and the Fabric accessors that replace Forge's capability objects.
 */
public final class CuriosCapability {

  public static final ResourceLocation ID_INVENTORY = new ResourceLocation(CuriosApi.MODID,
      "inventory");
  public static final ResourceLocation ID_ITEM = new ResourceLocation(CuriosApi.MODID, "item");

  private CuriosCapability() {
  }

  public static Optional<ICuriosItemHandler> inventory(LivingEntity entity) {
    return CuriosApi.getCuriosInventory(entity);
  }

  public static Optional<ICurio> item(ItemStack stack) {
    return CuriosApi.getCurio(stack);
  }
}
