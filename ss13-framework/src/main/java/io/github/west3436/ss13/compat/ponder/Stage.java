package io.github.west3436.ss13.compat.ponder;

import io.github.west3436.ss13.api.FrameworkApi;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.minecraft.resources.ResourceLocation;

/**
 * The floors scenes stand on, and how a scene opens. A floor is a layer of Ponder's usual white
 * concrete and snow at the bottom of a cube of air as tall as it's wide, since Ponder ignores blocks
 * set outside those bounds. A scene builds everything else with {@link Build}. Ponder sizes the view to
 * the floor, so pick the smallest one the scene fits on.
 *
 * <p>The floors are the framework's own files, {@code assets/ss13_framework/ponder/stage_<n>.nbt}. Give
 * one to {@code addStoryBoard} as it is. The scene still belongs to the mod whose plugin registers it,
 * so its text keys start with that mod's id.
 */
public final class Stage {
    /** A 3 × 3 floor, for one block and what joins it. */
    public static final ResourceLocation SMALL = floor(3);

    /** A 5 × 5 floor. */
    public static final ResourceLocation MEDIUM = floor(5);

    /** A 7 × 7 floor. */
    public static final ResourceLocation LARGE = floor(7);

    /** A 9 × 9 floor, for a room. */
    public static final ResourceLocation HUGE = floor(9);

    private Stage() {}

    /**
     * Opens a scene: names it, then raises its floor. Its title is {@code <mod id>.ponder.<id>.header}
     * in the mod's {@code en_us.json}; the code gives none, so text stays out of it.
     *
     * @param scene the scene
     * @param id the scene's id, unique among the mod's scenes
     */
    public static void open(SceneBuilder scene, String id) {
        scene.title(id, "");
        scene.showBasePlate();
        scene.idle(10);
    }

    private static ResourceLocation floor(int size) {
        return ResourceLocation.fromNamespaceAndPath(FrameworkApi.MOD_ID, "stage_" + size);
    }
}
