package io.github.west3436.ss13.window;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.west3436.ss13.data.DatapackErrors;
import java.util.Map;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/**
 * The look a datapack gives a window, in place of TGUI's. Each file skins the window its path names:
 *
 * <pre>data/&lt;namespace&gt;/ss13_framework/window/&lt;path&gt;.json   →   the window &lt;namespace&gt;:&lt;path&gt;</pre>
 *
 * <p>A device's window has its menu's id, so {@code data/zas_atmos/ss13_framework/window/canister.json}
 * skins ZAS³'s canister. A window with no menu has the id its mod gives it. {@code default.json} skins
 * every window of its namespace that has no file of its own.
 *
 * <pre>{
 *   "textures": { "window": "mypack:device/window", "button": "mypack:device/button" },
 *   "text_colors": { "title": "#404040", "text": "#202020" }
 * }</pre>
 *
 * <p>A texture is a GUI sprite, as the game's own buttons are: {@code mypack:device/window} is the
 * resource pack's {@code assets/mypack/textures/gui/sprites/device/window.png}. An {@code .mcmeta}
 * beside it says how it fills its part: stretched, tiled or in nine slices. Whatever a skin leaves
 * out, or a player's resource packs don't have, is drawn as TGUI draws it.
 *
 * @param textures the texture of each part
 * @param textColors the colour of each kind of text, ARGB and opaque
 */
public record WindowSkin(Map<Part, ResourceLocation> textures, Map<Text, Integer> textColors) {
    /** The datapack folder, under {@code data/<namespace>/}. */
    public static final String DIRECTORY = "ss13_framework/window";

    /** What a file defines, in log messages. */
    public static final String KIND = "window skin";

    /** A part of a window that can have a texture. */
    public enum Part implements StringRepresentable {
        /** The whole window, its title bar included: the top 16 pixels. */
        WINDOW("window"),
        /** The ground of a group of controls. */
        SECTION("section"),
        /** An item slot's frame, 18 x 18. */
        SLOT("slot"),
        /** The frame of a slot whose item can't be moved, 18 x 18. */
        LOCKED_SLOT("locked_slot"),
        BUTTON("button"),
        /** A plain button under the mouse. Without a texture it keeps {@link #BUTTON}'s. */
        BUTTON_HOVERED("button_hovered"),
        /** The button of what is on, or of the current choice. */
        BUTTON_SELECTED("button_selected"),
        BUTTON_CAUTION("button_caution"),
        BUTTON_DANGER("button_danger");

        static final Codec<Part> CODEC = StringRepresentable.fromEnum(Part::values);

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** A kind of text that can have a colour. Any other, such as a gas's own, keeps what the window gives it. */
    public enum Text implements StringRepresentable {
        /** The window's title, and the marks of the buttons beside it. */
        TITLE("title"),
        /** The names of rows. */
        LABEL("label"),
        /** Values, and any other plain text on the window. */
        TEXT("text"),
        /** What a button with a texture says. */
        BUTTON("button"),
        /** A state that is fine. TGUI's green is too light to read on a light window, as are the next two. */
        GOOD("good"),
        /** A state to look at, in TGUI's orange. */
        AVERAGE("average"),
        /** A state that is wrong, in TGUI's red. */
        BAD("bad");

        static final Codec<Text> CODEC = StringRepresentable.fromEnum(Text::values);

        private final String name;

        Text(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    private static final Codec<Integer> COLOUR =
            TextColor.CODEC.xmap(colour -> 0xFF000000 | colour.getValue(), argb -> TextColor.fromRgb(argb & 0xFFFFFF));

    /** A file's content. */
    public static final Codec<WindowSkin> CODEC = RecordCodecBuilder.create(i -> i.group(
                    DatapackErrors.field(Codec.unboundedMap(Part.CODEC, ResourceLocation.CODEC), "textures")
                            .forGetter(WindowSkin::textures),
                    DatapackErrors.optionalField(Codec.unboundedMap(Text.CODEC, COLOUR), "text_colors", Map.of())
                            .forGetter(WindowSkin::textColors))
            .apply(i, WindowSkin::new));

    public WindowSkin {
        textures = Map.copyOf(textures);
        textColors = Map.copyOf(textColors);
    }
}
