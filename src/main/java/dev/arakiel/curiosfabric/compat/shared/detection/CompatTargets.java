package dev.arakiel.curiosfabric.compat.shared.detection;

import dev.arakiel.gemini.integration.GeminiIntegrations;

/**
 * Detection of the accessory implementations that this mod takes over.
 *
 * <p>Nothing here links against those mods: everything is done through mod ids and class names, so
 * the class is always loadable and simply reports "absent" when a target is missing.</p>
 */
public final class CompatTargets {

  /** The mod id of Trinkets. */
  public static final String TRINKETS = "trinkets";
  /** The platform mod id used by Trinkets 4 while retaining the legacy alias. */
  public static final String TRINKETS_UPDATED = "trinkets_updated";
  /** Package of Trinkets' client side. */
  public static final String TRINKETS_CLIENT_PACKAGE = "eu.pb4.trinkets";

  private CompatTargets() {
  }

  /** {@code true} when Trinkets is present. */
  public static boolean isTrinketsLoaded() {
    return GeminiIntegrations.hasActiveIntegration(TRINKETS)
        || GeminiIntegrations.isModLoaded(TRINKETS)
        || GeminiIntegrations.isModLoaded(TRINKETS_UPDATED)
        || classExists("eu.pb4.trinkets.api.TrinketsApi");
  }

  /**
   * {@code true} when the screen belongs to another accessory implementation and should therefore
   * never be shown: Curios is the only accessory UI in this installation.
   *
   * @param className The fully qualified class name of the screen
   */
  public static boolean isForeignAccessoryScreen(String className) {

    if (className == null || className.startsWith("dev.arakiel.curiosfabric")) {
      return false;
    }
    return className.startsWith(TRINKETS_CLIENT_PACKAGE);
  }

  /** {@code true} when a class is present on the current class loader. */
  public static boolean classExists(String className) {

    try {
      Class.forName(className, false, CompatTargets.class.getClassLoader());
      return true;
    } catch (Throwable throwable) {
      return false;
    }
  }

  /** Loads a class without initializing it, or {@code null} when it is absent. */
  public static Class<?> loadClass(String className) {

    try {
      return Class.forName(className, false, CompatTargets.class.getClassLoader());
    } catch (Throwable throwable) {
      return null;
    }
  }
}
