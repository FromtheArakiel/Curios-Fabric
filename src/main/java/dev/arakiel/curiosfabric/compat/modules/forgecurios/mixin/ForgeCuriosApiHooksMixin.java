package dev.arakiel.curiosfabric.compat.modules.forgecurios.mixin;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.compat.modules.forgecurios.api.ForgeCuriosApiFacade;
import dev.arakiel.curiosfabric.common.slottype.SlotMetadata;

/**
 * Redirects the Forge edition's lookup helpers to this mod's data.
 *
 * <p>The Forge API classes of Curios are stubs whose bodies are filled in by that mod's own mixins,
 * so injecting into its hook class makes its CuriosApi answer with our inventory, our curios and
 * our slot assignment. That is what lets a Forge mod written against Curios see the accessories the
 * player actually wears in this mod.</p>
 */
@Mixin(targets = "top.theillusivec4.curios.mixin.CuriosImplMixinHooks")
public class ForgeCuriosApiHooksMixin {

  @Inject(method = "getCuriosInventory", at = @At("HEAD"), cancellable = true)
  private static void curiosfabric$getCuriosInventory(LivingEntity livingEntity,
                                                      CallbackInfoReturnable<Object> cir) {
    Object bridged = ForgeCuriosApiFacade.inventory(livingEntity);
    Object result = ForgeCuriosApiFacade.wrapInForgeLazyOptional(bridged);
    if (result != null) {
      cir.setReturnValue(result);
    }
  }

  @Inject(method = "getCurio", at = @At("HEAD"), cancellable = true)
  private static void curiosfabric$getCurio(ItemStack stack,
                                            CallbackInfoReturnable<Object> cir) {
    Object bridged = ForgeCuriosApiFacade.curio(stack);
    Object result = ForgeCuriosApiFacade.wrapInForgeLazyOptional(bridged);
    if (result != null) {
      cir.setReturnValue(result);
    }
  }

  @Inject(method = "getSlots(Z)Ljava/util/Map;", at = @At("HEAD"), cancellable = true)
  private static void curiosfabric$getSlots(boolean isClient,
                                            CallbackInfoReturnable<Map<?, ?>> cir) {
    cir.setReturnValue(curiosfabric$slotTypes(CuriosApi.getSlots(isClient)));
  }

  @Inject(
      method = "getEntitySlots(Lnet/minecraft/world/entity/EntityType;Z)Ljava/util/Map;",
      at = @At("HEAD"), cancellable = true)
  private static void curiosfabric$getEntitySlots(EntityType<?> type, boolean isClient,
                                                  CallbackInfoReturnable<Map<?, ?>> cir) {
    cir.setReturnValue(curiosfabric$slotTypes(CuriosApi.getEntitySlots(type, isClient)));
  }

  @Inject(
      method = "getItemStackSlots(Lnet/minecraft/world/item/ItemStack;Z)Ljava/util/Map;",
      at = @At("HEAD"), cancellable = true)
  private static void curiosfabric$getItemStackSlotsClient(ItemStack stack, boolean isClient,
                                                           CallbackInfoReturnable<Map<?, ?>> cir) {
    cir.setReturnValue(curiosfabric$slotTypes(CuriosApi.getItemStackSlots(stack, isClient)));
  }

  @Inject(
      method = "getItemStackSlots(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Map;",
      at = @At("HEAD"), cancellable = true)
  private static void curiosfabric$getItemStackSlotsEntity(ItemStack stack,
                                                           LivingEntity livingEntity,
                                                           CallbackInfoReturnable<Map<?, ?>> cir) {
    cir.setReturnValue(curiosfabric$slotTypes(CuriosApi.getItemStackSlots(stack, livingEntity)));
  }

  private static Map<String, Object> curiosfabric$slotTypes(Map<String, ISlotType> ours) {
    Map<String, Object> bridged = new LinkedHashMap<>();
    ours.forEach((id, slotType) -> bridged.put(
        SlotMetadata.mappingIdentifier(slotType), ForgeCuriosApiFacade.slotType(slotType)));
    return bridged;
  }
}
