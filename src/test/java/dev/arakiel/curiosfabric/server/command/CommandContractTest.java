package dev.arakiel.curiosfabric.server.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.CommandDispatcher;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosApi;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.flag.FeatureFlags;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CommandContractTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void commandAndModIdUseCuriosFabricNamespace() {
    assertEquals("curiosfabric", CuriosFabricCommand.COMMAND_NAME);
    assertEquals("curiosfabric", CuriosApi.MODID);
    assertEquals("curiosfabric", CuriosFabricConstants.MOD_ID);
  }

  @Test
  void publicPackageNoLongerExposesTheOldCuriosRoot() {
    assertThrows(ClassNotFoundException.class,
        () -> Class.forName("dev.arakiel.curios.Curios"));
    assertThrows(ClassNotFoundException.class,
        () -> Class.forName("dev.arakiel.curios.server.command.CuriosCommand"));
  }

  @Test
  void replaceCommandExposesEveryForgeCuriosItemSource() {
    CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
    CuriosFabricCommand.register(dispatcher,
        CommandBuildContext.simple(
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY),
            FeatureFlags.DEFAULT_FLAGS));

    var root = dispatcher.getRoot().getChild("curiosfabric");
    assertNotNull(root);
    var destination = root.getChild("replace").getChild("slot")
        .getChild("index").getChild("player");
    assertNotNull(destination);
    assertNotNull(destination.getChild("with"));

    var from = destination.getChild("from");
    assertNotNull(from);
    assertNotNull(from.getChild("block"));
    assertNotNull(from.getChild("entity-vanilla"));
    assertNotNull(from.getChild("entity-curios"));
  }
}
