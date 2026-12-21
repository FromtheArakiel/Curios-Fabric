package dev.arakiel.curiosfabric.api;

import com.mojang.serialization.Codec;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nonnull;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.TooltipFlag;
import dev.arakiel.curiosfabric.api.type.ISlotType;

/**
 * A wrapper representing a slot type as an attribute for slot-size modifiers.
 */
public class SlotAttribute extends Attribute {

  private static final DecimalFormat FORMAT =
      Util.make(new DecimalFormat("#.##"),
          format -> format.setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(Locale.ROOT)));

  private static final Map<String, Holder<? extends Attribute>> SLOT_ATTRIBUTES = new HashMap<>();

  public static final Codec<Holder<Attribute>> CODEC = Identifier.CODEC.xmap(
      SlotAttribute::fromResource,
      attribute -> attribute.value() instanceof SlotAttribute slotAttribute
          ? slotAttribute.resourceLocation()
          : CuriosResources.resource(CuriosSlotTypes.Preset.CURIO.id()));

  public static final StreamCodec<RegistryFriendlyByteBuf, Holder<Attribute>> STREAM_CODEC =
      StreamCodec.of(
          (buffer, attribute) -> Identifier.STREAM_CODEC.encode(
              buffer,
              attribute.value() instanceof SlotAttribute slotAttribute
                  ? slotAttribute.resourceLocation()
                  : CuriosResources.resource(CuriosSlotTypes.Preset.CURIO.id())),
          buffer -> SlotAttribute.fromResource(Identifier.STREAM_CODEC.decode(buffer)));

  private final String id;

  @SuppressWarnings("unchecked")
  public static Holder<Attribute> getOrCreate(String id) {
    return (Holder<Attribute>) SLOT_ATTRIBUTES.computeIfAbsent(id,
        key -> new Holder.Direct<>(new SlotAttribute(key), DataComponentMap.EMPTY));
  }

  protected SlotAttribute(String id) {
    super(CuriosResources.MOD_ID + ".identifier." + id, 0.0D);
    this.id = id;
  }

  public String id() {
    return this.id;
  }

  public Identifier resourceLocation() {
    return CuriosResources.resource(this.id);
  }

  private static Holder<Attribute> fromResource(Identifier id) {
    if (CuriosResources.MOD_ID.equals(id.getNamespace())
        && ISlotType.get(id.getPath()) != null) {
      return getOrCreate(id.getPath());
    }
    return getOrCreate(CuriosSlotTypes.Preset.CURIO.id());
  }

  public String getIdentifier() {
    return this.id;
  }

  @Nonnull
  public MutableComponent toComponent(
      @Nonnull AttributeModifier modifier, @Nonnull TooltipFlag tooltipFlag) {
    double value = modifier.amount();
    String key = value > 0
        ? CuriosResources.MOD_ID + ".modifiers.slots.plus"
        : CuriosResources.MOD_ID + ".modifiers.slots.take";
    if (value > 1) {
      key += ".multiple";
    }
    ChatFormatting color = this.getStyle(value > 0);
    Component description = Component.translatable(this.getDescriptionId());
    Component amount = Component.literal(this.toValue(modifier.operation(), value));
    return Component.translatable(key, amount, description).withStyle(color);
  }

  private String toValue(AttributeModifier.Operation operation, double value) {
    double displayed = operation == AttributeModifier.Operation.ADD_VALUE ? value : value * 100;
    String formatted = FORMAT.format(displayed);
    return operation == AttributeModifier.Operation.ADD_VALUE ? formatted : formatted + "%";
  }
}
