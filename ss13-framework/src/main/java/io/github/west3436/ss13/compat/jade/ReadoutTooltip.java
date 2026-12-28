package io.github.west3436.ss13.compat.jade;

import io.github.west3436.ss13.api.FrameworkApi;
import io.github.west3436.ss13.client.tgui.Readout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;

/**
 * A readout's client part: draws the reading the server sent for the block looked at, and nothing where
 * it sent none, so it can be registered for every block with {@code
 * IWailaClientRegistration.registerBlockComponent(tooltip, Block.class)}.
 *
 * <p>A row is an icon and a pressure, then a thermometer and a temperature, in the player's units
 * ({@link Readout}). Several rows keep their numbers in columns. A machine's speed and power are on one
 * line, where their units say what they are. There are no other words.
 *
 * <p>Client only: call {@link #builder} from the plugin's {@code registerClient}, never from a class a
 * dedicated server loads.
 */
public final class ReadoutTooltip implements IBlockComponentProvider {
    /** The icons' side in pixels, the height of a line of text. */
    public static final int ICON = 8;

    /** The pixels between an icon and what it stands before. */
    public static final int GAP = 2;

    /** The pixels between two values on one line. */
    public static final int WIDE_GAP = 6;

    private static final ResourceLocation PRESSURE = sprite("pressure");
    private static final ResourceLocation TEMPERATURE = sprite("temperature");
    private static final ResourceLocation IN = sprite("in");
    private static final ResourceLocation OUT = sprite("out");
    private static final ResourceLocation SIDE = sprite("side");

    /**
     * Draws a mod's own part.
     *
     * @param <P> the part
     */
    @FunctionalInterface
    public interface PartDrawer<P extends Reading.Part> {
        /**
         * Adds the part's lines to the tooltip.
         *
         * @param tooltip where to
         * @param part the part
         */
        void draw(ITooltip tooltip, P part);
    }

    /** Collects how a mod's own leads and parts are drawn. */
    public static final class Builder {
        private final ReadoutData data;
        private final Map<Lead, Function<Row, IElement>> leads = new HashMap<>();
        private final Map<Class<?>, PartDrawer<?>> parts = new HashMap<>();

        private Builder(ReadoutData data) {
            this.data = data;
            lead(Leads.BODY, icon(PRESSURE));
            lead(Leads.IN, icon(IN));
            lead(Leads.OUT, icon(OUT));
            lead(Leads.SIDE, icon(SIDE));
            lead(Leads.ITEM, ReadoutTooltip::item);
            part(Output.class, ReadoutTooltip::output);
        }

        /**
         * Says what stands in front of a row with a lead.
         *
         * @param lead the lead
         * @param icon makes the icon for a row, {@value ReadoutTooltip#ICON} pixels square
         * @return this
         */
        public Builder lead(Lead lead, Function<Row, IElement> icon) {
            leads.put(lead, icon);
            return this;
        }

        /**
         * Says how a part is drawn.
         *
         * @param <P> the part
         * @param type the part's class
         * @param drawer draws one
         * @return this
         */
        public <P extends Reading.Part> Builder part(Class<P> type, PartDrawer<P> drawer) {
            parts.put(type, drawer);
            return this;
        }

        /**
         * The tooltip.
         *
         * @return the tooltip, to register with Jade
         * @throws IllegalStateException if the readout's codec was given a lead or a part that nothing
         *     here draws
         */
        public ReadoutTooltip build() {
            Map<Lead, Function<Row, IElement>> icons = Map.copyOf(leads);
            parts.putIfAbsent(Rows.class, (PartDrawer<Rows>) (tooltip, rows) -> rows(tooltip, rows, icons));
            for (Lead lead : data.codec().leads()) {
                if (!icons.containsKey(lead)) {
                    throw new IllegalStateException("nothing draws the lead " + lead);
                }
            }
            for (PartKind<?> kind : data.codec().kinds()) {
                if (!parts.containsKey(kind.type())) {
                    throw new IllegalStateException("nothing draws the part " + kind.type());
                }
            }
            return new ReadoutTooltip(data, Map.copyOf(parts));
        }
    }

    private final ReadoutData data;
    private final Map<Class<?>, PartDrawer<?>> parts;

