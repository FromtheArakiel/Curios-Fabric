package dev.arakiel.curiosfabric.common.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.common.slottype.SlotType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.TestBootstrap;

class CuriosStacksResourceHandlerMaxStackTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    TestBootstrap.bootStrap();
  }

  @Test
  void itemStackLimitIsUsedForEquippedCurios() {
    ExposedHandler handler = new ExposedHandler();

    assertEquals(16, handler.limit(new ItemStack(Items.ENDER_PEARL)));
  }

  private static final class ExposedHandler extends CuriosStacksResourceHandler {
    private ExposedHandler() {
      super(new SlotType.Builder("ring").size(1).build(), null, false);
    }

    private int limit(ItemStack stack) {
      return getStackLimit(0, stack);
    }
  }
}
