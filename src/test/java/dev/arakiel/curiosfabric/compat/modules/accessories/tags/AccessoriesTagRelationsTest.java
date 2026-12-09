package dev.arakiel.curiosfabric.compat.modules.accessories.tags;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.arakiel.curiosfabric.compat.core.contract.BridgeContext;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeGeneration;
import dev.arakiel.curiosfabric.compat.core.contract.BridgePhase;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeRefreshReason;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeSide;
import org.junit.jupiter.api.Test;

class AccessoriesTagRelationsTest {

  @Test
  void nativeAndDynamicSlotTagsMapToSemanticIds() {
    assertEquals("head", AccessoriesTagRelations.semanticMapping("hat", context()));
    assertEquals("head", AccessoriesTagRelations.semanticMapping("face", context()));
    assertEquals("back", AccessoriesTagRelations.semanticMapping("cape", context()));
    assertEquals(
        "accessories_thirdparty_focus",
        AccessoriesTagRelations.semanticMapping("thirdparty:focus", context()));
    assertEquals("curio", AccessoriesTagRelations.semanticMapping("any", context()));
    assertNull(AccessoriesTagRelations.semanticMapping("all", context()));
  }

  private static BridgeContext context() {
    return new BridgeContext(
        BridgeSide.SERVER, BridgePhase.TAGS, BridgeRefreshReason.INIT,
        false, new BridgeGeneration(1));
  }
}
