package dev.arakiel.curiosfabric.compat.modules.forgecurios.mixin;

import dev.arakiel.curiosfabric.compat.modules.forgecurios.duck.ForgeCuriosSlotContextDuck;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Injects a namespaced, strongly typed view into Forge Curios SlotContext. */
@Mixin(targets = "top.theillusivec4.curios.api.SlotContext", remap = false)
public abstract class ForgeCuriosSlotContextMixin implements ForgeCuriosSlotContextDuck {

  @Shadow
  @Final
  private String identifier;

  @Shadow
  @Final
  private LivingEntity entity;

  @Shadow
  @Final
  private int index;

  @Shadow
  @Final
  private boolean cosmetic;

  @Shadow
  @Final
  private boolean visible;

  @Override
  public String curiosfabric$identifier() {
    return identifier;
  }

  @Override
  public LivingEntity curiosfabric$entity() {
    return entity;
  }

  @Override
  public int curiosfabric$index() {
    return index;
  }

  @Override
  public boolean curiosfabric$cosmetic() {
    return cosmetic;
  }

  @Override
  public boolean curiosfabric$visible() {
    return visible;
  }
}
