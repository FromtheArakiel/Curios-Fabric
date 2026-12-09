package dev.arakiel.curiosfabric.compat.modules.tags;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.api.type.SlotSource;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelation;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationDirection;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeContext;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeGeneration;
import dev.arakiel.curiosfabric.compat.core.contract.BridgePhase;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeRefreshReason;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeSide;
import dev.arakiel.curiosfabric.compat.modules.neoforgecurios.tags.NeoforgeCuriosTagRelations;
import dev.arakiel.curiosfabric.compat.modules.trinkets.tags.TrinketsTagRelations;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class ModuleTagRelationsTest {

  @Test
  void trinketsOwnsItsNamespaceRelation() {
    ResourceLocation trinkets =
        ResourceLocation.fromNamespaceAndPath("trinkets", "tarotcards/tarot");
    ResourceLocation semantic =
        ResourceLocation.fromNamespaceAndPath("curiosfabric", "trinkets_tarot");

    assertTrue(new TrinketsTagRelations().relations(context(), Set.of(trinkets)).relations()
        .contains(new TagRelation(
            trinkets, semantic, TagRelationDirection.ONE_WAY, "trinkets_slot_mapping")));
  }

  @Test
  void neoforgeCuriosOwnsItsNamespaceRelation() {
    ResourceLocation source =
        ResourceLocation.fromNamespaceAndPath("curios", "ring");
    ResourceLocation semantic =
        ResourceLocation.fromNamespaceAndPath("curiosfabric", "ring");

    assertTrue(new NeoforgeCuriosTagRelations().relations(context(), Set.of(source)).relations()
        .contains(new TagRelation(
            source, semantic, TagRelationDirection.ONE_WAY,
            "neoforge_curios_slot_mapping")));
  }

  private static BridgeContext context() {
    return new BridgeContext(
        BridgeSide.SERVER, BridgePhase.TAGS, BridgeRefreshReason.INIT,
        false, new BridgeGeneration(1));
  }
}
