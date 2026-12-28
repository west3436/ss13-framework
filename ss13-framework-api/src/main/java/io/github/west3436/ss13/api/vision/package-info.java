/**
 * Vision modes: views that show what a player couldn't see otherwise, such as a station's walls
 * through one another (mesons) or the pipes and cables under a floor (T-ray). {@link
 * io.github.west3436.ss13.api.vision.VisionModes} holds the modes, what gives a player one and what
 * each shows; the {@code ss13_framework} mod draws them. The framework has no goggles or scanner of
 * its own.
 *
 * <p>A mode is a display aid. The client draws it from blocks it has already been sent, so a server
 * can't enforce who sees what: never keep a secret by leaving a block out of a mode.
 */
package io.github.west3436.ss13.api.vision;
