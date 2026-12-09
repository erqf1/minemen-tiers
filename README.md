# Minemen Tiers

A Fabric client mod for Minecraft 1.21.11 that shows a player's [Minemen Club](https://minemen.club) PvP tier next to their name, with a small icon for the game mode the tier belongs to.

![Tab list entry with the overall tier](docs/tablist.png)
![Action bar after pressing F4](docs/hotkey.png)

*Screenshots from the automated client test (singleplayer, test data).*

- **Name tag and tab list.** `Steve ✦ HT3`: the tier sits after the name above the player's head and in the player list (Tab), in the colour Minemen Club uses for it.
- **Works with server name tags.** Minemen Club draws its own name tags with an entity riding the player, which hides the vanilla one. The mod appends the tier to that name tag (text display or armor stand) when it contains the player's name; if there is none it can use, it draws the tier as a small line above the head.
- **One key to switch the mode.** `F4` cycles through the modes, the action bar tells you which one is active. Rebind it under *Options → Controls → Key Binds → Minemen Tiers*; there is also an (unbound) key for the previous mode.
- **Best mode (default).** Shows the player's highest tier in any kit, with the icon of the kit it comes from. Most players are ranked in only one or two kits, so this is the mode where you see the most tiers.
- **Modern Practice (1.21) tiers** from the Season 1 ranked system, LT5 (lowest) up to HT1 (highest), for Overall, Sword, Mace, Crystal, Spear Mace, Diamond SMP, SMP, UHC, Cart, Netherite Potion, Diamond Potion, Axe and Shieldless UHC. Classic 1.8 practice is left out: it has no tiers.
- **`/minemen-tiers <name>`** lists every tier of a player in chat. **`/minemen-tiers`** shows the status: whether the mod is active on this server, how many lookups worked, and why names were not decorated.
- **No lag.** Lookups run in the background and are cached per player UUID. Nothing ever waits on the network while the game renders.
- **Every world.** Singleplayer, LAN worlds and any server: players are looked up by name, so offline-mode servers and bots named like a Minemen player get their tier too. Set `onlyOnMinemen` to `true` to keep it to Minemen Club.
- **Gentle on the website.** One request at a time, at most one every 0.75 s, and only for players you actually see. Results are kept for 15 minutes, unknown players for an hour. When the site answers with "too many requests", the mod pauses for a minute.

Icons are drawn from the game's own item textures, so they follow your resource pack.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.17 or newer for Minecraft 1.21.11 and [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download `minemen-tiers-<version>.jar` from the [Releases page](../../releases/latest).
3. Put it into the `mods` folder of your instance. In Prism Launcher: right-click the instance → *Folder* → `minecraft/mods` (or *Edit → Mods → Add file*).
4. Start the game and open any world or join any server, for example `minemen.club`.

## Settings

`config/minemen-tiers.json` is created on first start:

| Key | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Master switch |
| `onlyOnMinemen` | `false` | Only look players up on servers whose address contains `minemen` |
| `showInNametag` | `true` | Tier above the head |
| `showInTabList` | `true` | Tier in the player list |
| `prefix` | `false` | Put the tier in front of the name instead of after it |
| `tierAboveHead` | `true` | Draw the tier above the head when the server hides the name tag and its own tag can't take it |
| `mode` | `best` | Mode currently shown (changed by the hotkey) |

## Where the data comes from

Minemen Club has no public API for tiers. The mod reads the public player page `https://minemen.club/player/<name>/practice/modern`, the same page you see in the browser (allowed by the site's `robots.txt`). Requests carry the user agent `MinemenTiers-Mod/1.4`. If Minemen Club changes the page layout, the mod shows nothing instead of breaking. This is an unofficial mod and not affiliated with Minemen Club.

## Build

```
./gradlew build
```

The jar ends up in `build/libs/`. `./gradlew test` runs the unit tests. The client game test (`./gradlew runClientGameTest`) starts a real Minecraft client; CI runs it on a virtual display.

## License

[Apache License 2.0](LICENSE)
