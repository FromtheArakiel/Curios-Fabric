package dev.arakiel.curiosfabric.compat.modules.trinkets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.compat.modules.neoforgecurios.discovery.NeoforgeCuriosNativeMappings;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class TrinketSlotMappingTest {

  @Test
  void nativeTrinketsSlotsUseSemanticCuriosSlots() {
    assertEquals("head", TrinketsCompat.curiosSlotId("head/face"));
    assertEquals("head", TrinketsCompat.curiosSlotId("head/hat"));
    assertEquals("hands", TrinketsCompat.curiosSlotId("offhand/glove"));
    assertEquals("ring", TrinketsCompat.curiosSlotId("hand/ring"));
  }

  @Test
  void thirdPartySlotPathsDropTheBodyGroupAndAppendTheSlotName() {
    assertEquals("trinkets_example_custom_slot",
        TrinketsCompat.curiosSlotId("example/custom_slot"));
    assertEquals("trinkets_custom_slot",
        TrinketsCompat.curiosMappingId("example/custom_slot"));
  }

  @Test
  void thirdPartySlotPathsProduceStableCuriosIds() {
    assertEquals("trinkets_example_custom_slot",
        TrinketsCompat.curiosSlotId("example/custom_slot"));
    assertEquals("trinkets_example_custom_slot",
        TrinketsCompat.curiosSlotId("Example//Custom Slot"));
  }

  @Test
  void translatedNamesComeFromTheOriginalTrinketsSlotPath() {
    assertEquals("trinkets.slot.life.amulet",
        TrinketsCompat.translationKeyForPath("life/amulet"));
  }

  @Test
  void customTrinketsPredicatesArePreservedInsteadOfCollapsedToTag() {
    assertEquals(
        Set.of(ResourceLocation.fromNamespaceAndPath("trinkets", "tag"),
            ResourceLocation.fromNamespaceAndPath("example", "special")),
        TrinketsCompat.parsePredicates(List.of("trinkets:tag", "example:special")));
  }

  @Test
  void curioSlotUsesEveryOriginalValidatorPredicate() {
    ResourceLocation custom = ResourceLocation.fromNamespaceAndPath("example", "special");
    TrinketsCompat.TrinketSlot slot = new TrinketsCompat.TrinketSlot(
        "example/custom", "trinkets_example_custom", "trinkets_example_custom",
        false, 0, 1, ResourceLocation.fromNamespaceAndPath("trinkets", "slot/empty"),
        Set.of(custom), Set.of(), Set.of(), ICurio.DropRule.DEFAULT);

    assertTrue(TrinketsCompat.createSlotType(slot).getValidators().contains(custom));
  }

  @Test
  void transformedTrinketsTexturePathsBecomeCuriosSpriteIds() {
    assertEquals(ResourceLocation.fromNamespaceAndPath("tarotcards", "slot/tarot"),
        TrinketsCompat.normalizeIcon(
            ResourceLocation.fromNamespaceAndPath("tarotcards", "textures/slot/tarot.png")));
  }

  @Test
  void thirdPartyTrinketsSlotsAllowRenderToggling() {
    TrinketsCompat.TrinketSlot slot =
        trinketSlot("tarotcards/tarot", "trinkets_tarotcards_tarot");

    assertTrue(TrinketsCompat.createSlotType(slot).canToggleRendering());
  }

  @Test
  void neoforgeNativeMappingsRemainExplicitAndDoNotCaptureThirdPartyIds() {
    assertEquals("ring", NeoforgeCuriosNativeMappings.nativeId("ring"));
    assertNull(NeoforgeCuriosNativeMappings.nativeId("example_custom"));
  }

  @Test
  void lifecycleRefreshKeepsMappingsMissingFromAnIncompleteSnapshot() {
    TrinketsCompat.TrinketSlot builtIn = trinketSlot("hand/ring", "ring");
    TrinketsCompat.TrinketSlot tarot = trinketSlot("tarotcards/tarot", "trinkets_tarot");
    Map<String, TrinketsCompat.TrinketSlot> previous = new LinkedHashMap<>();
    previous.put(builtIn.path(), builtIn);
    previous.put(tarot.path(), tarot);

    Map<String, TrinketsCompat.TrinketSlot> incomplete = Map.of(builtIn.path(), builtIn);
    Map<String, TrinketsCompat.TrinketSlot> merged =
        TrinketsCompat.mergeSlotMappings(previous, incomplete, false);

    assertEquals(2, merged.size());
    assertSame(tarot, merged.get("tarotcards/tarot"));
  }

  @Test
  void authoritativeReloadRemovesSlotsNoLongerPresent() {
    TrinketsCompat.TrinketSlot builtIn = trinketSlot("hand/ring", "ring");
    TrinketsCompat.TrinketSlot tarot = trinketSlot("tarotcards/tarot", "trinkets_tarot");

    Map<String, TrinketsCompat.TrinketSlot> reloaded = TrinketsCompat.mergeSlotMappings(
        Map.of(builtIn.path(), builtIn, tarot.path(), tarot),
        Map.of(builtIn.path(), builtIn), true);

    assertEquals(Map.of("hand/ring", builtIn), reloaded);
  }

  private static TrinketsCompat.TrinketSlot trinketSlot(String path, String curiosId) {
    return new TrinketsCompat.TrinketSlot(path, curiosId, curiosId, false, 0, 1,
        ResourceLocation.fromNamespaceAndPath("trinkets", "slot/empty"),
        Set.of(), Set.of(), Set.of(), ICurio.DropRule.DEFAULT);
  }
}
