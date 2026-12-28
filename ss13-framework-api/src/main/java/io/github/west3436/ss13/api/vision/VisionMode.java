package io.github.west3436.ss13.api.vision;

import java.util.Objects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * A vision mode, such as {@link VisionModes#MESONS} or {@link VisionModes#T_RAY}. A mod with a view
 * of its own makes one and registers it with {@link VisionModes#register}.
 */
public final class VisionMode {
    /** The furthest a mode may reach, in blocks. */
    public static final int MAX_RANGE = 64;

    private final ResourceLocation id;
    private final VisionStyle style;
    private final int color;
    private final int range;
    private final TagKey<Item> grantedBy;
    private final TagKey<Block> shownBlocks;

    /**
     * Creates a mode, which does nothing until it is {@linkplain VisionModes#register registered}.
     *
     * @param id the mode's id, in its mod's namespace, which names its two tags
     * @param style how it draws what it shows
     * @param color a colour as 0xRRGGBB: that of an {@link VisionStyle#OUTLINE}'s lines, or one that a
     *     {@link VisionStyle#MODEL}'s own colours are multiplied by, 0xFFFFFF for no change
     * @param range how far from the player's eyes it reaches, in blocks, from 1 to {@link #MAX_RANGE}.
     *     What it shows fades out towards its range
     * @throws IllegalArgumentException if the colour has more than its 24 bits, or the range isn't
     *     from 1 to {@link #MAX_RANGE}
     */
    public VisionMode(ResourceLocation id, VisionStyle style, int color, int range) {
        this.id = Objects.requireNonNull(id, "id");
        this.style = Objects.requireNonNull(style, "style");
        if ((color & 0xFF000000) != 0) {
            throw new IllegalArgumentException(
                    "vision mode " + id + " needs a colour as 0xRRGGBB, not 0x" + Integer.toHexString(color));
        }
        if (range < 1 || range > MAX_RANGE) {
            throw new IllegalArgumentException(
                    "vision mode " + id + " needs a range from 1 to " + MAX_RANGE + ", not " + range);
        }
        this.color = color;
        this.range = range;
        // Made once, as they are asked for block by block.
        grantedBy = TagKey.create(Registries.ITEM, id.withPrefix("grants_vision/"));
        shownBlocks = TagKey.create(Registries.BLOCK, id.withPrefix("shown_in_vision/"));
    }

    /**
     * The mode's id.
     *
     * @return the id
     */
    public ResourceLocation id() {
        return id;
    }

    /**
     * How the mode draws what it shows.
     *
     * @return the style
     */
    public VisionStyle style() {
        return style;
    }

    /**
     * The mode's colour: that of an {@link VisionStyle#OUTLINE}'s lines, or one that a {@link
     * VisionStyle#MODEL}'s own colours are multiplied by.
     *
     * @return the colour, as 0xRRGGBB
     */
    public int color() {
        return color;
    }

    /**
     * How far from the player's eyes the mode reaches.
     *
     * @return the range, in blocks
     */
    public int range() {
        return range;
    }

    /**
     * The items that give a player this mode: {@code <namespace>:grants_vision/<path>}, so {@code
     * ss13_framework:grants_vision/t_ray} for the T-ray. {@link VisionModes#sees} says when an item
     * in it counts.
     *
     * @return the tag
     */
    public TagKey<Item> grantedBy() {
        return grantedBy;
    }

    /**
     * The blocks this mode shows as they are: {@code <namespace>:shown_in_vision/<path>}, so {@code
     * ss13_framework:shown_in_vision/mesons} for the mesons. A block drawn as something else is
     * registered with {@link VisionModes#show} instead.
     *
     * @return the tag
     */
    public TagKey<Block> shownBlocks() {
        return shownBlocks;
    }

    @Override
    public String toString() {
        return "VisionMode[" + id + "]";
    }
}
