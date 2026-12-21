package dev.arakiel.curiosfabric.common.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.arakiel.curiosfabric.common.network.client.CPacketDestroy;
import dev.arakiel.curiosfabric.common.network.client.CPacketOpenCuriosTab;
import dev.arakiel.curiosfabric.common.network.client.CPacketPage;
import dev.arakiel.curiosfabric.common.network.client.CPacketToggleRender;
import dev.arakiel.curiosfabric.common.network.server.SPacketPage;
import dev.arakiel.curiosfabric.common.network.server.sync.SPacketSyncRender;
import dev.arakiel.gemini.network.NetworkCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class NetworkCodecTest {

  @Test
  void clientAndServerPageMessagesRoundTrip() {
    assertEquals(new CPacketPage(12, true),
        roundTrip(CPacketPage.STREAM_CODEC, new CPacketPage(12, true)));
    assertEquals(new CPacketOpenCuriosTab(2),
        roundTrip(CPacketOpenCuriosTab.STREAM_CODEC, new CPacketOpenCuriosTab(2)));
    assertEquals(new SPacketPage(7, 3),
        roundTrip(SPacketPage.STREAM_CODEC, new SPacketPage(7, 3)));
  }

  @Test
  void renderAndToggleRoundTrip() {
    assertEquals(
        new SPacketSyncRender(44, "ring", 2, false),
        roundTrip(SPacketSyncRender.STREAM_CODEC,
            new SPacketSyncRender(44, "ring", 2, false)));
    assertEquals(
        new CPacketToggleRender("necklace", 1),
        roundTrip(CPacketToggleRender.STREAM_CODEC,
            new CPacketToggleRender("necklace", 1)));
  }

  @Test
  void emptyCommandHasNoTrailingData() {
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    try {
      CPacketDestroy.STREAM_CODEC.encode(buffer, new CPacketDestroy());
      new CPacketDestroy();
      assertFalse(buffer.isReadable());
    } finally {
      buffer.release();
    }
  }

  private static <T> T roundTrip(NetworkCodec<T> codec, T value) {
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    try {
      codec.encode(buffer, value);
      return codec.decode(buffer);
    } finally {
      buffer.release();
    }
  }
}
