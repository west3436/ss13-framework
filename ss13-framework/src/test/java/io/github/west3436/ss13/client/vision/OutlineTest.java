package io.github.west3436.ss13.client.vision;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Which edges a body of blocks is outlined by, without the game. */
class OutlineTest {
    private final Map<String, Object> blocks = new HashMap<>();

    private Object at(int x, int y, int z) {
        return blocks.get(x + "," + y + "," + z);
    }

    private void fill(Object kind, int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    blocks.put(x + "," + y + "," + z, kind);
                }
            }
        }
    }

    /** The outline of the blocks in the section from 0 to 15, as "axis u v from-to". */
    private Set<String> lines() {
        Outline outline = new Outline();
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    if (at(x, y, z) != null) {
                        outline.add(this::at, x, y, z);
                    }
                }
            }
        }
        Set<String> lines = new TreeSet<>();
        outline.drain(
                (axis, u, v, from, to) -> lines.add("xyz".charAt(axis) + " " + u + " " + v + " " + from + "-" + to));
        return lines;
    }

    @Test
    void a_block_has_its_twelve_edges() {
        fill("wall", 5, 6, 7, 5, 6, 7);
        assertEquals(
                Set.of(
                        "x 6 7 5-6",
                        "x 7 7 5-6",
                        "x 6 8 5-6",
                        "x 7 8 5-6",
                        "y 5 7 6-7",
                        "y 6 7 6-7",
                        "y 5 8 6-7",
                        "y 6 8 6-7",
                        "z 5 6 7-8",
                        "z 6 6 7-8",
                        "z 5 7 7-8",
                        "z 6 7 7-8"),
                lines());
    }

    @Test
    void a_flat_wall_is_outlined_as_one() {
        fill("wall", 0, 0, 4, 15, 2, 4);
        assertEquals(
                Set.of(
                        "x 0 4 0-16",
                        "x 3 4 0-16",
                        "x 0 5 0-16",
                        "x 3 5 0-16",
                        "y 0 4 0-3",
                        "y 16 4 0-3",
                        "y 0 5 0-3",
                        "y 16 5 0-3",
                        "z 0 0 4-5",
                        "z 16 0 4-5",
                        "z 0 3 4-5",
                        "z 16 3 4-5"),
                lines());
    }

    @Test
    void an_inner_corner_has_an_edge() {
        fill("wall", 2, 0, 2, 6, 0, 2);
        fill("wall", 2, 0, 2, 2, 0, 6);
        Set<String> lines = lines();
        assertEquals(true, lines.contains("y 3 3 0-1"), "where the two walls meet inside: " + lines);
        assertEquals(true, lines.contains("y 2 2 0-1"), "where they meet outside: " + lines);
        assertEquals(6, lines.stream().filter(l -> l.startsWith("y")).count(), "the L's six corners: " + lines);
    }

    @Test
    void another_kind_in_a_wall_shows() {
        fill("wall", 0, 0, 4, 4, 0, 4);
        fill("window", 2, 0, 4, 2, 0, 4);
        Set<String> lines = lines();
        assertEquals(true, lines.contains("y 2 4 0-1") && lines.contains("y 3 4 0-1"), "the window's sides: " + lines);
        assertEquals(true, lines.contains("x 0 4 0-5"), "the wall's foot runs on under it: " + lines);
    }

    @Test
    void nothing_is_outlined_inside_a_solid() {
        fill("wall", -1, -1, -1, 16, 16, 16);
        assertEquals(Set.of(), lines());
    }

    /** The edge between two sections is drawn by one of them, and a wall that goes on has none there. */
    @Test
    void sections_share_no_edge() {
        fill("wall", -1, 5, 5, 0, 5, 5);
        Set<String> lines = lines();
        assertEquals(0, lines.stream().filter(l -> l.startsWith("y 0")).count(), "it goes on to the west: " + lines);
        assertEquals(4, lines.stream().filter(l -> l.startsWith("x")).count(), lines.toString());

        blocks.clear();
        fill("wall", 0, 5, 5, 0, 5, 5);
        fill("wall", -1, 5, 6, -1, 5, 6);
        // They touch only along the edge x 0, z 6, which belongs to the block with the lower z.
        assertEquals(true, lines().contains("y 0 6 5-6"), lines().toString());
        blocks.clear();
        fill("wall", 0, 5, 6, 0, 5, 6);
        fill("wall", -1, 5, 5, -1, 5, 5);
        assertEquals(false, lines().contains("y 0 6 5-6"), "the section to the west draws it: " + lines());
    }
}
