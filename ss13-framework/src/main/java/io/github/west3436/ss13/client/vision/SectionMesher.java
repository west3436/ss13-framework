package io.github.west3436.ss13.client.vision;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.west3436.ss13.api.vision.VisionStyle;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/**
 * Makes the mesh of what a vision mode shows in a chunk section, in the section's own coordinates:
 * the blocks' models, or their outlines.
 *
 * <p>Models are put together here rather than by the game's block renderer, which would light a part
 * by the dark inside of the wall it is in, and which other mods replace.
 */
final class SectionMesher {
    /** Each side of a block, and null for what is on none of them. */
    private static final @Nullable Direction[] SIDES = Arrays.copyOf(Direction.values(), 7);

    private static final int[] NO_LIGHT = new int[4];
    /** Marks a place in {@link #kinds} that has no full block, where null is one not looked at yet. */
    private static final Object NONE = new Object();

    private static final int KINDS = 18;

    /** The corners of a line's six faces: down, up, north, south, west and east. */
    private static final int[] BOX = {0, 1, 5, 4, 2, 6, 7, 3, 0, 2, 3, 1, 4, 5, 7, 6, 0, 4, 6, 2, 1, 3, 7, 5};

    private final ShownWorld world;
    private final VisionStyle style;
    private final RandomSource random = RandomSource.create();
    private final Outline outline = new Outline();
    private final Object[] kinds = new Object[KINDS * KINDS * KINDS];

    SectionMesher(ShownWorld world, VisionStyle style) {
        this.world = world;
        this.style = style;
    }

    /** Meshes a section again from what the level holds now. */
    void mesh(SectionView section) {
        world.moveTo(section.origin);
        section.startMesh();
        BufferBuilder builder =
                Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        switch (style) {
            case MODEL -> models(section, builder);
            case OUTLINE -> outlines(section, builder);
        }
        section.finishMesh(builder.build());
    }

    private void models(SectionView section, BufferBuilder builder) {
        PoseStack pose = new PoseStack();
        short[] cells = section.cells();
        for (int i = 0; i < cells.length; i++) {
            BlockState state = section.drawn(i);
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            int x = SectionView.x(cells[i]);
            int y = SectionView.y(cells[i]);
            int z = SectionView.z(cells[i]);
            BlockPos pos = section.origin.offset(x, y, z);
            Vec3 offset = state.getOffset(world, pos);
            pose.pushPose();
            pose.translate(x + offset.x, y + offset.y, z + offset.z);
            model(section, builder, pose.last(), pos, state);
            pose.popPose();
        }
    }

    private void model(
            SectionView section, BufferBuilder builder, PoseStack.Pose pose, BlockPos pos, BlockState state) {
        Minecraft game = Minecraft.getInstance();
        BlockColors colors = game.getBlockColors();
        BakedModel model = game.getBlockRenderer().getBlockModel(state);
        ModelData own = world.getModelData(pos);
        if (own != ModelData.EMPTY) {
            section.usesData(pos, own);
        }
        ModelData data = model.getModelData(world, pos, state, own);
        long seed = state.getSeed(pos);
        random.setSeed(seed);
        int tintIndex = -1;
        int tint = -1;
        for (RenderType layer : model.getRenderTypes(state, random, data)) {
            for (Direction side : SIDES) {
                if (side != null && !Block.shouldRenderFace(state, world, pos, side, pos.relative(side))) {
                    continue;
                }
                random.setSeed(seed);
                for (BakedQuad quad : model.getQuads(state, side, random, data, layer)) {
                    int color = -1;
                    if (quad.isTinted()) {
                        if (quad.getTintIndex() != tintIndex) {
                            tintIndex = quad.getTintIndex();
                            tint = colors.getColor(state, world, pos, tintIndex);
                            section.usesTint(pos, state, tintIndex, tint);
                        }
                        color = tint;
                    }
                    float shade = world.getShade(quad.getDirection(), quad.isShade());
                    builder.putBulkData(
                            pose,
                            quad,
                            new float[] {shade, shade, shade, shade},
                            (color >> 16 & 0xFF) / 255.0F,
                            (color >> 8 & 0xFF) / 255.0F,
                            (color & 0xFF) / 255.0F,
                            1.0F,
                            NO_LIGHT,
                            OverlayTexture.NO_OVERLAY,
                            true);
                }
            }
        }
    }

    private void outlines(SectionView section, BufferBuilder builder) {
        Arrays.fill(kinds, null);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Outline.Kinds full = (x, y, z) -> kind(section.origin, pos, x, y, z);
        short[] cells = section.cells();
        for (int i = 0; i < cells.length; i++) {
            int x = SectionView.x(cells[i]);
            int y = SectionView.y(cells[i]);
            int z = SectionView.z(cells[i]);
            if (full.at(x, y, z) != null) {
                outline.add(full, x, y, z);
                continue;
            }
            VoxelShape shape = section.drawn(i).getShape(world, section.origin.offset(x, y, z));
            shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> line(
                    builder,
                    (float) (x + x1),
                    (float) (y + y1),
                    (float) (z + z1),
                    (float) (x + x2),
                    (float) (y + y2),
                    (float) (z + z2)));
        }
        outline.drain((axis, u, v, from, to) -> {
            switch (axis) {
                case 0 -> line(builder, from, u, v, to, u, v);
                case 1 -> line(builder, u, from, v, u, to, v);
                default -> line(builder, u, v, from, u, v, to);
            }
        });
    }

    /** The block of a full block drawn at a place in or next to the section, or null. */
    private @Nullable Object kind(BlockPos origin, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        int i = ((y + 1) * KINDS + z + 1) * KINDS + x + 1;
        Object kind = kinds[i];
        if (kind == null) {
            pos.setWithOffset(origin, x, y, z);
            BlockState state = world.getBlockState(pos);
            kind = !state.isAir() && Block.isShapeFullBlock(state.getShape(world, pos)) ? state.getBlock() : NONE;
            kinds[i] = kind;
        }
        return kind == NONE ? null : kind;
    }

    /**
     * A line from one point to another on the same axis, the lower first, as a box. The shader gives
     * it its width, from the colour of each corner, which says on which side of its end it lies.
     */
    private static void line(BufferBuilder builder, float x1, float y1, float z1, float x2, float y2, float z2) {
        // Each corner has a bit for each axis, x, y and z from the lowest, set on the upper side. Each
        // face goes counterclockwise as seen from outside.
        for (int corner : BOX) {
            boolean x = (corner & 1) != 0;
            boolean y = (corner & 2) != 0;
            boolean z = (corner & 4) != 0;
            builder.addVertex(x ? x2 : x1, y ? y2 : y1, z ? z2 : z1)
                    .setUv(0.5F, 0.5F)
                    .setColor(x ? 255 : 0, y ? 255 : 0, z ? 255 : 0, 255);
        }
    }
}
