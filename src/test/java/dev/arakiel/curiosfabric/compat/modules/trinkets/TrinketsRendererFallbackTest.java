package dev.arakiel.curiosfabric.compat.modules.trinkets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class TrinketsRendererFallbackTest {

  @Test
  void nativeSlotPathsMapToAccessoriesBodySlotsForRendering() {
    assertEquals("hat", TrinketsCompat.rendererFallbackSlotForPath("head/hat"));
    assertEquals("face", TrinketsCompat.rendererFallbackSlotForPath("head/face"));
    assertEquals("necklace",
        TrinketsCompat.rendererFallbackSlotForPath("chest/necklace"));
    assertEquals("back", TrinketsCompat.rendererFallbackSlotForPath("chest/back"));
    assertEquals("ring", TrinketsCompat.rendererFallbackSlotForPath("hand/ring"));
    assertEquals("hand", TrinketsCompat.rendererFallbackSlotForPath("offhand/glove"));
    assertEquals("belt", TrinketsCompat.rendererFallbackSlotForPath("legs/belt"));
  }

  @Test
  void unknownTrinketsGroupsDoNotInventABodySlot() {
    assertNull(TrinketsCompat.rendererFallbackSlotForPath("tarotcards/tarot"));
  }
}
