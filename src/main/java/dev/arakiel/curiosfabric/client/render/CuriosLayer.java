package dev.arakiel.curiosfabric.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.client.CuriosRendererRegistry;
import dev.arakiel.curiosfabric.api.client.ICurioRenderer;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.extension.CurioExtensions;
import java.util.List;
import javax.annotation.Nonnull;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CuriosLayer<S extends LivingEntityRenderState,
    M extends EntityModel<? super S>> extends RenderLayer<S, M> {

  private final RenderLayerParent<S, M> renderLayerParent;
  private final EntityRendererProvider.Context context;

  public CuriosLayer(RenderLayerParent<S, M> renderer,
                     EntityRendererProvider.Context context) {
    super(renderer);
    this.renderLayerParent = renderer;
    this.context = context;
  }

  @Override
  public void submit(@Nonnull PoseStack poseStack, @Nonnull SubmitNodeCollector collector,
                     int light, @Nonnull S renderState, float partialTick, float ageInTicks) {
    List<SlotResult> entries = renderState instanceof CuriosRenderStateAccessor accessor
        ? accessor.curiosfabric$renderEntries() : List.of();
    poseStack.pushPose();
    for (SlotResult entry : entries) {
      SlotContext slotContext = entry.slotContext();
      var renderer = CuriosRendererRegistry.getRenderer(entry.stack().getItem());
      if (renderer.isPresent()) {
        ICurioRenderer curioRenderer = renderer.get();
        curioRenderer.render(
            entry.stack(),
            slotContext,
            poseStack,
            collector,
            light,
            renderState,
            this.renderLayerParent,
            this.context,
            partialTick,
            ageInTicks);
      } else {
        ISlotType slotType = CuriosApi.getSlot(
            slotContext.identifier(), slotContext.entity().level()).orElse(null);
        CurioExtensions.render(
            slotType,
            entry.stack(),
            slotContext,
            new Object[] {
                this.renderLayerParent.getModel(),
                this.renderLayerParent,
                poseStack,
                collector,
                light,
                renderState,
                this.context,
                partialTick,
                ageInTicks
            });
      }
    }
    poseStack.popPose();
  }
}
