package dev.arakiel.curiosfabric.compat.engine.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.slottype.SlotType;
import dev.arakiel.curiosfabric.compat.contribution.entity.EntitySlotBinding;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EntityBindingMergerTest {

  @BeforeAll
  static void bootstrapRegistries() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void unknownSlotCandidatesAreIgnoredWithoutCreatingBindings() {
    ISlotType known = new SlotType.Builder("known").build();
    Map<EntityType<?>, Map<String, ISlotType>> result = EntityBindingMerger.merge(
        Map.of("known", known),
        List.of(
            new EntitySlotBinding(EntityType.PLAYER, Set.of("known", "missing")),
            new EntitySlotBinding(EntityType.ZOMBIE, Set.of("missing"))));

    assertEquals(Set.of("known"), result.get(EntityType.PLAYER).keySet());
    assertEquals(null, result.get(EntityType.ZOMBIE));
  }
}
