package dev.arakiel.curiosfabric.compat.modules.trinkets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.compat.shared.detection.CompatTargets;
import dev.arakiel.gemini.integration.GeminiIntegration;
import dev.arakiel.gemini.integration.GeminiIntegrationType;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.client.TrinketRenderer;
import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import java.util.Optional;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.item.ItemStack;

/** Strongly typed, client-only Trinkets renderer integration. */
@GeminiIntegration(value = "trinkets", type = GeminiIntegrationType.CLIENT)
public final class TrinketsRendererIntegration {

  private static volatile boolean active;

  public void applyClient() {
    active = true;
  }

  private static boolean isAvailable() {
    return active || CompatTargets.isTrinketsLoaded();
  }

  public static boolean hasRenderer(ItemStack stack) {
    return isAvailable()
        && stack != null
        && !stack.isEmpty()
        && TrinketRendererRegistry.hasRenderer(stack.getItem());
  }

  @SuppressWarnings("unchecked")
  public static boolean render(Object[] arguments) {
    if (!isAvailable() || arguments.length < 9
        || !(arguments[0] instanceof ItemStack stack)
        || !(arguments[1] instanceof TrinketSlotAccess access)
        || !(arguments[2] instanceof EntityModel<?> model)
        || !(arguments[3] instanceof PoseStack poseStack)
        || !(arguments[4] instanceof SubmitNodeCollector collector)
        || !(arguments[5] instanceof Integer light)
        || !(arguments[6] instanceof LivingEntityRenderState renderState)
        || !(arguments[7] instanceof Float partialTick)
        || !(arguments[8] instanceof Float ageInTicks)) {
      return false;
    }
    Optional<TrinketRenderer> resolved = Optional.ofNullable(
        TrinketRendererRegistry.LEGACY_RENDERERS.get(stack.getItem()));
    if (resolved.isEmpty()) {
      return false;
    }
    try {
      EntityModel<? extends LivingEntityRenderState> typedModel =
          (EntityModel<? extends LivingEntityRenderState>) model;
      resolved.get().submit(
          stack,
          access,
          typedModel,
          poseStack,
          collector,
          light,
          renderState,
          partialTick,
          ageInTicks);
      return true;
    } catch (Throwable throwable) {
      CuriosFabricConstants.LOG.debug(
          "Failed to invoke a bridged Trinkets renderer", throwable);
      return false;
    }
  }
}
