package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import eu.pb4.trinkets.impl.slots.SlotTypeImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Materializes a complete upstream slot type from Trinkets' raw slot JSON. */
@Mixin(targets = "eu.pb4.trinkets.impl.data.SlotLoader$SlotData", remap = false)
public interface TrinketSlotDataAccessor {

  @Invoker("create")
  SlotTypeImpl curiosfabric$create(String group, String slot);
}
