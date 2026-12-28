/**
 * Adapters for other mods: the loader that starts each one only when its target is installed in a
 * supported version, for every mod that nests the framework.
 *
 * <p>{@link io.github.west3436.ss13.compat.Adapters} is one mod's table and loads it; {@link
 * io.github.west3436.ss13.compat.PluginGate} gates a plugin that its target starts itself; {@link
 * io.github.west3436.ss13.compat.VersionGate} is the version check alone. The adapters themselves
 * live in the mods that have them, and nothing here names their classes or their targets'.
 *
 * <p>The packages under this one, {@code ponder}, {@code jade}, {@code viewer} and {@code cc}, are
 * what those adapters are built with. Some of their classes name a target's, which the framework only
 * compiles against, so they load only where a mod's adapter uses them: nothing else in the framework
 * may name them, and tests hold it to that.
 */
package io.github.west3436.ss13.compat;
