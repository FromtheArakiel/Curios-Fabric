package dev.arakiel.curiosfabric.mixin.client;

import dev.arakiel.curiosfabric.api.SlotResult;
import dev.arakiel.curiosfabric.client.render.CuriosRenderStateAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements CuriosRenderStateAccessor {

  @Unique
  private List<SlotResult> curiosfabric$renderEntries = new ArrayList<>();

  @Override
  public List<SlotResult> curiosfabric$renderEntries() {
    return this.curiosfabric$renderEntries;
  }

  @Override
  public void curiosfabric$setRenderEntries(List<SlotResult> entries) {
    this.curiosfabric$renderEntries = entries;
  }
}
