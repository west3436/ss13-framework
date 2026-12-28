package io.github.west3436.ss13.compat.jade;

/**
 * What stands in front of a {@link Row}, saying what the row reads. The framework's are {@link
 * Leads}. A mod with others makes an enum of its own that implements this, gives its constants to the
 * {@link ReadingCodec}, and tells the {@link ReadoutTooltip} how each is drawn.
 */
public interface Lead {
    /**
     * Whether its rows carry an id, such as the item or fluid the row is about.
     *
     * @return true if every row with this lead has an id, false if none has
     */
    default boolean named() {
        return false;
    }
}
