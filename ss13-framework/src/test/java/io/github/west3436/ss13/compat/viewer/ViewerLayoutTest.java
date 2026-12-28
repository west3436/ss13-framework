package io.github.west3436.ss13.compat.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;

/** Where a page's parts go: everything is on the page and nothing overlaps. */
class ViewerLayoutTest {
    /** Six pixels a character, about the game's font, with a translated line as long as its key's arguments. */
    private static final ToIntFunction<Line> WIDTH = line -> 6
            * switch (line) {
                case Line.Key keyed -> String.join(" ", keyed.args()).length() + 8;
                case Line.Text plain -> plain.text().length();
            };

    private static final List<Chip> CHIPS = List.of(
            new Chip(Icon.SPARK, Line.NONE, Line.of("hint.spark")),
            new Chip(Icon.THERMOMETER, Line.plain("≥27 °C"), Line.of("hint.temperature")),
            new Chip(Icon.SHARE, Line.plain("A ≥10%"), Line.of("hint.share")),
            new Chip(Icon.CLOCK, Line.of("rate", "39"), Line.of("hint.rate")),
            new Chip(Icon.HEAT_OUT, Line.of("heat", "802.3"), Line.of("hint.heat")));

    @Test
    void a_small_process_is_one_row_left_to_right() {
        ViewerLayout.Page<String> page = ViewerLayout.process(List.of("a", "b"), List.of(), List.of("c"), CHIPS, WIDTH);
        sound(page);
        assertEquals(
                List.of("a", "b", "c"),
                page.slots().stream().map(ViewerLayout.Slot::stack).toList());
        assertEquals(
                CHIPS, page.chips().stream().map(ViewerLayout.PlacedChip::chip).toList());
        for (ViewerLayout.Slot<String> slot : page.slots()) {
            assertEquals(0, slot.y(), slot.stack());
            if (slot.role() == ViewerLayout.Role.INPUT) {
                assertTrue(slot.x() + ViewerLayout.SLOT <= page.arrowX(), slot.stack());
            } else {
                assertTrue(slot.x() >= page.arrowX() + ViewerLayout.ARROW_WIDTH, slot.stack());
            }
        }
    }

    @Test
    void a_process_with_many_slots_and_catalysts_still_fits() {
        ViewerLayout.Page<String> page = ViewerLayout.process(
                List.of("a", "b", "c", "d", "e"),
                List.of("j", "k"),
                List.of("f", "g", "h", "i"),
                List.of(CHIPS.get(1), CHIPS.get(2), CHIPS.get(2), CHIPS.get(3), CHIPS.get(4)),
                WIDTH);
        sound(page);
        assertEquals(11, page.slots().size());
        List<ViewerLayout.Slot<String>> catalysts = page.slots().stream()
                .filter(slot -> slot.role() == ViewerLayout.Role.CATALYST)
                .toList();
        assertEquals(
                List.of("j", "k"),
                catalysts.stream().map(ViewerLayout.Slot::stack).toList());
        // Two rows of slots, then the catalysts under them, then the chips, which wrap.
        assertTrue(catalysts.get(0).y() >= 2 * ViewerLayout.SLOT);
        assertTrue(page.chips().get(0).y() >= catalysts.get(0).y() + ViewerLayout.SLOT);
        assertTrue(page.chips().getLast().y() > page.chips().get(0).y(), "the chips wrap");
    }

    @Test
    void a_process_that_takes_nothing_has_only_what_it_gives() {
        ViewerLayout.Page<String> page =
                ViewerLayout.process(List.<String>of(), List.of(), List.of("a"), List.of(), WIDTH);
        sound(page);
        assertEquals(1, page.slots().size());
        assertEquals(ViewerLayout.SLOT, page.height());
    }

