package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes one Trinkets group's raw slot-data map. */
@Mixin(targets = "eu.pb4.trinkets.impl.data.SlotLoader$GroupData", remap = false)
public interface TrinketGroupDataAccessor {

  @Accessor("slots")
  Map<String, Object> curiosfabric$getSlots();
}
