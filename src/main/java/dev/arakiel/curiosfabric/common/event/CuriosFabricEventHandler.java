package dev.arakiel.curiosfabric.common.event;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.event.CurioChangeEvent;
import dev.arakiel.curiosfabric.api.event.CurioDropsEvent;
import dev.arakiel.curiosfabric.api.event.CurioUnequipEvent;
import dev.arakiel.curiosfabric.common.event.CuriosEventBus;
import dev.arakiel.curiosfabric.api.event.DropRulesEvent;
import dev.arakiel.curiosfabric.api.type.ICuriosMenu;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;
import dev.arakiel.curiosfabric.api.type.capability.ICurio.DropRule;
import dev.arakiel.curiosfabric.api.type.capability.ICuriosItemHandler;
import dev.arakiel.curiosfabric.api.type.inventory.ICurioStacksHandler;
import dev.arakiel.curiosfabric.api.type.inventory.IDynamicStackHandler;
import dev.arakiel.curiosfabric.common.CuriosFabricConfig;
import dev.arakiel.curiosfabric.common.CuriosFabricRegistry;
import dev.arakiel.curiosfabric.common.data.CuriosEntityManager;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.inventory.CurioEquipTargeting;
import dev.arakiel.curiosfabric.common.inventory.InventoryOperationPolicy;
import dev.arakiel.curiosfabric.common.inventory.container.CuriosContainer;
import dev.arakiel.curiosfabric.common.network.NetworkHandler;
import dev.arakiel.curiosfabric.common.network.server.SPacketSetIcons;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncCurios;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncData;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncModifiers;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncStack;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncStack.HandlerType;
import dev.arakiel.curiosfabric.mixin.CuriosUtilMixinHooks;
import dev.arakiel.gemini.event.GeminiEvents;
import dev.arakiel.gemini.event.entity.player.PlayerXpPickupEvent;
import dev.arakiel.gemini.event.server.PlayerLoggedInEvent;
import dev.arakiel.gemini.event.server.PlayerLoggedOutEvent;
import dev.arakiel.gemini.event.server.ServerTickEvent;

/**
 * Server side game logic of Curios.
 *
 * <p>Every Forge event that the Forge edition subscribed to is replaced here by the matching
 * Fabric event, and where Fabric has no event the logic moved into a mixin (entity ticking,
 * experience orbs, ender masks, equipment changes and block experience). Experience orb pickup
 * uses Gemini's event bridge.</p>
 */
public class CuriosFabricEventHandler {

  public static boolean dirtyTags = false;
  private static final int MAX_SYNC_ATTEMPTS = 200;
  private static final Map<UUID, Integer> PENDING_SYNC = new ConcurrentHashMap<>();

  private CuriosFabricEventHandler() {
  }

