package io.github.west3436.ss13.compat.jade;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A reading as the bytes Jade carries from the server to the client: a device with one row is a dozen
 * of them. Jade sends them in its own packet, with its own limit on how often, so a mod needs no packet
 * of its own.
 *
 * <p>A mod makes one, with the leads and the parts it adds to the framework's. The client and the
 * server must make it with the same ones in the same order, which they do as long as they run the same
 * version of the mod; bytes from another are a reading that isn't drawn, or in the worst case one with a
 * wrong icon.
 */
public final class ReadingCodec {
    private static final PartKind<Output> OUTPUT = PartKind.of(
            Output.class,
            (output, out) -> {
                out.writeFloat(output.rpm());
                out.writeFloat(output.fePerTick());
            },
            in -> new Output(in.readFloat(), in.readFloat()));

    /** How rows are sent: each lead is its place in the codec's list, so this is the codec's own. */
    private final PartKind<Rows> rows = PartKind.of(Rows.class, this::writeRows, this::readRows);

    private final List<Lead> leads;
    private final List<PartKind<?>> kinds;

    /**
     * A codec for the framework's leads and parts, and a mod's own.
     *
     * @param ownLeads the mod's leads, such as {@code List.of(MyLead.values())}, or an empty list
     * @param ownKinds the kinds of the mod's parts, or an empty list
     * @throws IllegalArgumentException if a lead or a part's class is given twice, or there are too many
     *     for a byte
     */
    public ReadingCodec(List<? extends Lead> ownLeads, List<? extends PartKind<?>> ownKinds) {
        List<Lead> allLeads = new ArrayList<>(List.of(Leads.values()));
        allLeads.addAll(ownLeads);
        List<PartKind<?>> allKinds = new ArrayList<>(List.of(rows, OUTPUT));
        allKinds.addAll(ownKinds);
        leads = List.copyOf(allLeads);
        kinds = List.copyOf(allKinds);
        if (leads.stream().distinct().count() != leads.size()
                || kinds.stream().map(PartKind::type).distinct().count() != kinds.size()) {
            throw new IllegalArgumentException("a lead or a part is given twice: " + leads + ", " + kinds);
        }
        if (leads.size() > 256 || kinds.size() > 256) {
            throw new IllegalArgumentException(leads.size() + " leads and " + kinds.size() + " kinds of part");
        }
    }

    /** The leads it knows: the framework's, then the mod's. */
    List<Lead> leads() {
        return leads;
    }

    /** The parts it knows: the framework's, then the mod's. */
    List<PartKind<?>> kinds() {
        return kinds;
    }

    /**
     * A reading's bytes.
     *
     * @param reading the reading
     * @return its bytes, which {@link #decode} reads
     * @throws IllegalArgumentException if it has a part or a lead this codec wasn't given
     */
    public byte[] encode(Reading reading) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(64);
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(reading.parts().size());
            for (Reading.Part part : reading.parts()) {
                write(part, out);
            }
        } catch (IOException e) {
            // Writing to memory doesn't fail.
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * The reading some bytes hold.
     *
     * @param bytes the bytes, from over the network, so they aren't trusted
     * @return the reading, or empty if the bytes aren't one, which the client then draws nothing for
     */
    public Optional<Reading> decode(byte[] bytes) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            int count = in.readUnsignedByte();
            if (count > Reading.MOST_PARTS) {
                return Optional.empty();
            }
            List<Reading.Part> parts = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                parts.add(pick(kinds, in).reader().read(in));
            }
            return in.available() == 0 ? Optional.of(new Reading(parts)) : Optional.empty();
        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private void write(Reading.Part part, DataOutput out) throws IOException {
        for (int i = 0; i < kinds.size(); i++) {
            if (kinds.get(i).type() == part.getClass()) {
                out.writeByte(i);
                write(kinds.get(i), part, out);
                return;
            }
        }
        throw new IllegalArgumentException("the codec wasn't given the kind of the part " + part);
    }

    private static <P extends Reading.Part> void write(PartKind<P> kind, Reading.Part part, DataOutput out)
            throws IOException {
        kind.writer().write(kind.type().cast(part), out);
    }

    private void writeRows(Rows part, DataOutput out) throws IOException {
        out.writeByte(part.rows().size());
        for (Row row : part.rows()) {
            int lead = leads.indexOf(row.lead());
            if (lead < 0) {
                throw new IllegalArgumentException("the codec wasn't given the lead of the row " + row);
            }
            out.writeByte(lead);
            if (row.lead().named()) {
                out.writeUTF(row.id());
            }
            out.writeFloat(row.kpa());
            out.writeFloat(row.kelvin());
        }
    }

    private Rows readRows(DataInput in) throws IOException {
        int count = in.readUnsignedByte();
        if (count > Rows.MOST) {
            throw new IOException(count + " rows");
        }
        List<Row> rows = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Lead lead = pick(leads, in);
            rows.add(new Row(lead, lead.named() ? in.readUTF() : "", in.readFloat(), in.readFloat()));
        }
        return new Rows(rows);
    }

    /** The one the next byte numbers. */
    private static <T> T pick(List<T> from, DataInput in) throws IOException {
        int index = in.readUnsignedByte();
        if (index >= from.size()) {
            throw new IOException("number " + index + " of " + from.size());
        }
        return from.get(index);
    }
}
