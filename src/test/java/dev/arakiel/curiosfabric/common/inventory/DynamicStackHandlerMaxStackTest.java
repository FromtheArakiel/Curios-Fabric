package dev.arakiel.curiosfabric.common.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DynamicStackHandlerMaxStackTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void bridgeStackLimitIsUsedForEquippedCurios() {
    CuriosApi.registerCurio(Items.BARRIER, new ICurioItem() {
      @Override
      public int getMaxStackSize(ItemStack stack) {
        return 3;
      }
    });
    ExposedHandler handler = new ExposedHandler();

    assertEquals(3, handler.limit(new ItemStack(Items.BARRIER)));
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
