package io.github.west3436.ss13.api.vision;

/** How a {@link VisionMode} draws the blocks it shows. */
public enum VisionStyle {
    /**
     * Each block as it looks, at full brightness and over whatever is in front of it, which shows
     * through a little. The nearest block shown hides those behind it. For parts, such as the pipes a T-ray scanner finds.
     *
     * <p>It draws a block's model. What a block entity renderer draws, such as a chest, isn't shown.
     */
    MODEL,

    /**
     * The edges of each block's shape, as lines in the mode's {@link VisionMode#color colour}. Full
     * blocks of one kind that touch are outlined as one, and nothing hides a line, so a room shows
     * behind another. For structure, such as the walls mesons show.
     */
    OUTLINE
}
