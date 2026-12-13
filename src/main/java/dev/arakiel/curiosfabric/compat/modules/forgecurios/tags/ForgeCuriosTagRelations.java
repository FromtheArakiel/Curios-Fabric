package dev.arakiel.curiosfabric.compat.modules.forgecurios.tags;

import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import dev.arakiel.curiosfabric.compat.contribution.slot.SlotCandidate;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelation;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationContributor;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationDirection;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationSet;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeContext;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/** Forge Curios-owned tag namespace conversion. */
public final class ForgeCuriosTagRelations implements TagRelationContributor {

  @Override
  public TagRelationSet relations(
      BridgeContext context, Collection<ResourceLocation> tagIds) {
    Set<TagRelation> relations = new LinkedHashSet<>();
    for (ResourceLocation tag : tagIds) {
      if (!tag.getNamespace().equals(CuriosFabricConstants.FORGE_CURIOS_DATA_NAMESPACE)) {
        continue;
      }
      relations.add(new TagRelation(
          tag,
          new ResourceLocation(CuriosFabricConstants.MOD_ID, tag.getPath()),
          TagRelationDirection.ONE_WAY,
          "forge_curios_slot_mapping"));
    }
    return new TagRelationSet(relations);
  }

  @Override
  public Set<ResourceLocation> semanticTags(SlotCandidate candidate) {
    if (candidate.key().source() != SlotSource.FORGE_CURIOS) {
      return Set.of();
    }
    return Set.of(new ResourceLocation(
        CuriosFabricConstants.FORGE_CURIOS_DATA_NAMESPACE, candidate.mappingId()));
  }
}
