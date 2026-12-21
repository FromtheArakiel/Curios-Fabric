package dev.arakiel.curiosfabric.common.runtime;

import dev.arakiel.curiosfabric.api.type.util.ICuriosHelper;
import dev.arakiel.curiosfabric.api.type.util.IIconHelper;
import dev.arakiel.curiosfabric.api.type.util.ISlotHelper;

/** Storage for deprecated helper facades retained for binary compatibility. */
public final class CuriosLegacyHelperRegistry {

  private static IIconHelper iconHelper;
  private static ICuriosHelper curiosHelper;
  private static ISlotHelper slotHelper;

  private CuriosLegacyHelperRegistry() {
  }

  public static void setIconHelperIfAbsent(IIconHelper helper) {
    if (iconHelper == null) {
      iconHelper = helper;
    }
  }

  public static IIconHelper iconHelper() {
    return iconHelper;
  }

  public static void setCuriosHelperIfAbsent(ICuriosHelper helper) {
    if (curiosHelper == null) {
      curiosHelper = helper;
    }
  }

  public static ICuriosHelper curiosHelper() {
    return curiosHelper;
  }

  public static void setSlotHelper(ISlotHelper helper) {
    slotHelper = helper;
  }

  public static ISlotHelper slotHelper() {
    return slotHelper;
  }
}
