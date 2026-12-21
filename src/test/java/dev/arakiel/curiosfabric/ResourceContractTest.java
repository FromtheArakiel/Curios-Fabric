package dev.arakiel.curiosfabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ResourceContractTest {

  private static final List<String> NATIVE_SLOT_IDS = List.of(
      "curio", "necklace", "ring", "head", "back", "belt", "body", "charm", "hands", "bracelet");

  @Test
  void everyLanguageUsesCuriosFabricTranslationKeys() throws Exception {
    assertFalse(Files.exists(Path.of("src/main/resources/assets/curios")));
    try (var files = Files.list(Path.of("src/main/resources/assets/curiosfabric/lang"))) {
      for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
          JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
          assertTrue(json.has("commands.curiosfabric.add.success"), file.toString());
          assertTrue(json.has("menu.tabs.curios"), file + " is missing the Curios tab title");
          assertTrue(json.has("gui.curiosfabric.page"), file + " is missing the page label");
          assertFalse(json.has("commands.curios.add.success"), file.toString());
          assertFalse(json.has("curios.identifier.ring"), file.toString());
          for (String slotId : NATIVE_SLOT_IDS) {
            String key = "curiosfabric.identifier." + slotId;
            assertTrue(json.has(key), file + " is missing " + key);
            assertFalse(json.get(key).getAsString().isBlank(), file + " has a blank " + key);
          }
        }
      }
    }
  }

  @Test
  void fabricMetadataRequiresGeminiAndUsesTheNewEntrypoint() throws Exception {
    String metadata = Files.readString(
        Path.of("src/main/resources/fabric.mod.json"), StandardCharsets.UTF_8);

    assertTrue(metadata.contains("\"gemini\": \">=2.0.0\""));
    assertTrue(metadata.contains("\"curiosfabric:inventory\""));
    assertTrue(metadata.contains("\"curiosfabric\": []"));
    assertFalse(metadata.contains("\"curios\": []"));
  }

  @Test
  void universalCurioSlotIsNotAssignedToPlayersByDefault() throws Exception {
    String playerData = Files.readString(
        Path.of("src/main/resources/data/curiosfabric/curiosfabric/entities/player.json"),
        StandardCharsets.UTF_8);
    JsonObject json = JsonParser.parseString(playerData).getAsJsonObject();

    assertFalse(json.getAsJsonArray("slots").asList().stream()
        .anyMatch(element -> element.getAsString().equals("curio")));
    assertTrue(Files.exists(
        Path.of("src/main/resources/data/curiosfabric/curiosfabric/slots/curio.json")));
  }

  @Test
  void tabResourcesMatchGeminiSpriteAndL2TabsLayouts() throws Exception {
    Path textureRoot = Path.of(
        "src/main/resources/assets/curiosfabric/textures/gui");
    for (int rows = 3; rows <= 6; rows++) {
      BufferedImage image = ImageIO.read(
          textureRoot.resolve("container/curios_tab_" + rows + ".png").toFile());
      assertTrue(image != null, "Missing tab background for " + rows + " rows");
      assertEquals(256, image.getWidth());
      assertEquals(256, image.getHeight());
    }

    BufferedImage icon = ImageIO.read(
        textureRoot.resolve("sprites/tab/curios.png").toFile());
    assertTrue(icon != null, "Missing Curios tab icon");
    assertEquals(16, icon.getWidth());
    assertEquals(16, icon.getHeight());

    for (String state : List.of(
        "previous", "next", "previous_hover", "next_hover",
        "previous_disabled", "next_disabled")) {
      BufferedImage pageButton = ImageIO.read(
          textureRoot.resolve("curios/page/" + state + ".png").toFile());
      assertTrue(pageButton != null, "Missing page button resource: " + state);
      assertEquals(10, pageButton.getWidth());
      assertEquals(11, pageButton.getHeight());
    }
  }
}
