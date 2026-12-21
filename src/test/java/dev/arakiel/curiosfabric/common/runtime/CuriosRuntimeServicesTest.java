package dev.arakiel.curiosfabric.common.runtime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.api.CuriosApi;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.api.client.CuriosRendererRegistry;
import dev.arakiel.curiosfabric.api.client.ICurioRenderer;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;

class CuriosRuntimeServicesTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  void apiFacadesUseTheDedicatedRuntimeServices() {
    ICurioItem behavior = new ICurioItem() {
    };
    CuriosItemService.register(Items.BARRIER, behavior);
    ItemStack stack = new ItemStack(Items.BARRIER);

    assertSame(stack, CuriosItemService.resolve(stack).orElseThrow().getStack());
    assertSame(stack, CuriosApi.getCurio(stack).orElseThrow().getStack());
  }

  @Test
  void predicateRegistrationIsSharedByApiAndRuntime() {
    ResourceLocation id =
        ResourceLocation.fromNamespaceAndPath("runtime_test", "predicate");
    ItemStack stack = new ItemStack(Items.APPLE);
    SlotResult result =
        new SlotResult(new SlotContext("ring", null, 0, false, true), stack);

    CuriosApi.registerCurioPredicate(id, candidate -> candidate.stack().is(Items.APPLE));

    assertTrue(CuriosPredicateService.get(id).orElseThrow().test(result));
    assertTrue(CuriosApi.testCurioPredicates(java.util.Set.of(id), result));
  }

  @Test
  void rendererRegistryLivesOutsideTheApiFacade() {
    ICurioRenderer first = new TestRenderer();
    ICurioRenderer replacement = new TestRenderer();

    CuriosRendererRegistry.register(Items.APPLE, () -> first);
    assertSame(first, CuriosRendererRegistry.getRenderer(Items.APPLE).orElseThrow());

    CuriosRendererRegistry.register(Items.APPLE, () -> replacement);
    assertSame(replacement, CuriosRendererRegistry.getRenderer(Items.APPLE).orElseThrow());
    assertFalse(CuriosRendererRegistry.getRenderer(Items.BARRIER).isPresent());
  }

  private static final class TestRenderer implements ICurioRenderer {

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
        ItemStack stack,
        SlotContext context,
        PoseStack poseStack,
        RenderLayerParent<T, M> parent,
        MultiBufferSource buffers,
        int light,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
    }
  }
}
