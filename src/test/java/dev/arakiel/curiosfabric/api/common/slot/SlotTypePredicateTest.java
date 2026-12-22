package dev.arakiel.curiosfabric.api.common.slot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.predicates.MinMaxBounds;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.api.common.DropRule;
import dev.arakiel.curiosfabric.common.slottype.SlotType;

class SlotTypePredicateTest {

  @Test
  void matchesSlotMetadataAndUsesTheFullCodecRoundTrip() {
    SlotType ring = new SlotType.Builder("ring")
        .size(2)
        .hasCosmetic(true)
        .renderToggle(false)
        .dropRule(DropRule.ALWAYS_KEEP)
        .build();
    SlotTypePredicate predicate = new SlotTypePredicate(
        List.of("ring"),
        MinMaxBounds.Ints.exactly(2),
        Optional.of(DropRule.ALWAYS_KEEP),
        Optional.of(true),
        Optional.of(false));

    assertTrue(predicate.matches(ring));
    assertFalse(predicate.matches(new SlotType.Builder("ring").size(1).build()));
    assertEquals(
        predicate,
        SlotTypePredicate.CODEC.parse(
                JsonOps.INSTANCE,
                SlotTypePredicate.CODEC.encodeStart(JsonOps.INSTANCE, predicate).getOrThrow())
            .getOrThrow());
  }

  @Test
  void fullCodecAcceptsTheShorthandId() {
    SlotTypePredicate predicate =
        SlotTypePredicate.FULL_CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("ring"))
            .getOrThrow();

    assertEquals(List.of("ring"), predicate.id());
  }
}
