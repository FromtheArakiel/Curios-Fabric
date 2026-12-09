package dev.arakiel.curiosfabric.common.slottype;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class SlotTypeTest {

  @Test
  void defaultsMatchCuriosFabricContract() {
    SlotType slot = new SlotType.Builder("ring").build();

    assertEquals("ring", slot.getIdentifier());
    assertEquals(SlotSource.CURIOSFABRIC, slot.getSource());
    assertEquals(1, slot.getSize());
    assertTrue(slot.getOrder().isEmpty());
    assertTrue(slot.useNativeGui());
    assertFalse(slot.hasCosmetic());
    assertTrue(slot.canToggleRendering());
    assertEquals(ICurio.DropRule.DEFAULT, slot.getDropRule());
    assertEquals(
        ResourceLocation.fromNamespaceAndPath("curiosfabric", "tag"),
        slot.getValidators().iterator().next());
  }

  @Test
  void additiveAndRemovalSizingIsAppliedAfterTheBaseSize() {
    SlotType additive = new SlotType.Builder("ring")
        .size(2)
        .size(3, "ADD")
        .build();
    SlotType removed = new SlotType.Builder("belt")
        .size(5)
        .size(2, "REMOVE")
        .build();

    assertEquals(5, additive.getSize());
    assertEquals(3, removed.getSize());
  }

  @Test
  void replaceUsesTheLastExplicitlyReplacingValue() {
    SlotType slot = new SlotType.Builder("necklace")
        .order(80)
        .order(120, true)
        .size(2)
        .size(4, "SET", true)
        .build();

    assertEquals(120, slot.getOrder().orElseThrow());
    assertEquals(4, slot.getSize());
  }

  @Test
  void nbtRoundTripPreservesDefinitions() {
    SlotType original = new SlotType.Builder("charm")
        .source(SlotSource.NEOFORGE_CURIOS)
        .icon(ResourceLocation.fromNamespaceAndPath("curios", "slot/empty_ring_slot"))
        .order(15)
        .size(3)
        .hasCosmetic(true, true)
        .useNativeGui(false, true)
        .renderToggle(false, true)
        .dropRule(ICurio.DropRule.ALWAYS_KEEP)
        .validator(ResourceLocation.fromNamespaceAndPath("example", "charm"))
        .build();

    ISlotType restored = SlotType.from(original.writeNbt());

    assertEquals(original, restored);
    assertEquals(original.getOrder(), restored.getOrder());
    assertEquals(original.getSize(), restored.getSize());
    assertEquals(original.hasCosmetic(), restored.hasCosmetic());
    assertEquals(original.useNativeGui(), restored.useNativeGui());
    assertEquals(original.canToggleRendering(), restored.canToggleRendering());
    assertEquals(original.getDropRule(), restored.getDropRule());
    assertEquals(original.getValidators(), restored.getValidators());
    assertEquals(original.getIcon(), restored.getIcon());
    assertEquals(original.getMappingIdentifier(), restored.getMappingIdentifier());
    assertEquals(SlotSource.NEOFORGE_CURIOS, restored.getSource());
  }

  @Test
  void absentOrderIsNotReplacedByADefaultValue() {
    SlotType original = new SlotType.Builder("queued").build();
    ISlotType restored = SlotType.from(original.writeNbt());

    assertTrue(original.getOrder().isEmpty());
    assertTrue(restored.getOrder().isEmpty());
    assertFalse(original.writeNbt().contains("Order", net.minecraft.nbt.Tag.TAG_INT));
  }

  @Test
  void explicitOrderValueIsPreservedWithoutSpecialCasing() {
    SlotType slot = new SlotType.Builder("explicit")
        .order(1000)
        .build();

    assertEquals(1000, slot.getOrder().orElseThrow());
  }

  @Test
  void sourceControlsTheInheritedTranslationNamespace() {
    assertEquals("curiosfabric.identifier.charm",
        SlotSource.CURIOSFABRIC.translationKey("charm").orElseThrow());
    assertEquals("curios.identifier.charm",
        SlotSource.NEOFORGE_CURIOS.translationKey("charm").orElseThrow());
    assertTrue(SlotSource.TRINKETS.translationKey("charm").isEmpty());
  }

  @Test
  void thirdPartySlotsSortAfterAllNativeSlotsRegardlessOfSourceOrder() {
    SlotType nativeLate = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .order(500)
        .build();
    SlotType trinketsEarly = new SlotType.Builder("trinkets_tarot")
        .source(SlotSource.TRINKETS)
        .order(1)
        .build();
    SlotType neoEarly = new SlotType.Builder("example_slot")
        .source(SlotSource.NEOFORGE_CURIOS)
        .order(2)
        .build();
    List<ISlotType> sorted = new ArrayList<>(List.of(trinketsEarly, nativeLate, neoEarly));

    sorted.sort(ISlotType::compareTo);

    assertEquals(List.of("ring", "trinkets_tarot", "example_slot"),
        sorted.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void thirdPartyNativeMappingKeepsItsOwnInstanceKey() {
    SlotType nativeRing = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .order(160)
        .build();
    SlotType compatRing = new SlotType.Builder("neoforgecurios_example_ring")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("ring")
        .order(1)
        .build();

    assertEquals("ring", compatRing.getMappingIdentifier());
    assertFalse(nativeRing.getIdentifier().equals(compatRing.getIdentifier()));
  }

  @Test
  void upstreamSlotsMappedToDefaultsDoNotEnterTheFillQueue() {
    SlotType nativeRing = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .order(7)
        .build();
    SlotType nativeBelt = new SlotType.Builder("belt")
        .source(SlotSource.CURIOSFABRIC)
        .order(8)
        .build();
    SlotType externalRing = new SlotType.Builder("neoforgecurios_example_ring")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("ring")
        .order(40)
        .build();
    SlotType firstAwa = new SlotType.Builder("trinkets_example_awa")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("awa")
        .order(5)
        .build();
    SlotType secondAwa = new SlotType.Builder("trinkets_other_awa")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("awa")
        .order(5)
        .build();

    List<ISlotType> ordered = SlotOrdering.order(
        List.of(externalRing, nativeBelt, firstAwa, secondAwa, nativeRing));

    assertEquals(List.of("ring", "belt", "trinkets_example_awa"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void duplicateAnchorsAreLexicographicAndPushLaterAnchorsForward() {
    SlotType a = new SlotType.Builder("a")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("semantic_a")
        .order(80)
        .build();
    SlotType b = new SlotType.Builder("b")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("semantic_b")
        .order(80)
        .build();
    SlotType c = new SlotType.Builder("c")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("semantic_c")
        .order(100)
        .build();

    List<ISlotType> ordered = SlotOrdering.order(List.of(c, b, a));

    assertEquals(List.of("a", "b", "c"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void queueFillsOnlyPositionsNotClaimedByAnchors() {
    SlotType firstAnchor = new SlotType.Builder("anchor_1")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("semantic_1")
        .order(40)
        .build();
    SlotType secondAnchor = new SlotType.Builder("anchor_4")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("semantic_4")
        .order(100)
        .build();
    SlotType thirdAnchor = new SlotType.Builder("anchor_7")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("semantic_7")
        .order(160)
        .build();
    SlotType farAnchor = new SlotType.Builder("anchor_500")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("semantic_500")
        .order(10020)
        .build();
    List<SlotType> queuedSlots = new ArrayList<>();
    for (int index = 0; index < 8; index++) {
      queuedSlots.add(new SlotType.Builder("queue_" + index)
          .source(SlotSource.TRINKETS)
          .mappingIdentifier("queue_" + index)
          .order(1)
          .build());
    }
    List<ISlotType> slots = new ArrayList<>(queuedSlots);
    slots.addAll(List.of(farAnchor, thirdAnchor, firstAnchor, secondAnchor));

    List<ISlotType> ordered = SlotOrdering.order(slots);

    assertEquals(List.of("queue_0", "anchor_1", "queue_1", "queue_2", "anchor_4",
            "queue_3", "queue_4", "anchor_7", "queue_5", "queue_6", "queue_7",
            "anchor_500"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void trinketsThirdPartyOrderIsDiscoveryQueuePositionNotAnAnchor() {
    SlotType nativeRing = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .order(0)
        .build();
    SlotType neoAnchor = new SlotType.Builder("neoforgecurios_example")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("example")
        .order(80)
        .build();
    SlotType lowOrderTrinket = new SlotType.Builder("trinkets_signature")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("trinkets_signature")
        .order(1)
        .build();

    List<ISlotType> ordered = SlotOrdering.order(
        List.of(lowOrderTrinket, neoAnchor, nativeRing));

    assertEquals(List.of("ring", "trinkets_signature", "neoforgecurios_example"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void neoForgeImcSlotWithAnOrdinaryIdentifierStillUsesItsAnchor() {
    SlotType nativeRing = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .order(0)
        .build();
    SlotType imcSlot = new SlotType.Builder("example_imc")
        .source(SlotSource.NEOFORGE_CURIOS)
        .order(80)
        .build();

    List<ISlotType> ordered = SlotOrdering.order(List.of(imcSlot, nativeRing));

    assertEquals(List.of("ring", "example_imc"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void neoForgeSlotMappedToCuriosDefaultIsIgnoredEvenWithAnOrder() {
    SlotType neoRing = new SlotType.Builder("ring")
        .source(SlotSource.NEOFORGE_CURIOS)
        .order(160)
        .build();
    SlotType thirdPartyAnchor = new SlotType.Builder("neoforgecurios_example")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("example")
        .order(80)
        .build();

    List<ISlotType> ordered = SlotOrdering.order(List.of(thirdPartyAnchor, neoRing));

    assertEquals(List.of("neoforgecurios_example"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void duplicateMappedTrinketSlotIsRemovedAfterOrdering() {
    SlotType nativeRing = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .order(0)
        .build();
    SlotType nativeBelt = new SlotType.Builder("belt")
        .source(SlotSource.CURIOSFABRIC)
        .order(2)
        .build();
    SlotType mappedTrinket = new SlotType.Builder("trinkets_custom_ring")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("ring")
        .order(1)
        .build();

    List<ISlotType> ordered =
        SlotOrdering.order(List.of(nativeBelt, mappedTrinket, nativeRing));

    assertEquals(List.of("ring", "belt"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void slotsWithoutExplicitOrderEnterTheQueueInsteadOfBecomingAnchors() {
    SlotType explicitAnchor = new SlotType.Builder("anchor")
        .source(SlotSource.CURIOSFABRIC)
        .order(2)
        .build();
    SlotType curiosWithoutOrder = new SlotType.Builder("curios_queue")
        .source(SlotSource.CURIOSFABRIC)
        .build();
    SlotType neoWithoutOrder = new SlotType.Builder("neo_queue")
        .source(SlotSource.NEOFORGE_CURIOS)
        .build();

    List<ISlotType> ordered =
        SlotOrdering.order(List.of(explicitAnchor, neoWithoutOrder, curiosWithoutOrder));

    assertEquals(List.of("curios_queue", "neo_queue", "anchor"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void fillQueueOrdersSourcesAfterCuriosFabricDefaults() {
    SlotType anchor = new SlotType.Builder("anchor")
        .source(SlotSource.CURIOSFABRIC)
        .mappingIdentifier("explicit_anchor")
        .order(0)
        .build();
    SlotType defaultNecklace = new SlotType.Builder("necklace")
        .source(SlotSource.CURIOSFABRIC)
        .order(60)
        .build();
    SlotType defaultHead = new SlotType.Builder("head")
        .source(SlotSource.CURIOSFABRIC)
        .order(40)
        .build();
    SlotType curiosQueue = new SlotType.Builder("curios_queue")
        .source(SlotSource.CURIOSFABRIC)
        .build();
    SlotType neoQueue = new SlotType.Builder("neo_queue")
        .source(SlotSource.NEOFORGE_CURIOS)
        .build();
    SlotType trinketsQueue = new SlotType.Builder("trinkets_queue")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("trinkets_queue")
        .build();

    List<ISlotType> ordered = SlotOrdering.order(
        List.of(trinketsQueue, neoQueue, curiosQueue, defaultNecklace, anchor, defaultHead));

    assertEquals(List.of("anchor", "head", "necklace", "curios_queue", "neo_queue",
            "trinkets_queue"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void duplicateMappingsAreRemovedAndFollowingTypesAreCompacted() {
    SlotType firstRing = new SlotType.Builder("first_ring")
        .source(SlotSource.CURIOSFABRIC)
        .mappingIdentifier("ring")
        .order(3)
        .build();
    SlotType secondRing = new SlotType.Builder("second_ring")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("ring")
        .order(120)
        .build();
    SlotType belt = new SlotType.Builder("belt")
        .source(SlotSource.CURIOSFABRIC)
        .order(7)
        .build();
    SlotType hand = new SlotType.Builder("hand")
        .source(SlotSource.CURIOSFABRIC)
        .order(8)
        .build();

    List<ISlotType> ordered =
        SlotOrdering.order(List.of(hand, secondRing, belt, firstRing));

    assertEquals(List.of("first_ring", "belt", "hand"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void slotTypeTableDoesNotExpandSizeIntoRepeatedTypeEntries() {
    SlotType hand = new SlotType.Builder("hand")
        .source(SlotSource.CURIOSFABRIC)
        .order(0)
        .build();
    SlotType ring = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .order(1)
        .size(3)
        .build();
    SlotType head = new SlotType.Builder("head")
        .source(SlotSource.CURIOSFABRIC)
        .order(2)
        .build();

    List<ISlotType> ordered = SlotOrdering.order(List.of(head, ring, hand));

    assertEquals(List.of("hand", "ring", "head"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
    assertEquals(3, ordered.get(1).getSize());
  }

  @Test
  void curiosFabricOrderIsTheDirectNativeAnchorPosition() {
    SlotType directAnchor = new SlotType.Builder("native_anchor")
        .source(SlotSource.CURIOSFABRIC)
        .order(4)
        .build();
    List<ISlotType> slots = new ArrayList<>();
    slots.add(directAnchor);
    for (int index = 0; index < 4; index++) {
      slots.add(new SlotType.Builder("queue_" + index)
          .source(SlotSource.TRINKETS)
          .mappingIdentifier("queue_" + index)
          .order(1)
          .build());
    }

    List<ISlotType> ordered = SlotOrdering.order(slots);

    assertEquals(List.of("queue_0", "queue_1", "queue_2", "queue_3", "native_anchor"),
        ordered.stream().map(ISlotType::getIdentifier).toList());
  }

  @Test
  void neoForgeOrderIsTransformedToDenseNativePositions() {
    assertEquals(0, SlotOrdering.transformedOrder(20));
    assertEquals(1, SlotOrdering.transformedOrder(40));
    assertEquals(7, SlotOrdering.transformedOrder(160));
    assertEquals(49, SlotOrdering.transformedOrder(1000));
    assertEquals(499, SlotOrdering.transformedOrder(9999));
  }
}
