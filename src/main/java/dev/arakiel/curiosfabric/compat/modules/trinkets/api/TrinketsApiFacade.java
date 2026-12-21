package dev.arakiel.curiosfabric.compat.modules.trinkets.api;

import dev.arakiel.curiosfabric.compat.contribution.api.ForeignApiFacade;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeContext;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeInvalidationReason;
import dev.arakiel.curiosfabric.compat.modules.trinkets.TrinketsCompat;
import dev.arakiel.curiosfabric.compat.modules.trinkets.runtime.TrinketsRuntimeIntegration;
import eu.pb4.trinkets.api.TrinketAttachment;
import net.minecraft.world.entity.LivingEntity;

/** Presents Curios-owned accessory storage through Trinkets' public attachment API. */
public final class TrinketsApiFacade implements ForeignApiFacade {

  public TrinketsApiFacade() {
  }

  @Override
  public void initialize(BridgeContext context) {
  }

  @Override
  public void invalidate(BridgeInvalidationReason reason) {
    TrinketsCompat.invalidate();
  }

  public static TrinketAttachment attachment(LivingEntity entity) {
    return TrinketsRuntimeIntegration.attachment(entity);
  }
}
