package io.github.west3436.ss13.compat.ponder;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.west3436.ss13.testkit.PlayerTextScan;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * The test kit's scan finds what a mod's scenes say through {@link Say} and {@link Stage}, without
 * reading the framework's own classes, so a mod's unit test can hold its language file against them.
 */
class SceneTextTest {
    /** A scene for the scan to read. It's never run. */
    private static final class Scene {
        static void program(SceneBuilder scene, boolean on) {
            Stage.open(scene, "machine");
            Say.line(scene, 20, "a_line");
            Say.at(scene, Vec3.ZERO, "pointed_at", "Written in the code");
            Say.over(scene, 40, Vec3.ZERO, on ? "while_on" : "while_off");
            Say.plain(scene, "in_the_open", 12);
        }
    }

    @Test
    void the_scan_finds_the_lines_a_scene_says_and_text_that_should_be_one() throws IOException {
        PlayerTextScan scan;
        try (InputStream in = Scene.class.getResourceAsStream("SceneTextTest$Scene.class")) {
            scan = new PlayerTextScan(List.of(in.readAllBytes()), Set.of(), "some_mod");
        }
        assertEquals(
                new TreeSet<>(Set.of(
                        "some_mod.ponder.machine.header",
                        "some_mod.ponder.shared.a_line",
                        "some_mod.ponder.shared.pointed_at",
                        "some_mod.ponder.shared.while_on",
                        "some_mod.ponder.shared.while_off",
                        "some_mod.ponder.shared.in_the_open")),
                text(scan.keys()));
        assertEquals(Set.of("Written in the code"), text(scan.withLetters()));
    }

    private static Set<String> text(Set<PlayerTextScan.Found> found) {
        return found.stream().map(PlayerTextScan.Found::text).collect(Collectors.toCollection(TreeSet::new));
    }
}
