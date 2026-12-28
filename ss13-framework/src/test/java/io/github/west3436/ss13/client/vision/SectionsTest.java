package io.github.west3436.ss13.client.vision;

import static io.github.west3436.ss13.client.vision.SectionView.cell;
import static io.github.west3436.ss13.client.vision.SectionView.neighbour;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Which chunk sections a mode reads, and which it meshes again after a change, without the game. */
class SectionsTest {
    private static final int SELF = neighbour(0, 0, 0);

    @Test
    void a_cell_keeps_its_place() {
        short cell = cell(15, 9, 3);
        assertEquals(15, SectionView.x(cell));
        assertEquals(9, SectionView.y(cell));
        assertEquals(3, SectionView.z(cell));
        assertTrue(cell(15, 15, 15) > 0, "cells sort by their place");
    }

    @Test
    void nothing_changed_touches_nothing() {
        short[] cells = {cell(0, 0, 0), cell(3, 4, 5)};
        assertEquals(0, SectionView.changed(cells, new Object[] {"a", "b"}, cells.clone(), new Object[] {"a", "b"}));
    }

    @Test
    void a_change_inside_touches_the_section_alone() {
        short[] cells = {cell(5, 5, 5)};
        short[] none = {};
        assertEquals(SELF, SectionView.changed(none, none(0), cells, new Object[] {"a"}), "added");
        assertEquals(SELF, SectionView.changed(cells, new Object[] {"a"}, none, none(0)), "removed");
        assertEquals(SELF, SectionView.changed(cells, new Object[] {"a"}, cells, new Object[] {"b"}), "changed");
    }

    @Test
    void a_change_on_the_border_touches_the_neighbours_there() {
        short[] face = {cell(5, 0, 5)};
        assertEquals(SELF | neighbour(0, -1, 0), SectionView.changed(new short[0], none(0), face, new Object[] {"a"}));
        short[] corner = {cell(15, 15, 0)};
        int touched = SectionView.changed(new short[0], none(0), corner, new Object[] {"a"});
        assertEquals(8, Integer.bitCount(touched), "itself, three faces, three edges and a corner");
        assertTrue((touched & neighbour(1, 1, -1)) != 0, "the corner");
    }

    @Test
    void only_what_differs_counts() {
        short[] before = {cell(0, 5, 5), cell(7, 7, 7), cell(15, 8, 8)};
        short[] after = {cell(0, 5, 5), cell(15, 8, 8)};
        assertEquals(SELF, SectionView.changed(before, new Object[] {"a", "b", "c"}, after, new Object[] {"a", "c"}));
    }

    private static Object[] none(int length) {
        return new Object[length];
    }

    @Test
    void sections_in_range_come_nearest_first() {
        Vec3 eyes = new Vec3(8, 72, 8);
        long[] sections = ModeView.inRange(eyes, 16, -4, 20);
        assertEquals(SectionPos.asLong(0, 4, 0), sections[0], "the one the player is in");
        double[] distances = Arrays.stream(sections)
                .mapToDouble(s -> ModeView.distanceSquared(eyes, s))
                .toArray();
        double[] sorted = distances.clone();
        Arrays.sort(sorted);
        assertEquals(Arrays.toString(sorted), Arrays.toString(distances));
        assertEquals(27, sections.length, "every one it touches, and none twice, corners included");
        assertEquals(sections.length, Arrays.stream(sections).distinct().count());
    }

    @Test
    void sections_stay_within_the_range_and_the_level() {
        Vec3 bottom = new Vec3(8, -60, 8);
        for (long section : ModeView.inRange(bottom, 40, -4, 20)) {
            assertTrue(SectionPos.y(section) >= -4, "below the level");
            assertTrue(ModeView.distanceSquared(bottom, section) <= 40 * 40, "out of range");
        }
        assertEquals(0, ModeView.inRange(new Vec3(0, 400, 0), 16, -4, 20).length, "far above the level");
    }
}
