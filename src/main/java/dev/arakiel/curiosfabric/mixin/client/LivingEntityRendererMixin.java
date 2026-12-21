package dev.arakiel.curiosfabric.mixin.client;

import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.client.render.CuriosRenderStateAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

  @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
      at = @At("TAIL"))
  private void curiosfabric$captureCurios(
      LivingEntity entity,
      LivingEntityRenderState renderState,
      float partialTick,
      CallbackInfo ci
  ) {
    if (!(renderState instanceof CuriosRenderStateAccessor accessor)) {
      return;
    }
    List<SlotResult> entries = new ArrayList<>();
    CuriosApi.getCuriosInventory(entity).ifPresent(handler ->
        handler.getCurios().forEach((identifier, stacksHandler) -> {
          IDynamicStackHandler stacks = stacksHandler.getStacks();
          IDynamicStackHandler cosmetics = stacksHandler.getCosmeticStacks();
          NonNullList<Boolean> renders = stacksHandler.getRenders();
          for (int index = 0; index < stacks.getSlots(); index++) {
            ItemStack stack = cosmetics.getStackInSlot(index);
            boolean cosmetic = true;
            boolean renderable = renders.size() > index && renders.get(index);
            if (stack.isEmpty() && renderable) {
              stack = stacks.getStackInSlot(index);
              cosmetic = false;
            }
            if (!stack.isEmpty()) {
              entries.add(new SlotResult(
                  new SlotContext(
                      identifier,
                      entity,
                      index,
                      cosmetic,
                      renderable),
                  stack));
            }
          }
        }));
    accessor.curiosfabric$setRenderEntries(entries);
  }
}
