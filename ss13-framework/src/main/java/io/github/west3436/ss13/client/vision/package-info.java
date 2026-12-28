/**
 * Drawing the vision modes of {@link io.github.west3436.ss13.api.vision.VisionModes}, on the client
 * alone. {@link io.github.west3436.ss13.client.vision.VisionView} looks each client tick for the
 * modes the player has, a {@link io.github.west3436.ss13.client.vision.ModeView} keeps what one mode
 * shows round the player, chunk section by chunk section, and each {@link
 * io.github.west3436.ss13.client.vision.SectionView} has a mesh of its own.
 *
 * <p>It finds blocks by reading the chunks again every few ticks, and draws after the level is done.
 * It never touches the game's chunk rendering, which Sodium replaces.
 */
package io.github.west3436.ss13.client.vision;
