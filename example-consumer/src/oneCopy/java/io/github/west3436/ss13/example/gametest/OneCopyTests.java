package io.github.west3436.ss13.example.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.west3436.ss13.Ss13Framework;
import io.github.west3436.ss13.api.FrameworkApi;
import io.github.west3436.ss13.compat.Adapters;
import io.github.west3436.ss13.example.ExampleConsumer;
import io.github.west3436.ss13.example.MinecraftAdapter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforgespi.locating.IModFile;

/**
 * This server runs two built consumers, {@code ss13_example} and {@code ss13_example_newer}, each
 * nesting the framework mod and its API, with no other copy of either on the classpath. The newer
 * consumer's copies are one patch version up. FML's jar-in-jar locator chooses between them, as
 * in production, and must load one copy of each, the newest.
 *
 * <p>FML loads the first copy it finds inside every consumer's range, not the newest as such. The
 * newest wins because each consumer's range starts at the version it nests, so the newer
 * consumer's range leaves out the older copy, which this run finds first.
 */
@GameTestHolder(ExampleConsumer.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OneCopyTests {
    private static final String API_PACKAGE = "io.github.west3436.ss13.api";
    private static final String API_CLASS = API_PACKAGE.replace('.', '/') + "/FrameworkApi.class";
    private static final String MOD_CLASS = "io/github/west3436/ss13/Ss13Framework.class";
    private static final String MOD_TOML = "META-INF/neoforge.mods.toml";
    private static final List<String> CONSUMERS = List.of(ExampleConsumer.MOD_ID, "ss13_example_newer");
    private static final List<String> NESTED = List.of("ss13-framework", "ss13-framework-api");

    private OneCopyTests() {}

    /** Both consumers loaded, and each jar nests the mod and the API at the paths it names. */
    @GameTest(template = "empty")
    public static void both_consumers_nest_the_mod_and_the_api(GameTestHelper h) {
        for (String mod : CONSUMERS) {
            h.assertTrue(ModList.get().isLoaded(mod), mod + " isn't loaded");
            IModFile file = ModList.get().getModFileById(mod).getFile();
            for (String artifact : NESTED) {
                h.assertTrue(nests(file, artifact), mod + "'s jar doesn't nest io.github.west3436:" + artifact);
            }
        }
        h.succeed();
    }

    /** The game finds one copy of the framework mod's classes and one of the API's, in one module. */
    @GameTest(template = "empty")
    public static void one_copy_of_the_framework_loads(GameTestHelper h) {
        ClassLoader loader = FrameworkApi.class.getClassLoader();
        h.assertTrue(
                resources(loader, MOD_TOML).size() >= 3,
                "the class loader's search doesn't see across mod files, so a count of copies means nothing");
        List<URL> api = resources(loader, API_CLASS);
        h.assertValueEqual(api.size(), 1, "copies of the API's FrameworkApi class: " + api);
        List<URL> mod = resources(loader, MOD_CLASS);
        h.assertValueEqual(mod.size(), 1, "copies of the mod's Ss13Framework class: " + mod);
        List<Module> modules = FrameworkApi.class.getModule().getLayer().modules().stream()
                .filter(m -> m.getPackages().contains(API_PACKAGE))
                .toList();
        h.assertValueEqual(modules.size(), 1, "modules holding the API's package: " + modules);
        h.assertTrue(
                FrameworkApi.class.getModule() != Ss13Framework.class.getModule(),
                "the API loaded inside the mod's module");
        h.succeed();
    }

    /** The copy that loaded is the newest of the two, for the mod and for the API. */
    @GameTest(template = "empty")
    public static void the_newest_copy_wins(GameTestHelper h) {
        String newestMod = System.getProperty("ss13.example.newestMod");
        String newestApi = System.getProperty("ss13.example.newestApi");
        h.assertTrue(newestMod != null && newestApi != null, "the build didn't say which copy is newest");
        String loadedMod = ModList.get()
                .getModContainerById(FrameworkApi.MOD_ID)
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("none");
        h.assertValueEqual(loadedMod, newestMod, "the framework mod's loaded version");
        h.assertValueEqual(FrameworkApi.version(), Optional.of(newestApi), "the API's loaded version");
        h.succeed();
    }

    /**
     * The framework's adapter loader, in its own module, started an adapter class in this
     * consumer's jar by name, for this consumer.
     */
    @GameTest(template = "empty")
    public static void the_framework_loads_a_consumers_adapters(GameTestHelper h) {
        h.assertTrue(
                Adapters.class.getModule() != ExampleConsumer.class.getModule(),
                "the loader is in the consumer's module, so this shows nothing");
        h.assertTrue(
                ExampleConsumer.ADAPTERS.isActive("minecraft"),
                "the adapter isn't active: " + ExampleConsumer.ADAPTERS.statuses());
        h.assertValueEqual(MinecraftAdapter.startedBy(), ExampleConsumer.MOD_ID, "the mod the adapter started for");
        h.succeed();
    }

    /**
     * The framework's jar holds the helpers for Ponder, Jade, the recipe viewers and CC: Tweaked, and on
     * a server with none of those mods none of the helpers has loaded, nor any of the mods' classes. The
     * JVM's own list of the classes it loaded says so. {@code OptionalClassesTest} in the framework holds
     * the same for a client, by what its classes name.
     */
    @GameTest(template = "empty")
    public static void no_compat_helper_loads_without_its_mod(GameTestHelper h) {
        for (String mod : List.of("ponder", "flywheel", "create", "jade", "jei", "emi", "computercraft")) {
            h.assertFalse(ModList.get().isLoaded(mod), mod + " is on this server");
        }
        // They ship: these are looked up as files, which loads nothing.
        ClassLoader loader = Ss13Framework.class.getClassLoader();
        String compat = Ss13Framework.class.getPackageName() + ".compat.";
        for (String helper : List.of("ponder.Stage", "jade.ReadoutTooltip", "viewer.ViewerDraw", "cc.Lua")) {
            String file = (compat + helper).replace('.', '/') + ".class";
            h.assertTrue(loader.getResource(file) != null, "the framework's jar has no " + file);
        }

        List<String> loaded;
        // Latin-1 reads any byte, whatever the file's encoding, and what is looked for is ASCII.
        try (Stream<String> lines =
                Files.lines(FMLPaths.GAMEDIR.get().resolve("class-load.log"), StandardCharsets.ISO_8859_1)) {
            loaded = lines.toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        h.assertTrue(
                loaded.stream().anyMatch(line -> line.contains(" " + Adapters.class.getName() + " ")),
                "class-load.log doesn't list a class of the framework's that has run, so it isn't the JVM's list");
        for (String optional : List.of(
                compat + "ponder.",
                compat + "jade.",
                compat + "viewer.",
                compat + "cc.",
                "net.createmod.",
                "dev.engine_room.",
                "snownee.jade.",
                "mezz.jei.",
                "dev.emi.",
                "dan200.")) {
            h.assertValueEqual(
                    loaded.stream()
                            .filter(line -> line.contains(" " + optional))
                            .toList(),
                    List.of(),
                    "the classes of " + optional + "* this server loaded");
        }
        h.succeed();
    }

    private static boolean nests(IModFile file, String artifact) {
        Path metadata = file.findResource("META-INF", "jarjar", "metadata.json");
        if (!Files.exists(metadata)) {
            return false;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(metadata)).getAsJsonObject();
            for (JsonElement element : root.getAsJsonArray("jars")) {
                JsonObject jar = element.getAsJsonObject();
                JsonObject id = jar.getAsJsonObject("identifier");
                if ("io.github.west3436".equals(id.get("group").getAsString())
                        && artifact.equals(id.get("artifact").getAsString())) {
                    return Files.exists(
                            file.findResource(jar.get("path").getAsString().split("/")));
                }
            }
            return false;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<URL> resources(ClassLoader loader, String name) {
        try {
            return Collections.list(loader.getResources(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
