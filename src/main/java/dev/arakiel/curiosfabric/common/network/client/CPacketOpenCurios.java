package dev.arakiel.curiosfabric.common.network.client;

import javax.annotation.Nonnull;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.CuriosFabricConstants;

public record CPacketOpenCurios(ItemStack carried) implements CustomPacketPayload {

  public static final Type<CPacketOpenCurios> TYPE =
      new Type<>(Identifier.fromNamespaceAndPath(CuriosFabricConstants.MOD_ID, "open_curios"));

  public static final StreamCodec<RegistryFriendlyByteBuf, CPacketOpenCurios> STREAM_CODEC =
      StreamCodec.composite(
          ItemStack.OPTIONAL_STREAM_CODEC,
          CPacketOpenCurios::carried,
          CPacketOpenCurios::new);

  @Nonnull
  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
