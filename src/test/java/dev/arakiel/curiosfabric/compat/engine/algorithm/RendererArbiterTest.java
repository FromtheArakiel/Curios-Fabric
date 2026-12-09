package dev.arakiel.curiosfabric.compat.engine.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.compat.contribution.render.RendererDecision;
import dev.arakiel.curiosfabric.compat.contribution.render.RendererQuery;
import dev.arakiel.curiosfabric.compat.core.contract.CompatibilityBridge;
import dev.arakiel.curiosfabric.compat.support.TestCompatibilityBridge;
import java.util.Set;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RendererArbiterTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void singleRendererOwnerDeterminesTheSourceWithoutTags() {
    List<CompatibilityBridge> bridges = List.of(
        new TestCompatibilityBridge("trinkets", SlotSource.TRINKETS, true, false),
        new TestCompatibilityBridge(
            "neoforgecurios", SlotSource.NEOFORGE_CURIOS, true, true));

    RendererDecision decision = RendererArbiter.decide(
        query(SlotSource.CURIOSFABRIC), bridges);

    assertEquals(RendererDecision.State.UNIQUE, decision.state());
    assertEquals(SlotSource.NEOFORGE_CURIOS, decision.source().orElseThrow());
  }

  @Test
  void multipleRendererOwnersAreAmbiguousAndDoNotRender() {
    TestCompatibilityBridge trinkets =
        new TestCompatibilityBridge("trinkets", SlotSource.TRINKETS, true, true);
    TestCompatibilityBridge neoforge =
        new TestCompatibilityBridge(
            "neoforgecurios", SlotSource.NEOFORGE_CURIOS, true, true);

    RendererDecision decision = RendererArbiter.decide(
        query(SlotSource.CURIOSFABRIC), List.of(trinkets, neoforge));

    assertEquals(RendererDecision.State.AMBIGUOUS, decision.state());
    assertTrue(!RendererArbiter.render(decision, query(SlotSource.CURIOSFABRIC),
        List.of(trinkets, neoforge)));
    assertEquals(0, trinkets.renderCalls() + neoforge.renderCalls());
  }

  @Test
  void alternateRendererStillHasPriorityOverFallback() {
    TestCompatibilityBridge trinkets =
        new TestCompatibilityBridge("trinkets", SlotSource.TRINKETS, true, false);
    TestCompatibilityBridge neoforge =
        new TestCompatibilityBridge(
            "neoforgecurios", SlotSource.NEOFORGE_CURIOS, true, true);

    RendererDecision decision = RendererArbiter.decide(
        query(SlotSource.TRINKETS), List.of(trinkets, neoforge));

    assertEquals(RendererDecision.State.UNIQUE, decision.state());
    assertEquals(SlotSource.NEOFORGE_CURIOS, decision.source().orElseThrow());
  }

  @Test
  void uniqueThirdPartyRendererIsInvokedExactlyOnce() {
    TestCompatibilityBridge trinkets =
        new TestCompatibilityBridge("trinkets", SlotSource.TRINKETS, true, true);
    RendererQuery query = query(SlotSource.TRINKETS);
    RendererDecision decision = RendererArbiter.decide(query, List.of(trinkets));

    assertTrue(RendererArbiter.render(decision, query, List.of(trinkets)));
    assertEquals(1, trinkets.renderCalls());
  }

  @Test
  void accessoriesRendersATrinketOnlyAfterPrimaryAndAlternateRenderersReject() {
    TestCompatibilityBridge trinkets = new TestCompatibilityBridge(
        "trinkets", SlotSource.TRINKETS, true, false, false, null,
        Set.of("trinkets_tarot"), false);
    TestCompatibilityBridge accessories = new TestCompatibilityBridge(
        "accessories", SlotSource.ACCESSORIES, true, false, false, null,
        Set.of(), true);
    RendererQuery query = query(SlotSource.TRINKETS);
    List<CompatibilityBridge> bridges = List.of(trinkets, accessories);

    RendererDecision decision = RendererArbiter.decide(query, bridges);

    assertEquals(RendererDecision.State.UNIQUE, decision.state());
    assertEquals(SlotSource.ACCESSORIES, decision.source().orElseThrow());
    assertTrue(RendererArbiter.render(decision, query, bridges));
    assertEquals(0, trinkets.renderCalls());
    assertEquals(1, accessories.renderCalls());
  }

  @Test
  void accessoriesDoesNotFallbackWhenTheTrinketsRendererClaimsTheStack() {
    TestCompatibilityBridge trinkets = new TestCompatibilityBridge(
        "trinkets", SlotSource.TRINKETS, true, true, false, null,
        Set.of("trinkets_tarot"), false);
    TestCompatibilityBridge accessories = new TestCompatibilityBridge(
        "accessories", SlotSource.ACCESSORIES, true, false, false, null,
        Set.of(), true);
    List<CompatibilityBridge> bridges = List.of(trinkets, accessories);

    RendererDecision decision = RendererArbiter.decide(
        query(SlotSource.TRINKETS), bridges);

    assertEquals(RendererDecision.State.UNIQUE, decision.state());
    assertEquals(SlotSource.TRINKETS, decision.source().orElseThrow());
  }

  @Test
  void accessoriesFallbackRequiresAnActualTrinketAssignment() {
    TestCompatibilityBridge trinkets = new TestCompatibilityBridge(
        "trinkets", SlotSource.TRINKETS, true, false);
    TestCompatibilityBridge accessories = new TestCompatibilityBridge(
        "accessories", SlotSource.ACCESSORIES, true, false, false, null,
        Set.of(), true);

    RendererDecision decision = RendererArbiter.decide(
        query(SlotSource.TRINKETS), List.of(trinkets, accessories));

    assertEquals(RendererDecision.State.NONE, decision.state());
  }

  private static RendererQuery query(SlotSource source) {
    return new RendererQuery(
        source,
        net.minecraft.world.item.ItemStack.EMPTY,
        new SlotContext("ring", null, 0, false, true),
        new Object[12],
        true);
  }
}
