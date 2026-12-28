package io.github.west3436.ss13.compat.cc;

import dan200.computercraft.api.lua.LuaException;
import io.github.west3436.ss13.device.RedstoneControl;
import io.github.west3436.ss13.device.RedstoneControlled;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/** How a peripheral checks a value on its way in from a computer, and writes one on its way out. */
public final class Lua {
    private Lua() {}

    /**
     * A number a computer gave for a setting, if the device would keep it as given. The device's own
     * clamp decides, so the range is written once, in the device: a value it would change is refused,
     * with the range the clamp shows.
     *
     * @param what the setting, as the error names it, such as "target pressure"
     * @param unit the unit the error names
     * @param value the number given
     * @param clamp the device's clamp for that setting
     * @return the value
     * @throws LuaException if the clamp would change it, or it isn't a number
     */
    public static double inRange(String what, String unit, double value, DoubleUnaryOperator clamp)
            throws LuaException {
        if (Double.isNaN(value) || clamp.applyAsDouble(value) != value) {
            throw new LuaException(what + " must be " + number(clamp.applyAsDouble(-Double.MAX_VALUE)) + " to "
                    + number(clamp.applyAsDouble(Double.MAX_VALUE)) + " " + unit);
        }
        return value;
    }

    /**
     * A number as an error shows it: no exponent, and no ".0" on a whole one.
     *
     * @param value the number, finite
     * @return the number's text
     */
    public static String number(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    /**
     * An enum constant's word in Lua: its name in lower case.
     *
     * @param constant the constant
     * @return the word, which {@link #named} reads
     */
    public static String word(Enum<?> constant) {
        return constant.name().toLowerCase(Locale.ROOT);
    }

    /**
     * The enum constant a computer named.
     *
     * @param <E> the enum
     * @param what the setting, as the error names it
     * @param type the enum
     * @param word the word given
     * @return the constant
     * @throws LuaException if no constant has that word, listing the ones there are
     */
    public static <E extends Enum<E>> E named(String what, Class<E> type, String word) throws LuaException {
        List<String> words = new ArrayList<>();
        for (E constant : type.getEnumConstants()) {
            if (word(constant).equals(word)) {
                return constant;
            }
            words.add(word(constant));
        }
        throw new LuaException(what + " must be one of: " + String.join(", ", words));
    }

    /**
     * A device's redstone setting as a computer reads it.
     *
     * @param device the device
     * @return its mode's {@link #word}
     */
    public static String redstoneMode(RedstoneControlled device) {
        return word(device.redstone().mode());
    }

    /**
     * Sets a device's redstone setting from a computer. Redstone only ever stops a device, so this is
     * allowed while a controller orders it, as the window's buttons are.
     *
     * @param device the device
     * @param mode the mode's {@link #word}
     * @throws LuaException if the word names no mode
     */
    public static void setRedstoneMode(RedstoneControlled device, String mode) throws LuaException {
        device.redstone().set(named("redstone mode", RedstoneControl.Mode.class, mode));
    }

    /**
     * A reading that may be missing.
     *
     * @param value the reading, or NaN for none
     * @return the reading, or null, which a computer sees as {@code nil}
     */
    public static @Nullable Double orNil(double value) {
        return Double.isNaN(value) ? null : value;
    }

    /**
     * A position as a table of x, y and z.
     *
     * @param pos the position, or null for none
     * @return the table, or null, which a computer sees as {@code nil}
     */
    public static @Nullable Map<String, Integer> position(@Nullable BlockPos pos) {
        if (pos == null) {
            return null;
        }
        Map<String, Integer> table = new LinkedHashMap<>();
        table.put("x", pos.getX());
        table.put("y", pos.getY());
        table.put("z", pos.getZ());
        return table;
    }
}
