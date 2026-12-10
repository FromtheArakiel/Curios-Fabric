package dev.arakiel.curiosfabric.api.event;

import javax.annotation.Nonnull;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class CurioChangeEvent {

  private final LivingEntity entity;
  private final String identifier;
  private final ItemStack from;
  private final ItemStack to;
  private final int index;

  public CurioChangeEvent(LivingEntity living, String type, int index,
                          @Nonnull ItemStack from, @Nonnull ItemStack to) {
    this.entity = living;
    this.identifier = type;
    this.from = from;
    this.to = to;
    this.index = index;
  }

  public LivingEntity getEntity() {
    return this.entity;
  }

  public String getIdentifier() {
    return this.identifier;
  }

  public int getSlotIndex() {
    return this.index;
  }

  @Nonnull
  public ItemStack getFrom() {
    return this.from;
  }

  @Nonnull
  public ItemStack getTo() {
    return this.to;
  }
}
