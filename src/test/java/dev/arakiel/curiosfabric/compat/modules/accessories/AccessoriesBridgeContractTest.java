package dev.arakiel.curiosfabric.compat.modules.accessories;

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

class AccessoriesBridgeContractTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void rendererArgumentsUseAccessoriesParameterOrder() {
    SlotContext context = new SlotContext("accessories_focus", null, 2, false, true);
    Object[] shared = {
        "model", "layerParent", "pose", "buffer", 7, "entity",
        1.0F, 2.0F, 3.0F, 4.0F, 5.0F, 6.0F};
    RendererQuery query = new RendererQuery(
        SlotSource.ACCESSORIES, ItemStack.EMPTY, context, shared, true);
    Object reference = new Object();

    Object[] arguments = AccessoriesBridge.rendererArguments(query, reference);

    assertSame(query.stack(), arguments[0]);
    assertSame(reference, arguments[1]);
    assertEquals("pose", arguments[2]);
    assertEquals("model", arguments[3]);
    assertEquals("buffer", arguments[4]);
    assertEquals(7, arguments[5]);
    assertEquals(1.0F, arguments[6]);
    assertEquals(12, arguments.length);
  }

  @Test
  void descriptorQueuesAtFortyWithoutAnchorsOrDirectAliases() {
    AccessoriesBridge bridge = new AccessoriesBridge();

    assertEquals(SlotSource.ACCESSORIES, bridge.descriptor().source());
    assertEquals(40, bridge.descriptor().queueRank());
  }
}
