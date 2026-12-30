package io.github.west3436.ss13.registry;

import io.github.west3436.ss13.api.FrameworkApi;
import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What the framework notes about an entity while it is loaded. None of it is saved or sent. */
public final class FrameworkAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, FrameworkApi.MOD_ID);

    /**
     * {@code welder_used}: the game time a player last used a welder at, each side keeping its own.
     * It tells a use button held down from one pressed again.
     */
    public static final Supplier<AttachmentType<Long>> WELDER_USED = ATTACHMENTS.register(
            "welder_used", () -> AttachmentType.builder(() -> Long.MIN_VALUE).build());

    private FrameworkAttachments() {}

    /**
     * Registers the attachments.
     *
     * @param modBus the mod's event bus
     */
    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
