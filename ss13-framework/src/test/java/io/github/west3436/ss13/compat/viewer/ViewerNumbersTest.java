package io.github.west3436.ss13.compat.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.west3436.ss13.client.tgui.Readout;
import org.junit.jupiter.api.Test;

/** How a recipe viewer's page writes its numbers. */
class ViewerNumbersTest {
    @Test
    void numbers_are_short_and_have_a_true_minus() {
        assertEquals("0", ViewerNumbers.number(0.0001, 2));
        assertEquals("28.97", ViewerNumbers.number(28.9652, 2));
        assertEquals("100", ViewerNumbers.number(100, 2));
        assertEquals("−40", ViewerNumbers.number(-40, 0));
        assertEquals("0.0012", ViewerNumbers.significant(0.00123, 2));
        assertEquals("1000000", ViewerNumbers.significant(1.0e6, 3));
        assertEquals("2", ViewerNumbers.amount(2));
        assertEquals("0.5", ViewerNumbers.amount(0.5));
    }

    @Test
    void shares_are_percentages() {
        assertEquals("21%", ViewerNumbers.percent(0.21));
        assertEquals("0.05%", ViewerNumbers.percent(0.0005));
        assertEquals("5–15%", ViewerNumbers.percentRange(0.05, 0.15));
    }

    @Test
    void temperatures_and_pressures_are_in_the_players_units() {
        assertEquals("20 °C", ViewerNumbers.temperature(293.15));
        assertEquals("−40–100 °C", ViewerNumbers.temperatureRange(233.15, 373.15));
        assertEquals("101 kPa", ViewerNumbers.pressure(101.325));
        Readout.Units before = Readout.units();
        try {
            Readout.useUnits(new Readout.Units() {
                @Override
                public double pressure(double kpa) {
                    return kpa * 0.1450377377;
                }

                @Override
                public String pressureSymbol() {
                    return "psi";
                }

                @Override
                public double temperature(double kelvin) {
                    return kelvin * 9 / 5 - 459.67;
                }

                @Override
                public String temperatureSymbol() {
                    return "°F";
                }
            });
            assertEquals("68 °F", ViewerNumbers.temperature(293.15));
            assertEquals("−40–212 °F", ViewerNumbers.temperatureRange(233.15, 373.15));
            assertEquals("14.7 psi", ViewerNumbers.pressure(101.325));
        } finally {
            Readout.useUnits(before);
        }
    }
}
