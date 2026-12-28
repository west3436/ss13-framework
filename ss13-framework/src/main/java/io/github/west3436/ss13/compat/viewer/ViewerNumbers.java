package io.github.west3436.ss13.compat.viewer;

import io.github.west3436.ss13.client.tgui.Readout;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * How a viewer's page writes numbers: short, with no trailing zeros, and temperatures and pressures in
 * the player's units ({@link Readout#units}). Nothing here has a word in it, so nothing needs a
 * translation. The numbers on a page are fixed values from data, so they are written shorter than the
 * readings {@link Readout} writes, which change as a player watches.
 */
public final class ViewerNumbers {
    private ViewerNumbers() {}

    /**
     * A number to at most some decimals, with a true minus sign.
     *
     * @param value the number, finite
     * @param decimals the most decimals
     * @return the number, such as 28.97
     */
    public static String number(double value, int decimals) {
        return plain(BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP));
    }

    /**
     * A number to some significant figures, with a true minus sign.
     *
     * @param value the number, finite
     * @param digits the figures
     * @return the number, such as 101
     */
    public static String significant(double value, int digits) {
        return plain(BigDecimal.valueOf(value).round(new MathContext(digits, RoundingMode.HALF_UP)));
    }

    /**
     * How much of something a process takes or gives.
     *
     * @param amount the amount
     * @return the amount, such as 2 or 0.5
     */
    public static String amount(double amount) {
        return number(amount, 2);
    }

    /**
     * A share as a percentage.
     *
     * @param fraction the share, 0 to 1
     * @return the percentage, such as 21%
     */
    public static String percent(double fraction) {
        return String.format(Locale.ROOT, "%s%%", number(fraction * 100, 2));
    }

    /**
     * A range of shares.
     *
     * @param from the least, 0 to 1
     * @param to the most, 0 to 1
     * @return the range, such as 5–15%
     */
    public static String percentRange(double from, double to) {
        return String.format(Locale.ROOT, "%s–%s%%", number(from * 100, 2), number(to * 100, 2));
    }

    /**
     * A temperature in the player's unit, with the unit's symbol.
     *
     * @param kelvin the temperature in K
     * @return the temperature, such as 20 °C
     */
    public static String temperature(double kelvin) {
        return String.format(
                Locale.ROOT, "%s %s", degrees(kelvin), Readout.units().temperatureSymbol());
    }

    /**
     * A range of temperatures in the player's unit, with the unit's symbol once.
     *
     * @param fromKelvin the least, in K
     * @param toKelvin the most, in K
     * @return the range, such as 20–100 °C
     */
    public static String temperatureRange(double fromKelvin, double toKelvin) {
        return String.format(
                Locale.ROOT,
                "%s–%s %s",
                degrees(fromKelvin),
                degrees(toKelvin),
                Readout.units().temperatureSymbol());
    }

    /**
     * A pressure in the player's unit to three significant figures, with the unit's symbol.
     *
     * @param kpa the pressure in kPa
     * @return the pressure, such as 101 kPa
     */
    public static String pressure(double kpa) {
        Readout.Units units = Readout.units();
        return String.format(Locale.ROOT, "%s %s", significant(units.pressure(kpa), 3), units.pressureSymbol());
    }

    private static String degrees(double kelvin) {
        return number(Readout.units().temperature(kelvin), 0);
    }

    private static String plain(BigDecimal value) {
        if (value.signum() == 0) {
            return "0";
        }
        return value.stripTrailingZeros().toPlainString().replace('-', '−');
    }
}
