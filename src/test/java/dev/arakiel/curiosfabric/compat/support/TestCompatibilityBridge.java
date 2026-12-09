package dev.arakiel.curiosfabric.compat.support;

import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.api.type.capability.ICurioItem;
import dev.arakiel.curiosfabric.compat.contribution.api.ForeignApiFacade;
import dev.arakiel.curiosfabric.compat.contribution.entity.EntityBindingContributor;
import dev.arakiel.curiosfabric.compat.contribution.entity.EntitySlotBinding;
import dev.arakiel.curiosfabric.compat.contribution.event.GameplayHookContributor;
import dev.arakiel.curiosfabric.compat.contribution.item.ItemAssignmentContributor;
import dev.arakiel.curiosfabric.compat.contribution.item.ItemBehaviorContributor;
import dev.arakiel.curiosfabric.compat.contribution.item.ItemBehaviorResolution;
import dev.arakiel.curiosfabric.compat.contribution.lifecycle.ResourceDependencyContributor;
import dev.arakiel.curiosfabric.compat.contribution.render.RendererContributor;
import dev.arakiel.curiosfabric.compat.contribution.render.RendererQuery;
import dev.arakiel.curiosfabric.compat.contribution.slot.SlotCandidate;
import dev.arakiel.curiosfabric.compat.contribution.slot.SlotDataDirectory;
import dev.arakiel.curiosfabric.compat.contribution.slot.SlotDiscoveryContributor;
import dev.arakiel.curiosfabric.compat.contribution.slot.SlotNamingContributor;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationContributor;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationSet;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeAvailability;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeContext;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeContribution;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeDescriptor;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeInvalidationReason;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeServices;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeState;
import dev.arakiel.curiosfabric.compat.core.contract.CompatibilityBridge;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Fully self-contained bridge used to verify the module contract. */
public final class TestCompatibilityBridge implements CompatibilityBridge {

  private final BridgeDescriptor descriptor;
  private final boolean loaded;
  private final boolean rendererSupported;
  private final boolean fallbackSupported;
  private final boolean refreshFailure;
  private final ItemBehaviorResolution behaviorResolution;
  private final Set<String> assignedSlots;
  private final AtomicInteger renderCalls = new AtomicInteger();
  private final BridgeServices services;

  public TestCompatibilityBridge(
      String id, SlotSource source, boolean loaded, boolean rendererSupported) {
    this(id, source, loaded, rendererSupported, false);
  }

  public TestCompatibilityBridge(
      String id, SlotSource source, boolean loaded, boolean rendererSupported,
      boolean refreshFailure) {
    this(id, source, loaded, rendererSupported, refreshFailure, null);
  }

  public TestCompatibilityBridge(
      String id, SlotSource source, boolean loaded, boolean rendererSupported,
      boolean refreshFailure, ItemBehaviorResolution behaviorResolution) {
    this(id, source, loaded, rendererSupported, refreshFailure, behaviorResolution,
        Set.of(), false);
  }

  public TestCompatibilityBridge(
      String id, SlotSource source, boolean loaded, boolean rendererSupported,
      boolean refreshFailure, ItemBehaviorResolution behaviorResolution,
      Set<String> assignedSlots, boolean fallbackSupported) {
    this.descriptor = new BridgeDescriptor(id, id, source, source.queueRank(), Optional.empty());
    this.loaded = loaded;
    this.rendererSupported = rendererSupported;
    this.fallbackSupported = fallbackSupported;
    this.refreshFailure = refreshFailure;
    this.behaviorResolution = behaviorResolution;
    this.assignedSlots = Set.copyOf(assignedSlots);
    this.services = new BridgeServices(
        new EmptySlots(),
        (slotId, mappingId, ignored) -> source.translationKey(mappingId).orElse(mappingId),
        new EmptyTags(),
        context -> List.<EntitySlotBinding>of(),
        new TestAssignments(),
        stack -> Optional.ofNullable(behaviorResolution),
        new EmptyApi(),
        new TestRenderer(),
        new EmptyGameplay(),
        () -> List.of());
  }

  public int renderCalls() {
    return renderCalls.get();
  }

  @Override
  public BridgeDescriptor descriptor() {
    return descriptor;
  }

  @Override
  public BridgeAvailability availability(BridgeContext context) {
    return loaded
        ? BridgeAvailability.ready(context.generation())
        : BridgeAvailability.unavailable(
            BridgeState.UNLOADED, "test bridge unloaded", context.generation());
  }

  @Override
  public BridgeServices services() {
    return services;
  }

  @Override
  public BridgeContribution refresh(BridgeContext context) {
    if (refreshFailure) {
      throw new IllegalStateException("test refresh failure");
    }
    return BridgeContribution.empty();
  }

  @Override
  public void invalidate(BridgeInvalidationReason reason) {
  }

  private final class TestRenderer implements RendererContributor {
    @Override
    public boolean supports(RendererQuery query) {
      return rendererSupported;
    }

    @Override
    public boolean render(RendererQuery query) {
      renderCalls.incrementAndGet();
      return true;
    }

    @Override
    public boolean supportsFallback(RendererQuery query) {
      return fallbackSupported;
    }

    @Override
    public boolean ownsItemForFallback(RendererQuery query) {
      return !assignedSlots.isEmpty();
    }
  }

  private static final class EmptySlots implements SlotDiscoveryContributor {
    @Override
    public List<SlotCandidate> slots(BridgeContext context) {
      return List.of();
    }

    @Override
    public List<SlotDataDirectory> dataDirectories() {
      return List.of();
    }

    @Override
    public Optional<String> nativeMappedId(String upstreamId) {
      return Optional.empty();
    }
  }

  private static final class EmptyTags implements TagRelationContributor {
    @Override
    public TagRelationSet relations(BridgeContext context, Collection<ResourceLocation> tagIds) {
      return TagRelationSet.empty();
    }

    @Override
    public Set<ResourceLocation> semanticTags(SlotCandidate candidate) {
      return Set.of();
    }
  }

  private final class TestAssignments implements ItemAssignmentContributor {
    @Override
    public Set<String> slotsFor(ItemStack stack, boolean client) {
      return assignedSlots;
    }

    @Override
    public boolean matches(String slotId, ItemStack stack, boolean client) {
      return assignedSlots.contains(slotId);
    }
  }

  private static final class EmptyApi implements ForeignApiFacade {
    @Override
    public void initialize(BridgeContext context) {
    }

    @Override
    public void invalidate(BridgeInvalidationReason reason) {
    }
  }

  private static final class EmptyGameplay implements GameplayHookContributor {
    @Override
    public void initialize(BridgeContext context) {
    }

    @Override
    public void invalidate(BridgeInvalidationReason reason) {
    }
  }
}
