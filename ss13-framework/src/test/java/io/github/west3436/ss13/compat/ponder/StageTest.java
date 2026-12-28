package io.github.west3436.ss13.compat.ponder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Each floor {@link Stage} names is a structure where Ponder looks for it, as wide as it says. */
class StageTest {
    private static final Map<Integer, ResourceLocation> FLOORS =
            Map.of(3, Stage.SMALL, 5, Stage.MEDIUM, 7, Stage.LARGE, 9, Stage.HUGE);

    @Test
    void every_floor_is_a_checkered_layer_in_a_cube_of_air() throws IOException {
        for (Map.Entry<Integer, ResourceLocation> floor : FLOORS.entrySet()) {
            int size = floor.getKey();
            CompoundTag structure = read(floor.getValue());
            assertEquals(List.of(size, size, size), ints(structure.getList("size", Tag.TAG_INT)));
            ListTag palette = structure.getList("palette", Tag.TAG_COMPOUND);
            Map<String, Integer> blocks = new TreeMap<>();
            for (Tag tag : structure.getList("blocks", Tag.TAG_COMPOUND)) {
                CompoundTag block = (CompoundTag) tag;
                List<Integer> pos = ints(block.getList("pos", Tag.TAG_INT));
                String name = palette.getCompound(block.getInt("state")).getString("Name");
                blocks.merge(name + (pos.get(1) == 0 ? " in the floor" : " at the top"), 1, Integer::sum);
            }
            int cells = size * size;
            assertEquals(
                    Map.of(
                            "minecraft:white_concrete in the floor", (cells + 1) / 2,
                            "minecraft:snow_block in the floor", cells / 2,
                            "minecraft:air at the top", 1),
                    blocks,
                    floor.getValue().toString());
        }
    }

    private static CompoundTag read(ResourceLocation floor) throws IOException {
        // Where Ponder reads a schematic from.
        String file = "assets/" + floor.getNamespace() + "/ponder/" + floor.getPath() + ".nbt";
        try (InputStream in = StageTest.class.getClassLoader().getResourceAsStream(file)) {
            assertNotNull(in, "there is no " + file);
            return NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        }
    }

    private static List<Integer> ints(ListTag list) {
        return List.of(list.getInt(0), list.getInt(1), list.getInt(2));
    }
}
