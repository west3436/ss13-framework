package io.github.west3436.ss13.compat.ponder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Builds a scene on its floor. A scene's world starts as a bare floor ({@link Stage}), so blocks are
 * placed out of sight and then shown. Ponder places blocks without telling their neighbours, so
 * {@link #settle} joins cables, fences, walls and the like to what's beside them, as the game does when
 * a block is placed. Every method here that places, changes or removes a block settles the scene, apart
 * from {@link #place}.
 */
public final class Build {
    /** The ticks Ponder takes to show a section. */
    public static final int SHOW = 15;

    /** How far {@link #lift} moves a block, in blocks. */
    private static final double LIFT = 0.75;

    /** The ticks {@link #lift} and {@link #lower} take. */
    private static final int MOVE = 10;

    private Build() {}

    /**
     * Places a block out of sight, to be shown later. A block placed where one is already shown, such
     * as in the floor, shows at once.
     *
     * @param scene the scene
     * @param pos where
     * @param state what
     */
    public static void place(SceneBuilder scene, BlockPos pos, BlockState state) {
        scene.world().setBlock(pos, state, false);
    }

    /**
     * Places a block, joins everything to its neighbours, and shows it dropping in from above. It waits
     * until the block lands, since a block still coming in can't be {@link #lift lifted}.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param pos where
     * @param state what
     */
    public static void drop(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos, BlockState state) {
        reveal(scene, util, pos, state, Direction.DOWN);
    }

    /**
     * Places a block, joins everything to its neighbours, shows it coming in from one side, and waits
     * until it's in.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param pos where
     * @param state what
     * @param from the way it moves as it comes in, such as {@link Direction#DOWN} to drop it from above
     */
    public static void reveal(
            SceneBuilder scene, SceneBuildingUtil util, BlockPos pos, BlockState state, Direction from) {
        place(scene, pos, state);
        settle(scene);
        scene.world().showSection(util.select().position(pos), from);
        scene.idle(SHOW);
    }

    /**
     * Places several blocks, joins everything to its neighbours, shows them coming in together from
     * one side, and waits until they're in.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param blocks where and what, in any order; at least one
     * @param from the way they move as they come in, such as {@link Direction#DOWN} to drop them from
     *     above
     */
    public static void revealAll(
            SceneBuilder scene, SceneBuildingUtil util, Map<BlockPos, BlockState> blocks, Direction from) {
        blocks.forEach((pos, state) -> place(scene, pos, state));
        settle(scene);
        scene.world().showSection(select(util, blocks.keySet()), from);
        scene.idle(SHOW);
    }

    /**
     * Sets blocks into the floor, level with it, as a hatch or a drain goes: the floor blocks where they
     * go lift out, then they drop into the holes. A cable or pipe joins a block set this way from {@link
     * #under} the floor.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param blocks where, in the floor's layer, and what; at least one
     */
    public static void sink(SceneBuilder scene, SceneBuildingUtil util, Map<BlockPos, BlockState> blocks) {
        remove(scene, util, blocks.keySet().toArray(BlockPos[]::new));
        revealAll(scene, util, blocks, Direction.DOWN);
    }

    /**
     * Sets one block into the floor, level with it, as {@link #sink(SceneBuilder, SceneBuildingUtil, Map)}.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param pos where, in the floor's layer
     * @param state what
     */
    public static void sink(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos, BlockState state) {
        sink(scene, util, Map.of(pos, state));
    }

    /**
     * Places blocks under the floor, such as the cable that feeds a block set into it, and shows them.
     * They're out of sight but for what shows through a hole in the floor.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param blocks where, below the floor's layer, and what; at least one
     */
    public static void under(SceneBuilder scene, SceneBuildingUtil util, Map<BlockPos, BlockState> blocks) {
        // Ponder's own placing skips a block outside the floor's bounds. The level's own grows them.
        Map<BlockPos, BlockState> copy = Map.copyOf(blocks);
        scene.addInstruction(
                ponder -> copy.forEach((pos, state) -> ponder.getWorld().setBlock(pos, state, 0)));
        settle(scene);
        scene.world().showSection(select(util, blocks.keySet()), Direction.UP);
    }

    /**
     * Takes floor blocks out of sight a while, leaving them in the world, to show through the gap what's
     * {@link #under} the floor. Cut the blocks between the viewer and it: those north and west of it.
     * {@link #mend} puts them back.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param floor the floor blocks, at least one
     * @return the blocks, for {@link #mend}
     */
    public static Selection cut(SceneBuilder scene, SceneBuildingUtil util, BlockPos... floor) {
        Selection all = select(util, Arrays.asList(floor));
        scene.world().hideSection(all, Direction.UP);
        scene.idle(SHOW);
        return all;
    }

    /**
     * Puts back floor blocks {@link #cut} took out of sight, and waits until they're in.
     *
     * @param scene the scene
     * @param cut the blocks, as {@link #cut} gave them
     */
    public static void mend(SceneBuilder scene, Selection cut) {
        scene.world().showSection(cut, Direction.DOWN);
        scene.idle(SHOW);
    }

    /**
     * Changes a shown block's state, as a player's use, a wrench or a signal would, and joins
     * everything to its neighbours again: a switch thrown, a device turning on, a part turning.
     *
     * @param scene the scene
     * @param pos the block
     * @param change what it becomes, from what it is
     */
    public static void change(SceneBuilder scene, BlockPos pos, UnaryOperator<BlockState> change) {
        scene.world().modifyBlock(pos, change, false);
        settle(scene);
    }

    /**
     * Changes several shown blocks' states at once, and joins everything to its neighbours again: both
     * halves of a two-block block, such as a door closing, which would each take back the other's old
     * state if changed one at a time.
     *
     * @param scene the scene
     * @param blocks the blocks
     * @param change what each becomes, from what it is
     */
    public static void change(SceneBuilder scene, Selection blocks, UnaryOperator<BlockState> change) {
        scene.world().modifyBlocks(blocks, change, false);
        settle(scene);
    }

    /**
     * Takes shown blocks away together, as a wrench or a player would, lifting them out of sight, and
     * joins their neighbours to what's left: a cable beside a gap gets an open end.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param positions the blocks, at least one
     */
    public static void remove(SceneBuilder scene, SceneBuildingUtil util, BlockPos... positions) {
        scene.world().hideSection(select(util, Arrays.asList(positions)), Direction.UP);
        scene.idle(SHOW);
        for (BlockPos pos : positions) {
            place(scene, pos, Blocks.AIR.defaultBlockState());
        }
        settle(scene);
    }

    /**
     * Lifts a shown block a little way out of place, to show what joins it from below or behind, and
     * waits while it moves. {@link #lower} puts it back.
     *
     * @param scene the scene
     * @param util the scene's helpers
     * @param pos the block
     * @param away the way it moves, such as {@link Direction#UP}
     * @return the lifted block, for {@link #lower}
     */
    public static Lifted lift(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos, Direction away) {
        ElementLink<WorldSectionElement> link =
                scene.world().makeSectionIndependent(util.select().position(pos));
        Vec3 offset = Vec3.atLowerCornerOf(away.getNormal()).scale(LIFT);
        scene.world().moveSection(link, offset, MOVE);
        scene.idle(MOVE + 5);
        return new Lifted(link, offset);
    }

    /**
     * Puts a {@link #lift lifted} block back, and waits while it moves.
     *
     * @param scene the scene
     * @param lifted the block, as {@link #lift} gave it
     */
    public static void lower(SceneBuilder scene, Lifted lifted) {
        scene.world().moveSection(lifted.link(), lifted.offset().reverse(), MOVE);
        scene.idle(MOVE + 5);
    }

    /**
     * A block {@link #lift} moved, and how far.
     *
     * @param link the block, as Ponder tracks it
     * @param offset how far it moved
     */
    public record Lifted(ElementLink<WorldSectionElement> link, Vec3 offset) {}

    /**
     * Sets every block in the scene's world to the shape its neighbours give it, as the game does when
     * a neighbour changes: a cable's arms, a fence's rails, a wall's sides. It is each block's own {@code
     * updateShape} that decides, so a mod's blocks join as they do in a world. It runs where it is in the
     * scene, so call it after placing and before showing.
     *
     * @param scene the scene
     */
    public static void settle(SceneBuilder scene) {
        scene.addInstruction(ponder -> {
            PonderLevel level = ponder.getWorld();
            Map<BlockPos, BlockState> blocks = level.getBlockMap();
            for (BlockPos pos : new ArrayList<>(blocks.keySet())) {
                BlockState state = blocks.get(pos);
                BlockState settled = Block.updateFromNeighbourShapes(state, level, pos);
                if (settled != state) {
                    level.setBlock(pos, settled, 0);
                }
            }
            ponder.forEach(WorldSectionElement.class, WorldSectionElement::queueRedraw);
        });
    }

    /** The blocks at some positions, which are at least one. */
    private static Selection select(SceneBuildingUtil util, Collection<BlockPos> positions) {
        Selection all = null;
        for (BlockPos pos : positions) {
            Selection one = util.select().position(pos);
            all = all == null ? one : all.add(one);
        }
        if (all == null) {
            throw new IllegalArgumentException("no blocks");
        }
        return all;
    }
}
