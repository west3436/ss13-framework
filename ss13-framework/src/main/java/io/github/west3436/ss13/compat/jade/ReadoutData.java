package io.github.west3436.ss13.compat.jade;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/**
 * A readout's server part: what the block looked at reads now, as a few bytes in Jade's answer to the
 * client. Register it with {@code IWailaCommonRegistration.registerBlockDataProvider}, for the classes
 * of the block entities or blocks that have a reading. Jade asks for a block only while a player looks
 * at it, a few times a second.
 */
public final class ReadoutData implements IServerDataProvider<BlockAccessor> {
    /** Where a mod's readings come from. */
    public interface Source {
        /**
         * Whether a block is of a kind that can have a reading. Called on the client, each tick the
         * player looks at one of the blocks the readout is registered for, so use only what a client
         * knows, such as the block entity's class. A block that can have none asks the server nothing,
         * and its tooltip doesn't wait for an answer.
         *
         * @param accessor the block looked at
         * @return whether to ask the server
         */
        boolean reads(BlockAccessor accessor);

        /**
         * What a block reads now. Called on the server thread. It should change nothing.
         *
         * @param accessor the block looked at
         * @return its reading, or null if it has none
         */
        @Nullable
        Reading read(BlockAccessor accessor);
    }

    private final ResourceLocation uid;
    private final ReadingCodec codec;
    private final Source source;

    /**
     * A readout.
     *
     * @param uid its id, in the mod's namespace, which Jade's settings list it under. The name shown
     *     there is the translation of {@code config.jade.plugin_<namespace>.<path>}.
     * @param codec how its readings are sent
     * @param source what makes them
     */
    public ReadoutData(ResourceLocation uid, ReadingCodec codec, Source source) {
        this.uid = Objects.requireNonNull(uid, "uid");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.source = Objects.requireNonNull(source, "source");
    }

    @Override
    public ResourceLocation getUid() {
        return uid;
    }

    /** How its readings are sent. */
    ReadingCodec codec() {
        return codec;
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        Reading reading = source.read(accessor);
        if (reading != null) {
            data.putByteArray(uid.toString(), codec.encode(reading));
        }
    }

    @Override
    public boolean shouldRequestData(BlockAccessor accessor) {
        return source.reads(accessor);
    }

    /**
     * The reading in Jade's data for a block.
     *
     * @param data what the server sent, {@code accessor.getServerData()}
     * @return the reading, or empty if the server sent none or it can't be read
     */
    public Optional<Reading> reading(CompoundTag data) {
        String key = uid.toString();
        return data.contains(key, Tag.TAG_BYTE_ARRAY) ? codec.decode(data.getByteArray(key)) : Optional.empty();
    }
}
