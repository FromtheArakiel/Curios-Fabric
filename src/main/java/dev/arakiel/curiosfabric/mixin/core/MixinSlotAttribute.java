package dev.arakiel.curiosfabric.mixin.core;

import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.common.CuriosHelper;

/** Preserves the deprecated Forge Curios wrapper type returned by {@link SlotAttribute}. */
@Mixin(value = SlotAttribute.class, remap = false)
public class MixinSlotAttribute {

  @Shadow
  @Final
  private static Map<String, SlotAttribute> SLOT_ATTRIBUTES;

  @Inject(method = "getOrCreate", at = @At("HEAD"), cancellable = true)
  private static void curios$createLegacyWrapper(String id,
                                                 CallbackInfoReturnable<SlotAttribute> result) {
    result.setReturnValue(
        SLOT_ATTRIBUTES.computeIfAbsent(id, CuriosHelper.SlotAttributeWrapper::new));
  }
}
