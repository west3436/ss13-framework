package io.github.west3436.ss13.compat.viewer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

/**
 * Draws a page's text and chips, so every viewer draws them alike. Client only: a plugin calls this
 * from the methods its viewer calls to draw, never while it registers.
 */
public final class ViewerDraw {
    private ViewerDraw() {}

    /**
     * A line as a component.
     *
     * @param line the line
     * @return its text
     */
    public static Component text(Line line) {
        return switch (line) {
            case Line.Text plain -> Component.literal(plain.text());
            case Line.Key keyed -> {
                Object[] args = keyed.args().toArray();
                yield keyed.fallback().isEmpty()
                        ? Component.translatable(keyed.key(), args)
                        : Component.translatableWithFallback(keyed.key(), keyed.fallback(), args);
            }
        };
    }

    /**
     * A line's width in the game's font, which is how {@link ViewerLayout} measures a page in a game.
     *
     * @param line the line
     * @return its width in pixels
     */
    public static int width(Line line) {
        return font().width(text(line));
    }

    /**
     * Draws a page's text and chips. The viewer draws the slots and the arrow itself.
     *
     * @param graphics where to, with the page's top left corner at 0, 0
     * @param page the page
     */
    public static void page(GuiGraphics graphics, ViewerLayout.Page<?> page) {
        for (ViewerLayout.Text text : page.texts()) {
            line(graphics, text(text.line()), text.x(), text.y(), page.width() - text.x(), text.colour());
        }
        for (ViewerLayout.PlacedChip placed : page.chips()) {
            Icon icon = placed.chip().icon();
            graphics.blit(
                    icon.sheet(),
                    placed.x(),
                    placed.y(),
                    icon.u(),
                    icon.v(),
                    Icon.SIZE,
                    Icon.SIZE,
                    icon.sheetWidth(),
                    icon.sheetHeight());
            if (!placed.chip().text().isEmpty()) {
                int x = placed.x() + Icon.SIZE + ViewerLayout.ICON_GAP;
                line(
                        graphics,
                        text(placed.chip().text()),
                        x,
                        placed.y() + 1,
                        page.width() - x,
                        ViewerLayout.TEXT_COLOUR);
            }
        }
    }

    /**
     * Draws an amount over the bottom right corner of what is in a slot, as an item's count is, unless
     * it is 1. The amount may have decimals ({@link ViewerNumbers#amount}).
     *
     * @param graphics where to
     * @param amount the amount
     * @param x the left edge of the 16 by 16 square what is in the slot is drawn in
     * @param y its top edge
     */
    public static void amount(GuiGraphics graphics, double amount, int x, int y) {
        if (amount == 1) {
            return;
        }
        Font font = font();
        String text = ViewerNumbers.amount(amount);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.drawString(font, text, x + 17 - font.width(text), y + 9, 0xFFFFFF, true);
        graphics.pose().popPose();
    }

    /** Draws a line, cut short with an ellipsis if it is wider than the room it has. */
    private static void line(GuiGraphics graphics, Component text, int x, int y, int room, int colour) {
        Font font = font();
        if (font.width(text) <= room) {
            graphics.drawString(font, text, x, y, colour, false);
            return;
        }
        FormattedText cut = font.substrByWidth(text, room - font.width(CommonComponents.ELLIPSIS));
        graphics.drawString(
                font,
                Language.getInstance().getVisualOrder(FormattedText.composite(cut, CommonComponents.ELLIPSIS)),
                x,
                y,
                colour,
                false);
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }
}
