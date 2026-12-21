package dev.arakiel.curiosfabric.api.type.data;

import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import dev.arakiel.curiosfabric.api.common.DropRule;

/** Used in data generation to represent slot data. */
public interface ISlotData {

  ISlotData replace(boolean replace);

  ISlotData order(int order);

  ISlotData size(int size);

  ISlotData operation(String operation);

  default ISlotData operation(AttributeModifier.Operation operation) {
    return this.operation(
        operation == AttributeModifier.Operation.ADD_VALUE ? "ADD" : "SET");
  }

  ISlotData useNativeGui(boolean useNativeGui);

  ISlotData addCosmetic(boolean addCosmetic);

  ISlotData renderToggle(boolean renderToggle);

  ISlotData icon(Identifier icon);

  ISlotData dropRule(DropRule dropRule);

  ISlotData addCondition(ResourceCondition... conditions);

  ISlotData addValidator(Identifier... ids);

  ISlotData addEntity(EntityType<?>... entityTypes);

  ISlotData addEntities(TagKey<EntityType<?>>... tags);

  String getId();

  Entry build();

  JsonObject serialize(HolderLookup.Provider provider);

  interface Entry {
    com.mojang.serialization.Codec<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>>
        ENTITY_CODEC = Codec.STRING.xmap(
            value -> value.startsWith("#")
                ? Either.left(TagKey.create(
                    Registries.ENTITY_TYPE, Identifier.parse(value.substring(1))))
                : Either.right(ResourceKey.create(
                    Registries.ENTITY_TYPE, Identifier.parse(value))),
            either -> either.map(
                tag -> "#" + tag.location(),
                key -> key.identifier().toString()));

    Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("replace", false).forGetter(Entry::replace),
            Codec.STRING.optionalFieldOf("id").forGetter(Entry::id),
            Codec.INT.optionalFieldOf("order").forGetter(Entry::order),
            Codec.INT.optionalFieldOf("size").forGetter(Entry::size),
            Codec.STRING.optionalFieldOf("operation").forGetter(Entry::operation),
            Codec.BOOL.optionalFieldOf("use_native_gui").forGetter(Entry::useNativeGui),
            Codec.BOOL.optionalFieldOf("add_cosmetic").forGetter(Entry::hasCosmetic),
            Identifier.CODEC.optionalFieldOf("icon").forGetter(Entry::icon),
            DropRule.CODEC.optionalFieldOf("drop_rule").forGetter(Entry::dropRule),
            Codec.BOOL.optionalFieldOf("render_toggle").forGetter(Entry::renderToggle),
            ResourceCondition.LIST_CODEC
                .optionalFieldOf(ResourceConditions.CONDITIONS_KEY, List.of())
                .forGetter(Entry::conditions),
            Identifier.CODEC.listOf().optionalFieldOf("validators")
                .forGetter(Entry::validators),
            ENTITY_CODEC.listOf().optionalFieldOf("entities").forGetter(Entry::entities))
        .apply(instance, (replace, id, order, size, operation, useNativeGui, hasCosmetic,
                          icon, dropRule, renderToggle, conditions, validators, entities) ->
            newEntry(
                replace,
                id,
                order,
                size,
                operation,
                useNativeGui,
                hasCosmetic,
                icon,
                dropRule,
                renderToggle,
                conditions,
                validators,
                entities)));

    private static Entry newEntry(
        boolean replace,
        Optional<String> id,
        Optional<Integer> order,
        Optional<Integer> size,
        Optional<String> operation,
        Optional<Boolean> useNativeGui,
        Optional<Boolean> hasCosmetic,
        Optional<Identifier> icon,
        Optional<DropRule> dropRule,
        Optional<Boolean> renderToggle,
        List<ResourceCondition> conditions,
        Optional<List<Identifier>> validators,
        Optional<List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>>> entities) {
      return new Entry() {
        @Override
        public boolean replace() {
          return replace;
        }

        @Override
        public Optional<String> id() {
          return id;
        }

        @Override
        public Optional<Integer> order() {
          return order;
        }

        @Override
        public Optional<Integer> size() {
          return size;
        }

        @Override
        public Optional<String> operation() {
          return operation;
        }

        @Override
        public Optional<Boolean> useNativeGui() {
          return useNativeGui;
        }

        @Override
        public Optional<Boolean> hasCosmetic() {
          return hasCosmetic;
        }

        @Override
        public Optional<Identifier> icon() {
          return icon;
        }

        @Override
        public Optional<DropRule> dropRule() {
          return dropRule;
        }

        @Override
        public Optional<Boolean> renderToggle() {
          return renderToggle;
        }

        @Override
        public List<ResourceCondition> conditions() {
          return conditions;
        }

        @Override
        public Optional<List<Identifier>> validators() {
          return validators;
        }

        @Override
        public Optional<List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>>> entities() {
          return entities;
        }
      };
    }

    boolean replace();

    Optional<String> id();

    Optional<Integer> order();

    Optional<Integer> size();

    Optional<String> operation();

    Optional<Boolean> useNativeGui();

    Optional<Boolean> hasCosmetic();

    Optional<Identifier> icon();

    Optional<DropRule> dropRule();

    Optional<Boolean> renderToggle();

    List<ResourceCondition> conditions();

    Optional<List<Identifier>> validators();

    Optional<List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>>> entities();
  }
}
