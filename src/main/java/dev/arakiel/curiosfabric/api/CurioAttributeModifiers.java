package dev.arakiel.curiosfabric.api;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import dev.arakiel.curiosfabric.api.common.slot.SlotTypePredicate;
import dev.arakiel.curiosfabric.api.type.ISlotType;

/**
 * A data-component representation of Curios attribute modifiers.
 */
public record CurioAttributeModifiers(List<Entry> modifiers, boolean showInTooltip) {

  private static final Codec<Holder<Attribute>> ATTRIBUTE_CODEC =
      Codec.withAlternative(Attribute.CODEC, SlotAttribute.CODEC);

  private static final Codec<CurioAttributeModifiers> FULL_CODEC = RecordCodecBuilder.create(
      instance -> instance.group(
              Entry.CODEC.listOf().fieldOf("modifiers")
                  .forGetter(CurioAttributeModifiers::modifiers),
              Codec.BOOL.optionalFieldOf("show_in_tooltip", true)
                  .forGetter(CurioAttributeModifiers::showInTooltip))
          .apply(instance, CurioAttributeModifiers::new));

  public static final CurioAttributeModifiers EMPTY = new CurioAttributeModifiers(List.of(), true);

  public static final Codec<CurioAttributeModifiers> CODEC = Codec.withAlternative(
      FULL_CODEC, Entry.CODEC.listOf(), modifiers -> new CurioAttributeModifiers(modifiers, true));

  public static final StreamCodec<RegistryFriendlyByteBuf, CurioAttributeModifiers> STREAM_CODEC =
      StreamCodec.composite(
          Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
          CurioAttributeModifiers::modifiers,
          ByteBufCodecs.BOOL,
          CurioAttributeModifiers::showInTooltip,
          CurioAttributeModifiers::new);

  public static Builder builder() {
    return new Builder();
  }

  public CurioAttributeModifiers withTooltip(boolean showInTooltip) {
    return new CurioAttributeModifiers(this.modifiers, showInTooltip);
  }

  public CurioAttributeModifiers withModifierAdded(
      Holder<Attribute> attribute, AttributeModifier modifier, ISlotType slotType) {
    return this.withModifierAdded(attribute, modifier, SlotTypePredicate.builder()
        .withId(slotType.getId())
        .build());
  }

  public CurioAttributeModifiers withModifierAdded(
      Holder<Attribute> attribute, AttributeModifier modifier, String slot) {
    return this.withModifierAdded(
        attribute,
        modifier,
        SlotTypePredicate.builder().withId(slot).build());
  }

  public CurioAttributeModifiers withModifierAdded(
      Holder<Attribute> attribute, AttributeModifier modifier, SlotTypePredicate slotType) {
    ImmutableList.Builder<Entry> builder =
        ImmutableList.builderWithExpectedSize(this.modifiers.size() + 1);
    for (Entry entry : this.modifiers) {
      if (!entry.modifier.id().equals(modifier.id())) {
        builder.add(entry);
      }
    }
    builder.add(new Entry(attribute, modifier, slotType));
    return new CurioAttributeModifiers(builder.build(), this.showInTooltip);
  }

  public void forEach(
      SlotContext slotContext,
      BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
    for (Entry entry : this.modifiers) {
      if (!entry.slotType.matches(slotContext.identifier())) {
        continue;
      }
      AttributeModifier modifier = entry.modifier;
      consumer.accept(
          entry.attributeHolder,
          new AttributeModifier(
              modifier.id().withSuffix(
                  "/" + slotContext.identifier() + "/" + slotContext.index()),
              modifier.amount(),
              modifier.operation()));
    }
  }

  public void forEach(
      ISlotType slotType,
      BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
    for (Entry entry : this.modifiers) {
      if (!entry.slotType.matches(slotType)) {
        continue;
      }
      AttributeModifier modifier = entry.modifier;
      consumer.accept(
          entry.attributeHolder,
          new AttributeModifier(
              modifier.id().withSuffix("/" + slotType.getId()),
              modifier.amount(),
              modifier.operation()));
    }
  }

  @Deprecated(forRemoval = true)
  public CurioAttributeModifiers withModifierAdded(
      Identifier attribute, AttributeModifier modifier, String slot) {
    Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.get(attribute)
        .map(reference -> (Holder<Attribute>) reference)
        .orElseGet(() -> SlotAttribute.getOrCreate(attribute.getPath()));
    return this.withModifierAdded(holder, modifier, slot);
  }

  @Deprecated(forRemoval = true)
  public void forEach(
      String slot, BiConsumer<Identifier, AttributeModifier> consumer) {
    for (Entry entry : this.modifiers) {
      if (!entry.slotType.matches(slot)) {
        continue;
      }
      AttributeModifier modifier = entry.modifier;
      consumer.accept(
          entry.attribute(),
          new AttributeModifier(
              modifier.id().withSuffix("/" + slot),
              modifier.amount(),
              modifier.operation()));
    }
  }

  public static class Entry {

