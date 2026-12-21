package dev.arakiel.curiosfabric.common;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.CurioAttributeModifiers;
import dev.arakiel.curiosfabric.api.CuriosDataComponents;
import dev.arakiel.curiosfabric.api.CuriosResources;
import dev.arakiel.curiosfabric.api.common.loot.SetCurioAttributesFunction;
import dev.arakiel.curiosfabric.common.inventory.container.CuriosContainer;
import dev.arakiel.curiosfabric.common.inventory.container.CuriosTabMenu;
import dev.arakiel.curiosfabric.common.util.Deferred;
import dev.arakiel.curiosfabric.common.util.EquipCurioTrigger;
import dev.arakiel.curiosfabric.server.command.CurioArgumentType;

/** Registry bootstrap for the Fabric core. */
public class CuriosFabricRegistry {

  public static final Deferred<ArgumentTypeInfo<?, ?>> CURIO_SLOT_ARGUMENT = new Deferred<>();
  public static final Deferred<MenuType<CuriosContainer>> CURIO_MENU = new Deferred<>();
  public static final Deferred<MenuType<CuriosTabMenu>> CURIO_TAB_MENU = new Deferred<>();
  public static final Deferred<MapCodec<SetCurioAttributesFunction>> CURIO_ATTRIBUTES =
      new Deferred<>();
  public static final Deferred<EquipCurioTrigger> EQUIP_TRIGGER = new Deferred<>();

  public static final DataComponentType<CurioAttributeModifiers> CURIO_ATTRIBUTE_MODIFIERS =
      CuriosDataComponents.ATTRIBUTE_MODIFIERS;

  private CuriosFabricRegistry() {
  }

  private static Identifier id(String path) {
    return Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, path);
  }

  public static void init() {
    if (BuiltInRegistries.DATA_COMPONENT_TYPE
        .getResourceKey(CuriosDataComponents.ATTRIBUTE_MODIFIERS).isEmpty()) {
      Registry.register(
          BuiltInRegistries.DATA_COMPONENT_TYPE,
          CuriosResources.resource("attribute_modifiers"),
          CuriosDataComponents.ATTRIBUTE_MODIFIERS);
    }

    SingletonArgumentInfo<CurioArgumentType> slotArgument =
        SingletonArgumentInfo.contextFree(CurioArgumentType::slot);
    ArgumentTypeInfos.register(BuiltInRegistries.COMMAND_ARGUMENT_TYPE,
        CuriosResources.MOD_ID + ":slot_type", CurioArgumentType.class, slotArgument);
    CURIO_SLOT_ARGUMENT.set(slotArgument);

    MenuType<CuriosContainer> menuType =
        new MenuType<>(CuriosContainer::new, FeatureFlags.VANILLA_SET);
    CURIO_MENU.set(menuType);
    Registry.register(BuiltInRegistries.MENU, id("curios_container"), menuType);

    ExtendedMenuType<CuriosTabMenu, Integer> tabMenuType =
        new ExtendedMenuType<>(CuriosTabMenu::new, ByteBufCodecs.VAR_INT);
    CURIO_TAB_MENU.set(tabMenuType);
    Registry.register(BuiltInRegistries.MENU, id("curios_tab"), tabMenuType);

    CURIO_ATTRIBUTES.set(SetCurioAttributesFunction.CODEC);
    Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, id("set_curio_attributes"),
        SetCurioAttributesFunction.CODEC);

    EQUIP_TRIGGER.set(EquipCurioTrigger.INSTANCE);
    Registry.register(BuiltInRegistries.TRIGGER_TYPES, id("equip_curio"),
        EquipCurioTrigger.INSTANCE);
  }
}
