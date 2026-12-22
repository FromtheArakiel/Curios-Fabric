package dev.arakiel.curiosfabric.api.common.slot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import dev.arakiel.curiosfabric.api.CuriosSlotTypes;
import dev.arakiel.curiosfabric.api.common.DropRule;
import dev.arakiel.curiosfabric.api.type.ISlotType;

/**
 * Describes the slot types an attribute modifier applies to.
 */
public record SlotTypePredicate(
    List<String> id,
    MinMaxBounds.Ints size,
    Optional<DropRule> dropRule,
    Optional<Boolean> hasCosmetic,
    Optional<Boolean> canToggleRendering) {

  private static final Codec<List<String>> ID_CODEC =
      Codec.withAlternative(Codec.STRING.listOf(), Codec.STRING, List::of);

  public static final SlotTypePredicate ANY = builder().build();

  public static final Codec<SlotTypePredicate> CODEC = RecordCodecBuilder.create(instance ->
      instance.group(
              ID_CODEC.optionalFieldOf("id", List.of()).forGetter(SlotTypePredicate::id),
              MinMaxBounds.Ints.CODEC.optionalFieldOf("size", MinMaxBounds.Ints.ANY)
                  .forGetter(SlotTypePredicate::size),
              DropRule.CODEC.optionalFieldOf("drop_rule").forGetter(SlotTypePredicate::dropRule),
              Codec.BOOL.optionalFieldOf("add_cosmetic")
                  .forGetter(SlotTypePredicate::hasCosmetic),
              Codec.BOOL.optionalFieldOf("render_toggle")
                  .forGetter(SlotTypePredicate::canToggleRendering))
          .apply(instance, SlotTypePredicate::new));

  public static final Codec<SlotTypePredicate> FULL_CODEC =
      Codec.withAlternative(
          CODEC,
          ID_CODEC,
          ids -> builder().withId(ids.toArray(String[]::new)).build());

  public static final StreamCodec<RegistryFriendlyByteBuf, SlotTypePredicate> STREAM_CODEC =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
          SlotTypePredicate::id,
          ByteBufCodecs.fromCodec(MinMaxBounds.Ints.CODEC),
          SlotTypePredicate::size,
          ByteBufCodecs.optional(DropRule.STREAM_CODEC),
          SlotTypePredicate::dropRule,
          ByteBufCodecs.optional(ByteBufCodecs.BOOL),
          SlotTypePredicate::hasCosmetic,
          ByteBufCodecs.optional(ByteBufCodecs.BOOL),
          SlotTypePredicate::canToggleRendering,
          SlotTypePredicate::new);

  public static Builder builder() {
    return new Builder();
  }

  public boolean matches(String slotId) {
    ISlotType slotType = CuriosSlotTypes.getSlotType(slotId);
    return slotType != null && this.matches(slotType);
  }

  public boolean matches(ISlotType slotType) {
    for (String expectedId : this.id) {
      if (!slotType.getId().equals(expectedId)) {
        return false;
      }
    }
    return this.size.matches(slotType.getSize())
        && this.dropRule.map(expected -> slotType.getDropRule() == expected).orElse(true)
        && this.hasCosmetic.map(expected -> slotType.hasCosmetic() == expected).orElse(true)
        && this.canToggleRendering
            .map(expected -> slotType.canToggleRendering() == expected)
            .orElse(true);
  }

  public static class Builder {
    private final List<String> slots = new ArrayList<>();
    private MinMaxBounds.Ints size = MinMaxBounds.Ints.ANY;
    private DropRule dropRule;
    private Boolean hasCosmetic;
    private Boolean canToggleRendering;

    private Builder() {
    }

    public Builder withId(String... slots) {
      this.slots.addAll(Arrays.asList(slots));
      return this;
    }

    public Builder withSize(int size) {
      this.size = MinMaxBounds.Ints.exactly(size);
      return this;
    }

    public Builder withSize(MinMaxBounds.Ints size) {
      this.size = size;
      return this;
    }

    public Builder hasCosmetic(boolean hasCosmetic) {
      this.hasCosmetic = hasCosmetic;
      return this;
    }

    public Builder withDropRule(DropRule dropRule) {
      this.dropRule = dropRule;
      return this;
    }

    public Builder canToggleRendering(boolean canToggleRendering) {
      this.canToggleRendering = canToggleRendering;
      return this;
    }

    public SlotTypePredicate build() {
      return new SlotTypePredicate(
          List.copyOf(this.slots),
          this.size,
          Optional.ofNullable(this.dropRule),
          Optional.ofNullable(this.hasCosmetic),
          Optional.ofNullable(this.canToggleRendering));
    }
  }
}
