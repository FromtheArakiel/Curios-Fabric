package dev.arakiel.curiosfabric.common.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.CriterionTriggerInstance;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.api.CuriosTriggers;
import dev.arakiel.curiosfabric.api.SlotPredicate;

class EquipCurioTriggerCodecTest {

  @Test
  void serializesTheSlotConditionUnderTheCuriosFabricField() {
    EquipCurioTrigger.TriggerInstance trigger = new EquipCurioTrigger.TriggerInstance(
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.of(SlotPredicate.Builder.slot().of("ring").build()));

    JsonObject json = EquipCurioTrigger.TriggerInstance.CODEC
        .encodeStart(JsonOps.INSTANCE, trigger)
        .getOrThrow()
        .getAsJsonObject();

    assertTrue(json.has("curiosfabric:slot"));
    assertFalse(json.has("curios:slot"));
    EquipCurioTrigger.TriggerInstance decoded = EquipCurioTrigger.TriggerInstance.CODEC
        .parse(JsonOps.INSTANCE, json)
        .getOrThrow();
    assertTrue(decoded.slot().orElseThrow().slots().contains("ring"));
  }

  @Test
  void equipBuilderCreatesTheRealTriggerInstanceWithPartialConditions() {
    Criterion<? extends CriterionTriggerInstance> built = CuriosTriggers.equip()
        .withSlot(SlotPredicate.Builder.slot().of("ring"))
        .build();

    assertSame(EquipCurioTrigger.INSTANCE, built.trigger());
    assertInstanceOf(EquipCurioTrigger.TriggerInstance.class, built.triggerInstance());
  }
}
