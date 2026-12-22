package dev.arakiel.curiosfabric.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import dev.arakiel.curiosfabric.api.SlotContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import com.mojang.math.Axis;

public interface ICurioRenderer {

  ICurioRenderer DEFAULT = new ICurioRenderer() {
  };

  static void register(net.minecraft.world.item.Item item,
                       java.util.function.Supplier<ICurioRenderer> renderer) {
    CuriosRendererRegistry.register(item, renderer);
  }

  static ICurioRenderer get(ItemStack stack) {
    return get(stack.getItem());
  }

  static ICurioRenderer get(net.minecraft.world.item.Item item) {
    return CuriosRendererRegistry.getRenderer(item).orElse(DEFAULT);
  }

  static ICurioRenderer getOrNull(ItemStack stack) {
    return getOrNull(stack.getItem());
  }

  static ICurioRenderer getOrNull(net.minecraft.world.item.Item item) {
    return CuriosRendererRegistry.getRenderer(item).orElse(null);
  }

  @Deprecated
  default <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
      ItemStack stack,
      SlotContext slotContext,
      PoseStack poseStack,
      MultiBufferSource renderTypeBuffer,
      int light,
      S renderState,
      RenderLayerParent<S, M> renderLayerParent,
      EntityRendererProvider.Context context,
      float yRotation,
      float xRotation
  ) {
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
    this.render(
        stack,
        slotContext,
        poseStack,
        Minecraft.getInstance().renderBuffers().bufferSource(),
        light,
        renderState,
        renderLayerParent,
        context,
        partialTick,
        ageInTicks);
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

  static void renderModel(
      Model<?> model,
      Identifier texture,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int light,
      RenderType glintType
  ) {
    RenderType baseType = model.renderType(texture);
    VertexConsumer consumer = glintType != null
        ? VertexMultiConsumer.create(
            bufferSource.getBuffer(glintType),
            bufferSource.getBuffer(baseType))
        : bufferSource.getBuffer(baseType);
    model.renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY);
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

  static void translateIfSneaking(PoseStack poseStack, LivingEntity entity) {
    if (entity.isCrouching()) {
      poseStack.translate(0.0F, 0.1875F, 0.0F);
    }
  }

  static void rotateIfSneaking(PoseStack poseStack, LivingEntity entity) {
    if (!entity.isCrouching()) {
      return;
    }
    EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher()
        .getRenderer(entity);
    if (!(renderer instanceof LivingEntityRenderer<?, ?, ?> livingRenderer)) {
      return;
    }
    EntityModel<?> model = livingRenderer.getModel();
    if (model instanceof HumanoidModel<?> humanoidModel) {
      poseStack.mulPose(Axis.XP.rotation(humanoidModel.body.xRot));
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
          renderState.outlineColor,
          null);
      if (stack.hasFoil()) {
        collector.order(2).submitModel(
            model,
            renderState,
            poseStack,
            RenderTypes.armorEntityGlint(),
            light,
            OverlayTexture.NO_OVERLAY,
            -1,
            null,
            renderState.outlineColor,
            null);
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
          renderState.outlineColor,
          null);
      if (stack.hasFoil()) {
        collector.order(2).submitModel(
            model,
            renderState,
            poseStack,
            RenderTypes.armorEntityGlint(),
            light,
            OverlayTexture.NO_OVERLAY,
            -1,
            null,
            renderState.outlineColor,
            null);
      }
    }

  }
}
