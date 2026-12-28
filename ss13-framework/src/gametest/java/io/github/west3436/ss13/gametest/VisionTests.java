package io.github.west3436.ss13.gametest;

import io.github.west3436.ss13.api.FrameworkApi;
import io.github.west3436.ss13.api.vision.VisionMode;
import io.github.west3436.ss13.api.vision.VisionModes;
import io.github.west3436.ss13.gametest.TestVision.TestPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/**
 * The vision modes: what gives a player one and what each draws, on the test mod's items and blocks
 * ({@link TestVision}). How it looks is checked by eye in a dev client.
 */
@GameTestHolder(FrameworkApi.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VisionTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private VisionTests() {}

    @GameTest(template = "empty")
    public static void the_mesons_show_walls_and_windows_as_they_are(GameTestHelper h) {
        for (Block block : new Block[] {Blocks.BRICKS, Blocks.OBSIDIAN, Blocks.TINTED_GLASS}) {
            h.assertTrue(VisionModes.shows(VisionModes.MESONS, block.defaultBlockState()), block + " isn't shown");
            h.assertTrue(
                    drawn(h, VisionModes.MESONS, block.defaultBlockState()) == block.defaultBlockState(), "" + block);
        }
        h.assertTrue(!VisionModes.shows(VisionModes.MESONS, Blocks.STONE.defaultBlockState()), "stone is shown");
        h.assertTrue(drawn(h, VisionModes.MESONS, Blocks.STONE.defaultBlockState()) == null, "stone is drawn");
        h.assertTrue(!VisionModes.shows(VisionModes.T_RAY, Blocks.BRICKS.defaultBlockState()), "a wall in the T-ray");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void a_scanner_gives_its_mode_in_either_hand(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        assertSees(h, player, VisionModes.T_RAY, false, "with empty hands");
        for (EquipmentSlot hand : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            equip(player, hand, TestVision.scanner());
            assertSees(h, player, VisionModes.T_RAY, true, "with the scanner in " + hand);
            assertSees(h, player, VisionModes.MESONS, false, "with the scanner in " + hand);
            player.setItemSlot(hand, ItemStack.EMPTY);
            assertSees(h, player, VisionModes.T_RAY, false, "with the scanner put away");
        }
        equip(player, EquipmentSlot.HEAD, TestVision.scanner());
        assertSees(h, player, VisionModes.T_RAY, false, "with the scanner on the head");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void goggles_give_their_mode_only_while_worn(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        equip(player, EquipmentSlot.MAINHAND, TestVision.goggles());
        assertSees(h, player, VisionModes.MESONS, false, "with the goggles in the hand");
        equip(player, EquipmentSlot.HEAD, TestVision.goggles());
        assertSees(h, player, VisionModes.MESONS, true, "with the goggles on");
        equip(player, EquipmentSlot.MAINHAND, TestVision.scanner());
        assertSees(h, player, VisionModes.T_RAY, true, "with the scanner as well");
        assertSees(h, player, VisionModes.MESONS, true, "with the scanner as well");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void a_mod_gives_a_mode_from_code(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        equip(player, EquipmentSlot.HEAD, TestVision.switchedGoggles());
        assertSees(h, player, VisionModes.MESONS, false, "with the goggles off");
        TestVision.switchTo(player.getItemBySlot(EquipmentSlot.HEAD), true);
        assertSees(h, player, VisionModes.MESONS, true, "with the goggles on");
        assertSees(h, player, VisionModes.T_RAY, false, "with the goggles on");
        TestVision.switchTo(player.getItemBySlot(EquipmentSlot.HEAD), false);
        assertSees(h, player, VisionModes.MESONS, false, "with the goggles off again");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void a_spectator_has_no_mode(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SPECTATOR);
        equip(player, EquipmentSlot.MAINHAND, TestVision.scanner());
        equip(player, EquipmentSlot.HEAD, TestVision.switchedGoggles());
        TestVision.switchTo(player.getItemBySlot(EquipmentSlot.HEAD), true);
        assertSees(h, player, VisionModes.T_RAY, false, "as a spectator");
        assertSees(h, player, VisionModes.MESONS, false, "as a spectator");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void the_t_ray_draws_a_hidden_pipe_in_its_colour(GameTestHelper h) {
        h.setBlock(POS.east(), TestVision.pipe());
        BlockState cased = TestVision.casedPipe()
                .defaultBlockState()
                .setValue(TestPipeBlock.COLOR, DyeColor.RED)
                .setValue(PipeBlock.EAST, true);
        BlockState drawn = drawn(h, VisionModes.T_RAY, cased);
        h.assertTrue(VisionModes.shows(VisionModes.T_RAY, cased), "the cased pipe isn't shown");
        h.assertTrue(drawn != null && drawn.is(TestVision.pipe()), "drew " + drawn + " and not the pipe");
        h.assertValueEqual(drawn.getValue(TestPipeBlock.COLOR), DyeColor.RED, "the pipe's colour");
        h.assertTrue(drawn.getValue(PipeBlock.EAST), "the pipe doesn't join the next");
        h.assertTrue(!drawn.getValue(PipeBlock.WEST), "the pipe joins nothing to the west");

        BlockState bare = h.getBlockState(POS.east());
        h.assertTrue(drawn(h, VisionModes.T_RAY, bare) == bare, "a tagged block isn't drawn as it is");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void a_look_may_draw_nothing(GameTestHelper h) {
        BlockState empty = Blocks.COMPOSTER.defaultBlockState();
        h.assertTrue(VisionModes.shows(VisionModes.T_RAY, empty), "a composter has a look");
        h.assertTrue(drawn(h, VisionModes.T_RAY, empty) == null, "an empty composter draws something");
        BlockState filled = empty.setValue(ComposterBlock.LEVEL, 3);
        BlockState drawn = drawn(h, VisionModes.T_RAY, filled);
        h.assertTrue(drawn != null && drawn.is(Blocks.COARSE_DIRT), "a filled composter draws " + drawn);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void a_block_has_one_look_in_a_mode(GameTestHelper h) {
        try {
            VisionModes.show(VisionModes.T_RAY, (level, pos, state) -> state, Blocks.CAULDRON, TestVision.casedPipe());
            h.fail("a second look for one block was taken");
        } catch (IllegalArgumentException expected) {
            h.assertTrue(
                    !VisionModes.shows(VisionModes.T_RAY, Blocks.CAULDRON.defaultBlockState()),
                    "the cauldron was registered though the call failed");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void a_mod_adds_a_mode_of_its_own(GameTestHelper h) {
        h.assertTrue(VisionModes.registered().contains(TestVision.ORES), "the test mode isn't registered");
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        assertSees(h, player, TestVision.ORES, false, "with empty hands");
        equip(player, EquipmentSlot.MAINHAND, Items.SPYGLASS);
        assertSees(h, player, TestVision.ORES, true, "with a spyglass");
        h.assertTrue(VisionModes.shows(TestVision.ORES, Blocks.IRON_ORE.defaultBlockState()), "no iron ore");
        h.assertTrue(!VisionModes.shows(TestVision.ORES, Blocks.STONE.defaultBlockState()), "stone is an ore");
        h.succeed();
    }

    private static void equip(Player player, EquipmentSlot slot, Item item) {
        player.setItemSlot(slot, new ItemStack(item));
    }

    private static void assertSees(GameTestHelper h, Player player, VisionMode mode, boolean expected, String when) {
        h.assertTrue(
                VisionModes.sees(player, mode) == expected, (expected ? "no " : "still ") + mode.id() + " " + when);
    }

    /** What a mode draws for a state, set in the level so that a look may read it there. */
    private static @Nullable BlockState drawn(GameTestHelper h, VisionMode mode, BlockState state) {
        h.getLevel().setBlock(h.absolutePos(POS), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return VisionModes.shown(mode, h.getLevel(), h.absolutePos(POS), state);
    }
}
