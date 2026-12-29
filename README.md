<!-- main logo -->
[<img alt="Logo" src="src/main/resources/assets/enchanttweaker/icon.png" height="128" align="left">](https://github.com/adibarra/enchant-tweaker)

<!-- large badges -->
[<img alt="Download on Modrinth" src="https://github.com/adibarra/enchant-tweaker/assets/93070681/2fe57029-fbad-4e5f-8583-1ff1b300c18d" width="200"/>](https://modrinth.com/mod/e4Vpm1dD)
[<img alt="Fabric API" src="https://github.com/adibarra/enchant-tweaker/assets/93070681/0a730158-59ca-4cb0-a029-11337665328f" width="200"/>](https://modrinth.com/mod/P7dR8mSH)

<!-- badges -->
[<img alt="Modloader" src="https://img.shields.io/static/v1?color=00AF5C&amp;label=modloaders&amp;message=fabric/quilt&amp;style=for-the-badge"/>](https://fabricmc.net/use/installer)
[<img alt="Modrinth Downloads" src="https://img.shields.io/modrinth/dt/enchant-tweaker?color=00AF5C&amp;label=modrinth&amp;style=for-the-badge&amp;logo=modrinth"/>](https://modrinth.com/mod/e4Vpm1dD)



# Enchant Tweaker
Tweak many enchantment related mechanics while keeping the vanilla feel. Currently contains 202 configuration options.



## Installation
Client-side install is required for singleplayer (the integrated server runs in the client) and recommended for multiplayer when using visual quality-of-life tweaks such as Not Too Expensive and Shiny Names. On multiplayer servers, the client mod is optional unless those visual tweaks are desired.

|              | Client-Side  | Server-Side  |
|:------------:|:------------:|:------------:|
| Singleplayer | **Required** |     N/A      |
| Multiplayer  |   Optional   | **Required** |



## Configuration
Settings are stored in `config/enchant-tweaker.properties`. Install [Mod Menu](https://modrinth.com/mod/modmenu) to edit them from the Mods screen.

Editing settings from the title screen changes the config for all worlds. In a singleplayer world it only edits the settings that world uses. On a server, gameplay settings come from the server and are read-only, so use the `/et config` commands below instead (or edit the properties config file directly). Roman numerals, shiny names, and maximum level tooltips are client preferences and can be changed anytime.

Turning the entire mod on or off (`mod_enabled`) requires a restart. Everything else applies right away.

With REI or JEI installed, enchanted books in their item lists follow your max levels, leave out disabled enchantments, and update when the settings change.

### Per-World Settings
A world can have its own settings. In a singleplayer world, open the config screen and switch "All worlds" to "This world only", or run `/et world create`. This copies your current settings into `<world>/serverconfig/enchant-tweaker.properties`, and from then on that world uses its own copy. Changes to one don't affect the other.

To go back, switch to "All worlds" or run `/et world remove confirm`. This deletes the world's own settings.

Roman numerals, shiny names, and maximum level tooltips always follow the settings for all worlds. Setting `mod_enabled=false` in a world's own settings turns the mod off for just that world, with no restart. It can't turn the mod on if it was off when the game started.

On a dedicated server, the same file in the server's world folder works the same way.



## Commands
All commands use `/et` (or `/enchanttweaker`) and require operator permissions (cheats enabled in singleplayer).

<details>
<summary> View Commands </summary>

### /et
Points you to `/et help`.

### /et help
Shows every available command.

### /et reload
Reloads your settings after you edit the config file and updates connected players. Turning the entire mod on or off still requires a restart.

### /et config <key> [value]
Shows or changes a setting. Run it without a value to see the current value, or add a value to change it. Invalid values show a helpful error, and tab completion suggests available options. Use quotes for lists, like `/et config disable_enchantments "mending, example:frost"`, or `""` to clear one.

### /et config list [category] [page]
Shows settings by category. Add a category to view its settings, and a page number if the list is long. Use `all` to browse everything.

### /et config reset <key>|all
Resets one setting or every setting to its default value.

### /et diagnose
Helps troubleshoot settings that are not working. It shows disabled features, mod conflicts, anvil-repair status, and basic config file information, including whether a world uses its own settings.

### /et world [create|remove]
Shows whether this world uses its own settings or the settings for all worlds. `create` gives the world its own copy of the current settings. `remove confirm` deletes that copy and goes back to the settings for all worlds.

</details>



## Anvil Tweaks
Some small anvil related tweaks. Lightly alters the anvil's mechanics.

<details>
<summary> View Anvil Tweaks </summary>

### Cheap Names
Normally renaming an item will cost a similar amount of levels as adding an enchantment onto an item. Enabling this will force the cost for renaming items to always be one level. For those who don't enjoy spending nineteen levels to rename a pickaxe... again.

### Not Too Expensive
Normally once an item's enchant/repair cost reaches 40 levels you can no longer enchant or repair it. Enabling this tweak alters the "Too Expensive!" mechanic in the anvil changing the level it activates at to one of your choosing. Client-side install will hide the "Too Expensive!" message. Otherwise, it will still appear but will not prevent the action.

### Prior Work is Cheaper
Normally when enchanting/repairing an item, each operation will double the cost of the next action. Enabling this tweak will let you customize the penalty.

### Prior Work is Free
Normally when enchanting/repairing an item, each operation will double the cost of the next action. Enabling this tweak removes the prior work penalty from anvil costs.

### Sturdy Anvils
Normally an anvil has a 12% (0.12) chance to take damage when used. Enabling this tweak will let you customize the damage chance.

### Anvil Repair
Allows repairing damaged anvils by sneaking and right-clicking with iron. Each repair reverses one degradation step (damaged -> chipped -> pristine) and consumes `anvil_repair_ingot_cost` iron ingots (default 9). Iron blocks are also accepted when the cost is a multiple of 9 (1 block = 9 ingots). Set the cost to 0 to disable.

</details>



## Enhanced Enchantments
Some vanilla enchantments tweaked to scale better. Some of these require the enchantment's max level to be increased to take full advantage of the tweak.

<details>
<summary> View Enhanced Enchantments </summary>

### More Binding
Enabling this tweak will allow Curse of Binding to scale with enchantment level. Higher levels will decrease the chance of the item dropping on death. Binding I keeps vanilla's behavior, and each level after adds 10% retention by default, reaching 100% at Binding XI. Formula: `Drop Chance = clamp(1.0 - step * (bindingLevel - 1), 0, 1)`. The step is configurable (default 0.1).

### More Blast Protection
Enabling this tweak will replace the additive blast protection knockback formula with multiplicative scaling. Formula: `Knockback = knockback * base^level`. The base is configurable from 0 to 1 (default 0.85, meaning 15% reduction per level).

### More Channeling
Enabling this tweak will allow Channeling to scale with enchantment level. Channeling I only works during thunderstorms. Channeling II will allow Channeling to work during rain. No scaling for higher levels.

### More Fire Protection
Enabling this tweak will replace the additive fire protection duration formula with multiplicative scaling. Formula: `Duration = duration * base^level`. The base is configurable from 0 to 1 (default 0.85, meaning 15% reduction per level).

### More Flame
Enabling this tweak will allow Flame to scale with enchantment level. Flame I lasts 5 seconds. Each additional level adds extra burn time. Continues scaling for higher levels subject to a safety cap. Formula: `Burn Duration = 5 + per_level * (flameLevel - 1)`. The per-level increment is configurable (default 2).

### More Infinity
**Overrides BowInfinityFix.** Enabling this tweak will allow Infinity to scale with enchantment level. Lets bows with Infinity have a chance at shooting without consuming an arrow. Continues scaling for higher levels (capped at 100% chance). Formula: `Free Arrow Chance = pct * infinityLevel`. The per-level percentage is configurable (default 0.03, meaning +3% per level).

### More Looting
Enabling this tweak will make Looting also increase XP drops from mob kills. Higher Looting levels give more bonus XP. Formula: `XP = xp * (1.0 + lootingLevel * multiplier)`. The multiplier is configurable (default 0.5, meaning +50% XP per Looting level).

### More Mending
Enabling this tweak will allow Mending to scale with enchantment level. Mending II is the same as vanilla Mending. Mending I has ~10% XP efficiency loss and Mending III has ~10% XP efficiency gain. Formula: `Repair Cost = clamp(0.6 - step * mendingLevel, floor, 0.6)`. Both step (default 0.05) and floor (default 0.1) are configurable.

### More Multishot
Enabling this tweak will allow Multishot to scale with enchantment level. Each additional level adds extra arrows to the shot. Crossbows take damage for **each** Multishot arrow shot. Continues scaling for higher levels up to 256 projectiles. Formula: `Arrow Count = multishotLevel * per_level + 1`. The per-level increment is configurable (default 2).

### More Protection
Enabling this tweak will replace the additive EPF protection formula, and its 20 EPF cap, with multiplicative scaling. Formula: `Damage = damage * base^epf`. The base is configurable from 0 to 1 (default 0.96, meaning 4% reduction per EPF point).

</details>



## Other Tweaks
Some small tweaks that don't fit into the other categories. These are some of the more popular ones.

<details>
<summary> View Other Tweaks </summary>

### Axes are Not Tools
Normally axes are treated as tools when used in combat. This causes them to take double durability damage when they are used in combat. Enabling this tweak removes the double durability damage penalty.

### Axe Weapons
Allow the addition of some weapon enchantments that normally can not be added onto axes. Enabling this tweak allows you to add the following enchantments to axes: Fire Aspect, Knockback, and Looting.

### Better Mending
Normally Mending will only repair an item if it is being held or worn by the player. Enabling this tweak will allow Mending to be more flexible with what it can repair. Mending order: Main-Hand -> Off-Hand -> Armor -> Hotbar -> Inventory.

### Bow Infinity Fix
Normally even though you have Infinity on a bow, you need to have arrows in your inventory to shoot. Enabling this tweak will allow you to shoot arrows without having them in your inventory.

### Bow Looting
Normally Looting can only be applied to swords. Enabling this tweak allows Looting to be applied to bows and crossbows.

### Compatible Enchantments
Allow chosen pairs of enchantments to go on the same item even though they normally can not be added together. List each pair as two enchantment IDs joined by a plus sign, separated by commas (e.g. `sharpness+smite, silk_touch+fortune`). A pair works in either order.

### Disable Enchantments
Prevent specific enchantments from appearing in enchanting tables, loot, villager trades, and anvils. Provide a comma-separated list of enchantment IDs to disable (e.g. `sharpness,mending,example:frost`). Disabled enchantments cannot be traded at all.

Datapacks can also disable enchantments by adding them to the `enchanttweaker:disabled` tag, even when this option is off. Put the list in `data/enchanttweaker/tags/enchantment/disabled.json`, for example `{"values": ["minecraft:mending"]}`.

### Enforce on Existing Items
Items that already have a disabled enchantment, or a level above its maximum, act as if the enchantment is gone or at its maximum. The items themselves are not changed, so turning this off restores them. Off by default.

### Free Lunge
Normally Lunge uses hunger and stops working when your food is low. Enabling this tweak lets it work without using or needing any food.

### God Armor
Allow the combination of damage negation enchantments that normally can not be added together. Enabling this tweak allows you to combine the following enchantments: Protection, Blast Protection, Fire Protection, and Projectile Protection.

### God Weapons
Allow the combination of damage enhancement enchantments that normally can not be added together. Enabling this tweak allows you to combine the following enchantments: Sharpness, Smite, and Bane of Arthropods.

### Grindstone Disenchanting
Extract enchantments from items into books using a grindstone. Place an enchanted item and a regular book in the grindstone to transfer all non-curse enchantments to the book. Also supports splitting: place a multi-enchantment book and a regular book to split off the top enchantment. Curses can be split off books, but stay on other items unless Grindstone Curse Removal is on. You can set a level cost for each enchantment moved (`grindstone_disenchant_cost`, free by default). Optionally keeps the clean item in your inventory (`grindstone_disenchant_keep_item`).

### Grindstone Curse Removal
Normally curses can not be removed. Enabling this tweak lets the grindstone remove them for a level cost per curse (`grindstone_curse_cost`, 5 by default). The grindstone shows the cost. The levels are taken when you take the item, and you can't take it without enough levels. The grindstone gives no XP for that item.

### Infinite Mending
Normally you need to choose between having either Mending or Infinity. Enabling this tweak allows both enchantments to coexist.

### Loyal Void Tridents
Normally tridents enchanted with Loyalty will be lost if thrown into the void. Enabling this tweak will allow those tridents to return to the player.

### Mace Weapons
Allow the addition of some weapon enchantments that normally can not be added to maces. Enabling this tweak allows you to add the following enchantments to maces: Sharpness, Knockback, and Looting.

### Multishot Piercing
Normally you need to choose between having either Multishot or Piercing. Enabling this tweak allows both enchantments to coexist.

### No Lunge Backlash
Normally your spear will take damage each time Lunge launches you. Enabling this tweak will prevent your spear from taking damage from the enchantment. Hitting something still wears it down.

### No Mending + Unbreaking
Normally Mending and Unbreaking can coexist on the same item. Enabling this tweak makes them mutually exclusive.

### No Soul Speed Backlash
Normally boots will take damage when walking on soul sand with Soul Speed. Enabling this tweak will prevent your boots from taking damage from the enchantment.

### No Thorns Backlash
Normally armor will take damage when Thorns is triggered. Enabling this tweak will prevent your armor from taking damage from the enchantment.

### Protection Bypass
Normally all damage types are reduced by the Protection enchantment. Enabling this tweak allows specific damage types to bypass Protection entirely. Provide a comma-separated list of damage type IDs (e.g. `magic,thorns,wither`). Modded damage types are also supported.

### Roman Numerals
Vanilla only displays enchantment levels I through X (1-10). Enabling this tweak generates Roman numeral names for all levels above X (e.g. Sharpness XI, Protection XV). Client-side installation is required for this tweak. Enabled by default.

### Maximum Level Tooltips
Item tooltips show each enchantment's maximum level (e.g. Sharpness III / V), including caps changed by the server, and mark enchantments that can no longer be obtained. With Enforce on Existing Items, levels above the cap are marked as capped. Enchantments that only have one level are left alone. Client-side installation is required for this tweak. Enabled by default.

### Shiny Max Enchantment Names
Normally everyone knows what the max level for an enchantment is, but what about now? Enabling this tweak will color the name of enchantments at max level to be yellow. Client-side installation is required for this tweak.

### Trident Weapons
Allow the addition of some weapon enchantments that normally can not be added to tridents. Enabling this tweak allows you to add the following enchantments to tridents: Sharpness, Smite, Bane of Arthropods, Fire Aspect, Knockback, and Looting.

### XP Scaling
Replace vanilla's tiered XP-per-level formula with a configurable linear curve: `XP per level = base + step * currentLevel`. Both base (default 7) and step (default 2) are configurable. The defaults match vanilla's first tier and continue linearly.

</details>



## Villager Trade Limits
Control enchantment trade availability for villagers. Limit how many times enchantment trades can be used and whether they restock. Only affects trades that sell enchanted items (books, tools, weapons, armor). Non-enchantment trades are never affected.

<details>
<summary> View Villager Trade Limits </summary>

### Global Settings
Set `enchant_trade_max_uses` to limit all enchantment trades globally (-1 = vanilla). Toggle `enchant_trade_restock` to control whether trades restock. Add enchantment IDs to `enchant_trade_no_restock` (comma-separated) to prevent specific trades from restocking.

### Per-Enchantment Overrides
Override max uses for individual enchantment trades with `trade_<enchantment>` keys, such as `trade_sharpness` or `trade_example:frost` for modded enchantments. Accepted values: -1 (use global default), 0 (disable trade entirely), 1+ (custom max uses). When a trade sells multiple enchantments (e.g. enchanted tools), the most restrictive limit wins.

### Book Prices
Change what librarians charge for enchanted books with `book_price_enabled`. `book_price_multiplier` scales the vanilla price and `book_price_max` sets the most a book can cost, up to 64 emeralds. Only new trades are affected.

### Librarian Books
Choose which enchanted books librarians can sell with `librarian_books_enabled`, and list the enchantment IDs in `librarian_books` (e.g. `mending,soul_speed,swift_sneak`). You can include enchantments villagers never sell. Levels stay random, treasure books still cost double, and disabled enchantments are never sold. Only new trades are affected.

</details>



## Enchantment Rarity
Change how often each vanilla enchantment is picked by enchanting tables, fishing, and mob gear. Enable `enchant_weights_enabled` and set `weight_<enchantment>`, such as `weight_silk_touch=5` or `weight_unbreaking=20`. Accepted values: -1 (vanilla), 0 (never picked there), 1-100 (higher is more common). Vanilla uses 10 for common, 5 for uncommon, 2 for rare, and 1 for very rare enchantments.



## Modify Max Enchantment Levels
Tweak the max level for individual enchantments. Not all vanilla enchantments scale by default, some have capped effects at certain levels. For example: Protection 255 would still be affected by vanilla's 20 EPF cap despite going far above it. To avoid these limits you can enable a tweak from the 'Enhanced Enchantments' section (if available).

Enchanting tables normally can't reach raised levels. Enable `capmod_table_levels` to scale their rolls up to your new max (e.g. with Sharpness set to 10, a roll of IV becomes VIII). Loot, mob gear, and villager trades aren't affected by this setting, but librarian books and some loot already use raised levels.

<details>
<summary> View Suggested Custom Enchantment Levels </summary>

### Armor Enchantments:
|      Enchantment      | Max Level |
|:---------------------:|:---------:|
|     Aqua Affinity     |     1     |
|   Blast Protection    |    10     |
|     Depth Strider     |     3     |
|    Feather Falling    |     7     |
|    Fire Protection    |    10     |
|     Frost Walker      |     2     |
| Projectile Protection |    10     |
|      Protection       |    10     |
|      Respiration      |    10     |
|      Soul Speed       |     5     |
|      Swift Sneak      |     4     |
|        Thorns         |     5     |

### Curse Enchantments:
|      Enchantment      | Max Level |
|:---------------------:|:---------:|
|     Binding Curse     |     1     |
|    Vanishing Curse    |     1     |

### Melee Enchantments:
|      Enchantment      | Max Level |
|:---------------------:|:---------:|
|  Bane of Arthropods   |    10     |
|      Fire Aspect      |     3     |
|       Impaling        |     5     |
|       Knockback       |     2     |
|        Looting        |     5     |
|       Sharpness       |    10     |
|         Smite         |    10     |
|     Sweeping Edge     |     5     |

### Ranged Enchantments:
|      Enchantment      | Max Level |
|:---------------------:|:---------:|
|      Channeling       |     2     |
|         Flame         |     2     |
|       Infinity        |     1     |
|        Loyalty        |     5     |
|       Multishot       |     3     |
|       Piercing        |     5     |
|         Power         |    10     |
|         Punch         |     2     |
|     Quick Charge      |     3     |
|        Riptide        |     3     |

### Tool Enchantments:
|      Enchantment      | Max Level |
|:---------------------:|:---------:|
|      Efficiency       |    10     |
|        Fortune        |     5     |
|         Lure          |     3     |
|    Luck of the Sea    |     5     |
|        Mending        |     3     |
|      Silk Touch       |     1     |
|      Unbreaking       |    10     |

</details>
