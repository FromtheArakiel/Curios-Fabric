package dev.arakiel.curiosfabric.api.type.data;

import com.google.gson.JsonObject;
import net.minecraft.world.entity.EntityType;
import net.fabricmc.fabric.api.resource.conditions.v1.ConditionJsonProvider;

public interface IEntitiesData {

  IEntitiesData replace(boolean replace);

  IEntitiesData addPlayer();

  IEntitiesData addEntities(EntityType<?>... entityTypes);

  IEntitiesData addSlots(String... slots);

  IEntitiesData addCondition(ConditionJsonProvider condition);

  JsonObject serialize();
}
