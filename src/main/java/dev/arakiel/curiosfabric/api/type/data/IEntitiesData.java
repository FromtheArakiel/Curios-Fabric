package dev.arakiel.curiosfabric.api.type.data;

import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import dev.arakiel.curiosfabric.api.CuriosSlotTypes;

/** Used in data generation to represent entity slot assignments. */
public interface IEntitiesData {

  IEntitiesData replace(boolean replace);

  IEntitiesData addPlayer();

  IEntitiesData addEntities(EntityType<?>... entityTypes);

  IEntitiesData addEntities(TagKey<EntityType<?>>... tags);

  IEntitiesData addAllPresetSlots();

  IEntitiesData addAllPresetSlotsExcept(CuriosSlotTypes.Preset... presets);

  IEntitiesData addPresetSlots(CuriosSlotTypes.Preset... presets);

  IEntitiesData addSlots(String... slots);

  IEntitiesData addSlots(boolean create, ISlotData... slots);

  IEntitiesData addSlots(ISlotData... slots);

  IEntitiesData addCondition(ResourceCondition condition);

  Entry build();

  JsonObject serialize(HolderLookup.Provider provider);

  interface IEntitySlotEntry {
    boolean create();

    ISlotData.Entry slot();
  }

  interface Entry {
    Codec<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> ENTITY_CODEC =
        ISlotData.Entry.ENTITY_CODEC;

    Codec<IEntitySlotEntry> ENTITY_SLOT_CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
                Codec.BOOL.optionalFieldOf("create", true)
                    .forGetter(IEntitySlotEntry::create),
                ISlotData.Entry.CODEC.fieldOf("slot").forGetter(IEntitySlotEntry::slot))
            .apply(instance, (create, slot) -> newEntitySlot(create, slot)));

    Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("replace", false).forGetter(Entry::replace),
            ENTITY_CODEC.listOf().optionalFieldOf("entities", List.of())
                .forGetter(Entry::entities),
            Codec.either(Codec.STRING, ENTITY_SLOT_CODEC).listOf()
                .optionalFieldOf("slots", List.of())
                .forGetter(Entry::slots),
            ResourceCondition.LIST_CODEC
                .optionalFieldOf(ResourceConditions.CONDITIONS_KEY, List.of())
                .forGetter(Entry::conditions))
        .apply(instance, (replace, entities, slots, conditions) ->
            newEntry(replace, entities, slots, conditions)));

    private static IEntitySlotEntry newEntitySlot(boolean create, ISlotData.Entry slot) {
      return new IEntitySlotEntry() {
        @Override
        public boolean create() {
          return create;
        }

        @Override
        public ISlotData.Entry slot() {
          return slot;
        }
      };
    }

    private static Entry newEntry(
        boolean replace,
        List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> entities,
        List<Either<String, IEntitySlotEntry>> slots,
        List<ResourceCondition> conditions) {
      return new Entry() {
        @Override
        public boolean replace() {
          return replace;
        }

        @Override
        public List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> entities() {
          return entities;
        }

        @Override
        public List<Either<String, IEntitySlotEntry>> slots() {
          return slots;
        }

        @Override
        public List<ResourceCondition> conditions() {
          return conditions;
        }
      };
    }

    boolean replace();

    List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> entities();

    List<Either<String, IEntitySlotEntry>> slots();

    List<ResourceCondition> conditions();
  }
}