    public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
                ATTRIBUTE_CODEC.fieldOf("type").forGetter(Entry::attributeHolder),
                AttributeModifier.MAP_CODEC.forGetter(Entry::modifier),
                SlotTypePredicate.FULL_CODEC.optionalFieldOf("slot", SlotTypePredicate.ANY)
                    .forGetter(Entry::slotType))
            .apply(instance, Entry::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC =
        StreamCodec.composite(
            attributeStreamCodec(),
            Entry::attributeHolder,
            AttributeModifier.STREAM_CODEC,
            Entry::modifier,
            SlotTypePredicate.STREAM_CODEC,
            Entry::slotType,
            Entry::new);

    private final Holder<Attribute> attributeHolder;
    private final AttributeModifier modifier;
    private final SlotTypePredicate slotType;

    public Entry(
        Holder<Attribute> attributeHolder,
        AttributeModifier modifier,
        SlotTypePredicate slotType) {
      this.attributeHolder = attributeHolder;
      this.modifier = modifier;
      this.slotType = slotType;
    }

    public Entry(Identifier attribute, AttributeModifier modifier, String slot) {
      this(
          resolveLegacyAttribute(attribute),
          modifier,
          SlotTypePredicate.builder().withId(slot).build());
    }

    public Holder<Attribute> attributeHolder() {
      return this.attributeHolder;
    }

    public AttributeModifier modifier() {
      return this.modifier;
    }

    public SlotTypePredicate slotType() {
      return this.slotType;
    }

    public Identifier attribute() {
      return BuiltInRegistries.ATTRIBUTE.getKey(this.attributeHolder.value());
    }

    public String slot() {
      return this.slotType.id().isEmpty() ? "curio" : this.slotType.id().getFirst();
    }

    private static Holder<Attribute> resolveLegacyAttribute(Identifier attribute) {
      if (CuriosResources.MOD_ID.equals(attribute.getNamespace())
          || dev.arakiel.curiosfabric.CuriosFabricConstants.MOD_ID.equals(
              attribute.getNamespace())) {
        return SlotAttribute.getOrCreate(attribute.getPath());
      }
      return BuiltInRegistries.ATTRIBUTE.get(attribute)
          .map(reference -> (Holder<Attribute>) reference)
          .orElse(Attributes.ARMOR);
    }

    private static StreamCodec<RegistryFriendlyByteBuf, Holder<Attribute>> attributeStreamCodec() {
      return StreamCodec.of(
          (buffer, holder) -> {
            Identifier key;
            if (holder.value() instanceof SlotAttribute slotAttribute) {
              key = slotAttribute.resourceLocation();
            } else {
              key = BuiltInRegistries.ATTRIBUTE.getKey(holder.value());
              if (key == null) {
                key = CuriosResources.resource("curio");
              }
            }
            Identifier.STREAM_CODEC.encode(buffer, key);
          },
          buffer -> {
            Identifier attribute = Identifier.STREAM_CODEC.decode(buffer);
            if (CuriosResources.MOD_ID.equals(attribute.getNamespace())
                || dev.arakiel.curiosfabric.CuriosFabricConstants.MOD_ID.equals(
                    attribute.getNamespace())) {
              return SlotAttribute.getOrCreate(attribute.getPath());
            }
            return BuiltInRegistries.ATTRIBUTE.get(attribute)
                .map(reference -> (Holder<Attribute>) reference)
                .orElse(Attributes.ARMOR);
          });
    }
  }

  public static class Builder {
    private final ImmutableList.Builder<Entry> entries = ImmutableList.builder();

    Builder() {
    }

    public Builder addSlotModifier(String slot, AttributeModifier modifier) {
      return this.addSlotModifier(slot, modifier, SlotTypePredicate.ANY);
    }

    public Builder addSlotModifier(
        String slot, AttributeModifier modifier, String... slotIds) {
      SlotTypePredicate predicate = slotIds.length == 0
          ? SlotTypePredicate.builder().withId(slot).build()
          : SlotTypePredicate.builder().withId(slotIds).build();
      return this.addSlotModifier(slot, modifier, predicate);
    }

    public Builder addSlotModifier(
        String slot, AttributeModifier modifier, SlotTypePredicate predicate) {
      this.entries.add(
          new Entry(SlotAttribute.getOrCreate(slot), modifier, predicate));
      return this;
    }

    public Builder addModifier(Holder<Attribute> attribute, AttributeModifier modifier) {
      return this.addModifier(attribute, modifier, SlotTypePredicate.ANY);
    }

    public Builder addModifier(
        Holder<Attribute> attribute, AttributeModifier modifier, String... slotIds) {
      return this.addModifier(
          attribute,
          modifier,
          SlotTypePredicate.builder().withId(slotIds).build());
    }

    public Builder addModifier(
        Holder<Attribute> attribute, AttributeModifier modifier, SlotTypePredicate predicate) {
      this.entries.add(new Entry(attribute, modifier, predicate));
      return this;
    }

    public CurioAttributeModifiers build() {
      return new CurioAttributeModifiers(this.entries.build(), true);
    }
  }
}
