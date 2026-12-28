package io.github.west3436.ss13.compat.jade;

import java.util.List;

/**
 * What looking at a block shows: its parts, drawn one under another in this order. The server makes
 * one from the block entity and the client draws it. Neither this nor any part names a class of the
 * game or of Jade, so a mod's readings can be tested without either.
 *
 * @param parts the parts, at most {@value #MOST_PARTS}
 */
public record Reading(List<Reading.Part> parts) {
    /** The most parts a reading has. */
    public static final int MOST_PARTS = 8;

    /**
     * A part of a reading: the framework's {@link Rows} and {@link Output}, or a mod's own. A mod's own
     * is a record with a {@link PartKind} that says how it is sent, which the {@link ReadingCodec} is
     * given, and a {@link ReadoutTooltip.PartDrawer} that draws it.
     */
    public interface Part {}

    /** Checks the number of parts. */
    public Reading {
        parts = List.copyOf(parts);
        if (parts.size() > MOST_PARTS) {
            throw new IllegalArgumentException(parts.size() + " parts, and a reading has at most " + MOST_PARTS);
        }
    }

    /**
     * A reading of some parts.
     *
     * @param parts the parts, in the order they are drawn
     * @return the reading
     */
    public static Reading of(Part... parts) {
        return new Reading(List.of(parts));
    }

    /**
     * A reading of rows alone.
     *
     * @param rows the rows
     * @return the reading
     */
    public static Reading of(Row... rows) {
        return of(Rows.of(rows));
    }
}
