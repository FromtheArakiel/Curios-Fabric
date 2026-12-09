package dev.arakiel.curiosfabric.compat.engine.algorithm;

import static org.junit.jupiter.api.Assertions.assertSame;

import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.compat.contribution.item.ItemBehaviorResolution;
import dev.arakiel.curiosfabric.compat.support.TestCompatibilityBridge;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ItemBehaviorArbiterTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void codeBackedBehaviorWinsOverEarlierTagOnlyBehavior() {
    ICurioItem generic = new ICurioItem() {
    };
    ICurioItem codeBacked = new ICurioItem() {
    };
    TestCompatibilityBridge trinkets = new TestCompatibilityBridge(
        "trinkets", SlotSource.TRINKETS, true, false, false,
        new ItemBehaviorResolution(generic, false));
    TestCompatibilityBridge neoforge = new TestCompatibilityBridge(
        "neoforgecurios", SlotSource.NEOFORGE_CURIOS, true, false, false,
        new ItemBehaviorResolution(codeBacked, true));

    assertSame(codeBacked, ItemBehaviorArbiter.resolve(
        ItemStack.EMPTY, List.of(trinkets, neoforge)).orElseThrow());
  }
}
