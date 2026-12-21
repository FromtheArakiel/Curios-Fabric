package dev.arakiel.curiosfabric.compat.modules.trinkets.lifecycle;

import dev.arakiel.curiosfabric.compat.contribution.lifecycle.ResourceDependencyContributor;
import dev.arakiel.curiosfabric.compat.shared.detection.CompatTargets;
import java.util.Collection;
import java.util.List;
import net.minecraft.resources.Identifier;

/** Trinkets listeners that must finish before its dynamic slot metadata is consumed. */
public final class TrinketsResourceDependencies implements ResourceDependencyContributor {

  @Override
  public Collection<Identifier> dependencies() {
    if (!CompatTargets.isTrinketsLoaded()) {
      return List.of();
    }
    return List.of(
        Identifier.fromNamespaceAndPath("trinkets", "slots"),
        Identifier.fromNamespaceAndPath("trinkets", "entities"));
  }
}
