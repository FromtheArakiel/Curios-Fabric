package dev.arakiel.curiosfabric.api.common;

import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import io.netty.buffer.ByteBuf;

/**
 * Controls whether a curio drops, is kept, or is destroyed when its wearer dies.
 */
public enum DropRule implements StringRepresentable {
  DEFAULT,
  ALWAYS_DROP,
  ALWAYS_KEEP,
  DESTROY;

  public static final StringRepresentable.EnumCodec<DropRule> CODEC =
      StringRepresentable.fromEnum(DropRule::values);
  public static final StreamCodec<ByteBuf, DropRule> STREAM_CODEC =
      ByteBufCodecs.VAR_INT.map(
          ordinal -> {
            DropRule[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : DEFAULT;
          },
          DropRule::ordinal);

  @Override
  public String getSerializedName() {
    return this.name().toLowerCase(Locale.ROOT);
  }
}
