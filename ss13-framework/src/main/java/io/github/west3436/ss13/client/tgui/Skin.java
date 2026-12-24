package io.github.west3436.ss13.client.tgui;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.west3436.ss13.window.WindowSkin;
import io.github.west3436.ss13.window.WindowSkin.Part;
import io.github.west3436.ss13.window.WindowSkin.Text;
import io.github.west3436.ss13.window.WindowSkins;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * A window's {@link WindowSkin} as {@link Ui} draws with it. Every part answers for itself: one the
 * skin has no texture for, or whose image no resource pack has, is left to TGUI.
 *
 * @param skin what a datapack says; null if none skins the window
 */
record Skin(@Nullable WindowSkin skin) {
    /** The TGUI look. */
    static final Skin NONE = new Skin(null);

    private static final int RGB = 0xFFFFFF;

    /** How much of a greyed out button's texture shows: as much as of TGUI's own. */
    private static final float DISABLED = 0.5f;

    /** The skin of a window, looked up each frame so a {@code /reload} shows at once. */
    static Skin of(@Nullable ResourceLocation window) {
        WindowSkin skin = window == null ? null : WindowSkins.of(window);
        return skin == null ? NONE : new Skin(skin);
    }

    /**
     * Draws a part with the skin's texture.
     *
     * @return whether it did; if not, TGUI draws the part
     */
    boolean draw(GuiGraphics g, Part part, int x, int y, int w, int h) {
        return draw(g, part, x, y, w, h, 1);
    }

    private boolean draw(GuiGraphics g, Part part, int x, int y, int w, int h, float alpha) {
        ResourceLocation texture = skin == null ? null : skin.textures().get(part);
        if (texture == null || missing(texture)) {
            return false;
        }
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, alpha);
        g.blitSprite(texture, x, y, w, h);
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        return true;
    }

    private static boolean missing(ResourceLocation texture) {
        return Minecraft.getInstance()
                .getGuiSprites()
                .getSprite(texture)
                .contents()
                .name()
                .equals(MissingTextureAtlasSprite.getLocation());
    }

    /** Draws a button's ground, as {@link #draw} does. A greyed out one shows at half strength. */
    boolean drawButton(GuiGraphics g, Ui.Tone tone, boolean over, boolean enabled, int x, int y, int w, int h) {
        float alpha = enabled ? 1 : DISABLED;
        return draw(g, button(tone, over), x, y, w, h, alpha)
                || tone == Ui.Tone.DEFAULT && over && draw(g, Part.BUTTON, x, y, w, h, alpha);
    }

    /** Which part a button is. */
    static Part button(Ui.Tone tone, boolean over) {
        return switch (tone) {
            case DEFAULT -> over ? Part.BUTTON_HOVERED : Part.BUTTON;
            case SELECTED -> Part.BUTTON_SELECTED;
            case CAUTION -> Part.BUTTON_CAUTION;
            case DANGER -> Part.BUTTON_DANGER;
        };
    }

    /**
     * The colour of something written on the window: the skin's for its kind, as opaque as TGUI has it,
     * so dimmed text stays dimmed. A colour that is none of TGUI's text colours is kept.
     *
     * @param colour TGUI's colour, ARGB
     * @param plain what it is if it's in TGUI's white
     */
    int text(int colour, Text plain) {
        Text kind = switch (colour | ~RGB) {
            case Ui.WHITE, Ui.TAB_ON_TEXT -> plain;
            case Ui.LABEL -> Text.LABEL;
            case Ui.GOOD -> Text.GOOD;
            case Ui.AVERAGE -> Text.AVERAGE;
            case Ui.BAD -> Text.BAD;
            default -> null;
        };
        Integer own = skin == null || kind == null ? null : skin.textColors().get(kind);
        return own == null ? colour : colour & ~RGB | own & RGB;
    }
}
