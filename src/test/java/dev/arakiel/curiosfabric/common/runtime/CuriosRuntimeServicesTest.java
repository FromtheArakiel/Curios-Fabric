package dev.arakiel.curiosfabric.common.runtime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.TestBootstrap;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.CuriosSlotTypes;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.client.CuriosRendererRegistry;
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
  void legacyAndContextPredicateViewsShareTheSameRegistry() {
    Identifier legacy = Identifier.fromNamespaceAndPath("runtime_test", "legacy");
    ItemStack stack = new ItemStack(Items.APPLE);
    SlotContext context = new SlotContext("ring", null, 0, false, true);
    SlotResult result = new SlotResult(context, stack);
    CuriosApi.registerCurioPredicate(
        legacy, candidate -> candidate.stack().is(Items.APPLE));
    assertTrue(CuriosSlotTypes.getPredicate(legacy).test(context, stack));
    assertTrue(CuriosApi.testCurioPredicates(java.util.Set.of(legacy), result));

    Identifier contextual = Identifier.fromNamespaceAndPath("runtime_test", "contextual");
    CuriosSlotTypes.registerPredicate(
        contextual, (slotContext, candidate) -> candidate.is(Items.GOLD_INGOT));
    assertTrue(CuriosApi.getCurioPredicate(contextual).orElseThrow()
        .test(new SlotResult(context, new ItemStack(Items.GOLD_INGOT))));
  }

  @Test
  void rendererRegistryLivesOutsideTheApiFacade() {
    ICurioRenderer first = new ICurioRenderer() {
    };
    ICurioRenderer replacement = new ICurioRenderer() {
    };

    CuriosRendererRegistry.register(Items.APPLE, () -> first);
    assertSame(first, CuriosRendererRegistry.getRenderer(Items.APPLE).orElseThrow());

    CuriosRendererRegistry.register(Items.APPLE, () -> replacement);
    assertSame(replacement, CuriosRendererRegistry.getRenderer(Items.APPLE).orElseThrow());
    assertFalse(CuriosRendererRegistry.getRenderer(Items.BARRIER).isPresent());
  }
}
