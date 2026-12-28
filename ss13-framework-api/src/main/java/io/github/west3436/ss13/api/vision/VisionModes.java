package io.github.west3436.ss13.api.vision;

import io.github.west3436.ss13.api.FrameworkApi;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The vision modes, what gives a player one, and what each shows.
 *
 * <p><b>Giving a player a mode.</b> An item in the mode's {@link VisionMode#grantedBy} tag gives it
 * while in use, with no code: goggles while worn, a scanner while held. {@link #grantWhen} gives it
 * by a condition of the mod's own, for goggles that can be switched off or run out of charge. {@link
 * #sees} puts the two together.
 *
 * <p><b>Showing a block.</b> A block in the mode's {@link VisionMode#shownBlocks} tag shows as it is,
 * with no code. {@link #show} registers a {@link VisionLook} for blocks that something else is drawn
 * for, such as the pipe in a wall.
 *
 * <p><b>What the framework puts in them.</b> The mesons' tag starts with {@code
 * #ss13_framework:walls}, which takes in the reinforced ones, and {@code #ss13_framework:windows}. The
 * T-ray's starts empty, and so do both modes' item tags.
 *
 * <p>The {@code ss13_framework} mod draws the modes of the player at the screen, from the blocks that
 * client has. It is a display aid: a server can't enforce it.
 *
 * <p>Thread: registering may happen on any thread. The questions run on the level's own thread.
 */
public final class VisionModes {
    /** {@code ss13_framework:mesons}: a station's structure, outlined through everything, 32 blocks out. */
    public static final VisionMode MESONS = new VisionMode(id("mesons"), VisionStyle.OUTLINE, 0x5CFF8A, 32);

    /**
     * {@code ss13_framework:t_ray}: the parts under floors and in walls, such as pipes and cables, 16
     * blocks out.
     */
    public static final VisionMode T_RAY = new VisionMode(id("t_ray"), VisionStyle.MODEL, 0xFFFFFF, 16);

    private record Grant(ResourceLocation id, ResourceLocation mode, Predicate<Player> when) {}

    /** The modes in order of their ids, replaced whole on every registration, as the next two are. */
    private static volatile List<VisionMode> modes = List.of(MESONS, T_RAY);

    private static volatile List<Grant> grants = List.of();

    /** The looks by mode id, and by block within it. The inner maps are never changed once here. */
    private static volatile Map<ResourceLocation, Map<Block, VisionLook>> looks = Map.of();

    private VisionModes() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(FrameworkApi.MOD_ID, path);
    }

    /**
     * Registers a mode of a mod's own, usually during mod construction. {@link #MESONS} and {@link
     * #T_RAY} are registered already.
     *
     * @param mode the mode
     * @throws IllegalArgumentException if a mode with its id is already registered
     */
    public static synchronized void register(VisionMode mode) {
        Objects.requireNonNull(mode, "mode");
        if (isRegistered(mode.id())) {
            throw new IllegalArgumentException("a vision mode is already registered as " + mode.id());
        }
        List<VisionMode> next = new ArrayList<>(modes);
        next.add(mode);
        next.sort(Comparator.comparing(VisionMode::id));
        modes = List.copyOf(next);
    }

    /**
     * Whether a mode is registered under an id.
     *
     * @param id the id
     * @return true if one is
     */
    public static boolean isRegistered(ResourceLocation id) {
        Objects.requireNonNull(id, "id");
        return modes.stream().anyMatch(m -> m.id().equals(id));
    }

    /**
     * Every registered mode, in order of their ids.
     *
     * @return the modes; can't be changed
     */
    public static List<VisionMode> registered() {
        return modes;
    }

    /**
     * Gives players a mode whenever a condition holds, usually registered during mod construction. An
     * item whose condition is here must not be in the mode's {@link VisionMode#grantedBy} tag as well,
     * as the tag would give the mode whatever the condition says.
     *
     * <p>The condition is asked every tick on the client of the player at the screen, so it must be
     * quick, and may read only what that client knows, such as the data components of a worn item.
     *
     * @param id the condition's id, in its mod's namespace
     * @param mode the mode it gives
     * @param when the condition
     * @throws IllegalArgumentException if a condition with this id is already registered
     */
    public static synchronized void grantWhen(ResourceLocation id, VisionMode mode, Predicate<Player> when) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(when, "when");
        if (grants.stream().anyMatch(g -> g.id().equals(id))) {
            throw new IllegalArgumentException("a vision condition is already registered as " + id);
        }
        List<Grant> next = new ArrayList<>(grants);
        next.add(new Grant(id, mode.id(), when));
        grants = List.copyOf(next);
    }

    /**
     * Whether a player has a mode now: an item in its {@link VisionMode#grantedBy} tag is in use, or a
     * condition registered with {@link #grantWhen} holds.
     *
     * <p>An item that goes in an armour slot, such as goggles, is in use only while worn there. Any
     * other, such as a scanner, is in use while held in either hand. A spectator uses nothing, so it
     * has no mode.
     *
     * @param player the player, on either side
     * @param mode the mode
     * @return true if it does
     */
    public static boolean sees(Player player, VisionMode mode) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(mode, "mode");
        if (player.isSpectator()) {
            return false;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.is(mode.grantedBy()) && inUse(player.getEquipmentSlotForItem(stack), slot)) {
                return true;
            }
        }
        for (Grant grant : grants) {
            if (grant.mode().equals(mode.id()) && grant.when().test(player)) {
                return true;
            }
        }
        return false;
    }

    /** Whether an item that belongs in one slot is in use in another: worn if it is worn, held if not. */
    static boolean inUse(EquipmentSlot belongs, EquipmentSlot in) {
        return belongs.isArmor() ? in == belongs : in.getType() == EquipmentSlot.Type.HAND;
    }

    /**
     * Shows blocks in a mode as something else, usually registered in {@code FMLCommonSetupEvent}, once
     * blocks exist. The look counts for these blocks even if they are in the mode's {@link
     * VisionMode#shownBlocks} tag too. Registering on both sides, rather than on the client alone, lets
     * a server's GameTests check it with {@link #shows} and {@link #shown}.
     *
     * @param mode the mode
     * @param look what to draw in their place
     * @param blocks the blocks
     * @throws IllegalArgumentException if one of the blocks already has a look in this mode; none is
     *     then registered
     */
    public static synchronized void show(VisionMode mode, VisionLook look, Block... blocks) {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(look, "look");
        Map<Block, VisionLook> next = new IdentityHashMap<>(looks.getOrDefault(mode.id(), Map.of()));
        for (Block block : blocks) {
            Objects.requireNonNull(block, "block");
            if (next.putIfAbsent(block, look) != null) {
                throw new IllegalArgumentException(block + " already has a look in vision mode " + mode.id());
            }
        }
        Map<ResourceLocation, Map<Block, VisionLook>> all = new TreeMap<>(looks);
        all.put(mode.id(), next);
        looks = Map.copyOf(all);
    }

    /**
     * Whether a mode shows a block at all: it has a look there, or is in the mode's {@link
     * VisionMode#shownBlocks} tag. It may still draw nothing at a position, if its look says so.
     *
     * @param mode the mode
     * @param state the block's state
     * @return true if it does
     */
    public static boolean shows(VisionMode mode, BlockState state) {
        return lookOf(mode, state) != null || state.is(mode.shownBlocks());
    }

    /**
     * What a mode draws in a block's place: what its {@link VisionLook} answers, or the block itself
     * if it has none and is in the mode's {@link VisionMode#shownBlocks} tag.
     *
     * @param mode the mode
     * @param level the level, client or server
     * @param pos the block
     * @param state its state
     * @return the state drawn, or null if the mode draws nothing there
     */
    public static @Nullable BlockState shown(VisionMode mode, Level level, BlockPos pos, BlockState state) {
        VisionLook look = lookOf(mode, state);
        if (look != null) {
            return look.shown(level, pos, state);
        }
        return state.is(mode.shownBlocks()) ? state : null;
    }

    private static @Nullable VisionLook lookOf(VisionMode mode, BlockState state) {
        Map<Block, VisionLook> blocks = looks.get(mode.id());
        return blocks == null ? null : blocks.get(state.getBlock());
    }
}
