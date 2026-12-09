package dev.arakiel.curiosfabric.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.slottype.SlotType;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;

class SlotLanguageTest {

  @Test
  void neoforgeSlotsPreferTheInheritedCuriosNamespace() {
    assertEquals("curios.identifier.charm",
        SlotLanguage.theoreticalKey("charm", SlotSource.NEOFORGE_CURIOS));
  }

  @Test
  void bridgedSlotsDoNotFallBackAcrossLanguageNamespaces() {
    assertEquals("curiosfabric.identifier.charm",
        SlotLanguage.theoreticalKey("charm", SlotSource.CURIOSFABRIC));
  }

  @Test
  void neoforgeMappingBuildsTheTranslationKeyWithoutLosingItsSource() {
    ISlotType slot = new SlotType.Builder("neoforgecurios_example_awa")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("awa")
        .build();

    assertEquals("curios.identifier.awa", SlotLanguage.theoreticalKey(slot));
  }

  @Test
  void independentSlotIdentifierResolvesItsOwnSourceAfterSync() {
    ISlotType slot = new SlotType.Builder("neoforgecurios_example_awa")
        .source(SlotSource.NEOFORGE_CURIOS)
        .mappingIdentifier("awa")
        .build();
    ListTag sync = new ListTag();
    sync.add(slot.writeNbt());
    CuriosSlotManager.applySyncPacket(sync);
    try {
      assertEquals("curios.identifier.awa",
          SlotLanguage.translationKey("neoforgecurios_example_awa"));
      assertEquals("curios.identifier.awa", SlotLanguage.translationKey("awa"));
    } finally {
      CuriosSlotManager.applySyncPacket(new ListTag());
    }
  }

  @Test
  void trinketsFallbackNeverUsesTheCuriosFabricNamespace() {
    ISlotType slot = new SlotType.Builder("trinkets_example_custom")
        .source(SlotSource.TRINKETS)
        .mappingIdentifier("trinkets_custom")
        .build();

    assertTrue(SlotLanguage.theoreticalKey(slot).startsWith("trinkets.slot."));
  }
}
