package dev.arakiel.curiosfabric.common.inventory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InventoryOperationPolicyTest {

  @Test
  void remainingStacksFollowTheSamePlayerThroughNormalRespawn() {
    assertTrue(InventoryOperationPolicy.shouldCopyForRespawn(false, true));
    assertTrue(InventoryOperationPolicy.shouldCopyForRespawn(true, true));
    assertTrue(InventoryOperationPolicy.shouldCopyForRespawn(true, false));
    assertFalse(InventoryOperationPolicy.shouldCopyForRespawn(false, false));
  }

  @Test
  void partialTransfersKeepTheItemEquipped() {
    assertTrue(InventoryOperationPolicy.shouldRunUnequip(1, 0));
    assertTrue(InventoryOperationPolicy.shouldRunUnequip(16, 0));
    assertFalse(InventoryOperationPolicy.shouldRunUnequip(16, 15));
    assertFalse(InventoryOperationPolicy.shouldRunUnequip(0, 0));
  }

  @Test
  void canceledOrRejectedDropsNeverClearTheSourceSlot() {
    assertTrue(InventoryOperationPolicy.shouldClearAfterDrops(false, true));
    assertFalse(InventoryOperationPolicy.shouldClearAfterDrops(true, true));
    assertFalse(InventoryOperationPolicy.shouldClearAfterDrops(false, false));
  }
}
