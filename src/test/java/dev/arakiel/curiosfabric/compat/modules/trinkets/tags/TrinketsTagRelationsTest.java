package dev.arakiel.curiosfabric.compat.modules.trinkets.tags;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelation;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationDirection;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeContext;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeGeneration;
import dev.arakiel.curiosfabric.compat.core.contract.BridgePhase;
import dev.arakiel.curiosfabric.compat.core.contract.BridgeRefreshReason;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class TrinketsTagRelationsTest {

  @Test
  void mapsNativeTrinketsTagsToOneWayCuriosAliases() {
    Identifier necklace = Identifier.fromNamespaceAndPath("trinkets", "chest/necklace");
    Identifier custom = Identifier.fromNamespaceAndPath("trinkets", "custom/odd_slot");
    Identifier unrelated = Identifier.fromNamespaceAndPath("other", "chest/necklace");
    BridgeContext context = BridgeContext.server(
        BridgePhase.TAGS,
        BridgeRefreshReason.INIT,
        false,
        BridgeGeneration.initial());

    var relations = new TrinketsTagRelations()
        .relations(context, Set.of(necklace, custom, unrelated))
        .relations();

    assertEquals(2, relations.size());
    TagRelation nativeRelation = new TagRelation(
        necklace,
        Identifier.fromNamespaceAndPath("curiosfabric", "necklace"),
        TagRelationDirection.ONE_WAY,
        "trinkets_slot_mapping");
    TagRelation customRelation = new TagRelation(
        custom,
        Identifier.fromNamespaceAndPath("curiosfabric", "trinkets_odd_slot"),
        TagRelationDirection.ONE_WAY,
        "trinkets_slot_mapping");
    assertTrue(relations.contains(nativeRelation));
    assertTrue(relations.contains(customRelation));
    assertFalse(relations.stream().anyMatch(relation ->
        relation.sourceTag().equals(unrelated)));
  }
}
