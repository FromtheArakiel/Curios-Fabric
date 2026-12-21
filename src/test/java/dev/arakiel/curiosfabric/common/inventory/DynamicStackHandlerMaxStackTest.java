package dev.arakiel.curiosfabric.common.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.api.SlotContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.TestBootstrap;

class DynamicStackHandlerMaxStackTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    TestBootstrap.bootStrap();
  }

  @Test
  void itemStackLimitIsUsedForEquippedCurios() {
    ExposedHandler handler = new ExposedHandler();

    assertEquals(16, handler.limit(new ItemStack(Items.ENDER_PEARL)));
  }

  private static final class ExposedHandler extends DynamicStackHandler {
    private ExposedHandler() {
      super(1, index -> new SlotContext("ring", null, index, false, true));
    }

    private int limit(ItemStack stack) {
      return getStackLimit(0, stack);
    }
  }
}
