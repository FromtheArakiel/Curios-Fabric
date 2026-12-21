package dev.arakiel.curiosfabric.api;

import javax.annotation.Nonnull;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import dev.arakiel.curiosfabric.common.util.EquipCurioTrigger;

public final class CuriosTriggers {

  private CuriosTriggers() {
  }

  @Nonnull
  public static EquipBuilder equip() {
    return new EquipBuilder();
  }

  @Deprecated
  @Nonnull
  public static CriterionTriggerInstance equip(ItemPredicate.Builder itemPredicate) {
    return equip().withItem(itemPredicate).build();
  }

  @Deprecated
  @Nonnull
  public static CriterionTriggerInstance equipAtLocation(
      ItemPredicate.Builder itemPredicate, LocationPredicate.Builder locationPredicate) {
    return equip().withItem(itemPredicate).withLocation(locationPredicate).build();
  }

  public static final class EquipBuilder {

    private ItemPredicate.Builder itemPredicate;
    private LocationPredicate.Builder locationPredicate;
    private SlotPredicate.Builder slotPredicate;

    private EquipBuilder() {
    }

    public EquipBuilder withItem(ItemPredicate.Builder builder) {
      this.itemPredicate = builder;
      return this;
    }

    public EquipBuilder withLocation(LocationPredicate.Builder builder) {
      this.locationPredicate = builder;
      return this;
    }

    public EquipBuilder withSlot(SlotPredicate.Builder builder) {
      this.slotPredicate = builder;
      return this;
    }

    public CriterionTriggerInstance build() {
      return new EquipCurioTrigger.Instance(
          ContextAwarePredicate.ANY,
          this.itemPredicate == null ? ItemPredicate.ANY : this.itemPredicate.build(),
          this.locationPredicate == null
              ? LocationPredicate.ANY
              : this.locationPredicate.build(),
          this.slotPredicate == null ? SlotPredicate.ANY : this.slotPredicate.build());
    }
  }
}
