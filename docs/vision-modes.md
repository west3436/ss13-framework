# Vision modes

A vision mode shows a player what they couldn't see otherwise. SS13 Framework has two:

- **Mesons** outline a station's walls and windows through everything, up to 32 blocks away.
- **T-ray** shows the parts under floors and in walls, such as pipes and cables, up to 16 blocks away.

The framework draws them, and each mod says what gives a player a mode and what shows in it. The framework has no goggles or scanner of its own.

**A mode is a display aid.** The player's own game draws it, from blocks it already has, so a server can't stop anyone from seeing more. Don't rely on it to keep a secret.

## Giving a player a mode

Put an item in the mode's item tag:

| Mode | Item tag |
| --- | --- |
| Mesons | `ss13_framework:grants_vision/mesons` |
| T-ray | `ss13_framework:grants_vision/t_ray` |

So `data/ss13_framework/tags/item/grants_vision/t_ray.json` in your mod or datapack makes a scanner:

```json
{ "values": ["mymod:t_ray_scanner"] }
```

An item that goes in an armour slot, such as goggles, works only while worn there. Any other item works while held in either hand. Spectators have no mode.

For anything else, such as goggles with a switch or a battery, leave the item out of the tag and give the mode from code, when your mod is constructed:

```java
VisionModes.grantWhen(
        ResourceLocation.fromNamespaceAndPath("mymod", "meson_goggles"),
        VisionModes.MESONS,
        player -> MesonGoggles.isOn(player.getItemBySlot(EquipmentSlot.HEAD)));
```

The player's client asks this every tick. It can only read what that client knows, so keep the switch or the charge in a data component that syncs.

## Showing a block

Put a block in the mode's block tag to show it as it is:

| Mode | Block tag | What the framework puts in it |
| --- | --- | --- |
| Mesons | `ss13_framework:shown_in_vision/mesons` | `#ss13_framework:walls`, which includes reinforced walls, and `#ss13_framework:windows` |
| T-ray | `ss13_framework:shown_in_vision/t_ray` | Nothing |

A wall or window that is already in the framework's tags needs nothing more. Doors, hulls and machines show in the mesons only if you add them.

### Drawing something else in its place

A wall with a pipe in it looks like a wall, and the T-ray should show the pipe. Register what to draw, in `FMLCommonSetupEvent`:

```java
VisionModes.show(
        VisionModes.T_RAY,
        (level, pos, state) -> MyBlocks.PIPE.get().withPropertiesOf(state),
        MyBlocks.WALL_WITH_PIPE.get());
```

`withPropertiesOf` copies every property the two blocks share, such as the pipe's connections and its dye. Answer `null` to draw nothing.

**Colours.** What you answer is drawn as if it stood there: its own `BlockColor` is asked, with the state you answered, the level and the position. If the colour is in the state, copy it, as above. If it is in a block entity, there is nothing to do.

A block registered this way doesn't need the tag, and the tag doesn't change it. A block can have one look in each mode.

### What can be drawn

- The T-ray draws block models. What a block entity renderer draws, such as a chest, doesn't show.
- The mesons draw the edges of a block's shape. Full blocks of one kind that touch are outlined as one.
- A change usually shows within half a second.
- Blocks that another mod draws away from where they are, such as a Create contraption, don't show.

## A mode of your own

```java
public static final VisionMode ORES = new VisionMode(
        ResourceLocation.fromNamespaceAndPath("mymod", "ores"), VisionStyle.OUTLINE, 0xFFA53C, 12);

// When your mod is constructed:
VisionModes.register(ORES);
```

Its tags are `mymod:grants_vision/ores` for items and `mymod:shown_in_vision/ores` for blocks. `OUTLINE` draws edges in the colour you give, as the mesons do. `MODEL` draws the blocks themselves, as the T-ray does. The last number is the range in blocks, up to 64. A long range costs more.

## Testing it

Register on both sides, not only on the client, and a GameTest can check it on a server:

```java
h.assertTrue(VisionModes.shows(VisionModes.T_RAY, state), "the T-ray doesn't show it");
BlockState drawn = VisionModes.shown(VisionModes.T_RAY, level, pos, state);
h.assertTrue(VisionModes.sees(player, VisionModes.T_RAY), "the scanner doesn't work");
```

How it looks has to be checked in a client.

The framework's own dev client (`./gradlew :ss13-framework:runClient`) has test items to try the modes with. Get them with `/give`: `ss13_framework:test_t_ray_scanner`, `test_meson_goggles`, `test_switched_goggles`, `test_pipe` and `test_cased_pipe`.
