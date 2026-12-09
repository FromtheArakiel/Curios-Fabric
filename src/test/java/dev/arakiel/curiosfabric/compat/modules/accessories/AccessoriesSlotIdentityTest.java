package dev.arakiel.curiosfabric.compat.modules.accessories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.compat.modules.accessories.discovery.AccessoriesSlotIdentity;
import dev.arakiel.curiosfabric.compat.modules.accessories.discovery.AccessoriesTranslation;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AccessoriesSlotIdentityTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void uniqueNamesProduceReadableStableIds() {
    assertEquals(
        "accessories_thirdparty_focus",
        AccessoriesSlotIdentity.uniqueId(
            "accessories_", "thirdparty:focus", Set.of()));
    assertEquals(
        "accessories_thirdparty_focus",
        AccessoriesSlotIdentity.uniqueId(
            "accessories_", "thirdparty:focus", Set.of("something_else")));
  }

  @Test
  void normalizationCollisionsDoNotSilentlyMerge() {
    String first = AccessoriesSlotIdentity.uniqueId(
        "accessories_", "thirdparty:focus", Set.of());
    String second = AccessoriesSlotIdentity.uniqueId(
        "accessories_", "thirdparty/focus", Set.of(first));

    assertNotEquals(first, second);
    assertTrue(second.startsWith("accessories_thirdparty_focus_"));
  }

  @Test
  void iconPathsAndLanguageKeysFollowUpstreamRules() {
    ResourceLocation icon = ResourceLocation.fromNamespaceAndPath(
        "thirdparty", "textures/gui/slots/focus.png");
    assertEquals(
        ResourceLocation.fromNamespaceAndPath("thirdparty", "gui/slots/focus"),
        AccessoriesSlotIdentity.normalizeIcon(icon, icon));
    assertEquals(
        ResourceLocation.fromNamespaceAndPath("thirdparty", "gui/slots/focus"),
        AccessoriesSlotIdentity.normalizeIcon(
            ResourceLocation.fromNamespaceAndPath("thirdparty", "textures/gui/slots/focus"),
            icon));
    assertEquals(
        ResourceLocation.fromNamespaceAndPath("thirdparty", "gui/slots/focus"),
        AccessoriesSlotIdentity.normalizeIcon(
            ResourceLocation.fromNamespaceAndPath("thirdparty", "gui/slots/focus.png"),
            icon));
    assertEquals(
        "accessories.slot.thirdparty.focus",
        AccessoriesTranslation.fallbackKey("thirdparty:focus"));
  }
}
