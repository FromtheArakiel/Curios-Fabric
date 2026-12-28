package dev.arakiel.curiosfabric.api.extensions;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.common.extension.CuriosExtensions;

/**
 * An interface for defining additional behavior for curio slots. Registration occurs in {@link
 * RegisterCuriosExtensionsEvent}.
 */
public interface ICurioSlotExtension {

  ICurioSlotExtension DEFAULT = new ICurioSlotExtension() {
  };

  /**
   * Gets the current {@link ICurioSlotExtension} instance associated with a given slot identifier,
   * or a default non-operational instance if none is found.
   *
   * @param id The slot identifier
   * @return The associated slot extension instance
   */
  static ICurioSlotExtension from(String id) {
    return CuriosExtensions.SLOT_EXTENSIONS.getOrDefault(id, DEFAULT);
  }

  /**
   * Gets the {@link ItemStack} to display for a given {@link SlotContext}.
   *
   * <p>This is only fired on the logical client, and will override the rendering for the stack that
   * is normally found in the inventory. This has no effect on the functionality of those stacks,
   * only the rendering of the stack in the slot on the screen.
   *
   * @param slotContext  The slot context for the slot being rendered
   * @param defaultStack The default stack that is to be rendered from the slot's container
   * @return The stack to be rendered in the slot
   */
  default ItemStack getDisplayStack(SlotContext slotContext, ItemStack defaultStack) {
    return defaultStack;
  }

  default List<Component> getSlotTooltip(
      SlotContext slotContext, List<Component> tooltips, TooltipFlag tooltipFlag) {
    return tooltips;
  }
}
