package dev.arakiel.curiosfabric.client;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class KeyRegistry {

  private static final KeyMapping.Category CATEGORY =
      KeyMapping.Category.register(
          Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "category"));

  public static KeyMapping openCurios =
      new KeyMapping("key.curiosfabric.open.desc", GLFW.GLFW_KEY_G,
          CATEGORY);
}
