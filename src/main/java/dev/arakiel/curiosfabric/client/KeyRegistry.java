package dev.arakiel.curiosfabric.client;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class KeyRegistry {

  private static final KeyMapping.Category CATEGORY =
      new KeyMapping.Category(
          Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "general"));

  public static KeyMapping openCurios =
      new KeyMapping("key.curiosfabric.open.desc", InputConstants.KEY_G,
          CATEGORY);
}
