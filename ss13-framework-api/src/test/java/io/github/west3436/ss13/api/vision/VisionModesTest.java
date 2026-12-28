package io.github.west3436.ss13.api.vision;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.Test;

/**
 * The modes and their tags, without the game. The registry is global, so what this registers has ids
 * no other test uses. What a player sees and a block shows needs items, blocks and tags, so the mod's
 * GameTests check that.
 */
class VisionModesTest {
    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("ss13_framework_test", path);
    }

    private static VisionMode mode(String path) {
        return new VisionMode(id(path), VisionStyle.MODEL, 0xFFFFFF, 8);
    }

    /** Other mods' data names the tags, so they must never change. */
    @Test
    void the_tags_are_named_after_the_mode() {
        assertEquals(
                "ss13_framework:grants_vision/mesons",
                tag(VisionModes.MESONS.grantedBy().location()));
        assertEquals(
                "ss13_framework:shown_in_vision/mesons",
                tag(VisionModes.MESONS.shownBlocks().location()));
        assertEquals(
                "ss13_framework:grants_vision/t_ray",
                tag(VisionModes.T_RAY.grantedBy().location()));
        assertEquals(
                "ss13_framework:shown_in_vision/t_ray",
                tag(VisionModes.T_RAY.shownBlocks().location()));
        assertEquals(
                "ss13_framework_test:grants_vision/x", tag(mode("x").grantedBy().location()));
        assertEquals(
                "ss13_framework_test:shown_in_vision/x",
                tag(mode("x").shownBlocks().location()));
    }

    private static String tag(ResourceLocation id) {
        return id.toString();
    }

    @Test
    void a_mode_checks_its_colour_and_range() {
        assertDoesNotThrow(() -> new VisionMode(id("a"), VisionStyle.OUTLINE, 0, 1));
        assertDoesNotThrow(() -> new VisionMode(id("a"), VisionStyle.OUTLINE, 0xFFFFFF, VisionMode.MAX_RANGE));
        assertThrows(IllegalArgumentException.class, () -> new VisionMode(id("a"), VisionStyle.OUTLINE, 0xFF00FF00, 8));
        assertThrows(IllegalArgumentException.class, () -> new VisionMode(id("a"), VisionStyle.OUTLINE, 0, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new VisionMode(id("a"), VisionStyle.OUTLINE, 0, VisionMode.MAX_RANGE + 1));
        assertThrows(NullPointerException.class, () -> new VisionMode(null, VisionStyle.OUTLINE, 0, 8));
        assertThrows(NullPointerException.class, () -> new VisionMode(id("a"), null, 0, 8));
    }

    @Test
    void the_frameworks_modes_are_registered_and_a_mod_adds_its_own_once() {
        assertTrue(VisionModes.isRegistered(VisionModes.MESONS.id()));
        assertTrue(VisionModes.isRegistered(VisionModes.T_RAY.id()));
        assertFalse(VisionModes.isRegistered(id("never")));

        VisionMode late = mode("z_late");
        VisionMode early = mode("a_early");
        VisionModes.register(late);
        VisionModes.register(early);
        List<VisionMode> all = VisionModes.registered();
        assertTrue(VisionModes.isRegistered(late.id()));
        assertTrue(all.containsAll(List.of(VisionModes.MESONS, VisionModes.T_RAY, late, early)));
        assertEquals(
                all.stream().map(VisionMode::id).sorted().toList(),
                all.stream().map(VisionMode::id).toList(),
                "in order of their ids, whoever registered first");
        assertThrows(IllegalArgumentException.class, () -> VisionModes.register(mode("z_late")));
        assertThrows(UnsupportedOperationException.class, () -> all.add(mode("b")));
    }

    @Test
    void a_condition_is_registered_once() {
        VisionModes.grantWhen(id("condition"), VisionModes.T_RAY, player -> false);
        assertThrows(
                IllegalArgumentException.class,
                () -> VisionModes.grantWhen(id("condition"), VisionModes.MESONS, player -> true));
    }

    @Test
    void what_is_worn_counts_worn_and_what_is_held_counts_held() {
        assertTrue(VisionModes.inUse(EquipmentSlot.HEAD, EquipmentSlot.HEAD));
        assertFalse(VisionModes.inUse(EquipmentSlot.HEAD, EquipmentSlot.MAINHAND), "goggles in the hand");
        assertFalse(VisionModes.inUse(EquipmentSlot.HEAD, EquipmentSlot.CHEST));
        assertTrue(VisionModes.inUse(EquipmentSlot.MAINHAND, EquipmentSlot.MAINHAND));
        assertTrue(VisionModes.inUse(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND), "a scanner in the off hand");
        assertTrue(VisionModes.inUse(EquipmentSlot.OFFHAND, EquipmentSlot.MAINHAND), "a shield in the main hand");
        assertFalse(VisionModes.inUse(EquipmentSlot.MAINHAND, EquipmentSlot.HEAD), "a scanner on the head");
    }
}
