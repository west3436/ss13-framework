package io.github.west3436.ss13.compat.jade;

/**
 * What a machine makes: the speed of its shaft, the power it gives, or both, on one line.
 *
 * @param rpm its shaft's speed, or NaN if it has none
 * @param fePerTick the power it makes in FE/t, or NaN if it makes none
 */
public record Output(float rpm, float fePerTick) implements Reading.Part {
    /**
     * Whether it has a speed to show.
     *
     * @return false if it is NaN
     */
    public boolean hasSpeed() {
        return !Float.isNaN(rpm);
    }

    /**
     * Whether it has a power to show.
     *
     * @return false if it is NaN
     */
    public boolean hasPower() {
        return !Float.isNaN(fePerTick);
    }
}
