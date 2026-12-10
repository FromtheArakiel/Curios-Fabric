package dev.arakiel.curiosfabric.compat.modules.forgecurios.duck;

import net.minecraft.world.entity.LivingEntity;

/** Strongly typed view of Forge Curios' fixed SlotContext fields. */
public interface ForgeCuriosSlotContextDuck {

  String curiosfabric$identifier();

  LivingEntity curiosfabric$entity();

  int curiosfabric$index();

  boolean curiosfabric$cosmetic();

  boolean curiosfabric$visible();
}
