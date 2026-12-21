package dev.arakiel.curiosfabric.api;

import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.util.GsonHelper;

public class SlotPredicate {

  public static final SlotPredicate ANY = new SlotPredicate();
  private final Set<String> identifiers;
  private final MinMaxBounds.Ints indices;

  public SlotPredicate() {
    this.identifiers = new HashSet<>();
    this.indices = MinMaxBounds.Ints.ANY;
  }

  public SlotPredicate(Set<String> identifiers, MinMaxBounds.Ints indices) {
    this.identifiers = identifiers;
    this.indices = indices;
  }

  public boolean matches(SlotContext slotContext) {
    return this == ANY || this.identifiers.contains(slotContext.identifier())
        && this.indices.matches(slotContext.index());
  }

  public static SlotPredicate fromJson(@Nullable JsonElement json) {
    if (json == null || json.isJsonNull()) {
      return ANY;
    }
    JsonObject object = GsonHelper.convertToJsonObject(json, "curiosfabric:slot");
    MinMaxBounds.Ints indices = MinMaxBounds.Ints.fromJson(object.get("index"));
    JsonArray slots = GsonHelper.getAsJsonArray(object, "slots", new JsonArray());
    ImmutableSet.Builder<String> identifiers = ImmutableSet.builder();
    for (JsonElement slot : slots) {
      identifiers.add(slot.getAsString());
    }
    return new SlotPredicate(identifiers.build(), indices);
  }

  public JsonElement serializeToJson() {
    if (this == ANY) {
      return JsonNull.INSTANCE;
    }
    JsonObject object = new JsonObject();
    JsonArray slots = new JsonArray();
    this.identifiers.forEach(slots::add);
    object.add("slots", slots);
    object.add("index", this.indices.serializeToJson());
    return object;
  }

  public static class Builder {

    private Set<String> identifiers = new HashSet<>();
    private MinMaxBounds.Ints indices = MinMaxBounds.Ints.ANY;

    private Builder() {
    }

    public static Builder slot() {
      return new Builder();
    }

    public Builder of(String... identifiers) {
      this.identifiers = Stream.of(identifiers).collect(ImmutableSet.toImmutableSet());
      return this;
    }

    public Builder withIndex(MinMaxBounds.Ints index) {
      this.indices = index;
      return this;
    }

    public SlotPredicate build() {
      return new SlotPredicate(this.identifiers, this.indices);
    }
  }
}