    @Test
    void an_entry_has_its_name_beside_it_and_one_property_to_a_line() {
        Line title = Line.of("thing.name");
        ViewerLayout.Page<String> page = ViewerLayout.entry("a", title, Line.plain("A2"), CHIPS, WIDTH);
        sound(page);
        assertEquals(List.of(new ViewerLayout.Slot<>(0, 0, "a", ViewerLayout.Role.INPUT)), page.slots());
        assertEquals(-1, page.arrowX(), "an entry has no arrow");
        assertEquals(
                List.of(title, Line.plain("A2")),
                page.texts().stream().map(ViewerLayout.Text::line).toList());
        int y = ViewerLayout.SLOT + 5;
        for (ViewerLayout.PlacedChip chip : page.chips()) {
            assertEquals(0, chip.x());
            assertEquals(y, chip.y());
            y += 11;
        }

        ViewerLayout.Page<String> bare = ViewerLayout.entry("a", title, Line.NONE, List.of(), WIDTH);
        sound(bare);
        assertEquals(ViewerLayout.SLOT, bare.height());
        assertEquals(
                List.of(title),
                bare.texts().stream().map(ViewerLayout.Text::line).toList());
    }

    @Test
    void text_too_long_for_the_page_stays_on_it() {
        List<Chip> wordy = List.of(new Chip(Icon.GEAR, Line.plain("x".repeat(60)), Line.NONE));
        ViewerLayout.Page<String> process = ViewerLayout.process(List.<String>of(), List.of(), List.of(), wordy, WIDTH);
        sound(process);
        assertEquals(ViewerLayout.WIDTH, process.chips().get(0).width(), "the chip is cut to the page");
        sound(ViewerLayout.entry("a", Line.plain("A"), Line.NONE, wordy, WIDTH));
    }

    @Test
    void the_pointer_finds_the_chip_it_is_on() {
        ViewerLayout.Page<String> page = ViewerLayout.process(List.of("a"), List.of(), List.of("b"), CHIPS, WIDTH);
        for (ViewerLayout.PlacedChip chip : page.chips()) {
            Optional<Line> hint = Optional.of(chip.chip().hint());
            assertEquals(hint, page.hintAt(chip.x(), chip.y()));
            assertEquals(hint, page.hintAt(chip.x() + chip.width() - 1, chip.y() + Icon.SIZE - 1));
        }
        assertEquals(Optional.empty(), page.hintAt(0, 0), "a slot is not a chip");
        assertEquals(Optional.empty(), page.hintAt(-1, page.chips().get(0).y()));
    }

    /** Everything is on the page, and no slot or chip overlaps another. */
    private static void sound(ViewerLayout.Page<?> page) {
        assertEquals(ViewerLayout.WIDTH, page.width());
        List<int[]> boxes = new ArrayList<>();
        for (ViewerLayout.Slot<?> slot : page.slots()) {
            boxes.add(new int[] {slot.x(), slot.y(), ViewerLayout.SLOT, ViewerLayout.SLOT});
        }
        for (ViewerLayout.PlacedChip chip : page.chips()) {
            boxes.add(new int[] {chip.x(), chip.y(), chip.width(), Icon.SIZE});
        }
        if (page.arrowX() >= 0) {
            boxes.add(new int[] {page.arrowX(), page.arrowY(), ViewerLayout.ARROW_WIDTH, ViewerLayout.ARROW_HEIGHT});
        }
        for (int[] box : boxes) {
            assertTrue(box[0] >= 0 && box[1] >= 0, "off the top or left");
            assertTrue(box[0] + box[2] <= page.width(), "off the right");
            assertTrue(box[1] + box[3] <= page.height(), "off the bottom");
        }
        for (int i = 0; i < boxes.size(); i++) {
            for (int j = i + 1; j < boxes.size(); j++) {
                int[] a = boxes.get(i);
                int[] b = boxes.get(j);
                boolean apart =
                        a[0] + a[2] <= b[0] || b[0] + b[2] <= a[0] || a[1] + a[3] <= b[1] || b[1] + b[3] <= a[1];
                assertTrue(apart, "two parts overlap");
            }
        }
    }
}
