package dev.arakiel.curiosfabric.compat.modules.forgecurios;

import dev.arakiel.gemini.integration.GeminiIntegration;

/** Optional integration marker for Forge Curios loaded through Connector. */
@GeminiIntegration(ForgeCuriosCompat.FORGE_MOD_ID)
public final class ForgeCuriosGeminiIntegration {

  public void apply() {
    // Presence is the contract; the bridge itself remains lazily initialized.
  }
}
