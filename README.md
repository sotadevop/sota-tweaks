# SotaTweaks

Quality-of-life tweaks you can switch on and off one by one: a backpack, extra equipment slots, waypoints, chest
search, chosen enchanting and more. Mod for Minecraft: Java Edition.

## Requirements

- Minecraft: Java Edition 26.3
- Fabric Loader 0.19.5 or newer and Fabric API

## Install

1. Download the jar from the [latest release](../../releases/latest).
2. Put it into the `mods` folder together with [Fabric API](https://modrinth.com/mod/fabric-api).

Mod Menu is optional (a second way to open the settings), LambDynamicLights too (for the light slot's glow).
Remove the old Beta Menu and No Durability jars; the game refuses to start while they are installed alongside this one.

Singleplayer: the client is enough. Multiplayer: the server and every player need the mod, because of the Magic Mirror item and the extra inventory slots. The server uses its own config file.

## Features

Every feature can be switched on or off on its own. They are listed in the same tabs as in the settings.

### Inventory

- **Backpack:** New item, worn in its own equipment slot (unlocks once you have one). While worn, its 27 slots show as 3 extra rows under your inventory's main rows in every screen with your inventory (inventory, chests, shulker boxes, crafting table, furnaces, anvil, enchanting table, villagers, ...); the hotbar stays the bottom row. It counts as part of your inventory: shift-click works like from the inventory (a sword in the backpack goes into the enchanting table), Inventory Profiles Next treats it as player inventory, and the torch key, arrows, the Dimension Globe, the Whistle and the recipe book look in it too. When the inventory is full, picked-up items go into the backpack (option). Contents are stored in the item: taken off, everything stays inside; it drops on death as one item with its contents. Shulker boxes are allowed, backpacks inside a backpack are not. A sort button merges stacks and orders the contents. Shown on your back, hidden while you wear an elytra. Recipe: leather around a diamond, a chest under the diamond. On by default.
- **Equipment Slots:** Extra slots for things worn only for their effect, so the armor slots stay armor: **headgear** (turtle shell, carved pumpkin, mob heads; shown on the head instead of the helmet, effects work as if worn), **elytra** (glides, wears and shows its wings next to a chestplate), **totem** (saves you, used before a held totem) and **light** (exactly one torch or lantern, shown at the belt; it lights up the area if LambDynamicLights is installed). Each slot unlocks the first time you have an item for it. Right-click or shift-click puts items in; they drop on death unless kept. Each slot can be switched off; switched off, an item still in it can be taken out. Option: the elytra only opens with a set number of blocks of air below you, so small drops don't open it. On by default.
- **Chest Search:** A search field just above chests, barrels, shulker boxes, the ender chest and your own inventory (it also looks through the backpack) (outside the window, so it never covers buttons of mods like Inventory Profiles Next). Items in the container that don't match are dimmed. Options: also match enchantments (on), also look inside shulker boxes and bundles (on), remember the text for the next chest (on; an x next to the field clears it). Client only. On by default.
- **Torch Key:** A key (Controls, "Place Torch", unbound at first) that places a torch where you look without switching items. Takes torches (normal, soul, copper) from the inventory, held item and hotbar first; never the torch in the light slot, even if it is your last one. On by default.
- **Keep Inventory:** Keep items and experience on death, in every world. The world's own `keep_inventory` game rule is not changed. On by default.

### Items

- **No Durability:** Items never wear out (tools, weapons, armor, elytra, shields, ...), for players and mobs. Already damaged items keep their damage; repairing still works. On by default.
- **Dimension Globe:** New item: right-click to set waypoints at your position (name, an item as icon, a color) and travel to any of them for free, in every dimension. Tabs per dimension plus favorites, list or grid view, manual order, search. Recipe: planks in a helmet shape, a diamond in the middle, a stick below. On by default.
- **Whistle:** New item: lists all your animals (with their real look and name tag, starred ones first, sort by distance or animal, search) and calls the one you pick to you from anywhere, across dimensions. Each animal can get a home ("Set home here"); "Send home" sends it back, where it sits down. Recipe: iron nugget, stick and bone. On by default.
- **Magic Mirror:** New item. Right-click to teleport to your bed or charged respawn anchor, or world spawn if you have none. Works from every dimension, no cooldown, never used up. Recipe: 8 glass around a diamond. Switched off, the item and its recipe stay; right-clicking it just does nothing. On by default.
- **Perma Pearl:** New item: an ender pearl that never runs out. Throws a real ender pearl with the 1 second cooldown, but landing does no damage. Recipe: 8 ender pearls around a diamond. On by default.
- **Perma Rocket:** New item: a firework rocket for the elytra that never runs out, the same boost as a rocket with 3 gunpowder, 1 second apart. On the ground it launches you into the air, then jump to open the elytra. Recipe: 8 rockets around a diamond. On by default.
- **Map Wall:** Right-click a rectangle of item frames (wall or floor) with an empty map, pick the area, and every frame gets its map already drawn. Frames that already show the right part keep their map. To enlarge a wall, add frames and build it again. With 3D Maps: switch the whole wall between 3D and flat and set the start height. On by default.
- **Warding Stone:** New block (8 iron bars around a torch): no hostile mobs spawn in a box around it, including zombified piglins from nether portals, phantoms and pillager patrols. Spawners, spawn eggs and breeding still work. Right-click it to set how far the box reaches on each axis (0 to 128 blocks each way; an outline shows the box while the screen is open and while you hold a Warding Stone) and to pick a camouflage from a searchable list of full blocks. A camouflaged stone uses your resource pack's texture and is given away by a small engraved rune and/or a rare rune particle (setting "Camouflage Hint"). Broken stones keep their settings. On by default.

### World

- **Item Magnet:** Items and experience orbs near you fly to you. Options: strength (off to very strong), whether items you threw away come back. On by default.
- **Replant:** Saplings lying on the ground plant themselves after a few seconds (not next to another sapling, not ones you dropped). On by default.
- **Villager Restock:** How fast villagers refill sold-out trades: Vanilla, Fast (every 30 seconds while working) or Instant. Vanilla by default.
- **Sleep:** Beds work during the day too; while sleeping, choose to wake up in the morning or at night. Vanilla side effects stay (spawn point, phantoms, rain cleared when sleeping until morning). On by default.
- **Linked Doors & Gates:** Wooden doors in a row (double doors up to 5 wide), fence gates side by side or stacked (up to 5 wide and 5 high), and trapdoors in a row (also two-row hatches) open and close together. Shift + right-click with empty hands opens just the clicked one. Closed gate rows are drawn seamless (posts between gates hidden), with any resource pack whose gate model uses vanilla-like posts. Redstone-powered blocks are left alone. On by default.
- **Game Mode Key:** Vanilla's game mode switcher (F3 + F4) on one key (Controls, "Game Mode Switcher", unbound at first; also settable next to its switch): press to open it with the previous mode selected, press again for the next mode, it switches one second after the last press. Esc cancels, a click switches right away. Same permission as F3 + F4 (cheats or operator). Client only. On by default.
- **Hunger:** The hunger bar drains more slowly. Option: slider from 100% (vanilla) down to 0% (never hungry). On by default, at 100%.
- **Companions:** Animals you own (tamed wolves, cats, parrots, horses, donkeys, mules, llamas, camels, ...) don't die: they are saved with everything they have and come back next to you after a delay (slider, 0 to 30 minutes, default 5). Only a direct hit by you (melee) kills them for good; your arrows, lava, mobs, `/kill` etc. don't. If you're offline, they wait for you. On by default, 5 minutes.

### Enchanting

- **Chosen Enchanting:** The enchanting table lists every enchantment that fits the item (also treasure ones like Mending, no curses) and you pick one level, instead of three random offers. Bookshelves set the highest level: the table has 2 power per shelf (at least 8, 15 shelves = 30, like vanilla's top offer), and a level is available when its vanilla level requirement (capped at 30) fits that power, so 15 shelves allow every maximum level. Price like vanilla's offers: level I 1 level + 1 lapis, II 2 + 2, III and up 3 + 3, plus 1 level per enchantment already on the item; you also need vanilla's level requirement for that level (at most 30). One enchantment per visit; enchantments that don't go together stay blocked; an existing one can be raised. A book becomes an enchanted book. On by default.
- **Anvil:** Never "Too Expensive!": a repair or combination costs at most 39 levels, and the cost no longer rises each use. On by default.

### Look

- **Beta Menu:** Title screen, pause menu, options and world selection look like Beta 1.7.3: tiled dirt background, no blur, version text top left, no "Java Edition" badge. Option: original Beta dirt or the resource pack's dirt. On by default.
- **Multi-Select Worlds:** A "Select" button next to the world list's search field turns on select mode (inspired by Bedrock's multi-select): each world gets a vanilla checkbox, a click ticks it, Shift-click ticks a range. Ctrl-click or Shift-click also starts select mode from the normal list. Play, Edit and Re-Create are greyed out, and Delete becomes "Delete (n)": one confirmation listing the worlds, then each is deleted through vanilla's own delete call, so Delete Worlds To Trash moves them to the recycle bin. Only visible worlds count, so a search never deletes hidden ones. Esc or Cancel leaves select mode. The Delete key opens the same confirmation (for the ticked worlds in select mode, otherwise for the selected world); it never deletes without asking and does nothing while you type in the search field. Client only. On by default.
- **Appearance:** Not a switch but a settings page: what shows on your character. Gear (headgear, elytra wings, backpack, light, totem) can be hidden for everyone; armor pieces (helmet, chestplate, leggings, boots) only in your own view, others still see them. Only the look changes; everything keeps working, and the pumpkin overlay stays. The totem from the totem slot hangs on the left hip, the light on the right. Everything shown by default.

## Look and resource packs

The mod's own panels (backpack strip, equipment slot row, enchanting list) are drawn exactly like the game's windows: same outline, highlight, shadow and rounded corners as vanilla's container textures, slot frames copied from the inventory texture, game buttons for buttons. Their colors are read from the inventory texture that is active, so without a resource pack they look like Mojang drew them, and a pack that recolors the GUI recolors them too.

Supported packs get a tuned layout: with Recolourful Containers (detected by its name or author tag, and only when it provides the inventory texture) the equipment slots always form a row in the style of its armor panel, right above it, since the pack draws its crafting area above the offhand. Every other pack gets the vanilla shapes in its own colors.

Where the equipment slots go (setting "Position", default Auto), always sorted headgear, elytra, totem, light: Auto looks at the active inventory texture. If the space above the offhand is plain background (vanilla and most packs), the slots form a column there, headgear on top. That column has room for three; with all four slots unlocked they form the row above the armor instead. The other two choices force one layout. In creative they sit in a row right of the armor; the backpack's rows go between the main rows and the hotbar there too, and the window and its bottom tabs grow to fit.

CI tests both: plain vanilla, and Recolourful Containers GUI + HUD (DARK), which the screenshot job downloads at run time (it is all rights reserved, so it is never committed).

## Settings

Options, "SotaTweaks..." (no other mod needed), or with Mod Menu: Mods, SotaTweaks, Configure. The tweaks are sorted into tabs (Inventory, Items, World, Enchanting, Look), each with a short explanation. One switch per tweak, "Options..." for the tweaks that have more settings, and "Appearance..."; hover a switch for a description. Changes apply right away, also in a running world. Stored in `config/sotatweaks.json`.

The first start takes over the settings from the old `betamenu.json` and `nodurability.json`; a 1.0 config file is upgraded to the new layout.

## How it works

| Tweak | Hook |
|---|---|
| Beta Menu | `Screen` background methods, `TitleScreen` version text and fade-in, `LogoRenderer` badge (client only) |
| No Durability | `ItemStack.processDurabilityChange` (every kind of wear) |
| Hunger | `FoodData.addExhaustion` (every hunger cost) |
| Equipment Slots | Items stored as saved, synced player attachments (plus a saved "unlocked" flag per slot). Slot added to `InventoryMenu` (after all vanilla slots); `LivingEntity.canGlide` / `updateFallFlying` for gliding and wear; `WingsLayer` and `CapeLayer` for the wings; `Equippable.swapWithEquipmentSlot` for right-click; `Player.dropEquipment` for death; the creative slot packet's slot range. Headgear: `Player.turtleHelmetTick`, `LivingEntity.getVisibilityPercent` (mob_visibility), `Enderman.isBeingStaredBy`, the HUD camera overlay, the renderers' head item. Totem: `LivingEntity.checkTotemDeathProtection`. Light: an extra render layer on the player; LambDynamicLights' `lambdynlights:initializer` entrypoint registers the slot as a player light source |
| Torch Key | Key mapping and an empty client-to-server packet; the server does the ray cast (normal reach) and places through `BlockItem.place`, with the usual build permission checks |
| Backpack | Own item; contents in the vanilla `container` component. 27 slots added after all vanilla slots of `InventoryMenu` and every other menu with the player's inventory, backed by a working copy that is written into the worn item after each change; during vanilla shift-click logic the backpack slots are taken out of the slot list, so vanilla behaves as without them; `Inventory.add` overflow for pickups. Rows below: the screens' own textures; screens that work out their top from the screen height read an adjusted height. IPN: its per slot class "ignore" hint (optional compat mixin). Back layer draws the item's 3D model |
| Permanent Pearl | Own item; vanilla's ender pearl throw without using up the item, `use_cooldown` 1 s |
| Companions | Fabric `ALLOW_DEATH`: owned entity (`OwnableEntity` with an owner) saved to NBT and discarded instead of dying; waiting list stored as a persistent attachment on the Overworld; server tick brings it back next to the online owner |
| Chosen Enchanting | `EnchantmentMenu`: an extra synced data slot for the table's power (bookshelves); vanilla's offers are cleared after `slotsChanged`; a choice arrives as a menu button id (vanilla's own packet), is checked again on the server and applied like vanilla (`onEnchantmentPerformed`, lapis, stat, advancement, sound). `EnchantmentScreen`: the list panel, clicks and scrolling |
| Chest Search | `AbstractContainerScreen`: field added in `init`, dimming drawn after the slots, keys go to the field while it is focused. Drawing only, no packets |
| Multi-Select Worlds | `SelectWorldScreen`: button added to the search row in `init`, vanilla Delete hidden (not replaced) while "Delete (n)" sits in its place; `WorldListEntry` clicks and checkbox (vanilla `widget/checkbox*` sprites); ticked rows outlined like vanilla's selection outline; deletion like `WorldListEntry.doDeleteWorld` (`LevelStorageAccess.deleteLevel`, which Delete Worlds To Trash hooks) |
| Keep Inventory | The three places that read the `keep_inventory` game rule on death and respawn: `Player.dropEquipment`, `Player.getBaseExperienceReward`, `ServerPlayer.restoreFrom` |
| Magic Mirror | Own item; uses the game's respawn logic (`findRespawnPositionAndUseSpawnBlock`) without using up anchor charges |

All hooks wrap or adjust vanilla code instead of replacing it, and check their switch every time, so other mods hooking the same spots keep working.

## Note on the Beta dirt texture

`assets/sotatweaks/textures/gui/beta_dirt.png` is the dirt tile from Mojang's Beta 1.7.3 client (`terrain.png`), extracted from the official jar after checking its SHA-1 against Mojang's version manifest. It is a Mojang asset, which is why this repository is private and for personal use only.

## Other mods

Only Fabric API is required. Every other integration is optional: without that mod the feature it adds is simply missing. Integrations that reach into another mod's internal code (Inventory Profiles Next, 3D Maps, Delete Worlds To Trash) are checked at startup; if that mod changed, the log says so in one line starting with `[SotaTweaks]`, and the feature turns itself off instead of failing silently.

## StoryQuest

With [StoryQuest](https://github.com/sotadevop/story-quest) installed, the backpack and the extra equipment slots count as carried for its item quests, and a "SotaTweaks" questline with this mod's items appears. Both mods also work alone.

## Building from source

Every push to GitHub builds the jar and runs the tests (Actions tab, artifact `sota-tweaks`). Screenshots of every changed screen and the latest jar are pushed to the `ci-screenshots` branch. Locally: `./gradlew build`, output in `build/libs/`.

Requires Java 25.

## License

[GNU General Public License v3.0](LICENSE). You may use, change and share SotaTweaks, but any distributed version, including a modified one, must be released under the GPL-3.0 with its source code.
