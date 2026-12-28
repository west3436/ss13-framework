/**
 * A tooltip for Jade that shows what a device reads: pressures and temperatures as icons and numbers
 * in the player's units, its speed and power, and whatever parts a mod adds.
 *
 * <ul>
 *   <li>{@link io.github.west3436.ss13.compat.jade.Reading} is what one look at a block shows, as a
 *       list of parts. {@link io.github.west3436.ss13.compat.jade.Rows} and {@link
 *       io.github.west3436.ss13.compat.jade.Output} are the framework's parts; a mod writes its own
 *       {@link io.github.west3436.ss13.compat.jade.Reading.Part} for anything else.
 *   <li>{@link io.github.west3436.ss13.compat.jade.ReadingCodec} turns one into the few bytes Jade
 *       carries. A mod's own parts and leads are given to it.
 *   <li>{@link io.github.west3436.ss13.compat.jade.ReadoutData} is the server part, which makes the
 *       reading, and {@link io.github.west3436.ss13.compat.jade.ReadoutTooltip} the client part, which
 *       draws it. A mod's own parts and leads are drawn by what it gives the tooltip.
 * </ul>
 *
 * <p>A mod's Jade plugin makes one of each and registers them, once a {@link
 * io.github.west3436.ss13.compat.PluginGate} says the installed Jade is one it supports. Only {@link
 * io.github.west3436.ss13.compat.jade.ReadoutData} and {@link
 * io.github.west3436.ss13.compat.jade.ReadoutTooltip} name Jade's classes, so a mod's readings can be
 * tested without it. Nothing else in the framework names this package.
 */
package io.github.west3436.ss13.compat.jade;
