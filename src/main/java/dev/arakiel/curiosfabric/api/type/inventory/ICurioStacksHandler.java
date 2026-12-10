package dev.arakiel.curiosfabric.api.type.inventory;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;

public interface ICurioStacksHandler {

  IDynamicStackHandler getStacks();

  IDynamicStackHandler getCosmeticStacks();

  NonNullList<Boolean> getRenders();

  default boolean canToggleRendering() {
    return true;
  }

  default ICurio.DropRule getDropRule() {
    return ICurio.DropRule.DEFAULT;
  }

  int getSlots();

  boolean isVisible();

  boolean hasCosmetic();

  CompoundTag serializeNBT();

  void deserializeNBT(CompoundTag nbt);

  String getIdentifier();

  Map<UUID, AttributeModifier> getModifiers();

  Set<AttributeModifier> getPermanentModifiers();

  Set<AttributeModifier> getCachedModifiers();

  Collection<AttributeModifier> getModifiersByOperation(Operation operation);

  void addTransientModifier(AttributeModifier modifier);

  void addPermanentModifier(AttributeModifier modifier);

  void removeModifier(UUID uuid);

  void clearModifiers();

  void clearCachedModifiers();

  void copyModifiers(ICurioStacksHandler other);

  void update();

  CompoundTag getSyncTag();

  void applySyncTag(CompoundTag tag);

  @Deprecated
  int getSizeShift();

  @Deprecated
  void grow(int amount);

  @Deprecated
  void shrink(int amount);
}
