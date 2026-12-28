package io.github.west3436.ss13.compat.jade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** A reading as the bytes Jade carries, with a mod's own leads and part beside the framework's. */
class ReadingCodecTest {
    /** A mod's leads: a fluid, which a row names, and a coolant loop. */
    private enum Loop implements Lead {
        FLUID,
        COOLANT;

        @Override
        public boolean named() {
            return this == FLUID;
        }
    }

    /** A mod's part. */
    private record Rods(List<Float> depths) implements Reading.Part {
        private static final int MOST = 4;

        private static final PartKind<Rods> KIND = PartKind.of(
                Rods.class,
                (rods, out) -> {
                    out.writeByte(rods.depths().size());
                    for (float depth : rods.depths()) {
                        out.writeFloat(depth);
                    }
                },
                in -> {
                    int count = in.readUnsignedByte();
                    if (count > MOST) {
                        throw new IOException(count + " rods");
                    }
                    Float[] depths = new Float[count];
                    for (int i = 0; i < count; i++) {
                        depths[i] = in.readFloat();
                    }
                    return new Rods(List.of(depths));
                });
    }

    /** A part no codec here is given. */
    private record Stray() implements Reading.Part {}

    private static final ReadingCodec PLAIN = new ReadingCodec(List.of(), List.of());
    private static final ReadingCodec REACTOR = new ReadingCodec(List.of(Loop.values()), List.of(Rods.KIND));

    private static final Reading TANK = Reading.of(new Row(Leads.BODY, 101.325F, 293.15F));

    private static final Reading PORTS = Reading.of(
            new Row(Leads.IN, 250F, 300F), new Row(Leads.OUT, 0F, Float.NaN), new Row(Leads.SIDE, 12.5F, 280F));

    private static final Reading HELD = Reading.of(new Row(Leads.ITEM, "minecraft:bucket", 10F, 293.15F));

    private static final Reading ENGINE = Reading.of(Rows.of(new Row(Leads.BODY, 900F, 1200F)), new Output(3150, 1800));

    private static final Reading CORE = Reading.of(
            Rows.of(new Row(Loop.FLUID, "minecraft:water", 480F, 650F), new Row(Loop.COOLANT, Float.NaN, 295F)),
            new Rods(List.of(0.25F, 1F)),
            new Output(Float.NaN, 231.5F));

    @Test
    void every_kind_of_reading_comes_back_as_it_went() {
        for (Reading reading : List.of(TANK, PORTS, HELD, ENGINE, new Reading(List.of()))) {
            assertEquals(Optional.of(reading), PLAIN.decode(PLAIN.encode(reading)));
            assertEquals(Optional.of(reading), REACTOR.decode(REACTOR.encode(reading)));
        }
        assertEquals(Optional.of(CORE), REACTOR.decode(REACTOR.encode(CORE)), "with a mod's own leads and part");
    }

    /** NaN, which stands for no value, survives the trip. */
    @Test
    void a_missing_value_stays_missing() {
        Reading ports = PLAIN.decode(PLAIN.encode(PORTS)).orElseThrow();
        Row out = ((Rows) ports.parts().get(0)).rows().get(1);
        assertTrue(out.hasPressure());
        assertFalse(out.hasTemperature());
        Reading core = REACTOR.decode(REACTOR.encode(CORE)).orElseThrow();
        Row coolant = ((Rows) core.parts().get(0)).rows().get(1);
        assertFalse(coolant.hasPressure());
        assertTrue(coolant.hasTemperature());
        Output output = (Output) core.parts().get(2);
        assertFalse(output.hasSpeed());
        assertTrue(output.hasPower());
    }

    @Test
    void a_reading_is_a_few_dozen_bytes() {
        assertEquals(12, PLAIN.encode(TANK).length);
        assertTrue(REACTOR.encode(CORE).length < 64, "a full reading");
    }

    @Test
    void bytes_that_are_no_reading_decode_to_nothing() {
        byte[] good = PLAIN.encode(TANK);
        assertEquals(Optional.empty(), PLAIN.decode(new byte[0]));
        assertEquals(Optional.empty(), PLAIN.decode(Arrays.copyOf(good, good.length - 1)), "cut short");
        assertEquals(Optional.empty(), PLAIN.decode(Arrays.copyOf(good, good.length + 1)), "too long");
        // The bytes are the number of parts, then each part's kind, here the rows', then the number of
        // rows, then each row's lead and values.
        assertEquals(Optional.empty(), PLAIN.decode(with(good, 0, Reading.MOST_PARTS + 1)), "too many parts");
        assertEquals(Optional.empty(), PLAIN.decode(with(good, 1, 2)), "a part the codec doesn't know");
        assertEquals(Optional.empty(), PLAIN.decode(with(good, 2, Rows.MOST + 1)), "too many rows");
        assertEquals(Optional.empty(), PLAIN.decode(with(good, 3, Leads.values().length)), "an unknown lead");
        assertEquals(Optional.empty(), PLAIN.decode(new byte[] {(byte) 0xFF, 0x7F, 0x7F, 0x7F}), "noise");
        assertEquals(Optional.empty(), PLAIN.decode(REACTOR.encode(CORE)), "another mod's reading");

        byte[] rods = REACTOR.encode(Reading.of(new Rods(List.of(0.5F))));
        assertEquals(Optional.empty(), REACTOR.decode(with(rods, 2, Rods.MOST + 1)), "a part's reader refuses it");
        // A row whose lead needs an id, with an empty one: the row itself refuses it.
        byte[] nameless = {1, 0, 1, (byte) Leads.ITEM.ordinal(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
        assertEquals(Optional.empty(), PLAIN.decode(nameless), "an item row that names no item");
    }

    @Test
    void a_row_has_an_id_if_its_lead_needs_one_and_none_if_it_doesnt() {
        assertThrows(IllegalArgumentException.class, () -> new Row(Leads.ITEM, 1F, 1F));
        assertThrows(IllegalArgumentException.class, () -> new Row(Leads.BODY, "minecraft:bucket", 1F, 1F));
    }

    @Test
    void a_reading_and_its_rows_have_a_limit() {
        Row row = new Row(Leads.BODY, 1F, 1F);
        assertThrows(IllegalArgumentException.class, () -> new Rows(Collections.nCopies(Rows.MOST + 1, row)));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Reading(Collections.nCopies(Reading.MOST_PARTS + 1, new Output(1, 1))));
    }

    /** A part or lead left out of the codec fails where it is sent, not as a wrong tooltip. */
    @Test
    void a_part_or_a_lead_the_codec_wasnt_given_is_refused() {
        assertThrows(IllegalArgumentException.class, () -> PLAIN.encode(Reading.of(new Stray())));
        assertThrows(IllegalArgumentException.class, () -> PLAIN.encode(CORE));
        assertThrows(IllegalArgumentException.class, () -> new ReadingCodec(List.of(), List.of(Rods.KIND, Rods.KIND)));
        assertThrows(IllegalArgumentException.class, () -> new ReadingCodec(List.of(Leads.BODY), List.of()));
    }

    private static byte[] with(byte[] bytes, int at, int value) {
        byte[] changed = bytes.clone();
        changed[at] = (byte) value;
        return changed;
    }
}
