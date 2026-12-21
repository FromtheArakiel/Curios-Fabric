package dev.arakiel.curiosfabric.common.slottype;

import java.util.HashSet;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.apache.commons.lang3.EnumUtils;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.common.slottype.SlotSource;
import dev.arakiel.curiosfabric.api.common.DropRule;

public final class SlotType implements ISlotType {

  private final String identifier;
  private final String mappingIdentifier;
  private final SlotSource source;
  private final Integer order;
  private final int size;
  private final boolean useNativeGui;
  private final boolean hasCosmetic;
  private final Identifier icon;
  private final DropRule dropRule;
  private final boolean renderToggle;
  private final Set<Identifier> validators;
  private final Set<EntityType<?>> defaultEntityTypes;

  public static ISlotType from(CompoundTag tag) {
    Builder builder = new Builder(tag.getStringOr("Identifier", ""));
    builder.mappingIdentifier(tag.contains("MappingIdentifier")
        ? tag.getStringOr("MappingIdentifier", "") : tag.getStringOr("Identifier", ""));
    builder.source(SlotSource.fromId(tag.getStringOr("Source", "")));
    builder.icon(Identifier.parse(tag.getStringOr("Icon", "")));
    if (tag.contains("Order")) {
      builder.order(tag.getIntOr("Order", 0), true);
    }
    builder.size(tag.getIntOr("Size", 0));
    builder.useNativeGui(tag.getBooleanOr("UseNativeGui", false));
    builder.hasCosmetic(tag.getBooleanOr("HasCosmetic", false));
    builder.renderToggle(tag.getBooleanOr("ToggleRender", false));
    builder.dropRule(DropRule.values()[tag.getIntOr("DropRule", 0)]);
    ListTag list = tag.getListOrEmpty("Validators");
    for (Tag tag1 : list) {

      if (tag1 instanceof StringTag stringTag) {
        builder.validator(Identifier.parse(stringTag.value()));
      }
    }
    ListTag entities = tag.getListOrEmpty("Entities");
    for (Tag entityTag : entities) {
      if (entityTag instanceof StringTag stringTag) {
        BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(stringTag.value()))
            .ifPresent(holder -> builder.entity(holder.value()));
      }
    }
    return builder.build();
  }

  private SlotType(Builder builder) {
    this.identifier = builder.identifier;
    this.mappingIdentifier = builder.mappingIdentifier;
    this.source = builder.source;
    this.order = builder.order;
    this.size = builder.size;
    this.useNativeGui = builder.useNativeGui;
    this.hasCosmetic = builder.hasCosmetic;
    this.icon = builder.icon;
    this.dropRule = builder.dropRule;
    this.renderToggle = builder.renderToggle;
    this.validators = builder.validators;
    this.defaultEntityTypes = builder.defaultEntityTypes == null
        ? Set.of()
        : Set.copyOf(builder.defaultEntityTypes);
  }

  @Override
  public String getIdentifier() {
    return this.identifier;
  }

  public String getMappingIdentifier() {
    return this.mappingIdentifier;
  }

  public SlotSource getSource() {
    return this.source;
  }

  @Override
  public Identifier getIcon() {
    return this.icon;
  }

  @Override
  public int getOrder() {
    return this.order == null ? 0 : this.order;
  }

  public OptionalInt getOrderOptional() {
    return this.order == null ? OptionalInt.empty() : OptionalInt.of(this.order);
  }

  @Override
  public int getSize() {
    return this.size;
  }

  @Override
  public boolean useNativeGui() {
    return this.useNativeGui;
  }

  @Override
  public boolean hasCosmetic() {
    return this.hasCosmetic;
  }

  @Override
  public boolean canToggleRendering() {
    return this.renderToggle;
  }

  @Override
  public DropRule getDropRule() {
    return this.dropRule;
  }

  @Override
  public Set<Identifier> getValidators() {
    return this.validators;
  }

  @Override
  public Set<EntityType<?>> getDefaultEntityTypes() {
    return this.defaultEntityTypes;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    SlotType that = (SlotType) o;
    return this.identifier.equals(that.identifier);
  }

  @Override
  public int hashCode() {
    return Objects.hash(this.identifier);
  }

  @Override
  public int compareTo(ISlotType otherType) {
    if (this.identifier.equals(otherType.getIdentifier())) {
      return 0;
    }
    int comparison = Integer.compare(this.getOrder(), otherType.getOrder());
    return comparison != 0 ? comparison : this.identifier.compareTo(otherType.getIdentifier());
  }

  public CompoundTag writeNbt() {
    CompoundTag tag = new CompoundTag();
    tag.putString("Identifier", this.identifier);
    tag.putString("MappingIdentifier", this.mappingIdentifier);
    tag.putString("Source", this.source.id());
    tag.putString("Icon", this.icon.toString());
    if (this.order != null) {
      tag.putInt("Order", this.order);
    }
    tag.putInt("Size", this.size);
    tag.putBoolean("UseNativeGui", this.useNativeGui);
    tag.putBoolean("HasCosmetic", this.hasCosmetic);
    tag.putBoolean("ToggleRender", this.renderToggle);
    tag.putInt("DropRule", this.dropRule.ordinal());
    ListTag list = new ListTag();

    for (Identifier slotResultPredicate : this.validators) {
      list.add(StringTag.valueOf(slotResultPredicate.toString()));
    }
    tag.put("Validators", list);
    ListTag entityList = new ListTag();
    for (EntityType<?> entityType : this.defaultEntityTypes) {
      Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
      if (entityId != null) {
        entityList.add(StringTag.valueOf(entityId.toString()));
      }
    }
    tag.put("Entities", entityList);
    return tag;
  }

  public static class Builder {

    private final String identifier;
    private String mappingIdentifier;
    private SlotSource source = null;
    private Integer order = null;
    private Integer size = null;
    private int sizeMod = 0;
    private Boolean useNativeGui = null;
    private Boolean hasCosmetic = null;
    private Boolean renderToggle = null;
    private Identifier icon =
        Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "slot/empty_curio_slot");
    private DropRule dropRule = DropRule.DEFAULT;
    private Set<Identifier> validators = null;
    private Set<EntityType<?>> defaultEntityTypes = null;

    public Builder(String identifier) {
      this.identifier = identifier;
      this.mappingIdentifier = identifier;
    }

    public void apply(Builder builder) {

      if (!builder.identifier.equals(this.identifier)) {
        CuriosFabricConstants.LOG.error("Mismatched slot builders {} and {}", builder.identifier,
            this.identifier);
        return;
      }

      if (builder.source != null) {
        sourceIfAbsent(builder.source);
      }

      if (builder.mappingIdentifier != null) {
        this.mappingIdentifier = builder.mappingIdentifier;
      }

      if (builder.order != null) {
        this.order(builder.order);
      }

      if (builder.size != null) {
        this.size(builder.size);
      }

      if (builder.useNativeGui != null) {
        this.useNativeGui(builder.useNativeGui);
      }

      if (builder.hasCosmetic != null) {
        this.hasCosmetic(builder.hasCosmetic);
      }

      if (builder.renderToggle != null) {
        this.renderToggle(builder.renderToggle);
      }

      if (builder.icon != null) {
        this.icon(builder.icon);
      }

      if (builder.dropRule != null) {
        this.dropRule(builder.dropRule);
      }

      if (builder.validators != null) {
        this.validators = Set.copyOf(builder.validators);
      }
    }

    public Builder icon(Identifier icon) {
      this.icon = icon;
      return this;
    }

    public Builder source(SlotSource source) {
      this.source = source;
      return this;
    }

    public Builder mappingIdentifier(String mappingIdentifier) {
      this.mappingIdentifier = mappingIdentifier;
      return this;
    }

    public Builder sourceIfAbsent(SlotSource source) {
      if (this.source == null) {
        this.source = source;
      }
      return this;
    }

    public Builder order(int order) {
      return order(order, false);
    }

    public Builder order(int order, boolean replace) {
      this.order = replace || this.order == null ? order : Math.min(this.order, order);
      return this;
    }

    public Builder size(int size) {
      return size(size, false);
    }

    public Builder size(int size, String operation) {
      return size(size, operation, false);
    }

    public Builder size(int size, boolean replace) {
      return size(size, "SET", replace);
    }

    public Builder size(int size, String operation, boolean replace) {

      switch (operation) {
        case "SET" -> {
          this.size = replace || this.size == null ? size : Math.max(this.size, size);

          if (replace) {
            this.sizeMod = 0;
          }
        }
        case "ADD" -> this.sizeMod = replace ? size : this.sizeMod + size;
        case "REMOVE" -> this.sizeMod = replace ? -size : this.sizeMod - size;
      }
      return this;
    }

    public Builder useNativeGui(boolean useNativeGui) {
      return useNativeGui(useNativeGui, false);
    }

    public Builder useNativeGui(boolean useNativeGui, boolean replace) {
      this.useNativeGui =
          replace || this.useNativeGui == null ? useNativeGui : this.useNativeGui && useNativeGui;
      return this;
    }

    public Builder renderToggle(boolean renderToggle) {
      return renderToggle(renderToggle, false);
    }

    public Builder renderToggle(boolean renderToggle, boolean replace) {
      this.renderToggle =
          replace || this.renderToggle == null ? renderToggle : this.renderToggle && renderToggle;
      return this;
    }

    public Builder hasCosmetic(boolean hasCosmetic) {
      return hasCosmetic(hasCosmetic, false);
    }

    public Builder hasCosmetic(boolean hasCosmetic, boolean replace) {
      this.hasCosmetic =
          replace || this.hasCosmetic == null ? hasCosmetic : this.hasCosmetic || hasCosmetic;
      return this;
    }

    public Builder dropRule(DropRule dropRule) {
      this.dropRule = dropRule;
      return this;
    }

    public Builder dropRule(String dropRule) {
      DropRule newRule =
          EnumUtils.getEnum(DropRule.class, dropRule.toUpperCase(java.util.Locale.ROOT));

      if (newRule == null) {
        CuriosFabricConstants.LOG.error(dropRule + " is not a valid drop rule!");
      } else {
        this.dropRule = newRule;
      }
      return this;
    }

    public Builder validator(Identifier slotResultPredicate) {

      if (this.validators == null) {
        this.validators = new HashSet<>();
      }
      this.validators.add(slotResultPredicate);
      return this;
    }

    public Builder entity(EntityType<?> entityType) {
      if (this.defaultEntityTypes == null) {
        this.defaultEntityTypes = new HashSet<>();
      }
      this.defaultEntityTypes.add(entityType);
      return this;
    }

    public SlotType build() {

      if (this.size == null) {
        this.size = 1;
      }
      this.size += this.sizeMod;
      this.size = Math.max(this.size, 0);

      if (this.useNativeGui == null) {
        this.useNativeGui = true;
      }

      if (this.hasCosmetic == null) {
        this.hasCosmetic = false;
      }

      if (this.renderToggle == null) {
        this.renderToggle = true;
      }

      if (this.validators == null) {
        this.validators =
            Set.of(Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "tag"));
      }
      if (this.source == null) {
        this.source = SlotSource.CURIOSFABRIC;
      }
      return new SlotType(this);
    }
  }
}
