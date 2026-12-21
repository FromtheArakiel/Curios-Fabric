package dev.arakiel.curiosfabric.client.render;

import dev.arakiel.curiosfabric.api.SlotResult;
import java.util.List;

public interface CuriosRenderStateAccessor {

  List<SlotResult> curiosfabric$renderEntries();

  void curiosfabric$setRenderEntries(List<SlotResult> entries);
}
