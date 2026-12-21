package dev.arakiel.curiosfabric.compat.modules.trinkets.item;

import dev.arakiel.curiosfabric.api.common.DropRule;
import eu.pb4.trinkets.api.TrinketDropRule;

/** Bidirectional drop-rule conversion between the upstream and Curios models. */
final class TrinketDropRules {

  private TrinketDropRules() {
  }

  static DropRule toCurios(TrinketDropRule rule) {
    if (rule == null) {
      return DropRule.DEFAULT;
    }
    return switch (rule) {
      case KEEP -> DropRule.ALWAYS_KEEP;
      case DROP -> DropRule.ALWAYS_DROP;
      case DESTROY -> DropRule.DESTROY;
      case DEFAULT -> DropRule.DEFAULT;
    };
  }

  static TrinketDropRule toTrinkets(DropRule rule) {
    if (rule == null) {
      return TrinketDropRule.DEFAULT;
    }
    return switch (rule) {
      case ALWAYS_KEEP -> TrinketDropRule.KEEP;
      case ALWAYS_DROP -> TrinketDropRule.DROP;
      case DESTROY -> TrinketDropRule.DESTROY;
      case DEFAULT -> TrinketDropRule.DEFAULT;
    };
  }
}
