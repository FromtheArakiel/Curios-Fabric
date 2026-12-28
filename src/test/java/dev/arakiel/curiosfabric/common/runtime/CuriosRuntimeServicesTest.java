package dev.arakiel.curiosfabric.common.runtime;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.TestBootstrap;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.CuriosSlotTypes;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.client.ICurioRenderer;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;

class CuriosRuntimeServicesTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    TestBootstrap.bootStrap();
  }

  @Test
  void apiFacadesUseTheDedicatedRuntimeServices() {
    ICurioItem behavior = new ICurioItem() {
    };
    CuriosItemService.register(Items.BARRIER, behavior);
    ItemStack stack = new ItemStack(Items.BARRIER);

    assertSame(stack, CuriosItemService.resolve(stack).orElseThrow().getStack());
    assertSame(stack, CuriosApi.getCurio(stack).orElseThrow().getStack());
  }

  @Test
  void predicateRegistryUsesCuriosSlotTypesFacade() {
    Identifier first = Identifier.fromNamespaceAndPath("runtime_test", "first");
    ItemStack stack = new ItemStack(Items.APPLE);
    SlotContext context = new SlotContext("ring", null, 0, false, true);
    CuriosSlotTypes.registerPredicate(
        first, (slotContext, candidate) -> candidate.is(Items.APPLE));
    assertTrue(CuriosSlotTypes.getPredicate(first).test(context, stack));
    assertTrue(CuriosSlotTypes.testPredicates(context, stack, Set.of(first)));

    Identifier contextual = Identifier.fromNamespaceAndPath("runtime_test", "contextual");
    CuriosSlotTypes.registerPredicate(
        contextual, (slotContext, candidate) -> candidate.is(Items.GOLD_INGOT));
    assertTrue(CuriosSlotTypes.getPredicate(contextual)
        .test(context, new ItemStack(Items.GOLD_INGOT)));
  }

  @Test
  void rendererRegistryLivesOutsideTheApiFacade() {
    ICurioRenderer first = new ICurioRenderer() {
    };
    ICurioRenderer replacement = new ICurioRenderer() {
    };

    ICurioRenderer.register(Items.APPLE, () -> first);
    assertSame(first, ICurioRenderer.get(Items.APPLE));

    ICurioRenderer.register(Items.APPLE, () -> replacement);
    assertSame(replacement, ICurioRenderer.get(Items.APPLE));
    assertNull(ICurioRenderer.getOrNull(Items.BARRIER));
  }
}
