package io.github.west3436.ss13.compat.viewer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

/**
 * Where everything on a page goes, in pixels from the page's top left corner. Each viewer's plugin
 * places its slots and draws the rest from one of these, so the pages match. It measures text through a
 * function it is given, so it needs no font and a test can lay a page out.
 *
 * <p>There are two kinds of page. {@link #process} reads left to right: what a process takes, an arrow,
 * what it gives, with catalysts under the arrow and its conditions in rows of chips below. {@link
 * #entry} is about one thing: the thing, its name and a line under that, then its properties as chips.
 *
 * <p>What is in the slots, {@code T}, is the mod's own ingredient, such as an item stack or a type the
 * mod registers with the viewers.
 */
public final class ViewerLayout {
    /** Every page's width, which fits both viewers' panels. */
    public static final int WIDTH = 144;

    /** A slot's width and height, border included; what is in it is drawn 1 pixel in. */
    public static final int SLOT = 18;

    /** The space kept for the viewer's own arrow, which is drawn centred in it. */
    public static final int ARROW_WIDTH = 24;

    /** The height of the space kept for the viewer's own arrow. */
    public static final int ARROW_HEIGHT = 17;

    /** Dark grey, as a vanilla window's labels. */
    public static final int TEXT_COLOUR = 0x404040;

    /** A lighter grey, for what matters less. */
    public static final int FAINT_COLOUR = 0x6A6A6A;

    /** The space between a chip's icon and its text. */
    public static final int ICON_GAP = 2;

    private static final int SLOTS_PER_SIDE = 3;
    private static final int ARROW_GAP = 4;
    private static final int CHIP_GAP = 6;
    private static final int LINE = 11;

    private ViewerLayout() {}

    /** What a slot is to the process. */
    public enum Role {
        /** It is used up. */
        INPUT,
        /** It is made. */
        OUTPUT,
        /** It must be there, and isn't used up. */
        CATALYST
    }

    /**
     * A slot, by its top left corner, border included.
     *
     * @param <T> what is in it
     * @param x its left edge
     * @param y its top edge
     * @param stack what is in it
     * @param role what it is to the process
     */
    public record Slot<T>(int x, int y, T stack, Role role) {}

    /**
     * A line of text, by its top left corner.
     *
     * @param x its left edge
     * @param y its top edge
     * @param line the text
     * @param colour its colour, 0xRRGGBB
     */
    public record Text(int x, int y, Line line, int colour) {}

