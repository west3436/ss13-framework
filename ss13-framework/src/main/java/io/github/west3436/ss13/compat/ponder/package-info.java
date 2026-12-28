/**
 * What a mod's Ponder scenes are built with, for scenes that hold no text in the code and look alike
 * across the mods that use the framework:
 *
 * <ul>
 *   <li>{@link io.github.west3436.ss13.compat.ponder.Stage} opens a scene on one of four floors, which
 *       the framework ships.
 *   <li>{@link io.github.west3436.ss13.compat.ponder.Build} places blocks, shows them, changes them and
 *       takes them away, and joins what connects to its neighbours.
 *   <li>{@link io.github.west3436.ss13.compat.ponder.Hand} shows what the player does.
 *   <li>{@link io.github.west3436.ss13.compat.ponder.Say} shows a line from the mod's language file.
 * </ul>
 *
 * <p>Every class here names Ponder's, so only a mod's own scenes may use them, and the mod loads those
 * on a client that has Ponder, behind a {@link io.github.west3436.ss13.compat.PluginGate}. Nothing else
 * in the framework names this package.
 */
package io.github.west3436.ss13.compat.ponder;
