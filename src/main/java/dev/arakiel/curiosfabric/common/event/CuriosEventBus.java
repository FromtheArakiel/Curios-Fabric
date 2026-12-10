package dev.arakiel.curiosfabric.common.event;

import java.util.function.Consumer;
import dev.arakiel.gemini.event.GeminiEvent;
import dev.arakiel.gemini.event.GeminiEvents;

public final class CuriosEventBus {

  private CuriosEventBus() {
  }

  public static <T> void register(Class<T> eventType, Consumer<T> listener) {
    GeminiEvents.listen(Envelope.class, envelope -> {
      if (eventType.isInstance(envelope.event)) {
        listener.accept(eventType.cast(envelope.event));
      }
    });
  }

  public static <T> T post(T event) {
    GeminiEvents.post(new Envelope(event));
    return event;
  }

  private static final class Envelope extends GeminiEvent {

    private final Object event;

    private Envelope(Object event) {
      this.event = event;
    }
  }
}
