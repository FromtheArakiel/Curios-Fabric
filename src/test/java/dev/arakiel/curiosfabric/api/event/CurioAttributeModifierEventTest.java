package dev.arakiel.curiosfabric.api.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.arakiel.curiosfabric.api.CurioAttributeModifiers;
import dev.arakiel.curiosfabric.api.SlotContext;
import dev.arakiel.curiosfabric.api.common.CuriosCommonHooks;
import dev.arakiel.curiosfabric.TestBootstrap;
import dev.arakiel.curiosfabric.common.data.CuriosSlotManager;
import dev.arakiel.curiosfabric.common.slottype.SlotType;

class CurioAttributeModifierEventTest {

  @BeforeAll
  static void setup() {
    TestBootstrap.bootStrap();
  }

  @Test
  void listenersMutateModifiersThroughGeminiAndRuntimeIdsAreSlotScoped() {
    CuriosSlotManager.SERVER.mergeSlot(new SlotType.Builder("ring").build());
    CuriosSlotManager.CLIENT.mergeSlot(new SlotType.Builder("ring").build());
    var subscription = CuriosEventBus.register(
        CurioAttributeModifierEvent.class,
        event -> event.addModifier(
            Attributes.ARMOR,
            new AttributeModifier(
                Identifier.parse("test:event"),
                4.0D,
                AttributeModifier.Operation.ADD_VALUE),
            "ring"));
    try {
      CurioAttributeModifiers modifiers = CuriosCommonHooks.computeModifiedAttributes(
          new ItemStack(Items.STONE), CurioAttributeModifiers.EMPTY);
      AtomicReference<AttributeModifier> result = new AtomicReference<>();

      modifiers.forEach(
          new SlotContext("ring", null, 2, false, true),
          (attribute, modifier) -> result.set(modifier));

      assertEquals(Identifier.parse("test:event/ring/2"), result.get().id());
      assertEquals(4.0D, result.get().amount());
    } finally {
      CuriosEventBus.unregister(subscription);
    }
  }
}