  /** Registers every Fabric event this mod listens to. */
  public static void register() {
    GeminiEvents.listen(PlayerLoggedInEvent.class, event -> {
      if (event.getPlayer() instanceof ServerPlayer player) {
        queueSync(player);
      }
    });
    GeminiEvents.listen(PlayerLoggedOutEvent.class,
        event -> PENDING_SYNC.remove(event.getPlayer().getUUID()));
    GeminiEvents.listen(PlayerXpPickupEvent.class, CuriosFabricEventHandler::mendingPickup);
    GeminiEvents.listen(ServerTickEvent.class, event -> {
      if (event.getPhase() == ServerTickEvent.Phase.POST) {
        retryPendingSync(event.getServer());
      }
    });
    ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {

      if (success && server != null) {

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
          reloadPlayerInventory(player);
          queueSync(player);
        }
      }
    });
    EntityTrackingEvents.START_TRACKING.register(
        (trackedEntity, player) -> playerStartTracking(player, trackedEntity));
    // Respawning (or changing dimension) replaces the player entity on both sides, and the client
    // builds a brand new LocalPlayer without any curios data. Without a fresh sync the panel is
    // empty and every later per slot update is dropped because the client has no slot handlers.
    //
    // The sync is deferred to the next server tick. Fabric fires the world change event from
    // ServerPlayer#setServerLevel, which vanilla calls at the very start of the join sequence -
    // before the login packet that puts the client into the play phase - so syncing inline would
    // send play phase payloads too early.
    ServerPlayerEvents.AFTER_RESPAWN.register(
        (oldPlayer, newPlayer, alive) -> deferSync(newPlayer));
    ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
        (player, origin, destination) -> deferSync(player));
    ServerLivingEntityEvents.AFTER_DEATH.register(CuriosFabricEventHandler::playerDrops);
    UseItemCallback.EVENT.register(CuriosFabricEventHandler::curioRightClick);
  }

  private static void handleDrops(
      String identifier,
      LivingEntity livingEntity,
      List<Tuple<Predicate<ItemStack>, DropRule>> dropRules,
      NonNullList<Boolean> renders,
      IDynamicStackHandler stacks,
      boolean cosmetic,
      Collection<ItemEntity> drops,
      List<PendingDrop> pendingDrops,
      boolean keepInventory,
      DamageSource source,
      boolean recentlyHit) {
    for (int i = 0; i < stacks.getSlots(); i++) {
      ItemStack stack = stacks.getStackInSlot(i);
      SlotContext slotContext =
          new SlotContext(
              identifier, livingEntity, i, cosmetic, renders.size() > i && renders.get(i));

      if (!stack.isEmpty()) {
        DropRule dropRuleOverride = null;

        for (Tuple<Predicate<ItemStack>, DropRule> override : dropRules) {

          if (override.getA().test(stack)) {
            dropRuleOverride = override.getB();
          }
        }
        DropRule dropRule = dropRuleOverride != null ? dropRuleOverride :
            CuriosApi.getCurio(stack).map(curio -> curio
                .getDropRule(slotContext, source, 0, recentlyHit)).orElse(DropRule.DEFAULT);

        if (dropRule == DropRule.DEFAULT) {
          dropRule =
              CuriosApi.getSlot(identifier, livingEntity.level())
                  .map(ISlotType::getDropRule)
                  .orElse(DropRule.DEFAULT);
        }

        if ((dropRule == DropRule.DEFAULT && keepInventory) || dropRule == DropRule.ALWAYS_KEEP) {
          continue;
        }

        ItemEntity dropped = null;
        if (!EnchantmentHelper.hasVanishingCurse(stack)
            && dropRule != DropRule.DESTROY) {
          dropped = getDroppedItem(stack.copy(), livingEntity);
          drops.add(dropped);
        }
        pendingDrops.add(new PendingDrop(stacks, i, stack.copy(), dropped));
      }
    }
  }

  private static ItemEntity getDroppedItem(ItemStack droppedItem, LivingEntity livingEntity) {
    double d0 = livingEntity.getY() - 0.30000001192092896D + livingEntity.getEyeHeight();
    ItemEntity entityitem =
        new ItemEntity(livingEntity.level(), livingEntity.getX(), d0, livingEntity.getZ(),
            droppedItem);
    entityitem.setPickUpDelay(40);
    float f = livingEntity.level().random.nextFloat() * 0.5F;
    float f1 = livingEntity.level().random.nextFloat() * ((float) Math.PI * 2F);
    entityitem.setDeltaMovement((-Mth.sin(f1) * f), 0.20000000298023224D, (Mth.cos(f1) * f));
    return entityitem;
  }

  private static void queueSync(ServerPlayer player) {
    PENDING_SYNC.putIfAbsent(player.getUUID(), 0);
    syncPlayer(player);
  }

  private static void reloadPlayerInventory(ServerPlayer player) {
    CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
      Tag tag = handler.writeTag();
      handler.readTag(tag);
    });
  }

  /** Sends the slot/entity data, the equipped curios and the icons to a player. */
  private static boolean syncPlayer(ServerPlayer player) {

    try {
      boolean sent = syncPlayerUnchecked(player);
      if (sent) {
        PENDING_SYNC.remove(player.getUUID());
      }
      return sent;
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.warn("Failed to sync the curios inventory to {}",
          player.getScoreboardName(), throwable);
      return false;
    }
  }

  /** Re-syncs a player immediately before opening a menu that contains dynamic curio slots. */
  public static boolean syncBeforeOpen(ServerPlayer player) {
    return syncPlayer(player);
  }

  /** Runs {@link #syncPlayer(ServerPlayer)} on the next server tick. */
  private static void deferSync(ServerPlayer player) {
    net.minecraft.server.MinecraftServer server = player.getServer();

    if (server != null) {
      PENDING_SYNC.putIfAbsent(player.getUUID(), 0);
      server.execute(() -> syncPlayer(player));
    }
  }

  private static boolean syncPlayerUnchecked(ServerPlayer player) {
    List<Object> payloads = new ArrayList<>();
    payloads.add(
        new SPacketSyncData(CuriosSlotManager.getSyncPacket(),
            CuriosEntityManager.getSyncPacket()));
    CuriosApi.getCuriosInventory(player)
        .ifPresent(
            handler -> {
              // A freshly created entity never had its slot structure built, because the capability
              // is only initialised while it deserialises something. Without this the very first
              // join of a new world sent an empty map to the client, which discarded every curio
              // slot and made the panel unusable until the world was left and entered again.
              if (handler.getCurios().isEmpty()) {
                handler.reset();
              }
              payloads.add(new SPacketSyncCurios(player.getId(), handler.getCurios()));

              if (player.containerMenu instanceof ICuriosMenu curiosContainer) {
                curiosContainer.resetSlots();
              }
            });
    payloads.add(createIcons(player));
    return NetworkHandler.sendBundle(player, payloads);
  }

  private static SPacketSetIcons createIcons(ServerPlayer player) {
    Collection<ISlotType> slotTypes = CuriosApi.getPlayerSlots(player).values();
    Map<String, ResourceLocation> icons = new HashMap<>();
    slotTypes.forEach(type -> icons.put(type.getIdentifier(), type.getIcon()));
    return new SPacketSetIcons(icons);
  }

  private static void retryPendingSync(net.minecraft.server.MinecraftServer server) {
    if (PENDING_SYNC.isEmpty()) {
      return;
    }
    for (UUID playerId : PENDING_SYNC.keySet()) {
      ServerPlayer player = server.getPlayerList().getPlayer(playerId);
      if (player == null) {
        PENDING_SYNC.remove(playerId);
        continue;
      }
      if (syncPlayer(player)) {
        continue;
      }
      int attempts = PENDING_SYNC.merge(playerId, 1, Integer::sum);
      if (attempts >= MAX_SYNC_ATTEMPTS) {
        PENDING_SYNC.remove(playerId);
        CuriosFabricConstants.LOG.warn(
            "Gave up syncing curios to {} after {} Gemini handshake attempts",
            player.getScoreboardName(), attempts);
      }
    }
  }

  private static void mendingPickup(PlayerXpPickupEvent event) {
    if (!(event.getPlayer() instanceof ServerPlayer serverPlayer)
        || serverPlayer.takeXpDelay != 0) {
      return;
    }
    Optional<ItemStack> maybeStack = CuriosUtilMixinHooks.findMendingCurio(serverPlayer);
    if (maybeStack.isEmpty()) {
      return;
    }
    ItemStack stack = maybeStack.get();
    int amount = event.getAmount();
    int toRepair = Math.min(amount * 2, stack.getDamageValue());
    serverPlayer.takeXpDelay = 2;
    serverPlayer.take(event.getOrb(), 1);
    stack.setDamageValue(stack.getDamageValue() - toRepair);
    int remaining = amount - toRepair / 2;
    if (remaining > 0) {
      serverPlayer.giveExperiencePoints(remaining);
    }
    event.getOrb().discard();
    event.setCanceled(true);
  }

  private static void playerStartTracking(ServerPlayer player, Entity target) {

    if (target instanceof LivingEntity livingBase) {
      CuriosApi.getCuriosInventory(livingBase)
          .ifPresent(handler -> NetworkHandler.sendToPlayer(player,
              new SPacketSyncCurios(target.getId(), handler.getCurios())));
    }
  }

  private static void playerDrops(LivingEntity livingEntity, DamageSource source) {

    if (!livingEntity.isSpectator()) {
      CuriosApi.getCuriosInventory(livingEntity)
          .ifPresent(
              handler -> {
                Collection<ItemEntity> curioDrops = new ArrayList<>();
                List<PendingDrop> pendingDrops = new ArrayList<>();
                Map<String, ICurioStacksHandler> curios = handler.getCurios();
                boolean recentlyHit = livingEntity.getLastHurtByMob() != null
                    || livingEntity.getKillCredit() != null;
                DropRulesEvent dropRulesEvent =
                    new DropRulesEvent(livingEntity, handler, source, 0, recentlyHit);
                CuriosEventBus.post(dropRulesEvent);
                List<Tuple<Predicate<ItemStack>, DropRule>> dropRules =
                    dropRulesEvent.getOverrides();
                boolean keepInventory = false;

                if (livingEntity instanceof Player) {
                  keepInventory =
                      livingEntity.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);

                  CuriosFabricConfig.KeepCurios keepCurios =
                      CuriosFabricConfig.SERVER.value().keepCurios;
                  if (keepCurios != CuriosFabricConfig.KeepCurios.DEFAULT) {
                    keepInventory = keepCurios == CuriosFabricConfig.KeepCurios.ON;
                  }
                }
                boolean finalKeepInventory = keepInventory;
                curios.forEach(
                    (id, stacksHandler) -> {
                      handleDrops(
                          id,
                          livingEntity,
                          dropRules,
                          stacksHandler.getRenders(),
                          stacksHandler.getStacks(),
                          false,
                          curioDrops,
                          pendingDrops,
                          finalKeepInventory,
                          source,
                          recentlyHit);
                      handleDrops(
                          id,
                          livingEntity,
                          dropRules,
                          stacksHandler.getRenders(),
                          stacksHandler.getCosmeticStacks(),
                          true,
                          curioDrops,
                          pendingDrops,
                          finalKeepInventory,
                          source,
                          recentlyHit);
                    });
                CurioDropsEvent dropsEvent =
                    CuriosEventBus.post(
                        new CurioDropsEvent(
                            livingEntity,
                            handler,
                            source,
                            curioDrops,
                            0,
                            recentlyHit));

                if (!dropsEvent.isCanceled()) {
                  completeDrops(livingEntity, curioDrops, pendingDrops);
                }
              });
    }
  }

  private static void completeDrops(LivingEntity livingEntity, Collection<ItemEntity> drops,
                                    List<PendingDrop> pendingDrops) {
    Level level = livingEntity.level();
    Set<ItemEntity> staged = new HashSet<>();

    for (PendingDrop pending : pendingDrops) {
      if (pending.entity() != null) {
        staged.add(pending.entity());
      }
      if (!ItemStack.matches(pending.handler().getStackInSlot(pending.index()), pending.stack())) {
        continue;
      }
      boolean accepted = pending.entity() == null || drops.contains(pending.entity());
      if (!InventoryOperationPolicy.shouldClearAfterDrops(false, accepted)) {
        continue;
      }
      if (pending.entity() != null) {
        if (!level.addFreshEntity(pending.entity())) {
          continue;
        }
      }
      boolean cleared = false;
      try {
        pending.handler().setStackInSlot(pending.index(), ItemStack.EMPTY);
        cleared = true;
        pending.handler().setPreviousStackInSlot(pending.index(), ItemStack.EMPTY);
      } catch (Throwable throwable) {
        if (!cleared && pending.entity() != null) {
          pending.entity().discard();
        }
        CuriosFabricConstants.LOG.warn("Failed to clear a dropped curio stack", throwable);
      }
    }

    for (ItemEntity drop : drops) {
      if (!staged.contains(drop)) {
        level.addFreshEntity(drop);
      }
    }
  }

  private record PendingDrop(IDynamicStackHandler handler, int index, ItemStack stack,
                             ItemEntity entity) {
  }

  private static InteractionResultHolder<ItemStack> curioRightClick(Player player, Level level,
                                                                    InteractionHand hand) {
    ItemStack stack = player.getItemInHand(hand);
    if (CuriosFabricConfig.isRightClickEquipBlocked(stack)) {
      return InteractionResultHolder.pass(stack);
    }
    Optional<ICurio> possibleCurio = CuriosApi.getCurio(stack);

    if (possibleCurio.isEmpty()) {
      return InteractionResultHolder.pass(stack);
    }

    return CuriosApi.getCuriosInventory(player)
        .map(
            handler -> {
              ICurio curio = possibleCurio.get();
              Map<String, ICurioStacksHandler> curios = handler.getCurios();
              List<RightClickCandidate> candidates = new ArrayList<>();

              for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {
                IDynamicStackHandler stackHandler = entry.getValue().getStacks();

                for (int i = 0; i < stackHandler.getSlots(); i++) {
                  String id = entry.getKey();
                  NonNullList<Boolean> renderStates = entry.getValue().getRenders();
                  SlotContext slotContext =
                      new SlotContext(
                          id,
                          player,
                          i,
                          false,
                          renderStates.size() > i && renderStates.get(i));

                  if (stackHandler.isItemValid(i, stack)
                      && curio.canEquipFromUse(slotContext)) {
                    ItemStack present = stackHandler.getStackInSlot(i);
                    boolean swappable = false;
                    if (!present.isEmpty()) {
                      CurioUnequipEvent unequipEvent =
                          new CurioUnequipEvent(present, slotContext);
                      CuriosEventBus.post(unequipEvent);
                      swappable = unequipEvent.getResult() != EventResult.DENY
                          && stackHandler
                          .extractItem(i, stack.getMaxStackSize(), true)
                          .getCount()
                          == stack.getCount();
                    }
                    candidates.add(new RightClickCandidate(id, stackHandler, slotContext,
                        present, swappable));
                  }
                }
              }

              Optional<RightClickCandidate> selected =
                  CurioEquipTargeting.selectRightClickTarget(candidates,
                      RightClickCandidate::identifier, candidate -> candidate.present().isEmpty(),
                      RightClickCandidate::swappable);
              if (selected.isPresent()) {
                RightClickCandidate target = selected.get();
                int slot = target.context().index();
                target.handler().setStackInSlot(slot, stack.copy());
                curio.onEquipFromUse(target.context());

                if (target.present().isEmpty()) {
                  if (!player.isCreative()) {
                    stack.shrink(stack.getCount());
                  }
                } else {
                  player.setItemInHand(hand, target.present().copy());
                }
                return InteractionResultHolder.success(stack);
              }
              return InteractionResultHolder.pass(stack);
            })
        .orElse(InteractionResultHolder.pass(stack));
  }

  /** Returns the total fortune bonus contributed by equipped curios. */
  public static int getFortuneBonus(LivingEntity entity) {
    AtomicInteger fortune = new AtomicInteger();
    CuriosApi.getCuriosInventory(entity)
        .ifPresent(
            handler -> {
              for (Map.Entry<String, ICurioStacksHandler> entry : handler.getCurios().entrySet()) {
                IDynamicStackHandler stacks = entry.getValue().getStacks();
                NonNullList<Boolean> renderStates = entry.getValue().getRenders();

                for (int i = 0; i < stacks.getSlots(); i++) {
                  SlotContext context =
                      new SlotContext(
                          entry.getKey(),
                          entity,
                          i,
                          false,
                          renderStates.size() > i && renderStates.get(i));
                  int bonus = CuriosApi.getCurio(stacks.getStackInSlot(i))
                      .map(curio -> curio.getFortuneLevel(context, null))
                      .orElse(0);

                  fortune.addAndGet(bonus);
                }
              }
            });
    return fortune.get();
  }

  private record RightClickCandidate(String identifier, IDynamicStackHandler handler,
                                     SlotContext context, ItemStack present,
                                     boolean swappable) {
  }

  static Map<UUID, Pair<Long, Boolean>> enderManMaskCache = new HashMap<>();

  /** {@code true} when the player wears a curio that acts as an ender mask. */
  public static boolean hasEnderMask(Player player,
                                     net.minecraft.world.entity.monster.EnderMan enderMan) {
    // Check cached value first
    if (enderManMaskCache.size() > 500) {
      enderManMaskCache.clear();
    }
    long gameTime = player.level().getGameTime();

    if (enderManMaskCache.containsKey(player.getUUID())) {
      var pair = enderManMaskCache.get(player.getUUID());

      if (pair.getFirst() == gameTime) {
        return pair.getSecond();
      }
    }
    boolean[] result = {false};

    CuriosApi.getCuriosInventory(player)
        .ifPresent(
            handler -> {
              all:
              for (Map.Entry<String, ICurioStacksHandler> entry : handler.getCurios().entrySet()) {
                IDynamicStackHandler stacks = entry.getValue().getStacks();

                for (int i = 0; i < stacks.getSlots(); i++) {
                  final int index = i;
                  NonNullList<Boolean> renderStates = entry.getValue().getRenders();
                  boolean hasMask =
                      CuriosApi.getCurio(stacks.getStackInSlot(i))
                          .map(
                              curio ->
                                  curio.isEnderMask(
                                      new SlotContext(
                                          entry.getKey(),
                                          player,
                                          index,
                                          false,
                                          renderStates.size() > index && renderStates.get(index)),
                                      enderMan))
                          .orElse(false);

                  if (hasMask) {
                    result[0] = true;
                    break all;
                  }
                }
              }
            });
    enderManMaskCache.put(player.getUUID(), Pair.of(gameTime, result[0]));
    return result[0];
  }

  /** The entity tick logic, called from {@code MixinEntityTick} at the end of {@code Entity#tick}. */
  public static void tick(LivingEntity livingEntity) {

    if (livingEntity instanceof Player player
        && player.containerMenu instanceof CuriosContainer curiosContainer) {
      curiosContainer.checkQuickMove();
    }
    CuriosApi.getCuriosInventory(livingEntity)
        .ifPresent(
            handler -> {
              handler.clearCachedSlotModifiers();
              handler.handleInvalidStacks();
              Map<String, ICurioStacksHandler> curios = handler.getCurios();

              for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {
                ICurioStacksHandler stacksHandler = entry.getValue();
                String identifier = entry.getKey();
                IDynamicStackHandler stackHandler = stacksHandler.getStacks();
                IDynamicStackHandler cosmeticStackHandler = stacksHandler.getCosmeticStacks();
                NonNullList<Boolean> renderStates = stacksHandler.getRenders();

                for (int i = 0; i < stacksHandler.getSlots(); i++) {
                  int index = i;
                  SlotContext slotContext =
                      new SlotContext(
                          identifier,
                          livingEntity,
                          index,
                          false,
                          renderStates.size() > index && renderStates.get(index));
                  ItemStack stack = stackHandler.getStackInSlot(index);
                  Optional<ICurio> currentCurio = CuriosApi.getCurio(stack);

                  if (!stack.isEmpty()) {
                    stack.inventoryTick(livingEntity.level(), livingEntity, -1, false);
                    currentCurio.ifPresent(curio -> curio.curioTick(slotContext));

                    if (livingEntity.level().isClientSide) {
                      currentCurio.ifPresent(curio ->
                          curio.curioAnimate(identifier, index, livingEntity));
                    }
                  }

                  if (!livingEntity.level().isClientSide) {
                    ItemStack prevStack = stackHandler.getPreviousStackInSlot(index);

                    if (!ItemStack.matches(stack, prevStack)) {
                      Optional<ICurio> prevCurio = CuriosApi.getCurio(prevStack);
                      syncCurios(
                          livingEntity,
                          stack,
                          currentCurio,
                          prevCurio,
                          identifier,
                          index,
                          false,
                          renderStates.size() > index && renderStates.get(index),
                          HandlerType.EQUIPMENT);

                      CuriosEventBus.post(
                          new CurioChangeEvent(livingEntity, identifier, index, prevStack, stack));
                      UUID uuid = CuriosApi.getSlotUuid(slotContext);
                      AttributeMap attributeMap = livingEntity.getAttributes();

                      if (!prevStack.isEmpty()) {
                          Multimap<Attribute, AttributeModifier> map =
                              CuriosApi.getAttributeModifiers(slotContext, uuid, prevStack);
                          Multimap<String, AttributeModifier> slots = HashMultimap.create();
                          Set<Attribute> toRemove = new HashSet<>();

                          for (Attribute attribute : map.keySet()) {

                            if (attribute instanceof SlotAttribute wrapper) {
                              slots.putAll(wrapper.getIdentifier(), map.get(attribute));
                              toRemove.add(attribute);
                            }
                          }

                          for (Attribute attribute : toRemove) {
                            map.removeAll(attribute);
                          }
                          map.forEach(
                              (key, value) -> {
                                AttributeInstance attInst = attributeMap.getInstance(key);

                                if (attInst != null) {
                                  attInst.removeModifier(value);
                                }
                              });
                          handler.removeSlotModifiers(slots);
                          prevCurio.ifPresent(curio -> curio.onUnequip(slotContext, stack));
                      }

                      if (!stack.isEmpty()) {
                          Multimap<Attribute, AttributeModifier> map =
                              CuriosApi.getAttributeModifiers(slotContext, uuid, stack);
                          Multimap<String, AttributeModifier> slots = HashMultimap.create();
                          Set<Attribute> toRemove = new HashSet<>();

                          for (Attribute attribute : map.keySet()) {

                            if (attribute instanceof SlotAttribute wrapper) {
                              slots.putAll(wrapper.getIdentifier(), map.get(attribute));
                              toRemove.add(attribute);
                            }
                          }

                          for (Attribute attribute : toRemove) {
                            map.removeAll(attribute);
                          }
                          map.forEach(
                              (key, value) -> {
                                AttributeInstance attInst = attributeMap.getInstance(key);

                                if (attInst != null) {
                                  attInst.addTransientModifier(value);
                                }
                              });
                          handler.addTransientSlotModifiers(slots);
                          currentCurio.ifPresent(curio -> curio.onEquip(slotContext, prevStack));

                          if (livingEntity instanceof ServerPlayer serverPlayer) {
                            CuriosFabricRegistry.EQUIP_TRIGGER
                                .get()
                                .trigger(slotContext, serverPlayer, stack,
                                    (ServerLevel) serverPlayer.level(), serverPlayer.getX(),
                                    serverPlayer.getY(), serverPlayer.getZ());
                          }
                      }
                      stackHandler.setPreviousStackInSlot(index, stack.copy());
                    }
                    ItemStack cosmeticStack = cosmeticStackHandler.getStackInSlot(index);
                    ItemStack prevCosmeticStack =
                        cosmeticStackHandler.getPreviousStackInSlot(index);

                    if (!ItemStack.matches(cosmeticStack, prevCosmeticStack)) {
                      syncCurios(
                          livingEntity,
                          cosmeticStack,
                          CuriosApi.getCurio(cosmeticStack),
                          CuriosApi.getCurio(prevCosmeticStack),
                          identifier,
                          index,
                          true,
                          true,
                          HandlerType.COSMETIC);
                      cosmeticStackHandler.setPreviousStackInSlot(index, cosmeticStack.copy());
                    }
                  }
                }
              }

              if (!livingEntity.level().isClientSide()) {
                Set<ICurioStacksHandler> updates = handler.getUpdatingInventories();

                if (!updates.isEmpty()) {
                  NetworkHandler.sendToTrackingAndSelf(livingEntity,
                      new SPacketSyncModifiers(livingEntity.getId(), updates));
                  updates.clear();
                }
              }
            });
  }

  /** Called from {@code MixinLivingEntityEquipment} after an equipment slot changed. */
  public static void livingEquipmentChange(LivingEntity entity, EquipmentSlot slot, ItemStack from,
                                           ItemStack to) {
    CuriosApi.getCuriosInventory(entity)
        .ifPresent(
            inv -> {

              if (!from.isEmpty()) {
                Multimap<String, AttributeModifier> slots = HashMultimap.create();
                from.getAttributeModifiers(slot).forEach(
                    (att, modifier) -> {

                      if (att instanceof SlotAttribute wrapper) {
                        slots.putAll(wrapper.getIdentifier(), Collections.singleton(modifier));
                      }
                    });
                inv.removeSlotModifiers(slots);
              }

              if (!to.isEmpty()) {
                Multimap<String, AttributeModifier> slots = HashMultimap.create();
                to.getAttributeModifiers(slot).forEach(
                    (att, modifier) -> {

                      if (att instanceof SlotAttribute wrapper) {
                        slots.putAll(wrapper.getIdentifier(), Collections.singleton(modifier));
                      }
                    });
                inv.addTransientSlotModifiers(slots);
              }
            });
  }

  private static void syncCurios(
      LivingEntity livingEntity,
      ItemStack stack,
      Optional<ICurio> currentCurio,
      Optional<ICurio> prevCurio,
      String identifier,
      int index,
      boolean cosmetic,
      boolean visible,
      HandlerType type) {
    SlotContext slotContext = new SlotContext(identifier, livingEntity, index, cosmetic, visible);
    boolean syncable =
        currentCurio.map(curio -> curio.canSync(slotContext)).orElse(false)
            || prevCurio.map(curio -> curio.canSync(slotContext)).orElse(false);
    CompoundTag syncTag = new CompoundTag();
    if (syncable) {
      CompoundTag written = currentCurio.map(curio -> curio.writeSyncData(slotContext))
          .orElse(null);
      if (written != null) {
        syncTag = written;
      }
    }
    NetworkHandler.sendToTrackingAndSelf(
        livingEntity,
        new SPacketSyncStack(
            livingEntity.getId(), identifier, index, stack, type.ordinal(), syncTag));
  }
}