    /**
     * A chip: its icon's top left corner and its whole width, text included.
     *
     * @param x its left edge
     * @param y its top edge
     * @param width its width
     * @param chip the chip
     */
    public record PlacedChip(int x, int y, int width, Chip chip) {
        /**
         * Whether a point is on the chip.
         *
         * @param px the point, across
         * @param py the point, down
         * @return whether it is
         */
        public boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + Icon.SIZE;
        }
    }

    /**
     * A page.
     *
     * @param <T> what is in its slots
     * @param width its width, {@link #WIDTH}
     * @param height its height
     * @param slots its slots
     * @param arrowX the left edge of the arrow's space, or -1 on a page without one
     * @param arrowY the top edge of the arrow's space
     * @param texts its text, apart from the chips'
     * @param chips its chips
     */
    public record Page<T>(
            int width,
            int height,
            List<Slot<T>> slots,
            int arrowX,
            int arrowY,
            List<Text> texts,
            List<PlacedChip> chips) {
        /** Copies the lists. */
        public Page {
            slots = List.copyOf(slots);
            texts = List.copyOf(texts);
            chips = List.copyOf(chips);
        }

        /**
         * The name of the chip under a point, if one is.
         *
         * @param px the point, across
         * @param py the point, down
         * @return the chip's hint
         */
        public Optional<Line> hintAt(double px, double py) {
            for (PlacedChip chip : chips) {
                if (chip.contains(px, py)) {
                    return Optional.of(chip.chip().hint());
                }
            }
            return Optional.empty();
        }
    }

    /**
     * Lays out a process, such as a recipe or a reaction.
     *
     * @param <T> what is in the slots
     * @param inputs what it takes
     * @param catalysts what must be there and isn't used up
     * @param outputs what it gives
     * @param chips its conditions, in the order they are shown
     * @param textWidth the width of a line of text in pixels, {@code ViewerDraw::width} in a game
     * @return the page
     */
    public static <T> Page<T> process(
            List<? extends T> inputs,
            List<? extends T> catalysts,
            List<? extends T> outputs,
            List<Chip> chips,
            ToIntFunction<Line> textWidth) {
        int arrowX = (WIDTH - ARROW_WIDTH) / 2;
        int left = arrowX - ARROW_GAP;
        int right = arrowX + ARROW_WIDTH + ARROW_GAP;
        List<Slot<T>> slots = new ArrayList<>();
        // What it takes ends at the arrow, and what it gives starts there, however many there are.
        for (int i = 0; i < inputs.size(); i++) {
            int inRow = Math.min(SLOTS_PER_SIDE, inputs.size() - i / SLOTS_PER_SIDE * SLOTS_PER_SIDE);
            int x = left - (inRow - i % SLOTS_PER_SIDE) * SLOT;
            slots.add(new Slot<>(x, i / SLOTS_PER_SIDE * SLOT, inputs.get(i), Role.INPUT));
        }
        for (int i = 0; i < outputs.size(); i++) {
            int x = right + i % SLOTS_PER_SIDE * SLOT;
            slots.add(new Slot<>(x, i / SLOTS_PER_SIDE * SLOT, outputs.get(i), Role.OUTPUT));
        }
        int y = Math.max(1, Math.max(rows(inputs.size()), rows(outputs.size()))) * SLOT;
        if (!catalysts.isEmpty()) {
            y += 1;
            int perRow = WIDTH / SLOT;
            for (int i = 0; i < catalysts.size(); i++) {
                int inRow = Math.min(perRow, catalysts.size() - i / perRow * perRow);
                int x = (WIDTH - inRow * SLOT) / 2 + i % perRow * SLOT;
                slots.add(new Slot<>(x, y + i / perRow * SLOT, catalysts.get(i), Role.CATALYST));
            }
            y += ((catalysts.size() - 1) / perRow + 1) * SLOT;
        }
        List<PlacedChip> placed = new ArrayList<>();
        int bottom = flow(chips, y + 4, textWidth, placed);
        return new Page<>(WIDTH, bottom, slots, arrowX, 0, List.of(), placed);
    }

    /**
     * Lays out one thing and its properties. Its slot is an input.
     *
     * @param <T> what is in the slot
     * @param stack the thing
     * @param title its name
     * @param subtitle a fainter line under its name, or {@link Line#NONE}
     * @param chips its properties, one to a line, so every thing's page reads the same way down
     * @param textWidth the width of a line of text in pixels, {@code ViewerDraw::width} in a game
     * @return the page
     */
    public static <T> Page<T> entry(
            T stack, Line title, Line subtitle, List<Chip> chips, ToIntFunction<Line> textWidth) {
        List<Text> texts = new ArrayList<>(List.of(new Text(SLOT + 4, 0, title, TEXT_COLOUR)));
        if (!subtitle.isEmpty()) {
            texts.add(new Text(SLOT + 4, 10, subtitle, FAINT_COLOUR));
        }
        List<PlacedChip> placed = new ArrayList<>();
        int y = SLOT + 5;
        for (Chip chip : chips) {
            placed.add(new PlacedChip(0, y, width(chip, textWidth), chip));
            y += LINE;
        }
        int bottom = placed.isEmpty() ? SLOT : y - LINE + Icon.SIZE;
        List<Slot<T>> slots = List.of(new Slot<>(0, 0, stack, Role.INPUT));
        return new Page<>(WIDTH, bottom, slots, -1, 0, texts, placed);
    }

    private static int rows(int slots) {
        return (slots + SLOTS_PER_SIDE - 1) / SLOTS_PER_SIDE;
    }

    /** Places chips in rows from the left, starting a new row when one is full. Returns the bottom. */
    private static int flow(List<Chip> chips, int top, ToIntFunction<Line> textWidth, List<PlacedChip> out) {
        if (chips.isEmpty()) {
            return top - 4;
        }
        int x = 0;
        int y = top;
        for (Chip chip : chips) {
            int width = width(chip, textWidth);
            if (x > 0 && x + width > WIDTH) {
                x = 0;
                y += LINE;
            }
            out.add(new PlacedChip(x, y, width, chip));
            x += width + CHIP_GAP;
        }
        return y + Icon.SIZE;
    }

    /** A chip's width, text included. One too long for the page is as wide as the page: its text is cut. */
    private static int width(Chip chip, ToIntFunction<Line> textWidth) {
        int width = Icon.SIZE + (chip.text().isEmpty() ? 0 : ICON_GAP + textWidth.applyAsInt(chip.text()));
        return Math.min(width, WIDTH);
    }
}
