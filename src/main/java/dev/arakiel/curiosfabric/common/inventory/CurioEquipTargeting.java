package dev.arakiel.curiosfabric.common.inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/** Chooses equip destinations without changing the visible slot order. */
public final class CurioEquipTargeting {

  private static final String UNIVERSAL_CURIO = "curio";
  private static final String NAMESPACED_UNIVERSAL_CURIO = "curiosfabric:curio";

  private CurioEquipTargeting() {
  }

  public static boolean isUniversalCurio(String identifier) {
    return UNIVERSAL_CURIO.equals(identifier)
        || NAMESPACED_UNIVERSAL_CURIO.equals(identifier);
  }

  public static int priority(String identifier) {
    return isUniversalCurio(identifier) ? 1 : 0;
  }

  public static <T> List<T> sortByPriority(List<T> candidates,
                                           Function<T, String> identifier) {
    List<T> sorted = new ArrayList<>(candidates);
    sorted.sort(Comparator.comparingInt(candidate -> priority(identifier.apply(candidate))));
    return List.copyOf(sorted);
  }

  /**
   * Right-click prefers every non-universal destination, including swapping, before the
   * universal slot. Empty destinations are preferred over swaps within each tier.
   */
  public static <T> Optional<T> selectRightClickTarget(List<T> candidates,
                                                        Function<T, String> identifier,
                                                        Predicate<T> empty,
                                                        Predicate<T> swappable) {
    for (int priority = 0; priority <= 1; priority++) {
      for (T candidate : candidates) {
        if (priority(identifier.apply(candidate)) == priority && empty.test(candidate)) {
          return Optional.of(candidate);
        }
      }
      for (T candidate : candidates) {
        if (priority(identifier.apply(candidate)) == priority && swappable.test(candidate)) {
          return Optional.of(candidate);
        }
      }
    }
    return Optional.empty();
  }

  /**
   * Shift-click preserves normal merge-before-empty behavior inside each tier, while keeping
   * every non-universal destination ahead of the universal slot.
   */
  public static <T> Optional<T> selectQuickMoveTarget(List<T> candidates,
                                                       Function<T, String> identifier,
                                                       Predicate<T> mergeable,
                                                       Predicate<T> empty) {
    for (int priority = 0; priority <= 1; priority++) {
      for (T candidate : candidates) {
        if (priority(identifier.apply(candidate)) == priority && mergeable.test(candidate)) {
          return Optional.of(candidate);
        }
      }
      for (T candidate : candidates) {
        if (priority(identifier.apply(candidate)) == priority && empty.test(candidate)) {
          return Optional.of(candidate);
        }
      }
    }
    return Optional.empty();
  }
}
