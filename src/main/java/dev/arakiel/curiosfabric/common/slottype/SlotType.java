package dev.arakiel.curiosfabric.common.slottype;

import com.mojang.logging.LogUtils;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import dev.arakiel.curiosfabric.CuriosFabricConstants;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import dev.arakiel.curiosfabric.api.type.capability.ICurio;

public final class SlotType implements ISlotType {

  private static final Logger LOGGER = LogUtils.getLogger();
  private final String identifier;
  private final String mappingIdentifier;
  private final SlotSource source;
  private final int order;
  private final boolean explicitOrder;
  private final int size;
  private final boolean useNativeGui;
  private final boolean hasCosmetic;
  private final ResourceLocation icon;
  private final ICurio.DropRule dropRule;
  private final boolean renderToggle;
  private final Set<ResourceLocation> validators;

  public static ISlotType from(CompoundTag tag) {
    Builder builder = new Builder(tag.getString("Identifier"));
    builder.mappingIdentifier(tag.contains("MappingIdentifier", Tag.TAG_STRING)
        ? tag.getString("MappingIdentifier") : tag.getString("Identifier"));
    builder.source(SlotSource.fromId(tag.getString("Source")));
    builder.icon(new ResourceLocation(tag.getString("Icon")));
    int order = tag.getInt("Order");
    boolean explicitOrder = tag.contains("ExplicitOrder", Tag.TAG_BYTE)
        ? tag.getBoolean("ExplicitOrder") : order != 1000;
    builder.order(order, false, explicitOrder);
    builder.size(tag.getInt("Size"));
    builder.useNativeGui(tag.getBoolean("UseNativeGui"));
    builder.hasCosmetic(tag.getBoolean("HasCosmetic"));
    builder.renderToggle(tag.getBoolean("ToggleRender"));
    builder.dropRule(ICurio.DropRule.values()[tag.getInt("DropRule")]);
    for (Tag validator : tag.getList("Validators", Tag.TAG_STRING)) {
      if (validator instanceof StringTag stringTag) {
        builder.validator(new ResourceLocation(stringTag.getAsString()));
      }
    }
    return builder.build();
  }

