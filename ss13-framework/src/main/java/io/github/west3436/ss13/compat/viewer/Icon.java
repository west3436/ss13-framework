package io.github.west3436.ss13.compat.viewer;

import io.github.west3436.ss13.api.FrameworkApi;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/**
 * A small icon that stands for a condition or a property, {@value #SIZE} pixels square, on a sheet of
 * them. The constants are the framework's, on {@code assets/ss13_framework/textures/gui/viewer/icons.png}.
 * A mod adds its own from a sheet of its own.
 *
 * @param sheet the texture it is on
 * @param u its left edge there
 * @param v its top edge there
 * @param sheetWidth the texture's width
 * @param sheetHeight the texture's height
 */
public record Icon(ResourceLocation sheet, int u, int v, int sheetWidth, int sheetHeight) {
    /** An icon's width and height. */
    public static final int SIZE = 9;

    /** What it takes to start a process: something to light it. */
    public static final Icon SPARK = shared(0, 0);

    /** Fire: a temperature something burns at, or that it is flammable. */
    public static final Icon FLAME = shared(1, 0);

    /** A temperature. */
    public static final Icon THERMOMETER = shared(2, 0);

    /** A share of a mixture. */
    public static final Icon SHARE = shared(3, 0);

    /** A pressure. */
    public static final Icon GAUGE = shared(4, 0);

    /** How fast a process runs, or how long it takes. */
    public static final Icon CLOCK = shared(5, 0);

    /** Heat released. */
    public static final Icon HEAT_OUT = shared(0, 1);

    /** Heat absorbed. */
    public static final Icon HEAT_IN = shared(1, 1);

    /** An energy barrier to get over. */
    public static final Icon BARRIER = shared(2, 1);

    /** A machine, or a process that is code. */
    public static final Icon GEAR = shared(3, 1);

    /** A mass. */
    public static final Icon MASS = shared(4, 1);

    /** A capacity, such as for heat. */
    public static final Icon CAPACITY = shared(5, 1);

    /** A tag with no icon of its own. */
    public static final Icon TAG = shared(0, 2);

    /** Checks that there is a sheet. */
    public Icon {
        Objects.requireNonNull(sheet, "sheet");
    }

    /** One of the framework's, by its place on the sheet: six to a row, each in a cell of 10 pixels. */
    private static Icon shared(int column, int row) {
        ResourceLocation sheet =
                ResourceLocation.fromNamespaceAndPath(FrameworkApi.MOD_ID, "textures/gui/viewer/icons.png");
        return new Icon(sheet, column * 10, row * 10, 64, 32);
    }
}
