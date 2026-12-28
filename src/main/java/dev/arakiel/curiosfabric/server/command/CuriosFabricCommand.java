package dev.arakiel.curiosfabric.server.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import dev.arakiel.curiosfabric.common.slottype.SlotTypeMetadata;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.CuriosResources;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.common.data.CuriosEntityManager;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.slottype.SlotOrdering;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncCurios;

public class CuriosFabricCommand {

  public static final String COMMAND_NAME = "curiosfabric";
  private static final Identifier COMMAND = CuriosResources.resource("command");

  public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                              CommandBuildContext buildContext) {

    LiteralArgumentBuilder<CommandSourceStack> curiosFabricCommand =
        Commands.literal(COMMAND_NAME)
        .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));

    curiosFabricCommand.then(Commands.literal("list").executes(context -> {
      List<String> ordered = SlotOrdering.order(CuriosSlotManager.SERVER.getSlots().values()).stream()
          .map(slot -> slot.getIdentifier() + "(" + SlotTypeMetadata.source(slot).id() + ")")
          .toList();
      context.getSource().sendSuccess(
          () -> Component.literal("order: " + String.join(" -> ", ordered)),
          false);

      Map<String, Set<String>> map = new HashMap<>();

      for (Map.Entry<String, Set<String>> entry : CuriosSlotManager.SERVER.getModsFromSlots()
          .entrySet()) {
        map.computeIfAbsent(entry.getKey(), (k) -> new HashSet<>()).addAll(entry.getValue());
      }

      for (Map.Entry<String, Set<String>> entry : CuriosEntityManager.SERVER.getModsFromSlots()
          .entrySet()) {
        map.computeIfAbsent(entry.getKey(), (k) -> new HashSet<>()).addAll(entry.getValue());
      }

      for (Map.Entry<String, Set<String>> entry : map.entrySet()) {
        context.getSource().sendSuccess(
            () -> Component.literal(entry.getKey() + " - " + String.join(", ", entry.getValue())),
            false);
      }
      return Command.SINGLE_SUCCESS;
    }));

    curiosFabricCommand.then(Commands.literal("replace").then(
        Commands.argument("slot", CurioArgumentType.slot()).then(
            Commands.argument("index", IntegerArgumentType.integer()).then(
                Commands.argument("player", EntityArgument.player()).then(
                    Commands.literal("with").then(
                        Commands.argument("item", ItemArgument.item(buildContext)).executes(
                                context -> replaceItemForPlayer(context.getSource(),
                                                                EntityArgument.getPlayer(context,
                                                                                         "player"),
                                                                CurioArgumentType.getSlot(context,
                                                                                          "slot"),
                                                                IntegerArgumentType.getInteger(context,
                                                                                               "index"),
                                                                ItemArgument.getItem(context, "item")))
                            .then(
                                Commands.argument("count", IntegerArgumentType.integer()).executes(
                                    context -> replaceItemForPlayer(context.getSource(),
                                                                    EntityArgument.getPlayer(
                                                                        context, "player"),
                                                                    CurioArgumentType.getSlot(
                                                                        context, "slot"),
                                                                    IntegerArgumentType.getInteger(
                                                                        context, "index"),
                                                                    ItemArgument.getItem(context,
                                                                                         "item"),
                                                                    IntegerArgumentType.getInteger(
                                                                        context, "count"))))))))));

    curiosFabricCommand.then(Commands.literal("set").then(
        Commands.argument("slot", CurioArgumentType.slot()).then(
            Commands.argument("player", EntityArgument.player()).executes(
                context -> setSlotsForPlayer(context.getSource(),
                                             EntityArgument.getPlayer(context, "player"),
                                             CurioArgumentType.getSlot(context, "slot"), 1)).then(
                Commands.argument("amount", IntegerArgumentType.integer()).executes(
                    context -> setSlotsForPlayer(context.getSource(),
                                                 EntityArgument.getPlayer(context, "player"),
                                                 CurioArgumentType.getSlot(context, "slot"),
                                                 IntegerArgumentType.getInteger(context,
                                                                                "amount")))))));

    curiosFabricCommand.then(Commands.literal("add").then(
        Commands.argument("slot", CurioArgumentType.slot()).then(
            Commands.argument("player", EntityArgument.player()).executes(
                context -> growSlotForPlayer(context.getSource(),
                                             EntityArgument.getPlayer(context, "player"),
                                             CurioArgumentType.getSlot(context, "slot"), 1)).then(
                Commands.argument("amount", IntegerArgumentType.integer()).executes(
                    context -> growSlotForPlayer(context.getSource(),
                                                 EntityArgument.getPlayer(context, "player"),
                                                 CurioArgumentType.getSlot(context, "slot"),
                                                 IntegerArgumentType.getInteger(context,
                                                                                "amount")))))));

    curiosFabricCommand.then(Commands.literal("remove").then(
        Commands.argument("slot", CurioArgumentType.slot()).then(
            Commands.argument("player", EntityArgument.player()).executes(
                context -> shrinkSlotForPlayer(context.getSource(),
                                               EntityArgument.getPlayer(context, "player"),
                                               CurioArgumentType.getSlot(context, "slot"), 1)).then(
                Commands.argument("amount", IntegerArgumentType.integer()).executes(
                    context -> shrinkSlotForPlayer(context.getSource(),
                                                   EntityArgument.getPlayer(context, "player"),
                                                   CurioArgumentType.getSlot(context, "slot"),
                                                   IntegerArgumentType.getInteger(context,
                                                                                  "amount")))))));

    curiosFabricCommand.then(Commands.literal("clear").then(
        Commands.argument("player", EntityArgument.player()).executes(
            context -> clearSlotsForPlayer(context.getSource(),
                                           EntityArgument.getPlayer(context, "player"), "")).then(
            Commands.argument("slot", CurioArgumentType.slot()).executes(
                context -> clearSlotsForPlayer(context.getSource(),
                                               EntityArgument.getPlayer(context, "player"),
                                               CurioArgumentType.getSlot(context, "slot"))))));

    curiosFabricCommand.then(Commands.literal("drop").then(
        Commands.argument("player", EntityArgument.player()).executes(
            context -> dropSlotsForPlayer(context.getSource(),
                                          EntityArgument.getPlayer(context, "player"), "")).then(
            Commands.argument("slot", CurioArgumentType.slot()).executes(
                context -> dropSlotsForPlayer(context.getSource(),
                                              EntityArgument.getPlayer(context, "player"),
                                              CurioArgumentType.getSlot(context, "slot"))))));

    curiosFabricCommand.then(Commands.literal("reset").then(
        Commands.argument("player", EntityArgument.player()).executes(
            context -> resetSlotsForPlayer(context.getSource(),
                                           EntityArgument.getPlayer(context, "player")))));

    dispatcher.register(curiosFabricCommand);
  }

  private static int replaceItemForPlayer(CommandSourceStack source, ServerPlayer player,
                                          String slot, int index, ItemInput item)
      throws CommandSyntaxException {
    return replaceItemForPlayer(source, player, slot, index, item, 1);
  }

  private static int replaceItemForPlayer(CommandSourceStack source, ServerPlayer player,
                                          String slot, int index, ItemInput item, int count)
      throws CommandSyntaxException {
    ItemStack stack = item.createItemStack(count);
    CuriosApi.getCuriosInventory(player)
        .ifPresent(handler -> handler.setEquippedCurio(slot, index, stack));
    source.sendSuccess(() -> Component.translatable("commands.curiosfabric.replace.success", slot,
                                                    player.getDisplayName(),
                                                    stack.getDisplayName()), true);
    return Command.SINGLE_SUCCESS;
  }

  private static int setSlotsForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                       String slot, int amount) {
    CuriosApi.getCuriosInventory(playerMP)
        .flatMap(handler -> handler.getStacksHandler(slot))
        .ifPresent(stacksHandler -> {
          int currentSize = stacksHandler.getSlots();
          double difference = amount - currentSize;
          AttributeModifier modifier = stacksHandler.getModifiers().get(COMMAND);
          if (modifier != null) {
            difference += modifier.amount();
            stacksHandler.removeModifier(COMMAND);
          }
          stacksHandler.addPermanentModifier(new AttributeModifier(
              COMMAND, difference, AttributeModifier.Operation.ADD_VALUE));
        });
    source.sendSuccess(() -> Component.translatable("commands.curiosfabric.set.success", slot,
                                                    CuriosApi.getCuriosInventory(playerMP)
                                                        .flatMap(handler -> handler.getStacksHandler(slot))
                                                        .map(ICurioStacksHandler::getSlots)
                                                        .orElse(0),
                                                    playerMP.getDisplayName()),
                       true);
    return Command.SINGLE_SUCCESS;
  }

  private static int growSlotForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                       String slot, int amount) {
    if (accumulateSlotModifier(playerMP, slot, amount)) {
      source.sendSuccess(() -> Component.translatable(
          "commands.curiosfabric.add.success", amount, slot, playerMP.getDisplayName()), true);
    }
    return Command.SINGLE_SUCCESS;
  }

  private static int shrinkSlotForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                         String slot, int amount) {
    if (accumulateSlotModifier(playerMP, slot, -amount)) {
      source.sendSuccess(() -> Component.translatable(
          "commands.curiosfabric.remove.success", amount, slot, playerMP.getDisplayName()), true);
    }
    return Command.SINGLE_SUCCESS;
  }

  private static boolean accumulateSlotModifier(
      ServerPlayer player, String slot, int amount) {
    return CuriosApi.getCuriosInventory(player)
        .flatMap(handler -> handler.getStacksHandler(slot))
        .map(stacks -> {
          double target = amount;
          AttributeModifier modifier = stacks.getModifiers().get(COMMAND);
          if (modifier != null) {
            target += modifier.amount();
            stacks.removeModifier(COMMAND);
          }
          stacks.addPermanentModifier(new AttributeModifier(
              COMMAND, target, AttributeModifier.Operation.ADD_VALUE));
          return true;
        })
        .orElse(false);
  }

  private static int dropSlotsForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                        String slot) {

    CuriosApi.getCuriosInventory(playerMP).ifPresent(handler -> {
      Map<String, ICurioStacksHandler> curios = handler.getCurios();

      if (!slot.isEmpty() && curios.get(slot) != null) {
        drop(curios.get(slot), playerMP);
      } else {

        for (String id : curios.keySet()) {
          drop(curios.get(id), playerMP);
        }
      }
    });

    if (slot.isEmpty()) {
      source.sendSuccess(() -> Component.translatable("commands.curiosfabric.dropAll.success",
                                                      playerMP.getDisplayName()), true);
    } else {
      source.sendSuccess(() -> Component.translatable("commands.curiosfabric.drop.success", slot,
                                                      playerMP.getDisplayName()), true);
    }
    return Command.SINGLE_SUCCESS;
  }

  private static void drop(ICurioStacksHandler stacksHandler, ServerPlayer serverPlayer) {

    for (int i = 0; i < stacksHandler.getSlots(); i++) {
      ItemStack stack1 = stacksHandler.getStacks().getStackInSlot(i);
      stacksHandler.getStacks().setStackInSlot(i, ItemStack.EMPTY);
      ItemStack stack2 = stacksHandler.getCosmeticStacks().getStackInSlot(i);
      stacksHandler.getCosmeticStacks().setStackInSlot(i, ItemStack.EMPTY);

      if (!stack1.isEmpty()) {
        serverPlayer.drop(stack1, true, Prediction.SERVER_ONLY);
      }

      if (!stack2.isEmpty()) {
        serverPlayer.drop(stack2, true, Prediction.SERVER_ONLY);
      }
    }
  }

  private static int clearSlotsForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                         String slot) {

    CuriosApi.getCuriosInventory(playerMP).ifPresent(handler -> {
      Map<String, ICurioStacksHandler> curios = handler.getCurios();

      if (!slot.isEmpty() && curios.get(slot) != null) {
        clear(curios.get(slot));
      } else {

        for (String id : curios.keySet()) {
          clear(curios.get(id));
        }
      }
    });

    if (slot.isEmpty()) {
      source.sendSuccess(() -> Component.translatable("commands.curiosfabric.clearAll.success",
                                                      playerMP.getDisplayName()), true);
    } else {
      source.sendSuccess(() -> Component.translatable("commands.curiosfabric.clear.success", slot,
                                                      playerMP.getDisplayName()), true);
    }
    return Command.SINGLE_SUCCESS;
  }

  private static int resetSlotsForPlayer(CommandSourceStack source, ServerPlayer playerMP) {
    CuriosApi.getCuriosInventory(playerMP).ifPresent(handler -> {
      handler.reset();
      NetworkHandler.sendToTrackingAndSelf(playerMP,
                                           new SPacketSyncCurios(playerMP.getId(),
                                                                 handler.getCurios()));
    });
    source.sendSuccess(
        () -> Component.translatable("commands.curiosfabric.reset.success", playerMP.getDisplayName()),
        true);
    return Command.SINGLE_SUCCESS;
  }

  private static void clear(ICurioStacksHandler stacksHandler) {

    for (int i = 0; i < stacksHandler.getSlots(); i++) {
      stacksHandler.getStacks().setStackInSlot(i, ItemStack.EMPTY);
      stacksHandler.getCosmeticStacks().setStackInSlot(i, ItemStack.EMPTY);
    }
  }
}
