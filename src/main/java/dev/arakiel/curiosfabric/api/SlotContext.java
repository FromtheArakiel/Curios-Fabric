package dev.arakiel.curiosfabric.api;

import net.minecraft.world.entity.LivingEntity;

public record SlotContext(String identifier, LivingEntity entity, int index, boolean cosmetic,
                          boolean visible) {

  @Deprecated(forRemoval = true)
  public String getIdentifier() {
    return this.identifier;
  }

  @Deprecated(forRemoval = true)
  public int getIndex() {
    return this.index;
  }

  @Deprecated(forRemoval = true)
  public LivingEntity getWearer() {
    return this.entity;
  }
}
