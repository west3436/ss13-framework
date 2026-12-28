package io.github.west3436.ss13.compat.jade;

import java.util.Objects;

/**
 * One line of a reading: a pressure, a temperature or both, and what they are of. Values are in kPa
 * and K, and become the player's units only when they are drawn.
 *
 * @param lead what the row reads
 * @param id the id of what a {@linkplain Lead#named named} lead shows; empty for the others
 * @param kpa its pressure in kPa, or NaN if it has none
 * @param kelvin its temperature in K, or NaN if it has none
 */
public record Row(Lead lead, String id, float kpa, float kelvin) {
    /** Checks that the row has an id if its lead needs one, and none if it doesn't. */
    public Row {
        Objects.requireNonNull(lead, "lead");
        Objects.requireNonNull(id, "id");
        if (lead.named() == id.isEmpty()) {
            throw new IllegalArgumentException("a " + lead + " row with the id '" + id + "'");
        }
    }

    /**
     * A row with no id.
     *
     * @param lead what the row reads
     * @param kpa its pressure in kPa, or NaN if it has none
     * @param kelvin its temperature in K, or NaN if it has none
     */
    public Row(Lead lead, float kpa, float kelvin) {
        this(lead, "", kpa, kelvin);
    }

    /**
     * Whether it has a pressure to show.
     *
     * @return false if it is NaN
     */
    public boolean hasPressure() {
        return !Float.isNaN(kpa);
    }

    /**
     * Whether it has a temperature to show.
     *
     * @return false if it is NaN
     */
    public boolean hasTemperature() {
        return !Float.isNaN(kelvin);
    }
}
