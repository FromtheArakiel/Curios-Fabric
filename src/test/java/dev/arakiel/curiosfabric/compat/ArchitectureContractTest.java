package dev.arakiel.curiosfabric.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArchitectureContractTest {

  private static final List<Path> CENTRAL_PATHS = List.of(
      Path.of("src/main/java/dev/arakiel/curiosfabric/compat/CompatibilityRuntime.java"),
      Path.of("src/main/java/dev/arakiel/curiosfabric/compat/core"),
      Path.of("src/main/java/dev/arakiel/curiosfabric/compat/contribution"),
      Path.of("src/main/java/dev/arakiel/curiosfabric/compat/engine"));

  @Test
  void centralCompatibilityCodeDoesNotReferenceConcreteUpstreamImplementations()
      throws Exception {
    for (Path root : CENTRAL_PATHS) {
      List<Path> files = Files.isDirectory(root)
          ? Files.walk(root).filter(path -> path.toString().endsWith(".java")).toList()
          : List.of(root);
      for (Path file : files) {
        String source = Files.readString(file, StandardCharsets.UTF_8);
        assertFalse(source.contains("dev.emi."), file.toString());
        assertFalse(source.contains("top.theillusivec4."), file.toString());
        assertFalse(source.contains("io.wispforest.accessories"), file.toString());
      }
    }
  }

  @Test
  void oldCompatibilityRootsAreNotPresentInSourceTree() {
    assertFalse(Files.exists(
        Path.of("src/main/java/dev/arakiel/curiosfabric/compat/api")));
    assertFalse(Files.exists(
        Path.of("src/main/java/dev/arakiel/curiosfabric/compat/bridge")));
    assertFalse(Files.exists(
        Path.of("src/main/java/dev/arakiel/curiosfabric/compat/trinkets")));
    assertFalse(Files.exists(
        Path.of("src/main/java/dev/arakiel/curiosfabric/compat/neoforgecurios")));
  }

  @Test
  void bridgesDoNotImportSiblingBridgeImplementations() throws Exception {
    Path moduleRoot = Path.of("src/main/java/dev/arakiel/curiosfabric/compat/modules");
    assertSiblingIsolation(moduleRoot.resolve("trinkets"), "neoforgecurios");
    assertSiblingIsolation(moduleRoot.resolve("neoforgecurios"), "trinkets");
  }

  private static void assertSiblingIsolation(Path bridgeRoot, String sibling) throws Exception {
    try (var files = Files.walk(bridgeRoot)) {
      for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
        String source = Files.readString(file, StandardCharsets.UTF_8);
        assertFalse(source.contains(".modules." + sibling + "."), file.toString());
      }
    }
  }
}
