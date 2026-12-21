package dev.arakiel.curiosfabric.api.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import dev.arakiel.curiosfabric.api.CuriosResources;
import dev.arakiel.curiosfabric.api.CuriosSlotTypes;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.common.DropRule;

public interface ISlotType extends Comparable<ISlotType> {

  Identifier GENERIC_ICON = CuriosResources.resource("textures/gui/generic_icon.png");

  private static Set<EntityType<?>> decodeEntities(java.util.List<String> encoded) {
    Set<EntityType<?>> entities = new HashSet<>();
    for (String value : encoded) {
      if (value.startsWith("#")) {
        TagKey<EntityType<?>> tag = TagKey.create(
            Registries.ENTITY_TYPE, Identifier.parse(value.substring(1)));
        BuiltInRegistries.ENTITY_TYPE.get(tag)
            .ifPresent(holders -> holders.forEach(holder -> entities.add(holder.value())));
      } else {
        BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(value))
            .ifPresent(holder -> entities.add(holder.value()));
      }
    }
    return Set.copyOf(entities);
  }

  private static java.util.List<String> encodeEntities(Set<EntityType<?>> entities) {
    java.util.List<String> result = new java.util.ArrayList<>();
    for (EntityType<?> type : entities) {
      Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
      if (id != null) {
        result.add(id.toString());
      }
    }
    return result;
  }

  Codec<ISlotType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
          Codec.STRING.fieldOf("id").forGetter(ISlotType::getId),
          Codec.INT.optionalFieldOf("order", 0).forGetter(ISlotType::getOrder),
          Codec.INT.optionalFieldOf("size", 1).forGetter(ISlotType::getSize),
          Codec.BOOL.optionalFieldOf("use_native_gui", true).forGetter(ISlotType::useNativeGui),
          Codec.BOOL.optionalFieldOf("add_cosmetic", false).forGetter(ISlotType::hasCosmetic),
          Identifier.CODEC.optionalFieldOf("icon", GENERIC_ICON).forGetter(ISlotType::getIcon),
          DropRule.CODEC.optionalFieldOf("drop_rule", DropRule.DEFAULT)
              .forGetter(ISlotType::getDropRule),
          Codec.BOOL.optionalFieldOf("render_toggle", true)
              .forGetter(ISlotType::canToggleRendering),
          Identifier.CODEC.listOf().fieldOf("validators").forGetter(type ->
              type.getValidators().stream().toList()),
          Codec.STRING.listOf()
              .xmap(ISlotType::decodeEntities, ISlotType::encodeEntities)
              .fieldOf("entities")
              .forGetter(ISlotType::getDefaultEntityTypes))
      .apply(instance, (id, order, size, nativeGui, cosmetic, icon, dropRule, renderToggle,
                        validators, entities) -> {
        var builder = new dev.arakiel.curiosfabric.common.slottype.SlotType.Builder(id)
            .order(order)
            .size(size)
            .useNativeGui(nativeGui)
            .hasCosmetic(cosmetic)
            .renderToggle(renderToggle)
            .icon(icon)
            .dropRule(dropRule);
        validators.forEach(builder::validator);
        entities.forEach(builder::entity);
        return builder.build();
      }));

  StreamCodec<RegistryFriendlyByteBuf, ISlotType> STREAM_CODEC = StreamCodec.of(
      (buffer, type) -> ByteBufCodecs.fromCodec(CODEC).encode(buffer, type),
      buffer -> ByteBufCodecs.fromCodec(CODEC).decode(buffer));

  static ISlotType get(String id) {
    return CuriosSlotTypes.getSlotType(id);
  }

  default String getId() {
    return this.getIdentifier();
  }

  String getIdentifier();

  Identifier getIcon();

  int getOrder();

  int getSize();

  boolean useNativeGui();

  boolean hasCosmetic();

  boolean canToggleRendering();

  DropRule getDropRule();

  Set<Identifier> getValidators();

  Set<EntityType<?>> getDefaultEntityTypes();

  default boolean isItemValid(SlotContext slotContext, net.minecraft.world.item.ItemStack stack) {
    return CuriosSlotTypes.testPredicates(slotContext, stack, this.getValidators());
  }

  default int compareTo(ISlotType other) {
    if (this.getId().equals(other.getId())) {
      return 0;
    }
    int comparison = Integer.compare(this.getOrder(), other.getOrder());
    return comparison != 0 ? comparison : this.getId().compareTo(other.getId());
  }

}

