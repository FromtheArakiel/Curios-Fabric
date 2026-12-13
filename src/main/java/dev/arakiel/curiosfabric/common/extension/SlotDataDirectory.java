package dev.arakiel.curiosfabric.common.extension;

import dev.arakiel.curiosfabric.api.type.SlotSource;

/** A data-directory owned by an upstream-originated slot source. */
public record SlotDataDirectory(String path, SlotSource source, boolean nativeMapping) {

  public SlotDataDirectory {
    if (path == null || path.isBlank() || source == null) {
      throw new IllegalArgumentException("slot data directory fields must not be blank");
    }
  }
}
