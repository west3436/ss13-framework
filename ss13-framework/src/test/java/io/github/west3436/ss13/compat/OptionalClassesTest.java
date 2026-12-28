package io.github.west3436.ss13.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The compat helpers load only where a mod's adapter uses them, on a client and on a server alike,
 * since nothing else in the framework names them. A class loads when another that runs names it, as a
 * type or in a string for {@code Class.forName}, so this reads every name in every compiled class.
 *
 * <p>The example consumer's one-copy run checks the same from the other side: a dedicated server with
 * none of the helpers' mods has loaded none of them.
 */
class OptionalClassesTest {
    private static final String COMPAT = "io/github/west3436/ss13/compat/";

    /** Each helper package, and the prefixes of the classes of the mod it is for, which only it may name. */
    private static final Map<String, List<String>> HELPERS = Map.of(
            COMPAT + "ponder/", List.of("net/createmod/", "dev/engine_room/"),
            COMPAT + "jade/", List.of("snownee/jade/"),
            COMPAT + "cc/", List.of("dan200/"),
            // JEI and EMI both show its pages, and it names neither.
            COMPAT + "viewer/", List.of());

    /** Other mods' classes, which nothing here may name. */
    private static final List<String> NEVER = List.of("mezz/jei/", "dev/emi/", "com/simibubi/");

    @Test
    void only_a_helper_names_its_mods_classes_and_nothing_else_names_the_helper() throws IOException {
        Set<String> bad = new TreeSet<>();
        for (Map.Entry<String, Set<String>> file : classes().entrySet()) {
            for (String name : file.getValue()) {
                NEVER.stream()
                        .filter(name::contains)
                        .forEach(mod -> bad.add(file.getKey() + " names " + mod + " in " + name));
                HELPERS.forEach((helper, mods) -> {
                    if (file.getKey().startsWith(helper)) {
                        return;
                    }
                    Stream.concat(Stream.of(helper), mods.stream())
                            .filter(name::contains)
                            .forEach(prefix -> bad.add(file.getKey() + " names " + prefix + " in " + name));
                });
            }
        }
        assertEquals(Set.of(), bad);
    }

    /** The scan is live: it finds the names it looks for where they belong. */
    @Test
    void each_helper_names_its_mods_classes() throws IOException {
        Map<String, Set<String>> classes = classes();
        HELPERS.forEach((helper, mods) -> {
            List<String> own =
                    classes.keySet().stream().filter(c -> c.startsWith(helper)).toList();
            assertTrue(!own.isEmpty(), "no classes in " + helper);
            if (!mods.isEmpty()) {
                assertTrue(
                        own.stream().flatMap(c -> classes.get(c).stream()).anyMatch(name -> name.contains(mods.get(0))),
                        helper + " names nothing of " + mods.get(0));
            }
        });
    }

    /** Every class of the mod, by its path, and every string its class file holds, with slashes for dots. */
    private static Map<String, Set<String>> classes() throws IOException {
        Path root = Path.of(System.getProperty("ss13.framework.classes"));
        Map<String, Set<String>> classes = new TreeMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".class"))::iterator) {
                try (InputStream in = Files.newInputStream(file)) {
                    classes.put(root.relativize(file).toString().replace('\\', '/'), strings(in));
                }
            }
        }
        assertTrue(classes.size() > 100, "found only " + classes.size() + " classes in " + root);
        return classes;
    }

    /** Every string in a class file's constant pool: names, descriptors, signatures and constants. */
    private static Set<String> strings(InputStream raw) throws IOException {
        DataInputStream in = new DataInputStream(raw);
        if (in.readInt() != 0xCAFEBABE) {
            throw new IOException("not a class file");
        }
        in.readInt(); // the version
        List<String> strings = new ArrayList<>();
        int count = in.readUnsignedShort();
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> strings.add(in.readUTF().replace('.', '/'));
                case 7, 8, 16, 19, 20 -> in.readUnsignedShort(); // Class, String, MethodType, Module, Package
                case 15 -> in.skipNBytes(3); // MethodHandle
                case 3, 4, 9, 10, 11, 12, 17, 18 -> in.readInt(); // Integer, Float, refs, NameAndType, dynamic
                case 5, 6 -> { // Long and Double take two slots
                    in.readLong();
                    i++;
                }
                default -> throw new IOException("unknown constant pool tag " + tag);
            }
        }
        return Set.copyOf(strings);
    }
}
