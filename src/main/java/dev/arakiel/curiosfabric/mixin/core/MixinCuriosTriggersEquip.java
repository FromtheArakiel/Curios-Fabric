package dev.arakiel.curiosfabric.mixin.core;

import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.arakiel.curiosfabric.api.CuriosTriggers;
import dev.arakiel.curiosfabric.api.SlotPredicate;
import dev.arakiel.curiosfabric.common.util.EquipCurioTrigger;

@Mixin(value = CuriosTriggers.EquipBuilder.class, remap = false)
public class MixinCuriosTriggersEquip {

  @Shadow
  private ItemPredicate.Builder itemPredicate;
  @Shadow
  private LocationPredicate.Builder locationPredicate;
  @Shadow
  private SlotPredicate.Builder slotPredicate;

  @Inject(at = @At("HEAD"), method = "build", cancellable = true)
  private void curios$build(CallbackInfoReturnable<CriterionTriggerInstance> cir) {
    cir.setReturnValue(new EquipCurioTrigger.Instance(ContextAwarePredicate.ANY,
        this.itemPredicate.build(), this.locationPredicate.build(), this.slotPredicate.build()));
  }
}
