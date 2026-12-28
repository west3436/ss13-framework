package io.github.west3436.ss13.api.vision;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What a {@link VisionMode} draws in a block's place, for a block whose own look isn't what the mode
 * is for: a wall with a pipe in it looks like a wall, and a T-ray scanner is after the pipe.
 * Registered with {@link VisionModes#show}.
 *
 * <p>The answer is drawn as if it stood there, so its colour is its own block's: that block's {@code
 * BlockColor} is asked with the state answered, the level and the position. A colour the hidden part
 * keeps in the state must therefore be copied to the state answered; one read from the block entity
 * at the position needs nothing.
 */
@FunctionalInterface
public interface VisionLook {
    /**
     * The state to draw in a block's place.
     *
     * <p>It is asked again a few times a second while the mode is on, so a change usually shows
     * within half a second. It must be quick, change nothing and never load a chunk.
     *
     * <p>Thread: the level's own thread; the client's when it is drawn.
     *
     * @param level the level, client or server
     * @param pos the block
     * @param state its state
     * @return the state to draw, {@code state} itself to draw the block as it is, or null to draw
     *     nothing
     */
    @Nullable
    BlockState shown(Level level, BlockPos pos, BlockState state);
}
