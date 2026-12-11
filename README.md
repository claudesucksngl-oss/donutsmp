# Donut HUD (Fabric, Minecraft 26.3)

A client-side mod that adds DonutSMP-style:

- **Worth tooltips**: a green `$ 1.7K` line under the item's name when you hover it.
- **Sidebar scoreboard**: on the right side of the screen. It shows your name in small caps, then `$` money, `★` shards, `🗡` kills and `⌚` playtime.

Everything is editable in game, and your edits are saved to `config/donuthud.json`. That file can also be edited by hand.

## Build the jar

You need **Java 25** (for example Temurin 25 from adoptium.net).

```
cd donut-hud
./gradlew build          (Windows: gradlew.bat build)
```

The mod is at `build/libs/donut-hud-1.0.0+26.3.jar`. Put it in your `mods` folder with **Fabric Loader 0.20.1+** and **Fabric API** for 26.3.

There's another way, with no Java install: push this folder to a GitHub repo. The included workflow (`.github/workflows/build.yml`) builds the jar. You can download it from the run's *Artifacts*.

## Commands

The commands are client-side, and only you see them. They're named `dworth` / `dboard` so they don't clash with the server's own `/worth`.

| Command | What it does |
|---|---|
| `/dworth set 1.7K` | Sets the worth of the item in your hand |
| `/dworth item minecraft:diamond 120` | Sets the worth of any item |
| `/dworth remove [item]` | Removes a price (held item if none given) |
| `/dworth default 10` / `off` | Worth shown for items with no price |
| `/dworth stack true/false` | Multiplies by stack size (off by default) |
| `/dworth list` / `toggle` | Lists prices / turns tooltips on or off |
| `/dboard money 2.7B` | Also `shards`, `kills`, `playtime` (e.g. `/dboard playtime 11d 14h`) |
| `/dboard title <text>` / `reset` | Title line (defaults to your username) |
| `/dboard toggle` | Shows or hides the sidebar |
| `/dboard hideserver true/false` | Hides the server's own sidebar while yours is on (default true) |
| `/dboard smallcaps true/false` | Small-caps title on/off |

Numbers accept `1700`, `1.7K`, `2.5M`, `2.7B`, `1,500` and are displayed DonutSMP-style (`1.7K`, `2.7B`).
