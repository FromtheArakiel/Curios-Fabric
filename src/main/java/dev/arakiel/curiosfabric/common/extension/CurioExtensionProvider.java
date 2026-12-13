package dev.arakiel.curiosfabric.common.extension;

/** ServiceLoader bridge from the optional compat mod into the core extension registry. */
public interface CurioExtensionProvider {

  String id();

  CurioExtension create();
}
