package dev.arakiel.curiosfabric.common.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import dev.arakiel.curiosfabric.api.common.DropRule;
import dev.arakiel.curiosfabric.api.type.data.ISlotData;
import dev.arakiel.curiosfabric.common.util.CuriosConditions;

/** Mutable data-generation builder for a Curios slot definition. */
public class SlotData implements ISlotData {

  private final String id;
  private Integer order;
  private Integer size;
  private String operation;
  private Boolean useNativeGui;
  private Boolean hasCosmetic;
  private Identifier icon;
  private DropRule dropRule;
  private Boolean renderToggle;
  private Boolean replace;
  private List<ResourceCondition> conditions;
  private Set<Identifier> validators;
  private Set<EntityType<?>> entities;
  private Set<TagKey<EntityType<?>>> entityTags;

  public SlotData(String id) {
    this.id = id;
  }

  @Override
  public SlotData replace(boolean replace) {
    this.replace = replace;
    return this;
  }

  @Override
  public SlotData order(int order) {
    this.order = order;
    return this;
  }

  @Override
  public SlotData size(int size) {
    this.size = size;
    return this;
  }

  @Override
  public SlotData operation(String operation) {
    this.operation = operation;
    return this;
  }

  @Override
  public SlotData operation(AttributeModifier.Operation operation) {
    this.operation = operation == AttributeModifier.Operation.ADD_VALUE ? "ADD" : "SET";
    return this;
  }

  @Override
  public SlotData useNativeGui(boolean useNativeGui) {
    this.useNativeGui = useNativeGui;
    return this;
  }

  @Override
  public SlotData addCosmetic(boolean addCosmetic) {
    this.hasCosmetic = addCosmetic;
    return this;
  }

  @Override
  public SlotData renderToggle(boolean renderToggle) {
    this.renderToggle = renderToggle;
    return this;
  }

  @Override
  public SlotData icon(Identifier icon) {
    this.icon = icon;
    return this;
  }

  @Override
  public SlotData dropRule(DropRule dropRule) {
    this.dropRule = dropRule;
    return this;
  }

  @Override
  public SlotData addCondition(ResourceCondition... conditions) {
    if (this.conditions == null) {
      this.conditions = new ArrayList<>();
    }
    this.conditions.addAll(Arrays.asList(conditions));
    return this;
  }

  @Override
  public SlotData addValidator(Identifier... ids) {
    if (this.validators == null) {
      this.validators = new LinkedHashSet<>();
    }
    this.validators.addAll(Arrays.asList(ids));
    return this;
  }

  @Override
  public SlotData addEntity(EntityType<?>... entityTypes) {
    if (this.entities == null) {
      this.entities = new LinkedHashSet<>();
    }
    this.entities.addAll(Arrays.asList(entityTypes));
    return this;
  }

  @Override
  public SlotData addEntities(TagKey<EntityType<?>>... tags) {
    if (this.entityTags == null) {
      this.entityTags = new LinkedHashSet<>();
    }
    this.entityTags.addAll(Arrays.asList(tags));
    return this;
  }

  @Override
  public String getId() {
    return this.id;
  }

  @Override
  public Entry build() {
    List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> entityEntries =
        new ArrayList<>();
    if (this.entityTags != null) {
      this.entityTags.forEach(tag -> entityEntries.add(Either.left(tag)));
    }
    if (this.entities != null) {
      for (EntityType<?> entity : this.entities) {
        ResourceKey<EntityType<?>> key = BuiltInRegistries.ENTITY_TYPE.getResourceKey(entity)
            .orElse(null);
        if (key != null) {
          entityEntries.add(Either.right(key));
        }
      }
    }
    return new SlotEntry(
        this.replace != null && this.replace,
        Optional.of(this.id),
        Optional.ofNullable(this.order),
        Optional.ofNullable(this.size),
        Optional.ofNullable(this.operation),
        Optional.ofNullable(this.useNativeGui),
        Optional.ofNullable(this.hasCosmetic),
        Optional.ofNullable(this.icon),
        Optional.ofNullable(this.dropRule),
        Optional.ofNullable(this.renderToggle),
        this.conditions == null ? List.of() : List.copyOf(this.conditions),
        this.validators == null ? Optional.empty() : Optional.of(List.copyOf(this.validators)),
        entityEntries.isEmpty()
            ? Optional.empty()
            : Optional.of(List.copyOf(entityEntries)));
  }

