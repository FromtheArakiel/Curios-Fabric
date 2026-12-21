package dev.arakiel.curiosfabric.server.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosApi;
import org.junit.jupiter.api.Test;

class CommandContractTest {

  @Test
  void commandAndModIdUseCuriosFabricNamespace() {
    assertEquals("curiosfabric", CuriosFabricCommand.COMMAND_NAME);
    assertEquals("curiosfabric", CuriosApi.MODID);
    assertEquals("curiosfabric", dev.arakiel.curiosfabric.api.CuriosResources.MOD_ID);
    assertEquals("curiosfabric", CuriosFabricConstants.MOD_ID);
  }

  @Test
  void publicPackageNoLongerExposesTheOldCuriosRoot() {
    assertThrows(ClassNotFoundException.class,
        () -> Class.forName("dev.arakiel.curios.Curios"));
    assertThrows(ClassNotFoundException.class,
        () -> Class.forName("dev.arakiel.curios.server.command.CuriosCommand"));
  }

}