    private ReadoutTooltip(ReadoutData data, Map<Class<?>, PartDrawer<?>> parts) {
        this.data = data;
        this.parts = parts;
    }

    /**
     * Starts the tooltip of a readout, which draws the framework's leads and parts.
     *
     * @param data the readout's server part
     * @return a builder, for the mod's own leads and parts
     */
    public static Builder builder(ReadoutData data) {
        return new Builder(data);
    }

    @Override
    public ResourceLocation getUid() {
        return data.getUid();
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        data.reading(accessor.getServerData())
                .ifPresent(reading -> reading.parts().forEach(part -> draw(tooltip, part)));
    }

    private <P extends Reading.Part> void draw(ITooltip tooltip, P part) {
        @SuppressWarnings("unchecked") // Builder.part puts a drawer in under its own part's class.
        PartDrawer<P> drawer = (PartDrawer<P>) parts.get(part.getClass());
        drawer.draw(tooltip, part);
    }

    private static void rows(ITooltip tooltip, Rows part, Map<Lead, Function<Row, IElement>> icons) {
        Font font = Minecraft.getInstance().font;
        // The widest of each number, so the rows' numbers end at the same place.
        int pressureWidth = 0;
        int temperatureWidth = 0;
        for (Row row : part.rows()) {
            if (row.hasPressure()) {
                pressureWidth = Math.max(pressureWidth, font.width(Readout.pressure(row.kpa())));
            }
            if (row.hasTemperature()) {
                temperatureWidth = Math.max(temperatureWidth, font.width(Readout.temperature(row.kelvin())));
            }
        }
        for (Row row : part.rows()) {
            List<IElement> line = row(font, row, icons.get(row.lead()), pressureWidth, temperatureWidth);
            if (!line.isEmpty()) {
                tooltip.add(line);
            }
        }
    }

    /**
     * A row's icons and numbers, left to right. Each number is pushed right by what it lacks of its
     * column's width.
     */
    private static List<IElement> row(
            Font font, Row row, Function<Row, IElement> icon, int pressureWidth, int temperatureWidth) {
        IElementHelper elements = IElementHelper.get();
        List<IElement> line = new ArrayList<>(8);
        if (row.hasPressure()) {
            String pressure = Readout.pressure(row.kpa());
            line.add(icon.apply(row));
            line.add(elements.spacer(GAP + pressureWidth - font.width(pressure), ICON));
            line.add(elements.text(Component.literal(pressure)));
        }
        if (row.hasTemperature()) {
            String temperature = Readout.temperature(row.kelvin());
            if (!line.isEmpty()) {
                line.add(elements.spacer(WIDE_GAP, ICON));
            }
            line.add(elements.sprite(TEMPERATURE, ICON, ICON));
            line.add(elements.spacer(GAP + temperatureWidth - font.width(temperature), ICON));
            line.add(elements.text(Component.literal(temperature)));
        }
        return line;
    }

    private static void output(ITooltip tooltip, Output output) {
        IElementHelper elements = IElementHelper.get();
        List<IElement> line = new ArrayList<>(3);
        if (output.hasSpeed()) {
            line.add(elements.text(Component.translatable("gui.ss13_framework.jade.rpm", Math.round(output.rpm()))));
        }
        if (output.hasPower()) {
            if (!line.isEmpty()) {
                line.add(elements.spacer(WIDE_GAP, ICON));
            }
            line.add(elements.text(
                    Component.translatable("gui.ss13_framework.jade.fe_per_tick", Math.round(output.fePerTick()))));
        }
        if (!line.isEmpty()) {
            tooltip.add(line);
        }
    }

    private static Function<Row, IElement> icon(ResourceLocation sprite) {
        return row -> IElementHelper.get().sprite(sprite, ICON, ICON);
    }

    /** The item a row's id names, small, or the gauge if it names none. */
    private static IElement item(Row row) {
        ResourceLocation id = ResourceLocation.tryParse(row.id());
        Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR
                ? IElementHelper.get().sprite(PRESSURE, ICON, ICON)
                : IElementHelper.get().smallItem(new ItemStack(item));
    }

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(FrameworkApi.MOD_ID, "jade/" + name);
    }
}
