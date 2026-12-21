package dev.arakiel.curiosfabric.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import net.minecraft.SharedConstants;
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
    CriterionTriggerInstance built = CuriosTriggers.equip()
        .withSlot(SlotPredicate.Builder.slot().of("ring"))
        .build();

    EquipCurioTrigger.Instance instance =
        assertInstanceOf(EquipCurioTrigger.Instance.class, built);
    assertEquals(EquipCurioTrigger.ID, instance.getCriterion());
  }

  @Test
  void deprecatedHelpersDelegateToTheEquipBuilder() {
    CriterionTriggerInstance built =
        CuriosTriggers.equipAtLocation(
            net.minecraft.advancements.critereon.ItemPredicate.Builder.item(),
            net.minecraft.advancements.critereon.LocationPredicate.Builder.location());

    assertInstanceOf(EquipCurioTrigger.Instance.class, built);
    assertEquals(EquipCurioTrigger.ID,
        ((EquipCurioTrigger.Instance) built).getCriterion());
  }
}
