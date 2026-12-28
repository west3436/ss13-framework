package io.github.west3436.ss13.compat.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The framework's icons are where {@link Icon} says, each in a cell of its own. */
class IconTest {
    @Test
    void every_icon_is_drawn_on_the_sheet_and_nothing_else_is() throws IOException {
        List<Icon> icons = Arrays.stream(Icon.class.getFields())
                .filter(field -> field.getType() == Icon.class && Modifier.isStatic(field.getModifiers()))
                .map(field -> {
                    try {
                        return (Icon) field.get(null);
                    } catch (IllegalAccessException e) {
                        throw new AssertionError(field.getName(), e);
                    }
                })
                .toList();
        assertTrue(icons.size() > 1, "found " + icons);
        Icon first = icons.get(0);
        String file =
                "assets/" + first.sheet().getNamespace() + "/" + first.sheet().getPath();
        BufferedImage sheet;
        try (InputStream in = IconTest.class.getClassLoader().getResourceAsStream(file)) {
            assertNotNull(in, "there is no " + file);
            sheet = ImageIO.read(in);
        }
        Set<List<Integer>> places = new HashSet<>();
        int inIcons = 0;
        for (Icon icon : icons) {
            assertEquals(first.sheet(), icon.sheet());
            assertEquals(List.of(sheet.getWidth(), sheet.getHeight()), List.of(icon.sheetWidth(), icon.sheetHeight()));
            assertTrue(places.add(List.of(icon.u(), icon.v())), "two icons are at " + icon.u() + ", " + icon.v());
            int drawn = drawn(sheet, icon.u(), icon.v(), Icon.SIZE, Icon.SIZE);
            assertTrue(drawn > 0, "nothing is drawn at " + icon.u() + ", " + icon.v());
            inIcons += drawn;
        }
        assertEquals(drawn(sheet, 0, 0, sheet.getWidth(), sheet.getHeight()), inIcons, "pixels, in icons and in all");
    }

    private static int drawn(BufferedImage image, int left, int top, int width, int height) {
        int count = 0;
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + width; x++) {
                if (image.getRGB(x, y) >>> 24 != 0) {
                    count++;
                }
            }
        }
        return count;
    }
}
