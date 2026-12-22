package dev.arakiel.curiosfabric.common.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import dev.arakiel.curiosfabric.api.CuriosSlotTypes;
import dev.arakiel.curiosfabric.api.type.data.IEntitiesData;
import dev.arakiel.curiosfabric.api.type.data.ISlotData;
import dev.arakiel.curiosfabric.common.util.CuriosConditions;

/** Mutable data-generation builder for entity-to-slot assignments. */
public class EntitiesData implements IEntitiesData {

  private final Set<EntityType<?>> entities = new LinkedHashSet<>();
  private final Set<TagKey<EntityType<?>>> entityTags = new LinkedHashSet<>();
  private final List<String> slotIds = new ArrayList<>();
  private final List<InlineSlot> inlineSlots = new ArrayList<>();
  private Boolean replace;
  private List<ResourceCondition> conditions;

  @Override
  public EntitiesData replace(boolean replace) {
    this.replace = replace;
    return this;
  }

  @Override
  public EntitiesData addPlayer() {
    return this.addEntities(EntityTypes.PLAYER);
  }

  @Override
  public EntitiesData addEntities(EntityType<?>... entityTypes) {
    this.entities.addAll(Arrays.asList(entityTypes));
    return this;
  }

  @Override
  public EntitiesData addEntities(TagKey<EntityType<?>>... tags) {
    this.entityTags.addAll(Arrays.asList(tags));
    return this;
  }

  @Override
  public EntitiesData addAllPresetSlots() {
    return this.addPresetSlots(CuriosSlotTypes.Preset.values());
  }

  @Override
  public EntitiesData addAllPresetSlotsExcept(CuriosSlotTypes.Preset... excluded) {
    Set<CuriosSlotTypes.Preset> excludedSet = Set.of(excluded);
    return this.addPresetSlots(
        Arrays.stream(CuriosSlotTypes.Preset.values())
            .filter(preset -> !excludedSet.contains(preset))
            .toArray(CuriosSlotTypes.Preset[]::new));
  }

  @Override
  public EntitiesData addPresetSlots(CuriosSlotTypes.Preset... presets) {
    return this.addSlots(
        Arrays.stream(presets).map(CuriosSlotTypes.Preset::id).toArray(String[]::new));
  }

  @Override
  public EntitiesData addSlots(String... slots) {
    this.slotIds.addAll(Arrays.asList(slots));
    return this;
  }

  @Override
  public EntitiesData addSlots(ISlotData... slots) {
    return this.addSlots(true, slots);
  }

  @Override
  public EntitiesData addSlots(boolean create, ISlotData... slots) {
    for (ISlotData slot : slots) {
      this.inlineSlots.add(new InlineSlot(create, slot.build()));
    }
    return this;
  }

  @Override
  public EntitiesData addCondition(ResourceCondition condition) {
    if (this.conditions == null) {
      this.conditions = new ArrayList<>();
    }
    this.conditions.add(condition);
    return this;
  }

  @Override
  public Entry build() {
    List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> entityEntries =
        new ArrayList<>();
    this.entityTags.forEach(tag -> entityEntries.add(Either.left(tag)));
    for (EntityType<?> entity : this.entities) {
      BuiltInRegistries.ENTITY_TYPE.getResourceKey(entity)
          .ifPresent(key -> entityEntries.add(Either.right(key)));
    }
    List<Either<String, IEntitySlotEntry>> slotEntries = new ArrayList<>();
    this.slotIds.forEach(id -> slotEntries.add(Either.left(id)));
    this.inlineSlots.forEach(slot -> slotEntries.add(Either.right(slot)));
    return new BuiltEntry(
        this.replace != null && this.replace,
        List.copyOf(entityEntries),
        List.copyOf(slotEntries),
        this.conditions == null ? List.of() : List.copyOf(this.conditions));
  }

  public EntitiesData copy() {
    EntitiesData copy = new EntitiesData();
    if (this.replace != null) {
      copy.replace(this.replace);
    }
    copy.addEntities(this.entities.toArray(EntityType[]::new));
    @SuppressWarnings("unchecked")
    TagKey<EntityType<?>>[] tags = this.entityTags.toArray(TagKey[]::new);
    copy.addEntities(tags);
    copy.addSlots(this.slotIds.toArray(String[]::new));
    copy.inlineSlots.addAll(this.inlineSlots);
    if (this.conditions != null) {
      this.conditions.forEach(copy::addCondition);
    }
    return copy;
  }

  @Override
  public JsonObject serialize(HolderLookup.Provider provider) {
    JsonObject jsonObject = new JsonObject();
    if (this.replace != null) {
      jsonObject.addProperty("replace", this.replace);
    }
    if (!this.entities.isEmpty() || !this.entityTags.isEmpty()) {
      JsonArray array = new JsonArray();
      this.entityTags.forEach(tag -> array.add("#" + tag.location()));
      this.entities.forEach(entity -> {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entity);
        if (id != null) {
          array.add(id.toString());
        }
      });
      jsonObject.add("entities", array);
    }
    if (!this.slotIds.isEmpty() || !this.inlineSlots.isEmpty()) {
      JsonArray array = new JsonArray();
      this.slotIds.forEach(array::add);
      RegistryOps<JsonElement> ops =
          provider.createSerializationContext(JsonOps.INSTANCE);
      for (InlineSlot inline : this.inlineSlots) {
        JsonObject slotObject = new JsonObject();
        slotObject.addProperty("create", inline.create());
        ISlotData.Entry.CODEC.encodeStart(ops, inline.slot())
            .result()
            .ifPresent(json -> slotObject.add("slot", json));
        array.add(slotObject);
      }
      jsonObject.add("slots", array);
    }
    if (this.conditions != null) {
      CuriosConditions.write(jsonObject, this.conditions);
    }
    return jsonObject;
  }

  private record InlineSlot(boolean create, ISlotData.Entry slot)
      implements IEntitySlotEntry {
  }

  private record BuiltEntry(
      boolean replace,
      List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> entities,
      List<Either<String, IEntitySlotEntry>> slots,
      List<ResourceCondition> conditions) implements Entry {
  }
}
