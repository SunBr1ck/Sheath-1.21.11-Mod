# Sheathed (Fabric 1.21.11)

Craft a sheath for each kind of weapon, wear it anywhere on your body, and draw from it with a key.

## Build the jar

**With GitHub (nothing to install)**
1. Unzip this project and make a new GitHub repository.
2. Upload everything inside the folder, including the `.github` folder.
3. Open the **Actions** tab, wait for the green tick, click the run, and download **Sheathed-mod-jar**.

**On your PC:** install JDK 25, open a terminal in this folder and run `gradlew build` (`./gradlew build` on Mac/Linux).
The jar appears in `build/libs`.

Use `sheathed-1.0.0.jar`. The server and every player need it, plus Fabric API.

## Use it

- Right-click a sheath to wear it. You can wear one of each kind.
- **R** puts away the weapon you're holding, or draws the last one you used.
- **K** opens the positioning screen. Drag the character to turn it.
- Controls also has a separate draw key for each weapon type, unbound to start with.
- On death, sheaths and weapons drop unless `keepInventory` is on. Positions are remembered.

## Recipes

L = leather, I = iron ingot, S = string, . = empty

| Sword | Axe | Crossbow | Bow | Trident | Mace | Spear |
|---|---|---|---|---|---|---|
| `LIL` | `LSL` | `LIL` | `.LS` | `L.L` | `LIL` | `L..` |
| `LSL` | `LIL` | `SLS` | `L.S` | `SIS` | `S.S` | `SIS` |
| `.L.` | | `.L.` | `.LS` | `L.L` | | `..L` |

## Modded weapons

Weapons from other mods are matched by the words in their item ID (`battle_axe` counts as an axe, `katana` as a sword).
If one is missed, add its ID with a datapack file at `data/sheathed/tags/item/fits/<type>.json`:

```json
{ "values": ["somemod:some_weapon"] }
```

Types: `sword`, `axe`, `crossbow`, `bow`, `trident`, `mace`, `spear`.

## Items that must not be sheathed

Give the item this custom data and the mod will refuse it:

```
/give @s netherite_sword[custom_data={no_sheath:true}]
```
