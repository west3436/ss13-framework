package io.github.west3436.ss13.client.vision;

import io.github.west3436.ss13.api.vision.VisionMode;
import io.github.west3436.ss13.api.vision.VisionModes;
import java.util.Arrays;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/**
 * The level as a vision mode shows it: the state drawn at each position, and air where nothing is
 * shown, all in full light. A part is drawn against this rather than the level itself, so a pipe
 * hides the faces it shares with the next pipe, and not those it shares with the wall round it.
 *
 * <p>It remembers the states of one section and those next to it, for as long as that section is
 * being meshed.
 */
final class ShownWorld implements BlockAndTintGetter {
    private static final int SIDE = 18;

    private final ClientLevel level;
    private final VisionMode mode;
    private final BlockState[] near = new BlockState[SIDE * SIDE * SIDE];
    private int x0;
    private int y0;
    private int z0;

    ShownWorld(ClientLevel level, VisionMode mode) {
        this.level = level;
        this.mode = mode;
    }

    /** Starts on a section, whose first block this is, forgetting the last. */
    void moveTo(BlockPos origin) {
        x0 = origin.getX() - 1;
        y0 = origin.getY() - 1;
        z0 = origin.getZ() - 1;
        Arrays.fill(near, null);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        int x = pos.getX() - x0;
        int y = pos.getY() - y0;
        int z = pos.getZ() - z0;
        if (x < 0 || y < 0 || z < 0 || x >= SIDE || y >= SIDE || z >= SIDE) {
            return drawnAt(pos);
        }
        int i = (y * SIDE + z) * SIDE + x;
        BlockState state = near[i];
        if (state == null) {
            state = drawnAt(pos);
            near[i] = state;
        }
        return state;
    }

    private BlockState drawnAt(BlockPos pos) {
        BlockState drawn = VisionModes.shown(mode, level, pos, level.getBlockState(pos));
        return drawn == null ? Blocks.AIR.defaultBlockState() : drawn;
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        return level.getBlockEntity(pos);
    }

    @Override
    public ModelData getModelData(BlockPos pos) {
        return level.getModelData(pos);
    }

    @Override
    public float getShade(Direction direction, boolean shade) {
        return level.getShade(direction, shade);
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return level.getLightEngine();
    }

    @Override
    public int getBrightness(LightLayer type, BlockPos pos) {
        return getMaxLightLevel();
    }

    @Override
    public int getRawBrightness(BlockPos pos, int amount) {
        return getMaxLightLevel();
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        return level.getBlockTint(pos, resolver);
    }

    @Override
    public int getHeight() {
        return level.getHeight();
    }

    @Override
    public int getMinBuildHeight() {
        return level.getMinBuildHeight();
    }
}
