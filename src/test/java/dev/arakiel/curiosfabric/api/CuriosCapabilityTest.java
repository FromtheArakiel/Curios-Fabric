package dev.arakiel.curiosfabric.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.common.capability.CuriosCapabilities;
import dev.arakiel.curiosfabric.TestBootstrap;
import dev.arakiel.gemini.capability.GeminiCapabilities;

class CuriosCapabilityTest {

  @BeforeAll
  static void setup() {
    TestBootstrap.bootStrap();
    CuriosCapability.register();
  }

  @Test
  void registersAllCanonicalProvidersInGemini() {
    assertEquals(
        Identifier.fromNamespaceAndPath("curiosfabric", "inventory"),
        CuriosCapability.INVENTORY.id());
    assertEquals(
        Identifier.fromNamespaceAndPath("curiosfabric", "item_handler"),
        CuriosCapability.ITEM_HANDLER.id());
    assertEquals(
        Identifier.fromNamespaceAndPath("curiosfabric", "item"),
        CuriosCapability.ITEM.id());
    assertEquals("curiosfabric", CuriosResources.MOD_ID);
    assertEquals(CuriosResources.resource("inventory"), CuriosCapability.INVENTORY.id());
    assertEquals(4, CuriosCapabilities.handles().size());
    assertTrue(CuriosCapabilities.handles().stream().allMatch(handle -> handle.isRegistered()));
    assertTrue(GeminiCapabilities.registry().providerCount() >= 4);
  }

  @Test
  void itemLookupUsesTheRealGeminiProviderAndSharedItemBehavior() {
    CuriosApi.registerCurio(Items.BARRIER, new ICurioItem() {
    });
    ItemStack stack = new ItemStack(Items.BARRIER);

    ICurio viaApi = CuriosApi.getCurio(stack).orElseThrow();
    ICurio viaCapability = CuriosCapability.getItem(stack).orElseThrow();

    assertSame(stack, viaApi.getStack());
    assertSame(stack, viaCapability.getStack());
    assertFalse(CuriosCapability.getItem(new ItemStack(Items.STONE)).isPresent());
  }
}
