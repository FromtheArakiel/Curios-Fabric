package dev.arakiel.curiosfabric.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import java.util.Optional;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.slottype.SlotType;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;

class SlotLanguageTest {

  @Test
  void neoforgeSlotsPreferTheInheritedCuriosNamespace() {
    assertEquals("curios.identifier.charm",
        SlotLanguage.theoreticalKey("charm", SlotSource.FORGE_CURIOS));
  }

  @Test
  void bridgedSlotsDoNotFallBackAcrossLanguageNamespaces() {
    assertEquals("curiosfabric.identifier.charm",
        SlotLanguage.theoreticalKey("charm", SlotSource.CURIOSFABRIC));
  }

  @Test
  void neoforgeMappingBuildsTheTranslationKeyWithoutLosingItsSource() {
    ISlotType slot = new SlotType.Builder("forgecurios_example_awa")
        .source(SlotSource.FORGE_CURIOS)
        .mappingIdentifier("awa")
        .build();

    assertEquals("curios.identifier.awa", SlotLanguage.theoreticalKey(slot));
  }

  @Test
  void independentSlotIdentifierResolvesItsOwnSourceAfterSync() {
    ISlotType slot = new SlotType.Builder("forgecurios_example_awa")
        .source(SlotSource.FORGE_CURIOS)
        .mappingIdentifier("awa")
        .build();
    ListTag sync = new ListTag();
    sync.add(slot.writeNbt());
    CuriosSlotManager.applySyncPacket(sync);
    try {
      assertEquals("curios.identifier.awa",
          SlotLanguage.translationKey("forgecurios_example_awa"));
      assertEquals("curios.identifier.awa", SlotLanguage.translationKey("awa"));
    } finally {
      CuriosSlotManager.applySyncPacket(new ListTag());
    }
  }

  @Test
  void modifierHeadersPreferAnExistingNativeKey() {
    ISlotType slot = new SlotType.Builder("ring")
        .source(SlotSource.CURIOSFABRIC)
        .mappingIdentifier("ring")
        .build();

    assertEquals("curiosfabric.modifiers.ring",
        SlotLanguage.modifierTranslationKey(
            "ring", Optional.of(slot), key -> key.equals("curiosfabric.modifiers.ring")));
  }

  @Test
  void modifierHeadersReturnNoUpstreamKeyWhenNoneMatches() {
    ISlotType slot = new SlotType.Builder("custom")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("custom")
        .build();

    assertNull(SlotLanguage.modifierTranslationKey(
        "custom", Optional.of(slot), key -> false));
  }

}
