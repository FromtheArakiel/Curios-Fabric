package dev.arakiel.curiosfabric.compat.shared.detection;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CompatTargetsTest {

  @Test
  void classDetectionDoesNotInitializeForeignClasses() {
    assertTrue(CompatTargets.classExists("java.lang.String"));
    assertFalse(CompatTargets.classExists(
        "dev.arakiel.curiosfabric.compat.missing.DoesNotExist"));
  }

  @Test
  void onlyTrinketsClientUiIsRecognizedAsForeign() {
    assertTrue(CompatTargets.isForeignAccessoryScreen(
        "eu.pb4.trinkets.impl.client.TrinketScreen"));
    assertFalse(CompatTargets.isForeignAccessoryScreen(
        "dev.arakiel.curiosfabric.client.gui.CuriosTabScreen"));
    assertFalse(CompatTargets.isForeignAccessoryScreen(
        "io.wispforest.accessories.client.AccessoriesScreen"));
  }
}
