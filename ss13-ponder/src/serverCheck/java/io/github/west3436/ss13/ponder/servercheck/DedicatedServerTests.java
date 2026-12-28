package io.github.west3436.ss13.ponder.servercheck;

import java.nio.file.Files;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforgespi.locating.IModFile;

/**
 * A dedicated server runs with the Ponder addon installed. The server loads the built addon, with the
 * Ponder and Flywheel it nests, beside the framework, and these tests run inside it. A server that got
 * this far has loaded every mod and its world.
 */
@GameTestHolder(DedicatedServerTests.ADDON)
@PrefixGameTestTemplate(false)
public final class DedicatedServerTests {
    static final String ADDON = "ss13_ponder";

    private DedicatedServerTests() {}

    @GameTest(template = "empty")
    public static void a_dedicated_server_runs_with_the_ponder_addon(GameTestHelper h) {
        h.assertTrue(FMLEnvironment.dist == Dist.DEDICATED_SERVER, "not a dedicated server");
        for (String mod : List.of(ADDON, "ponder", "flywheel", "ss13_framework")) {
            h.assertTrue(ModList.get().isLoaded(mod), mod + " isn't loaded");
        }
        h.succeed();
    }

    /** Ponder and Flywheel are other people's work, so the jar that nests them carries their licences. */
    @GameTest(template = "empty")
    public static void the_addon_ships_the_licences_of_what_it_nests(GameTestHelper h) {
        IModFile addon = ModList.get().getModFileById(ADDON).getFile();
        for (String licence : List.of("Ponder.txt", "Flywheel.txt")) {
            h.assertTrue(
                    Files.exists(addon.findResource("META-INF", "licenses", licence)),
                    "the addon's jar has no META-INF/licenses/" + licence);
        }
        h.succeed();
    }
}
