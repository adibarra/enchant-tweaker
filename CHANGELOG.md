# Changelog

## 1.7.0

### Added

- Add option for Sharpness, Knockback, and Looting on maces (`mace_weapons`)
- Add option to stop Lunge from wearing down spears (`no_lunge_backlash`)
- Add option for Lunge to work without using hunger (`free_lunge`)
- Add option to choose which books librarians sell (`librarian_books_enabled`)

### Fixed

- Fix disabled enchantments still appearing on trial chamber loot and mob gear
- Fix fish never biting with Lure VI and above
- Fix Quick Charge description saying crossbows can't load above level V

## 1.6.1

### Added

- Add maximum level, rarity, and villager trade settings for Density, Breach, Wind Burst, and Lunge

### Fixed

- Fix God Weapons not combining Density and Breach with other damage enchantments

## 1.6.0

### Added

- Add Mod Menu config screen with category tabs, search, sliders, an ID picker, presets, resets, and undo
- Show maximum enchantment levels and unobtainable enchantments in item tooltips (`max_level_tooltips`)
- Add option to enforce caps and disabled enchantments on existing items (`enforce_existing`)
- Sync server gameplay settings to clients on join, reload, and config change
- Add `/et config list`, `/et config reset`, and `/et diagnose`
- Add per-world settings, from the config screen or `/et world`
- Add tab-completion and validation to `/et config`
- Keep `/et` commands available when the mod is disabled at startup
- Add anvil repair with iron (`anvil_repair`)
- Add grindstone disenchanting into books (`grindstone_disenchant`)
- Add grindstone curse removal for a level cost (`grindstone_remove_curses`)
- Add linear XP scaling (`xp_scaling`)
- Add per-enchantment villager trade limits (`villager_trade_limits`)
- Add librarian book price multiplier and maximum (`book_price_enabled`)
- Add option for enchanting tables to roll raised max levels (`capmod_table_levels`)
- Add per-enchantment rarity for enchanting tables and enchanted loot (`enchant_weights_enabled`)
- Add list of enchantment pairs that can be combined (`compatible_enchantments_enabled`)
- Add enchantment disabling (`disable_enchantments_enabled`)
- Add `#enchanttweaker:disabled` enchantment tag for datapacks
- Show max levels and disabled enchantments in REI and JEI
- Add multiplicative Protection, Fire Protection, and Blast Protection scaling
- Add per-damage-type Protection bypass (`protection_bypass_enabled`)
- Add configurable free-arrow rate for More Infinity (`more_infinity_pct`)
- Add Looting XP boost (`more_looting`)
- Add Mending/Unbreaking incompatibility toggle (`no_mending_unbreaking`)
- Allow Looting on bows and crossbows (`bow_looting`)
- Show Roman numerals above level X (`roman_numerals`)
- Make enhanced enchantment formulas configurable
- Support namespaced enchantment IDs for modded enchantments
- Make setting names and descriptions translatable

### Fixed

- Fix creative tabs showing old enchantment levels and blank enchanted books after settings change
- Fix Cheap Names, Prior Work is Cheaper, and Prior Work is Free not combining correctly
- Fix More Mending with Better Mending enabled
- Fix Flame levels being lost on fired arrows
- Fix Binding armor being lost on a death-screen disconnect
- Fix ownerless Loyalty tridents never despawning in the void
- Fix trident weapon enchantments at the enchanting table
- Fix grindstone extraction consuming extra books
- Fix open anvil, grindstone, and villager screens not updating after config changes
- Keep the previous config when the file can't be read or saved

### Changed

- Require Minecraft 1.21.11 and Java 21
- New mod icon

## 1.5.0

- Add support for modifying config at runtime when using commands without needing to restart
- Fixes several bugs

## 1.4.9.1

- Fix crash on 1.20.1

## 1.4.9

- Fix config saving in wrong directory

## 1.4.8

- Fix `/et reload` command not saving changes
- Clarify which changes require server/client restarts
- Clean up command outputs

## 1.4.7

- Fix enchanting table sometimes adding duplicate enchants

## 1.4.6

- Add support for MC 1.20.4
- Build against new fabric loader
  - Remove bundled MixinExtras
  - Reduces jar size by 48%

## 1.4.5

- Clarify which tweaks require client-side install
- Disable all tweaks in config by default
- Fix some settings not saving when using in-game commands
- Bump MixinExtras dependency version

## 1.4.4

- Fixes translation strings
- Adds more enchantment level roman numerals

## 1.4.3

- Adds support for MC 1.20+
- Fixes bad default config value
  - `anvil_damage_chance` 0.6 -> 0.06
- Compresses mod icon to reduce jar size
- Updates mod description

## 1.4.2

- Updated dependency `MixinExtras`
  - Fixes issues with other mods that use `MixinExtras`

## 1.4.1

- Adds `AxesAreWeapons` mod compatibility
  - Auto disables similar tweak giving priority to `AxesAreWeapons`

## 1.4.0

- Adds Quilt loader compatibility
- Adds BetterMending
  - `better_mending=true` to enable
  - Check readme/description for more info
- Adds MoreInfinity
  - `more_infinity=true` to enable (overrides bow_infinity_fix)
  - Check readme/description for more info
  - Thanks to James103 for the suggestion!
- Condensed multiple commands into one
  - `/et config <key> [value]` supersedes `keys`, `set`, and `get` cmds
  - Gets the current value if not supplied one, sets the value if it is
- Updates logo/icon

## 1.3.1

- Fixes tridents not accepting some enchantments
- Improves compatibility with other mods
- Adds minor performance improvements

## 1.3.0

- Fixed non-infinity bow playing pulling animation without arrows
- Adds curse enchantments now also affected by Shiny Names
- Adds option to allow Multishot and Piercing to coexist
  - `multishot_piercing=true` to enable it
- Adds level scaling for Curse of Binding
  - `more_binding=true` to enable it
  - See readme/description for what it does

## 1.2.1

- Fix broken 'click to run' command popups
- Improve compatibility system
- Set command now persists changes across restarts
- Remove default custom enchantment levels

## 1.2.0

- Fixed bug when shooting item frames with a flame arrow
- Added more commands
  - `/et help` for the full command list
  - Get and set the values for config keys in game
  - Set command does not (yet) persist changes across restarts
- More optimizations, cleanup, and improvements under the hood

## 1.1.0

> **Note:** If previously installed, delete the old config file (or add `capmod_enabled=true` to re-enable custom enchantment levels).

- Fix Fabrication incompatibility
- Config system overhaul to only apply enabled mixins
- Large codebase refactor
- More optimization
- Remove bloat from jar

## 1.0.2

- LuckEnchantments now respect config
- Re-enable Shiny Max Enchantment Names
- Clean up config keys

## 1.0.1

- Adds support for MC 1.19.4

## 1.0.0

- Initial Release
