package dev.arakiel.curiosfabric.compat.modules.neoforgecurios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.compat.contribution.render.RendererQuery;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class NeoforgeCuriosRendererArgumentsTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void rendererArgumentsKeepTheCuriosFabricContextForTheFacadeToConvertOnce() {
    SlotContext context = new SlotContext("back", null, 2, false, true);
    Object[] shared = {
        "model", "layerParent", "pose", "buffer", 7, "entity",
        1.0F, 2.0F, 3.0F, 4.0F, 5.0F, 6.0F};
    RendererQuery query = new RendererQuery(
        SlotSource.NEOFORGE_CURIOS, ItemStack.EMPTY, context, shared, true);

    Object[] arguments = NeoforgeCuriosBridge.rendererArguments(query);

    assertSame(context, arguments[1]);
    assertEquals("pose", arguments[2]);
    assertEquals("layerParent", arguments[3]);
    assertEquals(1.0F, arguments[6]);
    assertEquals(12, arguments.length);
  }
}
