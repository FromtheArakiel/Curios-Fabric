package dev.arakiel.curiosfabric.platform;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CuriosSlotTypes;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Services {

  public static final Platform CURIOS = new Platform();

  private Services() {
  }

  /**
   * Fabric implementation of the small set of vanilla checks used by Curios item hooks.
   */
  public static final class Platform {

    private static final TagKey<Item> PIGLIN_LOVED =
        TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("piglin_loved"));
    private static final TagKey<Item> FREEZE_IMMUNE_WEARABLES =
        TagKey.create(Registries.ITEM,
            Identifier.withDefaultNamespace("freeze_immune_wearables"));

    public Map<String, ISlotType> getItemStackSlots(
        ItemStack stack, @Nullable LivingEntity livingEntity) {
      return livingEntity != null
          ? CuriosSlotTypes.getItemSlotTypes(stack, livingEntity)
          : CuriosSlotTypes.getItemSlotTypes(stack, CuriosFabricConstants.IS_CLIENT);
    }

    public boolean makesPiglinsNeutral(ItemStack stack, LivingEntity livingEntity) {
      return stack.is(PIGLIN_LOVED)
          || stack.is(Items.GOLD_INGOT)
          || stack.is(Items.GOLD_NUGGET);
    }

    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity livingEntity) {
      return stack.is(FREEZE_IMMUNE_WEARABLES) || stack.is(Items.LEATHER_BOOTS);
    }

    public boolean isEnderMask(ItemStack stack, Player player, Enderman enderMan) {
      return stack.is(Items.CARVED_PUMPKIN);
    }
  }
}
