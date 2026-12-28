package io.github.west3436.ss13.client.vision;

import io.github.west3436.ss13.api.vision.VisionMode;
import io.github.west3436.ss13.api.vision.VisionModes;
import io.github.west3436.ss13.tick.TickBudget;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.Arrays;
import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

/**
 * What one vision mode shows round the player, kept up to date a little each tick.
 *
 * <p>It goes round the chunk sections in range again and again, the nearest first, and compares what
 * each shows with what it showed before. Most hold nothing the mode shows, which their palette tells
 * without reading a block. A section that changed is meshed again, and so are those next to it that
 * the change touches. This finds every change, whoever made it, without a hook in the chunk
 * rendering or the level.
 *
 * <p>Thread: the render thread.
 */
final class ModeView implements AutoCloseable {
    /** How many ticks go between the starts of two rounds, at least. */
    private static final int ROUND_TICKS = 5;

    /** What reading a section's blocks, or meshing it, spends: enough that the clock is read after it. */
    private static final int SECTION_WORK = 64;

    /** How many blocks a section holds. */
    private static final int BLOCKS = SectionPos.SECTION_SIZE * SectionPos.SECTION_SIZE * SectionPos.SECTION_SIZE;

    final VisionMode mode;
    final ClientLevel level;

    private final ShownWorld world;
    private final SectionMesher mesher;
    private final Predicate<BlockState> shown;
    private final Long2ObjectOpenHashMap<SectionView> sections = new Long2ObjectOpenHashMap<>();

    /** The sections to mesh again, in the order they were found. */
    private final LongLinkedOpenHashSet stale = new LongLinkedOpenHashSet();

    /** This round's sections, nearest first, and how many are done. */
    private long[] round = {};

    private int done;
    private int sinceRound = ROUND_TICKS;

    /** Scratch for {@link #read}. */
    private final short[] foundCells = new short[BLOCKS];

    private final BlockState[] foundDrawn = new BlockState[BLOCKS];

    ModeView(VisionMode mode, ClientLevel level) {
        this.mode = mode;
        this.level = level;
        world = new ShownWorld(level, mode);
        mesher = new SectionMesher(world, mode.style());
        shown = state -> VisionModes.shows(mode, state);
    }

    Collection<SectionView> sections() {
        return sections.values();
    }

    /**
     * Goes on with the round, and meshes what changed once the round is over, until the budget is
     * spent. At least one section is done each tick.
     */
    void tick(Vec3 eyes, TickBudget budget) {
        long since = System.nanoTime();
        sinceRound++;
        if (done == round.length && stale.isEmpty() && sinceRound >= ROUND_TICKS) {
            startRound(eyes);
        }
        while (done < round.length) {
            read(round[done++], budget);
            if (budget.spent(since)) {
                return;
            }
        }
        while (!stale.isEmpty()) {
            SectionView section = sections.get(stale.removeFirstLong());
            if (section != null) {
                mesher.mesh(section);
                budget.spend(SECTION_WORK);
                if (budget.spent(since)) {
                    return;
                }
            }
        }
    }

    private void startRound(Vec3 eyes) {
        sinceRound = 0;
        done = 0;
        round = inRange(eyes, mode.range(), level.getMinSection(), level.getMaxSection());
        // What is out of range has faded out already. Its blocks are still there, so no mesh changes.
        sections.long2ObjectEntrySet().removeIf(entry -> {
            boolean gone = distanceSquared(eyes, entry.getLongKey()) > Mth.square((double) mode.range());
            if (gone) {
                entry.getValue().close();
            }
            return gone;
        });
    }

