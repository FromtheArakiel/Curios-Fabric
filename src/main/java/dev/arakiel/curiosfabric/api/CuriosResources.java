package dev.arakiel.curiosfabric.api;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stable resource identifiers used by the public Curios contract.
 *
 * <p>Project-native data packs and public API resources use the same {@code curiosfabric}
 * namespace. Upstream resource namespaces are owned by compatibility modules instead of changing
 * this core contract.</p>
 */
public class CuriosResources {

  public static final String MOD_ID = CuriosFabricConstants.MOD_ID;
  public static final String MOD_NAME = "Curios API";
  public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

  public static Identifier resource(String path) {
    return Identifier.fromNamespaceAndPath(MOD_ID, path);
  }
}
