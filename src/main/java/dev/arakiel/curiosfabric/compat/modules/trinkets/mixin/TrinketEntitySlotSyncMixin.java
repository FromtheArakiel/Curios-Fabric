package dev.arakiel.curiosfabric.compat.modules.trinkets.mixin;

import dev.arakiel.curiosfabric.compat.modules.trinkets.TrinketsCompat;
import eu.pb4.trinkets.impl.payload.SyncSlotsPayload;
import eu.pb4.trinkets.impl.slots.SlotGroupImpl;
import java.util.List;
import java.util.Map;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps Trinkets' slot definitions in sync with clients without sending its inventory state.
 *
 * <p>The inventory half of {@code sync(List)} casts the public attachment to Trinkets' concrete
 * implementation. CuriosFabric returns a Curios-backed attachment, so only that half must be
 * skipped. Clients still need the slot definitions to resolve translations, renderers and
 * callbacks.</p>
 */
@Mixin(targets = "eu.pb4.trinkets.impl.data.EntitySlotLoader", remap = false)
public abstract class TrinketEntitySlotSyncMixin {

  @Shadow
  private Map<EntityType<?>, Map<String, SlotGroupImpl>> groups;

  @Inject(
      method = "sync(Ljava/util/List;)V",
      at = @At("HEAD"),
      cancellable = true,
      remap = false)
  private void curiosfabric$syncSlotDefinitions(
      List<? extends ServerPlayer> players, CallbackInfo callback) {
    ClientboundCustomPayloadPacket packet =
        new ClientboundCustomPayloadPacket(
            new SyncSlotsPayload(Map.copyOf(this.groups)));
    players.forEach(player -> player.connection.send(packet));
    callback.cancel();
  }

  @Inject(method = "setGroupsLegacy", at = @At("TAIL"), remap = false)
  private void curiosfabric$refreshAfterClientSlotSync(CallbackInfo callback) {
    TrinketsCompat.register(true, "trinkets_slot_sync", false);
  }
}