  private SlotType(Builder builder) {
    this.identifier = builder.identifier;
    this.mappingIdentifier = builder.mappingIdentifier;
    this.source = builder.source;
    this.order = builder.order;
    this.explicitOrder = builder.explicitOrder;
    this.size = builder.size;
    this.useNativeGui = builder.useNativeGui;
    this.hasCosmetic = builder.hasCosmetic;
    this.icon = builder.icon;
    this.dropRule = builder.dropRule;
    this.renderToggle = builder.renderToggle;
    this.validators = builder.validators;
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
  public ResourceLocation getIcon() {
    return this.icon;
  }

  @Override
  public int getOrder() {
    return this.order;
  }

  public boolean hasExplicitOrder() {
    return this.explicitOrder;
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
  public ICurio.DropRule getDropRule() {
    return this.dropRule;
  }

  @Override
  public Set<ResourceLocation> getValidators() {
    return this.validators;
  }

  @Override
  public boolean equals(Object other) {
    return this == other || other != null && this.getClass() == other.getClass()
        && this.identifier.equals(((SlotType) other).identifier);
  }

  @Override
  public int hashCode() {
    return Objects.hash(this.identifier);
  }

  @Override
  public int compareTo(ISlotType other) {
    if (this.identifier.equals(other.getIdentifier())) {
      return 0;
    }
    int sourceTier = this.source == SlotSource.CURIOSFABRIC ? 0 : 1;
    int otherTier = other instanceof SlotType slotType
        && slotType.source != SlotSource.CURIOSFABRIC ? 1 : 0;
    if (sourceTier != otherTier) {
      return Integer.compare(sourceTier, otherTier);
    }
    int comparison = Integer.compare(this.order, other.getOrder());
    return comparison != 0 ? comparison : this.identifier.compareTo(other.getIdentifier());
  }

  @Override
  public CompoundTag writeNbt() {
    CompoundTag tag = new CompoundTag();
    tag.putString("Identifier", this.identifier);
    tag.putString("MappingIdentifier", this.mappingIdentifier);
    tag.putString("Source", this.source.id());
    tag.putString("Icon", this.icon.toString());
    tag.putInt("Order", this.order);
    tag.putBoolean("ExplicitOrder", this.explicitOrder);
    tag.putInt("Size", this.size);
    tag.putBoolean("UseNativeGui", this.useNativeGui);
    tag.putBoolean("HasCosmetic", this.hasCosmetic);
    tag.putBoolean("ToggleRender", this.renderToggle);
    tag.putInt("DropRule", this.dropRule.ordinal());
    ListTag list = new ListTag();
    for (ResourceLocation validator : this.validators) {
      list.add(StringTag.valueOf(validator.toString()));
    }
    tag.put("Validators", list);
    return tag;
  }

  public static class Builder {

    private final String identifier;
    private String mappingIdentifier;
    private SlotSource source;
    private Integer order;
    private boolean explicitOrder;
    private Integer size;
    private int sizeMod;
    private Boolean useNativeGui;
    private Boolean hasCosmetic;
    private Boolean renderToggle;
    private ResourceLocation icon = new ResourceLocation(CuriosFabricConstants.MOD_ID,
        "slot/empty_curio_slot");
    private ICurio.DropRule dropRule = ICurio.DropRule.DEFAULT;
    private Set<ResourceLocation> validators;

    public Builder(String identifier) {
      this.identifier = identifier;
      this.mappingIdentifier = identifier;
    }

    public void apply(Builder builder) {
      if (!builder.identifier.equals(this.identifier)) {
        LOGGER.error("Mismatched slot builders {} and {}", builder.identifier, this.identifier);
        return;
      }
      if (builder.source != null) {
        this.sourceIfAbsent(builder.source);
      }
      if (builder.mappingIdentifier != null) {
        this.mappingIdentifier = builder.mappingIdentifier;
      }
      if (builder.order != null) {
        this.order(builder.order, false, builder.explicitOrder);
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

    public Builder icon(ResourceLocation icon) {
      this.icon = icon;
      return this;
    }

    public Builder mappingIdentifier(String mappingIdentifier) {
      this.mappingIdentifier = mappingIdentifier;
      return this;
    }

    public Builder source(SlotSource source) {
      this.source = source;
      return this;
    }

    public Builder sourceIfAbsent(SlotSource source) {
      if (this.source == null) {
        this.source = source;
      }
      return this;
    }

    public Builder order(int order) {
      return this.order(order, false);
    }

    public Builder order(int order, boolean replace) {
      return this.order(order, replace, true);
    }

    public Builder order(int order, boolean replace, boolean explicit) {
      this.order = !replace && this.order != null ? Math.min(this.order, order) : order;
      this.explicitOrder |= explicit;
      return this;
    }

    public Builder size(int size) {
      return this.size(size, false);
    }

    public Builder size(int size, String operation) {
      return this.size(size, operation, false);
    }

    public Builder size(int size, boolean replace) {
      return this.size(size, "SET", replace);
    }

    public Builder size(int size, String operation, boolean replace) {
      switch (operation) {
        case "SET" -> {
          this.size = !replace && this.size != null ? Math.max(this.size, size) : size;
          if (replace) {
            this.sizeMod = 0;
          }
        }
        case "ADD" -> this.sizeMod = replace ? size : this.sizeMod + size;
        case "REMOVE" -> this.sizeMod = replace ? -size : this.sizeMod - size;
        default -> LOGGER.error("Unknown slot size operation: {}", operation);
      }
      return this;
    }

    public Builder useNativeGui(boolean value) {
      return this.useNativeGui(value, false);
    }

    public Builder useNativeGui(boolean value, boolean replace) {
      this.useNativeGui = !replace && this.useNativeGui != null
          ? this.useNativeGui && value : value;
      return this;
    }

    public Builder renderToggle(boolean value) {
      return this.renderToggle(value, false);
    }

    public Builder renderToggle(boolean value, boolean replace) {
      this.renderToggle = !replace && this.renderToggle != null
          ? this.renderToggle && value : value;
      return this;
    }

    public Builder hasCosmetic(boolean value) {
      return this.hasCosmetic(value, false);
    }

    public Builder hasCosmetic(boolean value, boolean replace) {
      this.hasCosmetic = !replace && this.hasCosmetic != null
          ? this.hasCosmetic || value : value;
      return this;
    }

    public Builder dropRule(ICurio.DropRule dropRule) {
      this.dropRule = dropRule;
      return this;
    }

    public Builder dropRule(String dropRule) {
      try {
        this.dropRule = ICurio.DropRule.valueOf(dropRule);
      } catch (IllegalArgumentException exception) {
        LOGGER.error("{} is not a valid drop rule!", dropRule);
      }
      return this;
    }

    public Builder validator(ResourceLocation predicate) {
      if (this.validators == null) {
        this.validators = new HashSet<>();
      }
      this.validators.add(predicate);
      return this;
    }

    public SlotType build() {
      if (this.order == null) {
        this.order = 1000;
      }
      if (this.size == null) {
        this.size = 1;
      }
      this.size = Math.max(this.size + this.sizeMod, 0);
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
            Set.of(new ResourceLocation(CuriosFabricConstants.MOD_ID, "tag"));
      }
      if (this.source == null) {
        this.source = SlotSource.CURIOSFABRIC;
      }
      return new SlotType(this);
    }
  }
}
