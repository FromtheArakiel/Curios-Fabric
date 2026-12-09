package dev.arakiel.curiosfabric.compat.modules.accessories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.compat.modules.accessories.discovery.AccessoriesNativeMappings;
import org.junit.jupiter.api.Test;

class AccessoriesNativeMappingsTest {

  @Test
  void fixedNativeMappingsMatchTheApprovedSemanticTable() {
    assertEquals("head", AccessoriesNativeMappings.nativeId("hat"));
    assertEquals("head", AccessoriesNativeMappings.nativeId("face"));
    assertEquals("back", AccessoriesNativeMappings.nativeId("cape"));
    assertEquals("back", AccessoriesNativeMappings.nativeId("back"));
    assertEquals("hands", AccessoriesNativeMappings.nativeId("hand"));
    assertEquals("bracelet", AccessoriesNativeMappings.nativeId("wrist"));
    assertEquals("belt", AccessoriesNativeMappings.nativeId("belt"));
    assertEquals("charm", AccessoriesNativeMappings.nativeId("charm"));
  }

  @Test
  void unmappedBodyPartSlotsStayAccessoriesOwned() {
    assertFalse(AccessoriesNativeMappings.isNative("shoes"));
    assertFalse(AccessoriesNativeMappings.isNative("anklet"));
    assertNull(AccessoriesNativeMappings.nativeId("thirdparty:focus"));
    assertTrue(AccessoriesNativeMappings.builtInNames().contains("shoes"));
    assertTrue(AccessoriesNativeMappings.builtInNames().contains("anklet"));
  }

  @Test
  void vanillaArmorIntegrationSlotsAreIgnored() {
    assertTrue(AccessoriesNativeMappings.isIgnored("accessories:head"));
    assertTrue(AccessoriesNativeMappings.isIgnored("accessories:chest"));
    assertTrue(AccessoriesNativeMappings.isIgnored("accessories:legs"));
    assertTrue(AccessoriesNativeMappings.isIgnored("accessories:feet"));
    assertTrue(AccessoriesNativeMappings.isIgnored("accessories:animal_body"));
    assertFalse(AccessoriesNativeMappings.isIgnored("thirdparty:head"));
  }
}
