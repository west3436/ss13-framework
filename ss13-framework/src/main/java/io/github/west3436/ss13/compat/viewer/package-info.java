/**
 * Pages for the recipe viewers, with nothing of any viewer in them. A mod's JEI and EMI plugins both
 * lay a page out with {@link io.github.west3436.ss13.compat.viewer.ViewerLayout}, place the viewer's
 * own slots and arrow where it says, and draw the rest with {@link
 * io.github.west3436.ss13.compat.viewer.ViewerDraw}, so the two viewers show the same pages.
 *
 * <p>A page's conditions and properties are {@link io.github.west3436.ss13.compat.viewer.Chip}s: an
 * {@link io.github.west3436.ss13.compat.viewer.Icon}, a value and a name that shows under the pointer.
 * {@link io.github.west3436.ss13.compat.viewer.ViewerNumbers} writes the values.
 *
 * <p>Only {@link io.github.west3436.ss13.compat.viewer.ViewerDraw} needs a client. Everything else is
 * plain data and loads anywhere, so a mod can test its pages without a game.
 */
package io.github.west3436.ss13.compat.viewer;
