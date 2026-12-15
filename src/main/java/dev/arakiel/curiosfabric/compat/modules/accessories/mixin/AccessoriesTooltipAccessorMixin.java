package dev.arakiel.curiosfabric.compat.modules.accessories.mixin;

import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the tooltip component that identifies Accessories' icon-only inventory button. */
@Mixin(Tooltip.class)
public interface AccessoriesTooltipAccessorMixin {

  @Accessor("message")
  Component curiosfabric$getMessage();
}
