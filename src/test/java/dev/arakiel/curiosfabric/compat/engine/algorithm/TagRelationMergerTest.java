package dev.arakiel.curiosfabric.compat.engine.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelation;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationDirection;
import dev.arakiel.curiosfabric.compat.contribution.tag.TagRelationSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;
import net.minecraft.tags.TagEntry;
import org.junit.jupiter.api.Test;

class TagRelationMergerTest {

  @Test
  void oneWayRelationsCopyOnlyIntoTheCuriosFabricTag() {
    ResourceLocation source = ResourceLocation.fromNamespaceAndPath("trinkets", "life/amulet");
    ResourceLocation semantic =
        ResourceLocation.fromNamespaceAndPath("curiosfabric", "trinkets_amulet");
    TagLoader.EntryWithSource sourceEntry = entry("example:item_a");
    TagLoader.EntryWithSource semanticEntry = entry("example:item_b");
    Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags = new LinkedHashMap<>();
    tags.put(source, new ArrayList<>(List.of(sourceEntry)));
    tags.put(semantic, new ArrayList<>(List.of(semanticEntry)));

    TagRelationMerger.merge(tags, List.of(new TagRelationSet(Set.of(new TagRelation(
        source, semantic, TagRelationDirection.ONE_WAY, "test")))));

    assertEquals(1, tags.get(source).size());
    assertEquals(2, tags.get(semantic).size());
    assertEquals(Set.of(sourceEntry), Set.copyOf(tags.get(source)));
    assertEquals(Set.of(sourceEntry, semanticEntry), Set.copyOf(tags.get(semantic)));
  }

  @Test
  void separateUpstreamNamespacesNeverReceiveEachOthersEntries() {
    ResourceLocation trinkets = ResourceLocation.fromNamespaceAndPath("trinkets", "hand/ring");
    ResourceLocation accessories = ResourceLocation.fromNamespaceAndPath("accessories", "ring");
    ResourceLocation semantic = ResourceLocation.fromNamespaceAndPath("curiosfabric", "ring");
    TagLoader.EntryWithSource trinketEntry = entry("example:trinket");
    TagLoader.EntryWithSource accessoryEntry = entry("example:accessory");
    Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags = new LinkedHashMap<>();
    tags.put(trinkets, new ArrayList<>(List.of(trinketEntry)));
    tags.put(accessories, new ArrayList<>(List.of(accessoryEntry)));
    tags.put(semantic, new ArrayList<>());

    TagRelationMerger.merge(tags, List.of(new TagRelationSet(Set.of(
        new TagRelation(
            trinkets, semantic, TagRelationDirection.ONE_WAY, "trinkets"),
        new TagRelation(
            accessories, semantic, TagRelationDirection.ONE_WAY, "accessories")))));

    assertEquals(Set.of(trinketEntry), Set.copyOf(tags.get(trinkets)));
    assertEquals(Set.of(accessoryEntry), Set.copyOf(tags.get(accessories)));
    assertEquals(Set.of(trinketEntry, accessoryEntry), Set.copyOf(tags.get(semantic)));
  }

  private static TagLoader.EntryWithSource entry(String item) {
    return new TagLoader.EntryWithSource(
        TagEntry.element(ResourceLocation.parse(item)), "test");
  }
}
