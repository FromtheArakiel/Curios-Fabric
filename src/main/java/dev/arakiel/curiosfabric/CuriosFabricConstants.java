package dev.arakiel.curiosfabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CuriosFabricConstants {

  /** The namespace of this mod: assets, data ({@code data/curiosfabric/...}), registries, channels. */
  public static final String MOD_ID = "curiosfabric";
  /**
   * Upstream data and tag namespace consumed by the NeoForge Curios compatibility module.
   */
  public static final String NEOFORGE_CURIOS_DATA_NAMESPACE = "curios";
  public static final String MOD_NAME = "Curios Fabric";
  public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

  /** True on the physical client. */
  public static final boolean IS_CLIENT = detectClientEnvironment();

  private static boolean detectClientEnvironment() {
    try {
      return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    } catch (Throwable ignored) {
      return false;
    }
  }

  private CuriosFabricConstants() {
  }
}
