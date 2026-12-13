package dev.arakiel.curiosfabric;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ArchitectureSeparationTest {

  @Test
  void coreDoesNotReferenceCompatibilityImplementation() throws Exception {
    Path root = Path.of("src/main/java/dev/arakiel/curiosfabric");
    try (var files = Files.walk(root)) {
      for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
        String source = Files.readString(file, StandardCharsets.UTF_8);
        assertFalse(source.contains("dev.arakiel.curiosfabric.compat"), file.toString());
      }
    }
  }
}
