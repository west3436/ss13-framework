package io.github.west3436.ss13.gametest;

import static io.github.west3436.ss13.gametest.TestMachines.id;

import com.mojang.serialization.MapCodec;
import io.github.west3436.ss13.api.FrameworkApi;
import io.github.west3436.ss13.api.vision.VisionMode;
import io.github.west3436.ss13.api.vision.VisionModes;
import io.github.west3436.ss13.api.vision.VisionStyle;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * A test mod's side of the vision modes, registered the way a mod registers its own, so the GameTests
 * and a person in a dev run can try them:
 *
 * <ul>
 *   <li>The <b>test pipe</b> joins its neighbours and takes a dye. It is in the T-ray's block tag.
 *   <li>The <b>test cased pipe</b> looks like polished andesite and has a pipe in it, as ZAS³'s wall
 *       with a pipe does. The T-ray draws the pipe.
 *   <li>A <b>composter</b> shows what is in it, and nothing while it is empty.
 *   <li>The <b>test T-ray scanner</b> and the <b>test meson goggles</b> give their modes by tag.
 *   <li>The <b>test switched goggles</b> give the mesons from code while they are switched on, which a
 *       sneaking use does. They glint while on.
 *   <li>{@link #ORES} is a mode of the test mod's own, which a held spyglass gives.
 * </ul>
 *
 * <p>The tags come from a data pack in the gametest source set, {@code test_data/vision}, which is
 * always on in a dev run and never in the mod jar.
 */
@EventBusSubscriber(modid = FrameworkApi.MOD_ID)
public final class TestVision {
    /** The test mod's own mode: ores, outlined in orange, 12 blocks out. */
    public static final VisionMode ORES = new VisionMode(id("test_ores"), VisionStyle.OUTLINE, 0xFFA53C, 12);

    private static Block pipe;
    private static Block casedPipe;
    private static Item scanner;
    private static Item goggles;
    private static Item switchedGoggles;

    private TestVision() {}

    /** The test pipe. */
    public static Block pipe() {
        return pipe;
    }

    /** The test block that hides a pipe. */
    public static Block casedPipe() {
        return casedPipe;
    }

    /** The scanner that gives the T-ray while held. */
    public static Item scanner() {
        return scanner;
    }

    /** The goggles that give the mesons while worn. */
    public static Item goggles() {
        return goggles;
    }

    /** The goggles that give the mesons while worn and switched on. */
    public static Item switchedGoggles() {
        return switchedGoggles;
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            pipe = new TestPipeBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(1.0F)
                            .noOcclusion(),
                    false);
            casedPipe = new TestPipeBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F), true);
            helper.register(id("test_pipe"), pipe);
            helper.register(id("test_cased_pipe"), casedPipe);
            VisionModes.register(ORES);
            VisionModes.grantWhen(
                    id("test_switched_goggles"),
                    VisionModes.MESONS,
                    player -> isOn(player.getItemBySlot(EquipmentSlot.HEAD)));
        });
        event.register(Registries.ITEM, helper -> {
            helper.register(id("test_pipe"), new BlockItem(pipe, named("Test Pipe")));
            helper.register(id("test_cased_pipe"), new BlockItem(casedPipe, named("Test Cased Pipe")));
            scanner = new Item(named("Test T-Ray Scanner").stacksTo(1));
            goggles = new TestGoggles(named("Test Meson Goggles").stacksTo(1), false);
            switchedGoggles = new TestGoggles(named("Test Switched Goggles").stacksTo(1), true);
            helper.register(id("test_t_ray_scanner"), scanner);
            helper.register(id("test_meson_goggles"), goggles);
            helper.register(id("test_switched_goggles"), switchedGoggles);
        });
    }

    /** As a mod does it: once blocks exist, on both sides. */
    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        VisionModes.show(VisionModes.T_RAY, (level, pos, state) -> pipe.withPropertiesOf(state), casedPipe);
        VisionModes.show(
                VisionModes.T_RAY,
                (level, pos, state) ->
                        state.getValue(ComposterBlock.LEVEL) == 0 ? null : Blocks.COARSE_DIRT.defaultBlockState(),
                Blocks.COMPOSTER);
    }

    @SubscribeEvent
    public static void addPack(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA) {
            event.addPackFinders(
                    id("test_data/vision"),
                    PackType.SERVER_DATA,
                    Component.literal("SS13 Framework test vision"),
                    PackSource.BUILT_IN,
                    true,
                    Pack.Position.TOP);
        }
    }

    private static Item.Properties named(String name) {
        return new Item.Properties().component(DataComponents.ITEM_NAME, Component.literal(name));
    }

    /** Whether a stack is a pair of switched goggles that is on. */
    static boolean isOn(ItemStack stack) {
        return stack.is(switchedGoggles) && stack.getOrDefault(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
    }

    /** Switches a pair of switched goggles. */
    static void switchTo(ItemStack stack, boolean on) {
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, on);
    }

    /** Goggles worn on the head: a use puts them on, and a sneaking use switches those with a switch. */
    private static final class TestGoggles extends Item implements Equipable {
        private final boolean switched;

        TestGoggles(Properties properties, boolean switched) {
            super(properties);
            this.switched = switched;
        }

        @Override
        public EquipmentSlot getEquipmentSlot() {
            return EquipmentSlot.HEAD;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (switched && player.isShiftKeyDown()) {
                switchTo(stack, !isOn(stack));
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            return swapWithEquipmentSlot(this, level, player, hand);
        }
    }

    /** A pipe that joins its neighbours, bare or in a casing, and takes a dye used on it. */
    static final class TestPipeBlock extends PipeBlock {
        static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

        private final boolean cased;

        TestPipeBlock(Properties properties, boolean cased) {
            super(3 / 16.0F, properties);
            this.cased = cased;
            BlockState state = stateDefinition.any().setValue(COLOR, DyeColor.LIGHT_GRAY);
            for (Direction side : Direction.values()) {
                state = state.setValue(PROPERTY_BY_DIRECTION.get(side), false);
            }
            registerDefaultState(state);
        }

        @Override
        protected MapCodec<? extends PipeBlock> codec() {
            return MapCodec.unit(this);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(COLOR, NORTH, EAST, SOUTH, WEST, UP, DOWN);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = defaultBlockState();
            for (Direction side : Direction.values()) {
                BlockPos beside = context.getClickedPos().relative(side);
                state = state.setValue(
                        PROPERTY_BY_DIRECTION.get(side),
                        context.getLevel().getBlockState(beside).getBlock() instanceof TestPipeBlock);
            }
            return state;
        }

        @Override
        protected BlockState updateShape(
                BlockState state,
                Direction side,
                BlockState beside,
                LevelAccessor level,
                BlockPos pos,
                BlockPos besidePos) {
            return state.setValue(PROPERTY_BY_DIRECTION.get(side), beside.getBlock() instanceof TestPipeBlock);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return cased ? Shapes.block() : super.getShape(state, level, pos, context);
        }

        @Override
        protected ItemInteractionResult useItemOn(
                ItemStack stack,
                BlockState state,
                Level level,
                BlockPos pos,
                Player player,
                InteractionHand hand,
                BlockHitResult hit) {
            if (!(stack.getItem() instanceof DyeItem dye)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            level.setBlockAndUpdate(pos, state.setValue(COLOR, dye.getDyeColor()));
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected List<ItemStack> getDrops(
                BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
            return List.of(new ItemStack(this));
        }
    }
}