    /** The chunk sections a mode reaches from a point, the nearest first. */
    static long[] inRange(Vec3 eyes, int range, int minSection, int maxSection) {
        LongArrayList found = new LongArrayList();
        int minY = Math.max(minSection, SectionPos.posToSectionCoord(eyes.y - range));
        int maxY = Math.min(maxSection - 1, SectionPos.posToSectionCoord(eyes.y + range));
        for (int x = SectionPos.posToSectionCoord(eyes.x - range);
                x <= SectionPos.posToSectionCoord(eyes.x + range);
                x++) {
            for (int z = SectionPos.posToSectionCoord(eyes.z - range);
                    z <= SectionPos.posToSectionCoord(eyes.z + range);
                    z++) {
                for (int y = minY; y <= maxY; y++) {
                    long key = SectionPos.asLong(x, y, z);
                    if (distanceSquared(eyes, key) <= Mth.square((double) range)) {
                        found.add(key);
                    }
                }
            }
        }
        found.sort((a, b) -> Double.compare(distanceSquared(eyes, a), distanceSquared(eyes, b)));
        return found.toLongArray();
    }

    /** The square of the distance from a point to the nearest point of a chunk section. */
    static double distanceSquared(Vec3 from, long section) {
        double x = outside(from.x, SectionPos.sectionToBlockCoord(SectionPos.x(section)));
        double y = outside(from.y, SectionPos.sectionToBlockCoord(SectionPos.y(section)));
        double z = outside(from.z, SectionPos.sectionToBlockCoord(SectionPos.z(section)));
        return x * x + y * y + z * z;
    }

    private static double outside(double at, int min) {
        return Math.max(0, Math.max(min - at, at - (min + SectionPos.SECTION_SIZE)));
    }

    /** Reads what a section shows now, and marks it and its neighbours stale if that changed. */
    private void read(long key, TickBudget budget) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.x(key), SectionPos.z(key));
        LevelChunkSection blocks =
                chunk == null ? null : chunk.getSection(level.getSectionIndexFromSectionY(SectionPos.y(key)));
        if (blocks == null || blocks.hasOnlyAir() || !blocks.maybeHas(shown)) {
            budget.spend(1);
            remove(key);
            return;
        }
        budget.spend(SECTION_WORK);
        BlockPos origin = SectionPos.of(key).origin();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int found = 0;
        BlockState last = null;
        boolean lastShown = false;
        for (int y = 0; y < SectionPos.SECTION_SIZE; y++) {
            for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
                    BlockState state = blocks.getBlockState(x, y, z);
                    if (state != last) {
                        last = state;
                        lastShown = shown.test(state);
                    }
                    if (!lastShown) {
                        continue;
                    }
                    BlockState drawn = VisionModes.shown(mode, level, pos.setWithOffset(origin, x, y, z), state);
                    if (drawn != null && !drawn.isAir()) {
                        foundCells[found] = SectionView.cell(x, y, z);
                        foundDrawn[found++] = drawn;
                    }
                }
            }
        }
        if (found == 0) {
            remove(key);
            return;
        }
        SectionView section = sections.computeIfAbsent(key, SectionView::new);
        int touched = section.update(Arrays.copyOf(foundCells, found), Arrays.copyOf(foundDrawn, found));
        Arrays.fill(foundDrawn, 0, found, null);
        if (touched != 0) {
            markStale(key, touched);
        } else if (!stale.contains(key) && section.looksDifferent(world)) {
            stale.add(key);
        }
    }

    /** Drops a section that shows nothing now. */
    private void remove(long key) {
        SectionView section = sections.remove(key);
        if (section != null) {
            markStale(key, section.update(new short[0], new BlockState[0]));
            section.close();
        }
    }

    /** Marks a section's neighbours for meshing, by the bits of {@link SectionView#neighbour}. */
    private void markStale(long key, int touched) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if ((touched & SectionView.neighbour(dx, dy, dz)) != 0) {
                        long other = SectionPos.offset(key, dx, dy, dz);
                        if (sections.containsKey(other)) {
                            stale.add(other);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void close() {
        sections.values().forEach(SectionView::close);
        sections.clear();
        stale.clear();
    }
}
