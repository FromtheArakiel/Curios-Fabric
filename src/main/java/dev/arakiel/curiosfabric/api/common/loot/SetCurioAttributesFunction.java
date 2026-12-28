package dev.arakiel.curiosfabric.api.common.loot;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.arakiel.curiosfabric.api.CurioAttributeModifiers;
import dev.arakiel.curiosfabric.api.CuriosDataComponents;
import dev.arakiel.curiosfabric.api.SlotAttribute;
import dev.arakiel.curiosfabric.api.common.slot.SlotTypePredicate;
import dev.arakiel.curiosfabric.api.type.ISlotType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nonnull;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootContextUser;
import net.minecraft.world.level.storage.loot.Validatable;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;

/** Loot function that appends or replaces Curios attribute modifiers on an item stack. */
public class SetCurioAttributesFunction extends LootItemConditionalFunction {

  public static final MapCodec<SetCurioAttributesFunction> CODEC = RecordCodecBuilder.mapCodec(
      instance -> commonFields(instance)
          .and(instance.group(
              ExtraCodecs.nonEmptyList(Modifier.CODEC.listOf())
                  .fieldOf("modifiers")
                  .forGetter(function -> function.modifiers),
              Codec.BOOL.optionalFieldOf("replace", true)
                  .forGetter(function -> function.replace)))
          .apply(instance, SetCurioAttributesFunction::new));

  final List<Modifier> modifiers;
  final boolean replace;

  SetCurioAttributesFunction(
      Optional<Holder<LootItemCondition>> conditions,
      List<Modifier> modifiers,
      boolean replace) {
    super(conditions);
    this.modifiers = ImmutableList.copyOf(modifiers);
    this.replace = replace;
  }

  @Override
  public void validate(ValidationContext context) {
    super.validate(context);
    Validatable.validate(context, "modifiers", this.modifiers);
  }

  @Nonnull
  @Override
  public MapCodec<? extends LootItemConditionalFunction> codec() {
    return CODEC;
  }

  @Nonnull
  @Override
  public ItemStack run(@Nonnull ItemStack stack, @Nonnull LootContext context) {
    if (this.replace) {
      stack.set(
          CuriosDataComponents.ATTRIBUTE_MODIFIERS,
          this.updateModifiers(context, CurioAttributeModifiers.EMPTY));
    } else {
      CuriosDataComponents.updateCurioAttributeModifiers(
          stack, modifiers -> this.updateModifiers(context, modifiers));
    }
    return stack;
  }

  private CurioAttributeModifiers updateModifiers(
      LootContext context, CurioAttributeModifiers modifiers) {
    RandomSource random = context.getRandom();
    for (Modifier modifier : this.modifiers) {
      List<SlotTypePredicate> predicates = modifier.slotTypePredicate().isEmpty()
          ? List.of(SlotTypePredicate.ANY)
          : modifier.slotTypePredicate();
      SlotTypePredicate slotTypePredicate = Util.getRandom(predicates, random);
      modifiers = modifiers.withModifierAdded(
          modifier.attribute(),
          new AttributeModifier(
              modifier.id(), modifier.amount().value().getFloat(context), modifier.operation()),
          slotTypePredicate);
    }
    return modifiers;
  }

  public static ModifierBuilder modifier(
      Identifier id,
      Holder<Attribute> attribute,
      AttributeModifier.Operation operation,
      Holder<ContextFloatProvider> amount) {
    return new ModifierBuilder(id, attribute, operation, amount);
  }

  public static Builder setAttributes() {
    return new Builder();
  }

  public static class Builder
      extends LootItemConditionalFunction.Builder<Builder> {
    private final boolean replace;
    private final List<Modifier> modifiers = new ArrayList<>();

    public Builder(boolean replace) {
      this.replace = replace;
    }

    public Builder() {
      this(false);
    }

    @Override
    protected Builder getThis() {
      return this;
    }

    public Builder withModifier(ModifierBuilder modifier) {
      this.modifiers.add(modifier.build());
      return this;
    }

    @Override
    public LootItemFunction build() {
      return new SetCurioAttributesFunction(this.getCondition(), this.modifiers, this.replace);
    }
  }

  public static class ModifierBuilder {
    private final Identifier id;
    private final Holder<Attribute> attribute;
    private final AttributeModifier.Operation operation;
    private final Holder<ContextFloatProvider> amount;
    private final List<SlotTypePredicate> slotTypePredicates = new ArrayList<>();

    public ModifierBuilder(
        Identifier id,
        Holder<Attribute> attribute,
        AttributeModifier.Operation operation,
        Holder<ContextFloatProvider> amount) {
      this.id = id;
      this.attribute = attribute;
      this.operation = operation;
      this.amount = amount;
    }

    public ModifierBuilder forSlotId(String... ids) {
      this.slotTypePredicates.add(SlotTypePredicate.builder().withId(ids).build());
      return this;
    }

    public ModifierBuilder forSlot(ISlotType... slotTypes) {
      return this.forSlotId(
          Arrays.stream(slotTypes).map(ISlotType::getId).toArray(String[]::new));
    }

    public ModifierBuilder forSlot(SlotTypePredicate... predicates) {
      this.slotTypePredicates.addAll(Arrays.asList(predicates));
      return this;
    }

    public Modifier build() {
      return new Modifier(
          this.id,
          this.attribute,
          this.operation,
          this.amount,
          List.copyOf(this.slotTypePredicates));
    }
  }

  public record Modifier(
      Identifier id,
      Holder<Attribute> attribute,
      AttributeModifier.Operation operation,
      Holder<ContextFloatProvider> amount,
      List<SlotTypePredicate> slotTypePredicate) implements LootContextUser {

    public static final Codec<Modifier> CODEC =
        RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("id").forGetter(Modifier::id),
                Codec.withAlternative(Attribute.CODEC, SlotAttribute.CODEC)
                    .fieldOf("attribute")
                    .forGetter(Modifier::attribute),
                AttributeModifier.Operation.CODEC.fieldOf("operation")
                    .forGetter(Modifier::operation),
                ContextFloatProviders.CODEC.fieldOf("amount").forGetter(Modifier::amount),
                SlotTypePredicate.FULL_CODEC.listOf()
                    .optionalFieldOf("slot", List.of())
                    .forGetter(Modifier::slotTypePredicate))
            .apply(instance, Modifier::new));

    @Override
    public void validate(ValidationContext context) {
      LootContextUser.super.validate(context);
      Validatable.validateHolder(context, "amount", this.amount);
    }
  }
}
