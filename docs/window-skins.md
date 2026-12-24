# Window skins

A datapack can replace the look of the device windows of every mod that uses SS13 Framework's TGUI kit: ZAS³, Expedition and NT Engineering. It takes two parts:

- a **datapack**, which says which texture goes where
- a **resource pack**, which holds the images

Minecraft never sends a datapack's files to players, so everyone who should see your own images needs the resource pack. A server can offer it with `resource-pack` in `server.properties`. One zip can be both packs. Players without the images see the normal windows.

## The datapack

`data/<namespace>/ss13_framework/window/<name>.json` skins one window. A device's window has the id of its menu, so ZAS³'s canister, `zas_atmos:canister`, is `data/zas_atmos/ss13_framework/window/canister.json`:

```json
{
  "textures": {
    "window": "mypack:device/window",
    "section": "mypack:device/section",
    "slot": "mypack:device/slot",
    "button": "mypack:device/button",
    "button_hovered": "mypack:device/button_hovered",
    "button_selected": "mypack:device/button_selected"
  },
  "text_colors": {
    "title": "#404040",
    "label": "#606060",
    "text": "#202020",
    "button": "#FFFFFF",
    "good": "#2E6A00",
    "average": "#8A4500",
    "bad": "#B00000"
  }
}
```

A file named `default.json` skins every window of its namespace that has no file of its own.

`textures` is required. Leave out any part that should keep the TGUI look:

| Texture | What it covers |
| --- | --- |
| `window` | The whole window. The top 16 pixels are the title bar |
| `section` | The ground of a group of controls |
| `slot`, `locked_slot` | An item slot's frame, 18 x 18 |
| `button` | A plain button |
| `button_hovered` | A plain button under the mouse. Without it, `button` stays |
| `button_selected` | What is on, or the current choice |
| `button_caution`, `button_danger` | Yellow and red buttons |

A greyed-out button shows its texture at half strength. Checkboxes, tabs, bars, gauges, notices and tooltips keep the TGUI look.

`text_colors` is optional, and so is each colour in it:

| Colour | What it covers |
| --- | --- |
| `title` | The title, and the marks of the buttons beside it |
| `label` | The names of rows |
| `text` | Values and other plain text on the window |
| `button` | Text on a button that has a texture |
| `good`, `average`, `bad` | States and warnings, which are green, orange and red |

TGUI's colours are made for a dark window. On a light one, set them all, and make `good`, `average` and `bad` darker shades that players still take for green, orange and red. Other colours, such as a gas's own, can't be changed.

`/reload` applies a changed datapack. A file with a mistake is skipped, and the log names the file and the field.

## The images

A texture is a GUI sprite, as Minecraft's own buttons are. `mypack:device/window` is `assets/mypack/textures/gui/sprites/device/window.png` in the resource pack. F3+T applies a changed image.

Windows differ in size, and some change height while they are open. So give `window`, `section` and the buttons an `.mcmeta` file that cuts them in nine slices. For a 64 x 64 `window.png` with a border of 16 pixels, `window.png.mcmeta` is:

```json
{ "gui": { "scaling": { "type": "nine_slice", "width": 64, "height": 64, "border": 16 } } }
```

Minecraft's own sprites work too, and need no resource pack. This makes a window look like a vanilla one:

```json
{
  "textures": {
    "window": "minecraft:recipe_book/overlay_recipe",
    "section": "minecraft:recipe_book/overlay_recipe",
    "slot": "minecraft:container/slot",
    "button": "minecraft:widget/button",
    "button_hovered": "minecraft:widget/button_highlighted"
  },
  "text_colors": {
    "title": "#404040",
    "label": "#505050",
    "text": "#202020",
    "good": "#2E6A00",
    "average": "#8A4500",
    "bad": "#B00000"
  }
}
```

## For mods

A `TguiScreen` is skinned by its menu's id with nothing to do. A `TguiWindow` has no menu, so it can be skinned only if it overrides `windowId()`.
