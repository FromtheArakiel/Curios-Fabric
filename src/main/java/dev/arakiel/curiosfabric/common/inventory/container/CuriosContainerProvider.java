package dev.arakiel.curiosfabric.common.inventory.container;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import dev.arakiel.curiosfabric.common.CuriosFabricConfig;

public class CuriosContainerProvider implements MenuProvider {

  @Nonnull
  @Override
  public Component getDisplayName() {
    return Component.translatable("container.crafting");
  }

  @Nullable
  @Override
  public AbstractContainerMenu createMenu(int i, @Nonnull Inventory playerInventory,
                                          @Nonnull Player playerEntity) {
    return CuriosFabricConfig.SERVER.value().enableLegacyMenu
        ? new CuriosContainer(i, playerInventory)
        : new CuriosTabMenu(i, playerInventory, 0);
  }
}
