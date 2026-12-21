package dev.arakiel.curiosfabric.api.common;

import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.CurioAttributeModifiers;
import dev.arakiel.curiosfabric.api.event.CurioAttributeModifierEvent;
import dev.arakiel.curiosfabric.api.event.CuriosEventBus;

/** Common behavior which combines item data with event-driven attribute changes. */
public class CuriosCommonHooks {

  public static CurioAttributeModifiers computeModifiedAttributes(
      ItemStack stack, CurioAttributeModifiers modifiers) {
    CurioAttributeModifierEvent event = new CurioAttributeModifierEvent(stack, modifiers);
    CuriosEventBus.post(event);
    return event.build();
  }
}
