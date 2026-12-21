package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reads Trinkets' loaded group definitions without exposing private implementation types. */
@Mixin(targets = "eu.pb4.trinkets.impl.data.SlotLoader", remap = false)
public interface TrinketSlotLoaderAccessor {

  @Invoker("getSlots")
  Map<String, Object> curiosfabric$getLoadedSlots();
}
