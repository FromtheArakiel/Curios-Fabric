package dev.arakiel.curiosfabric.common.util;

import com.google.gson.JsonObject;
import java.util.List;
import net.fabricmc.fabric.api.resource.conditions.v1.ConditionJsonProvider;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import dev.arakiel.curiosfabric.CuriosFabricConstants;

/**
 * Reads and writes Fabric's {@code fabric:load_conditions} entries.
 *
 * <p>Forge's {@code ICondition} was used for this in the Forge edition. Fabric's API is not
 * applied automatically to custom reload listeners such as Curios' slot and entity managers, so the
 * check is done explicitly here.</p>
 */
public final class CuriosConditions {

  private CuriosConditions() {
  }

  /** {@code true} when the JSON object has no conditions or all of them match. */
  public static boolean matches(JsonObject object) {
    try {
      return ResourceConditions.objectMatchesConditions(object);
    } catch (RuntimeException exception) {
      CuriosFabricConstants.LOG.warn("Failed to parse the load conditions of a curio data file",
          exception);
      return false;
    }
  }

  /** Writes the conditions into the JSON object, if there are any. */
  public static void write(JsonObject object, List<ConditionJsonProvider> conditions) {

    if (conditions == null || conditions.isEmpty()) {
      return;
    }
    ConditionJsonProvider.write(object, conditions.toArray(ConditionJsonProvider[]::new));
  }
}
