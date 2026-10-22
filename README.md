# Sota Tweaks

Fabric mod for Minecraft 26.3 that bundles my tweaks. Each one can be switched on or off on its own. Personal project.

| Tweak | What it does | Default |
|---|---|---|
| Beta Menu | Title screen, pause menu, options and world selection look like Beta 1.7.3: tiled dirt background, no blur, version text top left, no "Java Edition" badge. Option: original Beta dirt or the resource pack's dirt. | On |
| No Durability | Items never wear out (tools, weapons, armor, elytra, shields, ...), for players and mobs. Already damaged items keep their damage; repairing still works. | On |
| Hunger | The hunger bar drains more slowly. Option: slider from 100% (vanilla) down to 0% (never hungry). | On, 100% |
| Elytra Slot | An extra inventory slot (above the offhand, or above the armor if a resource pack fills that spot; in creative, right of the armor) for an elytra, so you can wear it together with a chestplate. Right-click an elytra or shift-click it to put it there. Glides, wears, shows its wings and drops on death like a normal elytra. Switched off: you can't glide with it, but you can still take it out. | On |
| Magic Mirror | New item. Right-click to teleport to your bed or charged respawn anchor, or world spawn if you have none. Works from every dimension, no cooldown, never used up. Recipe: 8 glass around a diamond. | On |
| Keep Inventory | Keep items and experience on death, in every world. The world's own `keep_inventory` game rule is not changed. | On |

Switching the Magic Mirror off keeps the item and its recipe; right-clicking it just does nothing.

## Elytra slot and resource packs

The slot's frame is never drawn with fixed colors. It is copied from the inventory texture that is active, so it looks like vanilla without a resource pack and takes on a pack's style with one. Nothing checks for a particular pack or mod.

Where the slot goes (setting "Position", default Auto): Auto looks at the active inventory texture. If the spot above the offhand is plain background (vanilla and most packs), the slot goes there and continues the offhand's surroundings upward. If a pack draws something there (Recolourful Containers, for example), the slot goes just above the armor column and uses the game's slot sprite, which packs restyle too. The other two choices force one position.

CI tests both: plain vanilla, and Recolourful Containers GUI + HUD (DARK), which the screenshot job downloads at run time (it is all rights reserved, so it is never committed).

## Settings

With Mod Menu installed: Mods, Sota Tweaks, Configure. One switch per tweak, "Options..." for the tweaks that have more settings (Beta Menu, Hunger, Elytra Slot); hover a switch for a description. Changes apply right away, also in a running world. Stored in `config/sotatweaks.json`.

The first start takes over the settings from the old `betamenu.json` and `nodurability.json`; a 1.0 config file is upgraded to the new layout.

## Install

Put the jar into the `mods` folder together with Fabric API. Mod Menu is optional (for the settings screen).
Remove the old Beta Menu and No Durability jars; the game refuses to start while they are installed alongside this one.

Singleplayer: the client is enough. Multiplayer: the server and every player need the mod, because of the Magic Mirror item and the extra inventory slot. The server uses its own config file.

## Build

Every push to GitHub builds the jar and runs the tests (Actions tab, artifact `sota-tweaks`). Screenshots of every changed screen and the latest jar are pushed to the `ci-screenshots` branch. Locally: `./gradlew build`, output in `build/libs/`.

Requires Java 25.

## How it works

| Tweak | Hook |
|---|---|
| Beta Menu | `Screen` background methods, `TitleScreen` version text and fade-in, `LogoRenderer` badge (client only) |
| No Durability | `ItemStack.processDurabilityChange` (every kind of wear) |
| Hunger | `FoodData.addExhaustion` (every hunger cost) |
| Elytra Slot | Item stored as a saved, synced player attachment. Slot added to `InventoryMenu` (after all vanilla slots); `LivingEntity.canGlide` / `updateFallFlying` for gliding and wear; `WingsLayer` and `CapeLayer` for the wings; `Equippable.swapWithEquipmentSlot` for right-click; `Player.dropEquipment` for death; the creative slot packet's slot range |
| Keep Inventory | The three places that read the `keep_inventory` game rule on death and respawn: `Player.dropEquipment`, `Player.getBaseExperienceReward`, `ServerPlayer.restoreFrom` |
| Magic Mirror | Own item; uses the game's respawn logic (`findRespawnPositionAndUseSpawnBlock`) without using up anchor charges |

All hooks wrap or adjust vanilla code instead of replacing it, and check their switch every time, so other mods hooking the same spots keep working.

## Note on the Beta dirt texture

`assets/sotatweaks/textures/gui/beta_dirt.png` is the dirt tile from Mojang's Beta 1.7.3 client (`terrain.png`), extracted from the official jar after checking its SHA-1 against Mojang's version manifest. It is a Mojang asset, which is why this repository is private and for personal use only.
