package io.github.west3436.ss13.compat.jade;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Objects;

/**
 * A kind of {@link Reading.Part}, and how it is sent.
 *
 * <pre>{@code
 * record Fuel(float fraction) implements Reading.Part {
 *     static final PartKind<Fuel> KIND =
 *             PartKind.of(Fuel.class, (fuel, out) -> out.writeFloat(fuel.fraction()), in -> new Fuel(in.readFloat()));
 * }
 * }</pre>
 *
 * @param <P> the part
 * @param type the part's class
 * @param writer writes one
 * @param reader reads one back
 */
public record PartKind<P extends Reading.Part>(Class<P> type, Writer<P> writer, Reader<P> reader) {
    /**
     * Writes a part.
     *
     * @param <P> the part
     */
    @FunctionalInterface
    public interface Writer<P> {
        /**
         * Writes a part. Keep it small: Jade asks for it a few times a second.
         *
         * @param part the part
         * @param out where to
         * @throws IOException if {@code out} does
         */
        void write(P part, DataOutput out) throws IOException;
    }

    /**
     * Reads a part.
     *
     * @param <P> the part
     */
    @FunctionalInterface
    public interface Reader<P> {
        /**
         * Reads what the {@link Writer} wrote. The bytes come over the network, so they aren't trusted:
         * check a count before reading that many of anything.
         *
         * @param in where from
         * @return the part
         * @throws IOException if the bytes aren't this part, which leaves the whole reading undrawn. An
         *     {@link IllegalArgumentException}, such as the part's own constructor may throw, does the
         *     same.
         */
        P read(DataInput in) throws IOException;
    }

    /** Checks that nothing is missing. */
    public PartKind {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(writer, "writer");
        Objects.requireNonNull(reader, "reader");
    }

    /**
     * A kind of part.
     *
     * @param <P> the part
     * @param type the part's class
     * @param writer writes one
     * @param reader reads one back
     * @return the kind
     */
    public static <P extends Reading.Part> PartKind<P> of(Class<P> type, Writer<P> writer, Reader<P> reader) {
        return new PartKind<>(type, writer, reader);
    }
}
