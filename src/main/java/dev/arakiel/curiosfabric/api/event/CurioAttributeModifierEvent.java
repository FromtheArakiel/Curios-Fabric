package dev.arakiel.curiosfabric.api.event;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Multimaps;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import dev.arakiel.curiosfabric.api.CurioAttributeModifiers;
import dev.arakiel.curiosfabric.api.common.slot.SlotTypePredicate;
import dev.arakiel.curiosfabric.api.type.ISlotType;

/**
 * Fired while an item's data-component modifiers are turned into effective curio modifiers.
 */
public class CurioAttributeModifierEvent implements ICuriosEvent {

  private final ItemStack stack;
  private final CurioAttributeModifiers defaultModifiers;
  private final Multimap<Holder<Attribute>, AttributeModifier> originalMap;
  private final List<CurioAttributeModifiers.Entry> entries;

  public CurioAttributeModifierEvent(ItemStack stack, CurioAttributeModifiers defaultModifiers) {
    this.stack = stack;
    this.defaultModifiers = defaultModifiers;
    this.entries = new ArrayList<>(defaultModifiers.modifiers());
    LinkedHashMultimap<Holder<Attribute>, AttributeModifier> map = LinkedHashMultimap.create();
    for (CurioAttributeModifiers.Entry entry : defaultModifiers.modifiers()) {
      map.put(entry.attributeHolder(), entry.modifier());
    }
    this.originalMap = map;
  }

  public ItemStack getItemStack() {
    return this.stack;
  }

  public CurioAttributeModifiers getDefaultModifiers() {
    return this.defaultModifiers;
  }

  public List<CurioAttributeModifiers.Entry> getImmutableModifiers() {
    return List.copyOf(this.entries);
  }

  public boolean addModifier(
      Holder<Attribute> attribute, AttributeModifier modifier, SlotTypePredicate slotType) {
    for (CurioAttributeModifiers.Entry entry : this.entries) {
      if (entry.attributeHolder().equals(attribute)
          && entry.modifier().id().equals(modifier.id())) {
        return false;
      }
    }
    return this.entries.add(new CurioAttributeModifiers.Entry(attribute, modifier, slotType));
  }

  public boolean addModifier(
      Holder<Attribute> attribute, AttributeModifier modifier, String... slots) {
    return this.addModifier(
        attribute,
        modifier,
        SlotTypePredicate.builder().withId(slots).build());
  }

  public boolean addModifier(
      Holder<Attribute> attribute, AttributeModifier modifier, ISlotType... slots) {
    return this.addModifier(
        attribute,
        modifier,
        Arrays.stream(slots).map(ISlotType::getId).toArray(String[]::new));
  }

  public boolean addModifier(Holder<Attribute> attribute, AttributeModifier modifier) {
    return this.addModifier(attribute, modifier, SlotTypePredicate.ANY);
  }

  public boolean removeModifier(Holder<Attribute> attribute, Identifier id) {
    return this.entries.removeIf(
        entry -> entry.attributeHolder().equals(attribute) && entry.modifier().id().equals(id));
  }

  public boolean removeModifier(Holder<Attribute> attribute, AttributeModifier modifier) {
    return this.removeModifier(attribute, modifier.id());
  }

  public void replaceModifier(
      Holder<Attribute> attribute, AttributeModifier modifier, String... slots) {
    this.replaceModifier(
        attribute,
        modifier,
        SlotTypePredicate.builder().withId(slots).build());
  }

  public void replaceModifier(
      Holder<Attribute> attribute, AttributeModifier modifier, ISlotType... slots) {
    this.replaceModifier(
        attribute,
        modifier,
        Arrays.stream(slots).map(ISlotType::getId).toArray(String[]::new));
  }

  public void replaceModifier(
      Holder<Attribute> attribute, AttributeModifier modifier, SlotTypePredicate slotType) {
    this.removeModifier(attribute, modifier.id());
    this.entries.add(new CurioAttributeModifiers.Entry(attribute, modifier, slotType));
  }

  public boolean removeIf(Predicate<CurioAttributeModifiers.Entry> predicate) {
    return this.entries.removeIf(predicate);
  }

  public boolean removeAllModifiersFor(Holder<Attribute> attribute) {
    return this.entries.removeIf(entry -> entry.attributeHolder().equals(attribute));
  }

  public void clearModifiers() {
    this.entries.clear();
  }

  public CurioAttributeModifiers build() {
    return new CurioAttributeModifiers(List.copyOf(this.entries), this.defaultModifiers.showInTooltip());
  }

  public Multimap<Holder<Attribute>, AttributeModifier> getModifiers() {
    LinkedHashMultimap<Holder<Attribute>, AttributeModifier> map = LinkedHashMultimap.create();
    for (CurioAttributeModifiers.Entry entry : this.entries) {
      map.put(entry.attributeHolder(), entry.modifier());
    }
    return Multimaps.unmodifiableMultimap(map);
  }

  public Multimap<Holder<Attribute>, AttributeModifier> getOriginalModifiers() {
    return Multimaps.unmodifiableMultimap(this.originalMap);
  }

  public Collection<AttributeModifier> removeAttribute(Holder<Attribute> attribute) {
    List<AttributeModifier> removed = new ArrayList<>();
    this.entries.removeIf(entry -> {
      if (entry.attributeHolder().equals(attribute)) {
        removed.add(entry.modifier());
        return true;
      }
      return false;
    });
    return removed;
  }
}
