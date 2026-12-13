package dev.arakiel.curiosfabric.compat;

import dev.arakiel.curiosfabric.common.extension.CurioExtension;
import dev.arakiel.curiosfabric.common.extension.CurioExtensionProvider;

public final class CurioCompatExtensionProvider implements CurioExtensionProvider {

  @Override
  public String id() {
    return "curiosfabric-compat";
  }

  @Override
  public CurioExtension create() {
    return new CurioCompatExtension();
  }
}
