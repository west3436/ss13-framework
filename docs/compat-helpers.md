# Compat helpers

What ZAS³, Expedition and NT Engineering share when they add to Ponder, Jade, JEI, EMI and CC: Tweaked. It is all in the `ss13_framework` mod, which a mod already compiles against and nests, under `io.github.west3436.ss13.compat`:

| Package | For | Names the other mod's classes |
| --- | --- | --- |
| `compat.ponder` | Ponder scenes: floors, placing and changing blocks, the player's hand, text | Ponder |
| `compat.jade` | A Jade tooltip of pressures, temperatures, speed and power, and any part a mod adds | Jade: `ReadoutData`, `ReadoutTooltip` |
| `compat.viewer` | Pages for JEI and EMI, laid out once for both | Nothing. `ViewerDraw` needs a client |
| `compat.cc` | Checks and values for CC: Tweaked peripherals | CC: Tweaked |

The classes' javadoc has the details.

## Loading them safely

The framework bundles and requires none of those mods. A class that names one may only load when it is installed, so use these helpers only from code that is itself behind a gate:

- an `Adapters` row, for an adapter your mod starts, such as one for CC: Tweaked
- a `PluginGate`, for a plugin its target starts, such as one for Jade, JEI, EMI or Ponder

Nothing else in the framework names the helper packages, and tests fail if anything does.

Compile against the other mods yourself, as `compileOnly`. The helpers use nothing newer than Ponder 1.0.82, Jade 15.1.6 and CC: Tweaked 1.113.0, so a gate's range can start there.

## Ponder

A scene stands on one of the framework's floors and takes its text from your language file:

```java
// In your PonderPlugin's registerScenes.
helper.forComponents(MyMod.id("pump"))
        .addStoryBoard(Stage.MEDIUM, PumpScenes::pump);

// The scene.
public static void pump(SceneBuilder scene, SceneBuildingUtil util) {
    Stage.open(scene, "pump");
    BlockPos pump = util.grid().at(2, 1, 2);
    Build.drop(scene, util, pump, MyBlocks.PUMP.get().defaultBlockState());
    Say.at(scene, util.vector().topOf(pump), "pump.moves");
    Hand.use(scene, util, pump, Direction.UP, new ItemStack(FrameworkItems.MULTITOOL.get()));
    Build.change(scene, pump, state -> state.setValue(PumpBlock.ON, true));
}
```

- `Stage.SMALL`, `MEDIUM`, `LARGE` and `HUGE` are floors 3, 5, 7 and 9 blocks wide, and as high, the floor included. Ponder ignores blocks set outside a floor.
- The title is `<your mod id>.ponder.pump.header` and the line `<your mod id>.ponder.shared.pump.moves`. A scene's keys are under the mod id of the plugin that registers it, not the floor's. A missing key doesn't stop a scene, so check for them in a unit test: the test kit's `PlayerTextScan`, given your mod id as the Ponder namespace, lists every key the scenes' classes name.
- `Build.settle` joins pipes, walls and the like to their neighbours, which Ponder doesn't. `drop`, `reveal`, `change` and `remove` do it already.

### Players without Create

Ponder comes with Create. For players without it, **SS13 Ponder** (`ss13_ponder`), a client addon, nests Ponder and Flywheel. It is one addon for all the mods, holds no code and requires none of them. Never nest or require it. Have the gate check for the mod `ponder`, which is there with either.

To test with it, add the jar players install to a run: `io.github.west3436:ss13-ponder:<framework version>`, on Maven Central.

## Jade

A reading is a list of parts. The framework has two: `Rows`, each an icon with a pressure, a temperature or both, and `Output`, a machine's speed and power. Pass `Float.NaN` for a number a row or output doesn't have.

```java
/** Names nothing of the tooltip's, so a dedicated server may load it. */
public final class PumpReadout {
    public static final ReadingCodec CODEC = new ReadingCodec(List.of(), List.of());
    public static final ReadoutData DATA = new ReadoutData(MyMod.id("readout"), CODEC, new ReadoutData.Source() {
        @Override
        public boolean reads(BlockAccessor accessor) {
            return accessor.getBlockEntity() instanceof PumpBlockEntity;
        }

        @Override
        public Reading read(BlockAccessor accessor) {
            return accessor.getBlockEntity() instanceof PumpBlockEntity pump
                    ? Reading.of(
                            Rows.of(new Row(Leads.IN, pump.inKpa(), pump.inKelvin()), new Row(Leads.OUT, pump.outKpa(), pump.outKelvin())),
                            new Output(Float.NaN, pump.fePerTick()))
                    : null;
        }
    });
}

@WailaPlugin
public final class MyJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        if (JadeGate.GATE.on()) {
            registration.registerBlockDataProvider(PumpReadout.DATA, PumpBlockEntity.class);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        if (JadeGate.GATE.on()) {
            registration.registerBlockComponent(ReadoutTooltip.builder(PumpReadout.DATA).build(), PumpBlock.class);
        }
    }
}
```

Jade lists the readout in its settings by `config.jade.plugin_<namespace>.<path>`, which goes in your language file.

**A reading of your own** is a record that implements `Reading.Part`, with a `PartKind` that says how it is sent and a drawer that says how it looks. Parts are drawn in the reading's order.

```java
record Fuel(float fraction) implements Reading.Part {
    static final PartKind<Fuel> KIND =
            PartKind.of(Fuel.class, (fuel, out) -> out.writeFloat(fuel.fraction()), in -> new Fuel(in.readFloat()));
}

new ReadingCodec(List.of(), List.of(Fuel.KIND));
ReadoutTooltip.builder(DATA).part(Fuel.class, (tooltip, fuel) -> tooltip.add(...)).build();
```

**An icon of your own** in front of a row is an enum that implements `Lead`. Give the codec its constants and the builder an icon for each, with `lead(MyLead.CORE, row -> ...)`. If `named()` is true, its rows carry an id, such as a fluid's. `build()` throws if a lead or part has nothing to draw it, so a mistake shows when the client starts.

The kinds and leads are numbered in the order the codec is given them, and both sides must have the same list. They do, since a server and its clients run one version of your mod.

## JEI and EMI

Lay a page out once and draw it from both plugins:

```java
ViewerLayout.Page<ItemStack> page = ViewerLayout.process(
        inputs, catalysts, outputs,
        List.of(new Chip(Icon.CLOCK, Line.plain("5 s"), Line.of("gui.mymod.viewer.time"))),
        ViewerDraw::width);
```

- `process` is inputs, an arrow and outputs, with catalysts below. `entry` is one thing, its name and its properties. `T` is whatever your slots hold.
- Place the viewer's own slots at `page.slots()` and its arrow at `page.arrowX()`, unless that is negative. `ViewerDraw.page` draws the texts and chips, and `page.hintAt(x, y)` is the name to show under the pointer.
- `Icon`'s constants are the framework's. `new Icon(sheet, u, v, sheetWidth, sheetHeight)` is one on a sheet of your own, 9 x 9 pixels.
- `ViewerNumbers` writes amounts, percentages, temperatures and pressures, the last two in the units your mod gave `Readout.useUnits`.

## CC: Tweaked

`Lua` checks what a computer passes and throws a `LuaException` that says what was wrong:

```java
@LuaFunction(mainThread = true)
public final void setTarget(double kpa) throws LuaException {
    pump.setTarget(Lua.inRange("pressure", "kPa", kpa, pump::clampTarget));
}
```

`named` and `word` turn an enum into a word and back, `redstoneMode` and `setRedstoneMode` are for any `RedstoneControlled` device, `orNil` makes a missing number nil and `position` makes a block position a table.
