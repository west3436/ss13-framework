package io.github.west3436.ss13.gametest;

import io.github.west3436.ss13.api.FrameworkApi;
import io.github.west3436.ss13.data.DatapackErrors;
import io.github.west3436.ss13.window.WindowSkin;
import io.github.west3436.ss13.window.WindowSkin.Part;
import io.github.west3436.ss13.window.WindowSkin.Text;
import io.github.west3436.ss13.window.WindowSkins;
import io.github.west3436.ss13.window.WindowSkinsPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The window skins of a datapack: the test files in {@code data/ss13_framework/ss13_framework/window}.
 * {@code demo_skin.json} is also the skin {@code /ss13_framework tgui skin} shows in a dev client.
 */
@GameTestHolder(FrameworkApi.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WindowSkinTests {
    private WindowSkinTests() {}

    private static ResourceLocation window(String name) {
        return ResourceLocation.fromNamespaceAndPath(FrameworkApi.MOD_ID, name);
    }

    /** A valid file loads, one whose condition fails is left out, and an invalid one is reported. */
    @GameTest(template = "empty")
    public static void a_datapacks_window_skins_load(GameTestHelper helper) {
        Map<ResourceLocation, WindowSkin> skins = WindowSkins.loaded();
        helper.assertValueEqual(
                skins.get(window("demo_skin")),
                new WindowSkin(
                        Map.of(
                                Part.WINDOW,
                                ResourceLocation.withDefaultNamespace("recipe_book/overlay_recipe"),
                                Part.SECTION,
                                ResourceLocation.withDefaultNamespace("recipe_book/overlay_recipe"),
                                Part.SLOT,
                                ResourceLocation.withDefaultNamespace("container/slot"),
                                Part.BUTTON,
                                ResourceLocation.withDefaultNamespace("widget/button"),
                                Part.BUTTON_HOVERED,
                                ResourceLocation.withDefaultNamespace("widget/button_highlighted")),
                        Map.of(
                                Text.TITLE,
                                0xFF404040,
                                Text.LABEL,
                                0xFF505050,
                                Text.TEXT,
                                0xFF202020,
                                Text.GOOD,
                                0xFF2E6A00,
                                Text.AVERAGE,
                                0xFF8A4500,
                                Text.BAD,
                                0xFFB00000)),
                "the skin");
        helper.assertFalse(skins.containsKey(window("test_left_out")), "a file whose condition fails loaded");
        helper.assertFalse(skins.containsKey(window("test_unknown_part")), "an invalid file loaded");
        List<String> problems = DatapackErrors.recent(WindowSkin.KIND).stream()
                .map(DatapackErrors.Problem::file)
                .toList();
        helper.assertValueEqual(
                problems,
                List.of("data/ss13_framework/ss13_framework/window/test_unknown_part.json"),
                "the files reported");
        helper.succeed();
    }

    /** What a client is sent is what the server loaded. */
    @GameTest(template = "empty")
    public static void window_skins_reach_a_client_as_they_are(GameTestHelper helper) {
        WindowSkinsPayload sent = new WindowSkinsPayload(WindowSkins.loaded());
        helper.assertFalse(sent.skins().isEmpty(), "no skins to send");
        ByteBuf buffer = Unpooled.buffer();
        WindowSkinsPayload.STREAM_CODEC.encode(buffer, sent);
        helper.assertValueEqual(WindowSkinsPayload.STREAM_CODEC.decode(buffer), sent, "the payload");
        helper.assertValueEqual(buffer.readableBytes(), 0, "bytes left over");
        helper.succeed();
    }
}
