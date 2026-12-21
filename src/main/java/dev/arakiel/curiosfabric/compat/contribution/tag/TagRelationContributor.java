package dev.arakiel.curiosfabric.compat.contribution.tag;

import dev.arakiel.curiosfabric.compat.core.contract.BridgeContext;
import dev.arakiel.curiosfabric.compat.contribution.slot.SlotCandidate;
import java.util.Collection;
import java.util.Set;
import net.minecraft.resources.Identifier;

/** Contributes tag graph edges; the coordinator performs the final merge. */
public interface TagRelationContributor {

  TagRelationSet relations(BridgeContext context, Collection<Identifier> tagIds);

  Set<Identifier> semanticTags(SlotCandidate candidate);
}
