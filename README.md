![Vibecode](docs/banner.png)

# Vibecode

**A modern client for Minecraft 1.21.11 (Fabric).**

Vibecode is a client-side mod built around one idea: the interface should feel like it belongs in 2026.
Rounded panels, a smooth custom font, spring animations and an overlay that stays readable in any
fight — plus the quality-of-life modules you actually use.

[![Build](https://github.com/YoLexpi/Vibecode-Client/actions/workflows/build.yml/badge.svg)](https://github.com/YoLexpi/Vibecode-Client/actions/workflows/build.yml)

---

## Screenshots

| Mod menu | Module settings |
| --- | --- |
| ![Mod menu](docs/preview/clickgui-visual.png) | ![Settings](docs/preview/clickgui-settings.png) |

| HUD category | In-game overlay |
| --- | --- |
| ![HUD category](docs/preview/clickgui-hud.png) | ![HUD](docs/preview/hud.png) |

| HUD editor — drag anything, it stays there | Starred modules |
| --- | --- |
| ![HUD editor](docs/preview/hud-editor.png) | ![Starred](docs/preview/clickgui-starred.png) |

| Appearance — six accent themes, HUD opacity and scale | HUD at 130% | Search — results from every category |
| --- | --- | --- |
| ![Appearance](docs/preview/clickgui-appearance.png) | ![Scaled HUD](docs/preview/hud-large.png) | ![Search](docs/preview/clickgui-search.png) |

| Profiles — save and switch whole setups | Keybinds — every key in one list | Waypoints — saved places |
| --- | --- | --- |
| ![Profiles](docs/preview/clickgui-profiles.png) | ![Keybinds](docs/preview/clickgui-keybinds.png) | ![Waypoints](docs/preview/clickgui-waypoints.png) |

---

## Why Vibecode

- **A real custom font.** Inter is pre-rendered into smooth atlases (11 sizes, two weights) and drawn
  as textured quads, so nothing in the client uses Minecraft's pixel font.
- **Proper rounded corners.** Antialiased corner sprites generated at 4× resolution — no blocky
  corners, no shader hacks.
- **No text overflow.** Every label is measured against its own box and truncated with an ellipsis,
  so module names and descriptions always stay inside their rows.
- **A menu that feels like a launcher, not a cheat sheet.** Categories sit in a sidebar with a search
  field, every mod is one calm row with a switch, and settings open on their own page. Search ranks
  the best match first, accepts words in any order, looks at names, descriptions and categories, and
  every result carries a small category tag. Press `/` to jump into the field and Enter to open the
  top result. No neon cards, no wall of gradients.
- **A HUD you can move.** Open the HUD category, press the drag icon and drag any element. Edges snap,
  positions are saved as screen fractions, and a single click resets the layout. Elements carry their
  own options too: keystrokes can show a shift row plus mouse CPS (buttons light up while held),
  armour prints durability percentages and frames anything about to break, and potion status can list
  only buffs or only debuffs. Holding the zoom key shows its strength under the crosshair. A faint dot
  grid and centre lines in the editor make alignment easy.
- **Know where you are going.** A compass strip at the top of the screen scrolls with your heading:
  cardinal ticks every 15°, a fixed centre marker and your exact degree number in a chip. The Facing
  pill shows the same heading in short form for a tighter layout.
- **Know what you are fighting.** Target HUD reads the entity under your crosshair — name, health
  number, a gradient health bar with absorption drawn as a second segment, and the distance. It only
  appears when something is actually in front of you, and the HUD editor shows a sample so you can
  place it without hunting a mob.
- **The information a client should have.** Server Info prints the address and how many players are
  online, Potion Status flashes a red halo around the whole card when any effect has five seconds
  left, and the Module List is a compact right-aligned array of everything you have turned on.
- **More numbers, less guessing.** The FPS pill carries a 2.4-second sparkline, Memory shows how much
  of the Java heap is in use, Biome names the place you stand in readable words (not `cherry_grove`),
  and Reach prints the exact distance to the entity under your crosshair.
- **Never lose a spot again.** Waypoints stores named places with their dimension. The HUD chip shows
  the nearest one with its distance and compass bearing, the **Places** manager copies a chat-ready
  line with one click, and your last death is marked automatically with the distance back to it.
- **Know your run.** Session Stats counts playtime and distance walked (teleports are ignored), the
  Combo Counter keeps a streak alive for four seconds between hits, and the Item Counter tallies the
  stack that keeps you alive — totems, pearls, gapples, arrows or blocks — and stays hidden at zero.
- **Portal maths, done.** Nether Coords shows the overworld position divided by eight while you are
  in the Nether, and the multiplied position while you are in the overworld, so a portal trip does
  not need a calculator.
- **Small things that win fights.** Auto Tool swaps to the fastest hotbar tool the moment you swing,
  Auto Respawn clicks through the death screen, FPS Boost strips clouds, particles and entity
  shadows, Custom FOV locks a field of view, and Clean HUD hides the vanilla overlay entirely.
- **Every key in one place.** The **Keys** button in the footer opens a keybind manager that lists
  every module A–Z. Click a row, press the new key, and it saves instantly; the small X (or Esc)
  clears a bind. Binds used by more than one module turn amber and name the other module, and the
  footer counts them, so a clash is fixed before it costs a fight.
- **Size it to your screen.** One slider scales the whole overlay from 80% to 145% — chips, text,
  spacing and toasts grow together, while every element keeps the position you gave it. The potion
  card drops its least urgent rows on a tall scale instead of colliding with the pills above it.
- **Setups in one click.** Profiles save everything at once — modules, their settings, keybinds,
  starred modules, the HUD layout, theme and HUD look — so you can jump between PvP, building and
  recording layouts without touching a slider twice.
- **Star what you use.** Tap the star on a module's settings page and it jumps to the top of its
  category and into the **Starred** view, one click from the header.
- **Tune without hunting.** A small accent dot marks any option that differs from its default.
  Right-click that option to reset just that one value, or use the footer Reset to restore the whole
  module. Every change still saves the moment you make it.
- **Make it yours.** Six accent themes recolour the whole client at once — menu, HUD, toggles and
  toasts. The same page sets how solid the HUD chips are, how large the overlay is drawn and whether
  toggles show a notification.
- **Effects at a glance.** Potion Status lists every active effect with its level and a live timer,
  tinted by whether it helps or hurts, soonest to expire on top. Timers turn amber under 30 seconds
  and pulse red under five, the expiring row is washed behind and the whole card gains a pulsing red
  halo — no vanilla inventory pause needed.
- **Feedback, not noise.** Toggling a module slides in a small card bottom-right; hovering a clipped
  label or a control explains it in a tooltip instead of overlapping the next card.
- **Lightweight.** Client side only, no background services, no config server; the jar is about
  1.2 MB, most of it the pre-rendered font atlases.

## Modules

| Visual | HUD | Movement | Misc |
| --- | --- | --- | --- |
| Fullbright | Watermark | Toggle Sprint | Copy Coords |
| Zoom (hold `C`) | FPS Display + graph | Toggle Sneak | Smooth Camera |
| No View Bobbing | Coordinates | Auto Jump | Auto Respawn |
| No Hurt Cam | Nether Coords | | Auto Tool |
| FPS Boost | Facing | | Clean HUD |
| Custom FOV | Compass Bar | | |
| | Target HUD | | |
| | Server Info | | |
| | Biome | | |
| | Reach | | |
| | Memory | | |
| | Module List | | |
| | CPS Display | | |
| | Ping | | |
| | Speedometer | | |
| | World Clock | | |
| | Keystrokes | | |
| | Armor Status | | |
| | Potion Status | | |
| | Waypoint | | |
| | Item Counter | | |
| | Combo Counter | | |
| | Death Marker | | |
| | Session Stats | | |
| | Custom Crosshair | | |

Every module has settings (sliders, switches, modes, keybinds) and remembers them between sessions.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for **Minecraft 1.21.11**.
2. Drop [Fabric API](https://modrinth.com/mod/fabric-api) into your `mods` folder.
3. Drop `vibecode-<version>.jar` into `mods`.
4. Launch the game and press **Right Shift**.

## Default keys

| Action | Key |
| --- | --- |
| Open / close menu | `Right Shift` |
| Zoom (hold) | `C` |
| Copy coordinates | `J` |

All keybinds can be changed in the menu (**Keys** in the footer, or module → settings → Keybind) or in
Minecraft's controls.

## Config

Everything is stored in `.minecraft/config/vibecode.properties` as plain text, so profiles are easy to
copy, share or version. HUD positions live in the same file as `hud.<element>.x` / `hud.<element>.y`
fractions of the screen, so a dragged layout survives GUI-scale and window-size changes. The accent
theme is `ui.accent` (index into the palette list), HUD opacity is `ui.hudOpacity`, the overlay size
multiplier is `ui.hudScale` (0.8–1.45, snapped to 5%) and the toggle notifications switch is
`ui.toasts`. Waypoints are stored as `waypoint.<name>` with their coordinates and dimension, and the
last death is `death.*`; both stay out of profiles so a PvP setup never carries another world's
coordinates with it.

Profiles are the same properties file stored under `config/vibecode/profiles/<name>.properties`, so
they can be copied between installs or into a repository. Save one from **Appearance → Profiles**, or
write the file by hand; the menu lists whatever is in that folder.

## Build from source

The project uses Gradle with Fabric Loom. Building needs **JDK 25** for the toolchain (the mod itself
targets Java 21, which is what Minecraft 1.21.11 runs on).

```bash
./gradlew build
# jar: build/libs/vibecode-<version>.jar
```

Artifacts are produced automatically by GitHub Actions on every push, and a tagged push (`v1.0.0`)
creates a GitHub release with the jar attached.

### Regenerating assets

```bash
python3 tools/gen_font.py   # font atlases + icon set -> src/main/resources/assets/vibecode/font
python3 tools/gen_ui.py     # corner sprites, icon, banner
python3 tools/icon_sheet.py # icon legibility contact sheet
```

Requires Pillow and the Inter variable font (see `tools/gen_font.py` for the path).

### Previewing the UI without launching the game

The interface core (`ui/`, `core/`) has no Minecraft imports, so it can be rendered headlessly:

```bash
javac -d /tmp/preview $(find src/main/java/dev/vibecode/core src/main/java/dev/vibecode/ui -name '*.java') tools/preview/Preview.java
java -cp /tmp/preview Preview .
# writes docs/preview/*.png
```

## Notes

- Client-side only: modules like Fullbright, Zoom and Custom Crosshair work on any server.
- Some servers restrict client mods; check their rules before use.

## Credits

- Font: [Inter](https://rsms.me/inter/) by Rasmus Andersson, SIL OFL 1.1.
- Built with [Fabric](https://fabricmc.net/).
- Interface, modules and tooling by the Vibecode project.

## License

MIT — see [LICENSE](LICENSE).