  public SlotData copy() {
    return this.copy(this.id);
  }

  public SlotData copy(String copiedId) {
    SlotData copy = new SlotData(copiedId)
        .replace(this.replace != null && this.replace);
    if (this.order != null) {
      copy.order(this.order);
    }
    if (this.size != null) {
      copy.size(this.size);
    }
    if (this.operation != null) {
      copy.operation(this.operation);
    }
    if (this.useNativeGui != null) {
      copy.useNativeGui(this.useNativeGui);
    }
    if (this.hasCosmetic != null) {
      copy.addCosmetic(this.hasCosmetic);
    }
    if (this.icon != null) {
      copy.icon(this.icon);
    }
    if (this.dropRule != null) {
      copy.dropRule(this.dropRule);
    }
    if (this.renderToggle != null) {
      copy.renderToggle(this.renderToggle);
    }
    if (this.conditions != null) {
      copy.addCondition(this.conditions.toArray(ResourceCondition[]::new));
    }
    if (this.validators != null) {
      copy.addValidator(this.validators.toArray(Identifier[]::new));
    }
    if (this.entities != null) {
      copy.addEntity(this.entities.toArray(EntityType[]::new));
    }
    if (this.entityTags != null) {
      @SuppressWarnings("unchecked")
      TagKey<EntityType<?>>[] tags = this.entityTags.toArray(TagKey[]::new);
      copy.addEntities(tags);
    }
    return copy;
  }

  @Override
  public JsonObject serialize(HolderLookup.Provider provider) {
    JsonObject jsonObject = new JsonObject();
    if (this.replace != null) {
      jsonObject.addProperty("replace", this.replace);
    }
    if (this.order != null) {
      jsonObject.addProperty("order", this.order);
    }
    if (this.size != null) {
      jsonObject.addProperty("size", this.size);
    }
    if (this.operation != null) {
      jsonObject.addProperty("operation", this.operation);
    }
    if (this.useNativeGui != null) {
      jsonObject.addProperty("use_native_gui", this.useNativeGui);
    }
    if (this.hasCosmetic != null) {
      jsonObject.addProperty("add_cosmetic", this.hasCosmetic);
    }
    if (this.icon != null) {
      jsonObject.addProperty("icon", this.icon.toString());
    }
    if (this.dropRule != null) {
      jsonObject.addProperty("drop_rule", this.dropRule.getSerializedName());
    }
    if (this.renderToggle != null) {
      jsonObject.addProperty("render_toggle", this.renderToggle);
    }
    if (this.conditions != null) {
      CuriosConditions.write(jsonObject, this.conditions);
    }
    if (this.validators != null) {
      JsonArray array = new JsonArray();
      this.validators.forEach(validator -> array.add(validator.toString()));
      jsonObject.add("validators", array);
    }
    if (this.entities != null || this.entityTags != null) {
      JsonArray array = new JsonArray();
      if (this.entityTags != null) {
        this.entityTags.forEach(tag -> array.add("#" + tag.location()));
      }
      if (this.entities != null) {
        this.entities.forEach(entity -> {
          Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entity);
          if (entityId != null) {
            array.add(entityId.toString());
          }
        });
      }
      jsonObject.add("entities", array);
    }
    return jsonObject;
  }

  private record SlotEntry(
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
      Optional<List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>>> entities)
      implements Entry {
  }
}
