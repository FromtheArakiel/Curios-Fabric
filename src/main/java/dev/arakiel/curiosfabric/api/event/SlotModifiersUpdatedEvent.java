package dev.arakiel.curiosfabric.api.event;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;

public class SlotModifiersUpdatedEvent {

  private final LivingEntity entity;
  private final Set<String> types;

  public SlotModifiersUpdatedEvent(LivingEntity livingEntity, Set<String> types) {
    this.entity = livingEntity;
    this.types = types;
  }

  public LivingEntity getEntity() {
    return this.entity;
  }

  public Set<String> getTypes() {
    return ImmutableSet.copyOf(this.types);
  }
}
