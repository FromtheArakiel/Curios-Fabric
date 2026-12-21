package dev.arakiel.curiosfabric.api;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.SharedConstants;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.common.util.EquipCurioTrigger;

class CuriosTriggersTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void equipBuilderCreatesTheRealTriggerInstanceWithPartialConditions() {
    Criterion<? extends CriterionTriggerInstance> built = CuriosTriggers.equip()
        .withSlot(SlotPredicate.Builder.slot().of("ring"))
        .build();

    assertSame(EquipCurioTrigger.INSTANCE, built.trigger());
    assertInstanceOf(EquipCurioTrigger.TriggerInstance.class, built.triggerInstance());
  }

  @Test
  void deprecatedHelpersDelegateToTheEquipBuilder() {
    Criterion<? extends CriterionTriggerInstance> built =
        CuriosTriggers.equipAtLocation(
            net.minecraft.advancements.critereon.ItemPredicate.Builder.item(),
            net.minecraft.advancements.critereon.LocationPredicate.Builder.location());

    assertSame(EquipCurioTrigger.INSTANCE, built.trigger());
    assertInstanceOf(EquipCurioTrigger.TriggerInstance.class, built.triggerInstance());
  }
}
