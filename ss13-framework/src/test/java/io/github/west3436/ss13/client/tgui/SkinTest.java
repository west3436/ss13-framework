package io.github.west3436.ss13.client.tgui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.west3436.ss13.client.tgui.Ui.Tone;
import io.github.west3436.ss13.window.WindowSkin;
import io.github.west3436.ss13.window.WindowSkin.Part;
import io.github.west3436.ss13.window.WindowSkin.Text;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Which of a skin's colours a piece of text takes, and which of its textures a button does. */
class SkinTest {
    private static final Skin SKIN = new Skin(new WindowSkin(
            Map.of(),
            Map.of(
                    Text.TITLE,
                    0xFF111111,
                    Text.LABEL,
                    0xFF222222,
                    Text.TEXT,
                    0xFF333333,
                    Text.BUTTON,
                    0xFF444444,
                    Text.GOOD,
                    0xFF555555,
                    Text.AVERAGE,
                    0xFF666666,
                    Text.BAD,
                    0xFF777777)));

    @Test
    void plain_text_takes_the_skins_colour_and_keeps_its_opacity() {
        assertEquals(0xFF333333, SKIN.text(Ui.WHITE, Text.TEXT));
        assertEquals(0x80333333, SKIN.text(Ui.DIM, Text.TEXT));
        assertEquals(0xFF333333, SKIN.text(Ui.TAB_ON_TEXT, Text.TEXT));
        assertEquals(0xFF222222, SKIN.text(Ui.LABEL, Text.TEXT));
        assertEquals(0xBF111111, SKIN.text(0xBFFFFFFF, Text.TITLE));
        assertEquals(0xFF444444, SKIN.text(Ui.WHITE, Text.BUTTON));
        assertEquals(0x80444444, SKIN.text(Ui.DIM, Text.BUTTON));
    }

    @Test
    void a_state_has_a_colour_of_its_own() {
        assertEquals(0xFF555555, SKIN.text(Ui.GOOD, Text.TEXT));
        assertEquals(0xFF666666, SKIN.text(Ui.AVERAGE, Text.TEXT));
        assertEquals(0xFF777777, SKIN.text(Ui.BAD, Text.TEXT));
    }

    @Test
    void any_other_colour_is_kept() {
        for (int colour : new int[] {Ui.BLUE, Ui.ORANGE, Ui.TEAL, Ui.BLACK, 0x80123456}) {
            assertEquals(colour, SKIN.text(colour, Text.TEXT));
        }
    }

    @Test
    void text_keeps_tguis_colour_without_a_skin_or_in_one_that_gives_none() {
        assertEquals(Ui.WHITE, Skin.NONE.text(Ui.WHITE, Text.TEXT));
        assertEquals(Ui.LABEL, new Skin(new WindowSkin(Map.of(), Map.of())).text(Ui.LABEL, Text.TEXT));
        assertEquals(Ui.BAD, new Skin(new WindowSkin(Map.of(), Map.of())).text(Ui.BAD, Text.TEXT));
    }

    @Test
    void a_button_has_its_tones_texture_and_a_plain_one_another_under_the_mouse() {
        assertEquals(Part.BUTTON, Skin.button(Tone.DEFAULT, false));
        assertEquals(Part.BUTTON_HOVERED, Skin.button(Tone.DEFAULT, true));
        assertEquals(Part.BUTTON_SELECTED, Skin.button(Tone.SELECTED, true));
        assertEquals(Part.BUTTON_CAUTION, Skin.button(Tone.CAUTION, false));
        assertEquals(Part.BUTTON_DANGER, Skin.button(Tone.DANGER, false));
    }
}
