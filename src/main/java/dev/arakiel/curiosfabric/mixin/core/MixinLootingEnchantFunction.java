package dev.arakiel.curiosfabric.mixin.core;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootingEnchantFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import dev.arakiel.curiosfabric.mixin.CuriosUtilMixinHooks;

@Mixin(LootingEnchantFunction.class)
public class MixinLootingEnchantFunction {

  @ModifyVariable(
      method = "run",
      at = @At(
          value = "INVOKE_ASSIGN",
          target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;"
              + "getMobLooting(Lnet/minecraft/world/entity/LivingEntity;)I"),
      index = 4)
  private int curios$applyLooting(int looting, ItemStack stack, LootContext context) {
    return looting + CuriosUtilMixinHooks.getLootingLevel(context);
  }
}
