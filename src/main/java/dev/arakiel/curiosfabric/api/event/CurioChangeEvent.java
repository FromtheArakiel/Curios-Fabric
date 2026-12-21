package dev.arakiel.curiosfabric.api.event;

import javax.annotation.Nonnull;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.SlotContext;

/** Fired when the item or state of a Curios slot changes. */
public abstract class CurioChangeEvent implements ICuriosEvent {

  private final LivingEntity livingEntity;
  private final SlotContext slotContext;
  private final ItemStack from;
  private final ItemStack to;

  public CurioChangeEvent(
      LivingEntity livingEntity,
      SlotContext slotContext,
      @Nonnull ItemStack from,
      @Nonnull ItemStack to) {
    this.livingEntity = livingEntity;
    this.slotContext = slotContext;
    this.from = from;
    this.to = to;
  }

  public CurioChangeEvent(
      LivingEntity livingEntity,
      String identifier,
      int index,
      @Nonnull ItemStack from,
      @Nonnull ItemStack to) {
    this(
        livingEntity,
        new SlotContext(identifier, livingEntity, index, false, true),
        from,
        to);
  }

  public LivingEntity getEntity() {
    return this.livingEntity;
  }

  public SlotContext getSlotContext() {
    return this.slotContext;
  }

  public String getIdentifier() {
    return this.slotContext.identifier();
  }

  public int getSlotIndex() {
    return this.slotContext.index();
  }

  @Nonnull
  public ItemStack getFrom() {
    return this.from;
  }

  @Nonnull
  public ItemStack getTo() {
    return this.to;
  }

  public static class Item extends CurioChangeEvent {
    public Item(
        LivingEntity livingEntity,
        SlotContext slotContext,
        @Nonnull ItemStack from,
        @Nonnull ItemStack to) {
      super(livingEntity, slotContext, from, to);
    }

    public Item(
        LivingEntity livingEntity,
        String identifier,
        int index,
        @Nonnull ItemStack from,
        @Nonnull ItemStack to) {
      super(livingEntity, identifier, index, from, to);
    }
  }

  public static class State extends CurioChangeEvent {
    public State(
        LivingEntity livingEntity,
        SlotContext slotContext,
        @Nonnull ItemStack from,
        @Nonnull ItemStack to) {
      super(livingEntity, slotContext, from, to);
    }

    public State(
        LivingEntity livingEntity,
        String identifier,
        int index,
        @Nonnull ItemStack from,
        @Nonnull ItemStack to) {
      super(livingEntity, identifier, index, from, to);
    }
  }
}
