package dev.arakiel.curiosfabric.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.client.render.CuriosRendererService;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

public interface ICurioRenderer {

  ICurioRenderer DEFAULT = new ICurioRenderer() {
  };

  static void register(net.minecraft.world.item.Item item,
                       java.util.function.Supplier<ICurioRenderer> renderer) {
    CuriosRendererService.register(item, renderer);
  }

  static ICurioRenderer get(ItemStack stack) {
    return get(stack.getItem());
  }

  static ICurioRenderer get(net.minecraft.world.item.Item item) {
    return CuriosRendererService.get(item).orElse(DEFAULT);
  }

  static ICurioRenderer getOrNull(ItemStack stack) {
    return getOrNull(stack.getItem());
  }

  static ICurioRenderer getOrNull(net.minecraft.world.item.Item item) {
    return CuriosRendererService.get(item).orElse(null);
  }

  default <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
      ItemStack stack,
      SlotContext slotContext,
      PoseStack poseStack,
      SubmitNodeCollector collector,
      int light,
      S renderState,
      RenderLayerParent<S, M> renderLayerParent,
      EntityRendererProvider.Context context,
      float partialTick,
      float ageInTicks
  ) {
  }

  default void renderFirstPersonHand(
      ItemStack stack,
      SlotContext slotContext,
      HumanoidArm arm,
      PoseStack poseStack,
      SubmitNodeCollector collector,
      AvatarRenderState renderState,
      AbstractClientPlayer player,
      int light
  ) {
  }

  static void setupHumanoidAnimations(
      EntityModel<? extends HumanoidRenderState> model,
      LivingEntityRenderState renderState
  ) {
    if (renderState instanceof HumanoidRenderState humanoidState) {
      @SuppressWarnings("rawtypes")
      EntityModel rawModel = model;
      rawModel.setupAnim(humanoidState);
    }
  }

  interface ModelRender<S extends LivingEntityRenderState,
      M extends EntityModel<? super S>> extends ICurioRenderer {

    M getModel(ItemStack stack, SlotContext slotContext);

    Identifier getModelTexture(ItemStack stack, SlotContext slotContext);

    default void renderModel(
        ItemStack stack,
        SlotContext slotContext,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        int light,
        S renderState,
        RenderLayerParent<S, M> renderLayerParent,
        EntityRendererProvider.Context context,
        float partialTick,
        float ageInTicks
    ) {
      M model = getModel(stack, slotContext);
      collector.order(1).submitModel(
          model,
          renderState,
          poseStack,
          RenderTypes.armorCutoutNoCull(getModelTexture(stack, slotContext)),
          light,
          OverlayTexture.NO_OVERLAY,
          -1,
          null,
          renderState.outlineColor);
      if (stack.hasFoil()) {
        collector.order(2).submitModel(
            model,
            renderState,
            poseStack,
            RenderTypes.trimmedArmorGlint(),
            light,
            OverlayTexture.NO_OVERLAY,
            -1,
            null,
            renderState.outlineColor);
      }
    }

    default void prepareModel(
        ItemStack stack,
        SlotContext slotContext,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        int light,
        S renderState,
        RenderLayerParent<S, M> renderLayerParent,
        EntityRendererProvider.Context context,
        float partialTick,
        float ageInTicks
    ) {
    }

    @Override
    default <L extends LivingEntityRenderState,
        T extends EntityModel<? super L>> void render(
        ItemStack stack,
        SlotContext slotContext,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        int light,
        L renderState,
        RenderLayerParent<L, T> renderLayerParent,
        EntityRendererProvider.Context context,
        float partialTick,
        float ageInTicks
    ) {
      @SuppressWarnings("unchecked")
      S state = (S) renderState;
      @SuppressWarnings("unchecked")
      RenderLayerParent<S, M> parent = (RenderLayerParent<S, M>) (Object) renderLayerParent;
      prepareModel(
          stack,
          slotContext,
          poseStack,
          collector,
          light,
          state,
          parent,
          context,
          partialTick,
          ageInTicks);
      renderModel(
          stack,
          slotContext,
          poseStack,
          collector,
          light,
          state,
          parent,
          context,
          partialTick,
          ageInTicks);
    }
  }

  interface HumanoidRender
      extends ModelRender<HumanoidRenderState,
              EntityModel<HumanoidRenderState>> {

    @Override
    default void prepareModel(
        ItemStack stack,
        SlotContext slotContext,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        int light,
        HumanoidRenderState renderState,
        RenderLayerParent<HumanoidRenderState,
            EntityModel<HumanoidRenderState>> renderLayerParent,
        EntityRendererProvider.Context context,
        float partialTick,
        float ageInTicks
    ) {
      setupHumanoidAnimations(getModel(stack, slotContext), renderState);
    }

    @Override
    default void renderFirstPersonHand(
        ItemStack stack,
        SlotContext slotContext,
        HumanoidArm arm,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        AvatarRenderState renderState,
        AbstractClientPlayer player,
        int light
    ) {
      EntityModel<HumanoidRenderState> model = getModel(stack, slotContext);
      setupHumanoidAnimations(model, renderState);
      model.resetPose();
      collector.order(1).submitModel(
          model,
          renderState,
          poseStack,
          RenderTypes.armorCutoutNoCull(getModelTexture(stack, slotContext)),
          light,
          OverlayTexture.NO_OVERLAY,
          -1,
          null,
          renderState.outlineColor);
      if (stack.hasFoil()) {
        collector.order(2).submitModel(
            model,
            renderState,
            poseStack,
            RenderTypes.trimmedArmorGlint(),
            light,
            OverlayTexture.NO_OVERLAY,
            -1,
            null,
            renderState.outlineColor);
      }
    }

  }
}
