package io.github.west3436.ss13.client.vision;

import java.util.BitSet;
import org.jetbrains.annotations.Nullable;

/**
 * The outline of the full blocks in a chunk section: the edges where a body of blocks of one kind
 * bends or ends, with those on one line joined. Between two blocks of one kind that lie flat there is
 * no edge, so a wall is outlined as one.
 *
 * <p>An edge on the border of two sections belongs to one of them, so it is drawn once.
 *
 * <p>An edge along an axis is named by where it crosses the other two, {@code u} and {@code v}, in the
 * order x, y, z: an edge along y has x as its {@code u} and z as its {@code v}.
 */
final class Outline {
    private static final int SIZE = 16;
    /** Edges lie between blocks, so there is one more place for them than there are blocks. */
    private static final int PLACES = SIZE + 1;

    /** The full blocks in and round a section, by their place in it, from -1 to 16 on each axis. */
    @FunctionalInterface
    interface Kinds {
        /** What kind of full block is there, compared by identity, or null for none. */
        @Nullable
        Object at(int x, int y, int z);
    }

    /** Takes each line of the outline. */
    @FunctionalInterface
    interface Lines {
        /** A line along an axis (0 is x, 1 is y, 2 is z), at {@code u} and {@code v} on the others. */
        void line(int axis, int u, int v, int from, int to);
    }

    private final BitSet edges = new BitSet(3 * PLACES * PLACES * SIZE);

    /** Adds the edges of a full block in the section that belong to it. */
    void add(Kinds kinds, int x, int y, int z) {
        for (int axis = 0; axis < 3; axis++) {
            int along = axis == 0 ? x : axis == 1 ? y : z;
            int u = axis == 0 ? y : x;
            int v = axis == 2 ? y : z;
            for (int corner = 0; corner < 4; corner++) {
                // The four blocks round the edge, numbered with u in bit 0 and v in bit 1. This block
                // is on the far side of an edge at its own u, and on the near side of one at u + 1.
                int edgeU = u + (corner & 1);
                int edgeV = v + (corner >> 1);
                int self = 3 - corner;
                Object[] round = new Object[4];
                for (int i = 0; i < 4; i++) {
                    round[i] = at(kinds, axis, edgeU - 1 + (i & 1), edgeV - 1 + (i >> 1), along);
                }
                if (owner(round) == self && bends(round)) {
                    edges.set(((axis * PLACES + edgeU) * PLACES + edgeV) * SIZE + along);
                }
            }
        }
    }

    /** Gives every line of the edges added, the longest there are, and forgets them. */
    void drain(Lines lines) {
        for (int i = edges.nextSetBit(0); i >= 0; ) {
            int from = i % SIZE;
            int end = i;
            while (end % SIZE != SIZE - 1 && edges.get(end + 1)) {
                end++;
            }
            int place = i / SIZE;
            lines.line(place / PLACES / PLACES, place / PLACES % PLACES, place % PLACES, from, end % SIZE + 1);
            i = edges.nextSetBit(end + 1);
        }
        edges.clear();
    }

    private static @Nullable Object at(Kinds kinds, int axis, int u, int v, int along) {
        return switch (axis) {
            case 0 -> kinds.at(along, u, v);
            case 1 -> kinds.at(u, along, v);
            default -> kinds.at(u, v, along);
        };
    }

    /** Which of the blocks round an edge it belongs to: the first there is. */
    private static int owner(Object[] round) {
        for (int i = 0; i < round.length; i++) {
            if (round[i] != null) {
                return i;
            }
        }
        return -1;
    }

    /** Whether the blocks of any one kind round an edge bend or end there, rather than lie flat. */
    private static boolean bends(Object[] round) {
        for (Object kind : round) {
            if (kind == null) {
                continue;
            }
            int same = 0;
            for (int i = 0; i < round.length; i++) {
                if (round[i] == kind) {
                    same |= 1 << i;
                }
            }
            // All four, or two side by side, are flat. One, three, or two corner to corner bend.
            if (same != 0b1111 && same != 0b0011 && same != 0b1100 && same != 0b0101 && same != 0b1010) {
                return true;
            }
        }
        return false;
    }
}
