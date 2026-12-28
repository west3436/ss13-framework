package io.github.west3436.ss13.client.vision;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/**
 * What a vision mode shows in one chunk section: which blocks, as what, and their mesh.
 *
 * <p>Thread: the render thread. {@link #close} frees the mesh.
 */
final class SectionView implements AutoCloseable {
    /** A colour a mesh was built with, which a block entity may change without the state changing. */
    private record Tint(BlockPos pos, BlockState drawn, int index, int color) {}

    /** The model data a mesh was built with, compared by identity, as it is replaced whole. */
    private record Data(BlockPos pos, ModelData data) {}

    final BlockPos origin;
    final AABB box;

    /** The blocks shown, as {@link #cell} numbers them, ascending, and what is drawn for each. */
    private short[] cells = {};

    private BlockState[] drawn = {};

    private final List<Tint> tints = new ArrayList<>();
    private final List<Data> data = new ArrayList<>();
    private @Nullable VertexBuffer buffer;

    SectionView(long section) {
        origin = SectionPos.of(section).origin();
        box = AABB.encapsulatingFullBlocks(origin, origin.offset(15, 15, 15));
    }

    /** The number of a block in a section, which {@link #x}, {@link #y} and {@link #z} take apart. */
    static short cell(int x, int y, int z) {
        return (short) (y << 8 | z << 4 | x);
    }

    static int x(short cell) {
        return cell & 15;
    }

    static int y(short cell) {
        return cell >> 8 & 15;
    }

    static int z(short cell) {
        return cell >> 4 & 15;
    }

    short[] cells() {
        return cells;
    }

    BlockState drawn(int i) {
        return drawn[i];
    }

    /**
     * Takes what the section shows now.
     *
     * @return the neighbours that may see the change, as {@link #neighbour} numbers them: bit 13 is
     *     the section itself, and 0 means nothing changed
     */
    int update(short[] nowCells, BlockState[] nowDrawn) {
        int touched = changed(cells, drawn, nowCells, nowDrawn);
        cells = nowCells;
        drawn = nowDrawn;
        return touched;
    }

    /** The bit of a neighbour of a section, each step -1, 0 or 1. */
    static int neighbour(int dx, int dy, int dz) {
        return 1 << (dy + 1) * 9 + (dz + 1) * 3 + dx + 1;
    }

    static int changed(short[] oldCells, Object[] oldDrawn, short[] newCells, Object[] newDrawn) {
        if (Arrays.equals(oldCells, newCells) && Arrays.equals(oldDrawn, newDrawn)) {
            return 0;
        }
        int touched = 0;
        int o = 0;
        int n = 0;
        while (o < oldCells.length || n < newCells.length) {
            if (n == newCells.length || o < oldCells.length && oldCells[o] < newCells[n]) {
                touched |= touches(oldCells[o++]);
            } else if (o == oldCells.length || newCells[n] < oldCells[o]) {
                touched |= touches(newCells[n++]);
            } else {
                if (oldDrawn[o] != newDrawn[n]) {
                    touched |= touches(newCells[n]);
                }
                o++;
                n++;
            }
        }
        return touched;
    }

    /** The section itself and the neighbours a block in it touches, by a face, an edge or a corner. */
    private static int touches(short cell) {
        int touched = 0;
        for (int dy = low(y(cell)); dy <= high(y(cell)); dy++) {
            for (int dz = low(z(cell)); dz <= high(z(cell)); dz++) {
                for (int dx = low(x(cell)); dx <= high(x(cell)); dx++) {
                    touched |= neighbour(dx, dy, dz);
                }
            }
        }
        return touched;
    }

    private static int low(int at) {
        return at == 0 ? -1 : 0;
    }

    private static int high(int at) {
        return at == 15 ? 1 : 0;
    }

    /** Notes a colour the mesh being built uses. */
    void usesTint(BlockPos pos, BlockState state, int index, int color) {
        tints.add(new Tint(pos, state, index, color));
    }

    /** Notes the model data the mesh being built uses. */
    void usesData(BlockPos pos, ModelData used) {
        data.add(new Data(pos, used));
    }

    /** Whether a colour or model data changed since the mesh was built, though no state did. */
    boolean looksDifferent(ShownWorld world) {
        if (tints.isEmpty() && data.isEmpty()) {
            return false;
        }
        world.moveTo(origin);
        BlockColors colors = Minecraft.getInstance().getBlockColors();
        for (Tint tint : tints) {
            if (colors.getColor(tint.drawn(), world, tint.pos(), tint.index()) != tint.color()) {
                return true;
            }
        }
        for (Data used : data) {
            if (world.getModelData(used.pos()) != used.data()) {
                return true;
            }
        }
        return false;
    }

    /** Forgets what the last mesh used, before the next is built. */
    void startMesh() {
        tints.clear();
        data.clear();
    }

    /** Takes a new mesh, or null if there is nothing to draw. */
    void finishMesh(@Nullable MeshData mesh) {
        if (mesh == null) {
            closeBuffer();
            return;
        }
        if (buffer == null) {
            buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        }
        buffer.bind();
        buffer.upload(mesh);
        VertexBuffer.unbind();
    }

    @Nullable
    VertexBuffer buffer() {
        return buffer;
    }

    @Override
    public void close() {
        closeBuffer();
        startMesh();
    }

    private void closeBuffer() {
        if (buffer != null) {
            buffer.close();
            buffer = null;
        }
    }
}
