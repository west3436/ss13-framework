package io.github.west3436.ss13.compat.jade;

import java.util.List;

/**
 * A reading's rows, one under another with their numbers in columns.
 *
 * @param rows the rows, at most {@value #MOST}
 */
public record Rows(List<Row> rows) implements Reading.Part {
    /** The most rows a part has. */
    public static final int MOST = 8;

    /** Checks the number of rows. */
    public Rows {
        rows = List.copyOf(rows);
        if (rows.size() > MOST) {
            throw new IllegalArgumentException(rows.size() + " rows, and a reading has at most " + MOST);
        }
    }

    /**
     * Some rows.
     *
     * @param rows the rows
     * @return the part
     */
    public static Rows of(Row... rows) {
        return new Rows(List.of(rows));
    }
}
