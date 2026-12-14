package dev.arakiel.curiosfabric.compat.modules.forgecurios.mixin;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.arakiel.curiosfabric.compat.modules.forgecurios.api.ForgeCuriosApiFacade;

/** Bridges the Forge helper's first-item lookup directly to the core inventory. */
@Mixin(targets = "top.theillusivec4.curios.common.CuriosHelper")
public class ForgeCuriosHelperMixin {

  @Inject(
      method = "findFirstCurio(Lnet/minecraft/world/entity/LivingEntity;"
          + "Ljava/util/function/Predicate;)Ljava/util/Optional;",
      at = @At("HEAD"),
      cancellable = true)
  private void curiosfabric$findFirstCurio(
      LivingEntity entity,
      Predicate<ItemStack> filter,
      CallbackInfoReturnable<Object> result) {
    Object bridged = ForgeCuriosApiFacade.findFirstCurio(entity, filter);
    if (bridged != null) {
      result.setReturnValue(bridged);
    }
  }
}
