# Difficulty+

A [Dungeon Difficulty](https://www.curseforge.com/minecraft/mc-mods/dungeon-difficulty) addon for
1.21.1 (Fabric + NeoForge) that adds per-structure level randomization, damage-type resistances,
zone effects, and an in-game editor for the whole config.

Everything is configured **inside Dungeon Difficulty's own `difficulty_v2.json`**, as a
`difficultyplus` block on the object it applies to. There is no second config file.

You do not need to add these blocks by hand. Difficulty+ extends DD's config schema, so every
`difficultyplus` block appears in the file automatically the first time the game loads with the mod
installed — empty, ready to edit.

## In-game editor

Dungeon Difficulty's settings as well as ours are editable in game, with no file editing and no
restart:

- **Fabric** — Mod Menu → Difficulty+ → config button
- **NeoForge** — Mods list → Difficulty+ → Config

It needs no extra mod. The screen has six tabs:

- **General**: level gap, per-player difficulty, spawn rules, structure refresh and the rest.
- **Map**: how zones look on your own maps.
- **Difficulty Types**: what each type does to mobs, players and loot.
- **Dimensions**: each dimension with its zones. Every zone is listed with its place, difficulty and
  level, and the arrows change which one is checked first.
- **Loot Scaling**: how armor and weapons grow with their level.
- **Loot Rules**: opens the loot rules editor below.

Click a setting to change it. The title shows where you are, and a line above the buttons says in
plain words what the zone, type or rule you opened does. Structures, biomes, mobs, dimensions,
items, stats and effects are picked from lists that also accept tags and patterns.

**Save** writes `difficulty_v2.json` and reloads Dungeon Difficulty, exactly as
`/dungeon_difficulty_config_reload` does. Settings that only newer Dungeon Difficulty versions have
(player effects and roman numerals in zone titles) aren't shown yet, but saving keeps them as they are.

> Levels already applied to spawned mobs do not change retroactively — Dungeon Difficulty marks a
> scaled entity and skips it thereafter. Edits affect mobs that spawn afterwards.

## Loot rules

Put loot behind levels. A rule picks some items, or a whole loot table, and says what happens to
them at every level, below a level, above one, or outside a range. It can also make the items drop
more or less often as the level rises. The level is the one at the chest, block or mob that the loot comes from.
A structure with no level of its own uses the level of the zone around it.

### In game

`/difficultyplus editor` opens the loot rules editor. Operators can also open it from the
Loot Rules tab of the settings screen. It has four tabs:

- **Here** shows the dungeon you stand in or look at, and the container in front of you.
- **Dungeons** lists every structure. Opening one lists the loot tables found in its rooms, its
  mobs and the data files that name it.
- **Loot Tables** lists every loot table. You can filter it by kind: chests, vaults, mobs, blocks,
  archaeology, fishing.
- **Rules** lists every rule. Each one can be turned on or off, edited or deleted.

Opening a loot table shows every item it can give, with its chance and count. Tick items and
press **Replace With…** or **Remove…**, or **New Rule** for anything else. With nothing ticked the
rule covers the whole table. A rule made from a dungeon's table starts limited to that dungeon.
Type a level in **At level** to see what each item does there.

The rule editor reads top to bottom:

- **Which loot**: the items, the loot tables, and the dungeons or dimensions it's limited to.
- **When**: at every level, below a level, above one, below one level and above another, or never
  (then only the drop chance changes).
- **What happens**: remove, replace, roll again or keep, how often, and what to replace it with.
- **Drop chance**: how often the items drop as the level rises.
- **Details**: name, priority, and whether the rule is on.

The panel under the list says the whole rule in plain words, and what's still missing before it
can be saved. Saving writes `config/difficultyplus/loot_rules/<namespace>/<path>.json`. The rule
works at once for everyone on the server.

### Datapacks

Rules load from `data/<namespace>/difficultyplus_loot_rules/<path>.json`. A rule saved in game
with the same id replaces the datapack one. **Restore** deletes the in-game copy, and the datapack
rule is back.

```json
{
  "items": ["minecraft:diamond", "#c:gems", "!minecraft:emerald"],
  "loot_tables": ["minecraft:chests/ancient_city"],
  "structures": ["minecraft:ancient_city"],
  "dimensions": [],
  "min_level": 30,
  "max_level": 0,
  "below": {
    "action": "replace",
    "chance": 1.0,
    "give_all": false,
    "with": [
      { "type": "item", "id": "minecraft:emerald", "weight": 3 },
      { "type": "tag", "id": "minecraft:logs", "min_count": 2, "max_count": 4 },
      { "type": "loot_table", "id": "minecraft:chests/simple_dungeon", "min_count": 1, "max_count": 1 }
    ]
  },
  "odds": [
    { "level": 30, "multiplier": 1.0 },
    { "level": 80, "multiplier": 2.5 }
  ],
  "priority": 0,
  "enabled": true
}
```

| Field | Meaning |
|---|---|
| `items` | The items the rule acts on. Leave it empty and the rule acts on the whole roll of the table. |
| `loot_tables`, `structures`, `dimensions` | Where the rule applies. Empty means everywhere. A mob's drops count where the mob spawned, not where it died. |
| `min_level`, `max_level` | The level range. `0` means no limit on that side. |
| `below`, `above` | What happens under `min_level` or over `max_level`. |
| `always` | What happens at every level, also where there is no level. When it's set, `min_level`, `max_level`, `below` and `above` are not used. |
| `action` | `remove`, `replace`, `reroll` (roll the table again for something allowed, up to 3 tries) or `keep` (let the items through when a later rule would block them). |
| `chance` | How often the action happens, from 0 to 1. With a whole-table rule it is decided once per roll. |
| `give_all` | `replace` only: give every entry of `with`, instead of one picked by `weight`. |
| `with` | `item`, `tag` (a random item of the tag) or `loot_table` (rolls that table). A count of `0`, the default, keeps the original count. For a loot table, `0` gives everything it rolls. |
| `odds` | Level points with a multiplier from 0 to 10. Between two points the multiplier changes in a straight line. Below 1 the items drop less often, above 1 more often. |
| `priority` | Higher runs first. The first matching rule decides what happens to an item. |

Every list takes ids, `#tags`, `~regex`, `!exclusions` and `*`. A single string works as well as a
list.

A rule acts once per roll. When one table rolls another, a rule naming the outer table also covers
everything that comes in through the inner one. Tables that a rule rolls as a replacement follow
their own rules. On NeoForge, items added by global loot modifiers follow the rules of the table
they were added to. Trial spawner rewards use the spawner's position.

### EMI and EMI Loot

Both are optional. With [EMI](https://modrinth.com/mod/emi), a **Loot by Level** category shows a
page for every rule that is turned on: its items, levels, places and what it gives instead. With
[EMI Loot](https://modrinth.com/mod/emi-loot) as well, every item on an EMI Loot page that a rule
affects gets an orange corner mark, and its tooltip says what the rule does there. Both update when
a rule is saved in game.

## Config reference

### Global — on the root config object

```json
"difficultyplus": {
  "zone_poll_interval": 20,
  "resistance_reduction_cap": 0.8
}
```

| Field | Meaning |
|---|---|
| `zone_poll_interval` | Ticks between zone re-evaluations for a given entity. Checks are staggered across entities, so this is a per-entity period, not a global sweep. Status effects refresh at twice this value so they do not flicker between polls. |
| `resistance_reduction_cap` | Ceiling on stacked percentage resistance, so config cannot produce full immunity. Does **not** bound vulnerabilities. |
| `biome_fill_budget` | Biome patch flood fills allowed per tick, per dimension. A dimension can override it (below). |
| `reward_curve.scale` | Multiplies the level used for loot attribute values (`loot_scaling`). `0.5` makes a level 60 chest roll like level 30. Default `1.0`. |
| `reward_curve.ceiling` | Optional cap on that level, so loot stops growing past it. The item still records its real level. |
| `level_gap.mode` | How the listed Puffish categories combine into the player's level: `SUM` (default), `HIGHEST` or `AVERAGE`. |
| `level_gap.weights` | Optional `[{ "category": "ns:id", "weight": 0.5 }]`. A category's level is multiplied by its weight; `0` ignores it. Unlisted categories weigh `1.0`. |
| `level_gap.player_below.curve` | How damage changes while the player is below the mob. `LOGARITHMIC` (default) is `per_level × ln(1 + gap)`: strongest over the first few levels, then it flattens. `LINEAR` is `per_level × gap`, so `0.01` is 1% per level. Both stop at `min_multiplier` and `max_multiplier`. `player_above`, `mob_vs_mob.attacker_below` and `mob_vs_mob.attacker_above` have the same setting. |
| `level_gap.owned_mobs.enabled` | Mobs a player owns, like summons and pets, spawn at their owner's level instead of the zone's, in harder and easier zones alike. Only works while `level_gap` is on and the owner has a level from the listed categories; otherwise they scale with the zone as before. Mobs scaled before they had an owner, like animals tamed later, keep their level. Default `true`. |
| `level_gap.owned_mobs.targets` | Which owned mobs it applies to. `{ "attitude": "ANY", "type": "" }` matches all of them; `type` takes an entity id, a `#tag` or a regex, and `!` excludes. |

On a dimension, `"difficultyplus": { "biome_fill_budget": 4 }` gives that dimension its own budget.

### Level ranges — on a zone, or on a per-entity entry

Randomizes a level per structure instance (on a zone) or per mob (on an entity entry).

```json
"zone_matches": { "structure": "#dungeon_difficulty:level_1" },
"difficulty": { "name": "dungeon", "level": 1 },
"difficultyplus": {
  "level_range": {
    "mode": "RELATIVE",
    "min": -1, "max": 1,
    "floor": 1, "ceiling": 6,
    "lock_on_generation": false
  }
}
```

| Field | Meaning |
|---|---|
| `mode` | `RELATIVE` (default) reads `min`/`max` as offsets from this object's own `difficulty.level`. `ABSOLUTE` reads them as literal levels, ignoring it. |
| `min` / `max` | The window. Equal values mean no randomization. |
| `floor` / `ceiling` | Optional absolute bounds applied after the offset. Omit for unbounded. |
| `lock_on_generation` | `true` freezes the rolled level into the structure's chunk NBT at generation; `false` (default) recomputes it on every read, so range edits re-level existing structures. |
| `bias_scale` | Optional. Socketed bias points become a share of the window instead of flat levels: each point shifts the window by `bias_scale × (max − min)`, at least 1. Omit to keep flat biases. |

`RELATIVE` is the default because one range block can then be shared across every tier of a pack:
`-1…+1` with `floor: 1, ceiling: 6` gives `1–2` on a level 1 zone and `5–6` on a level 6 zone,
without rewriting it per tier.

Rolls are deterministic — derived from the world seed plus the structure's position and id (or the
mob's UUID) — so they survive restarts without being stored.

**On a zone**, every mob in that structure shares the rolled level. **On an entity entry**, each mob
rolls individually, which also works outside any structure.

The rolled level replaces `difficulty.level`, and `entity_level`/`reward_level` follow it unless
explicitly pinned — the same rule Dungeon Difficulty uses. A zone written as
`"level": 1, "entity_level": 2` keeps its +1 offset as the roll moves the base.

#### Commands

```
/difficultyplus level query      # level, source (hash|locked|set|reroll), structure id
/difficultyplus level set <n>    # pin the structure you are standing in
/difficultyplus level reroll     # new roll for that structure
/difficultyplus level clear      # drop the override, back to the base roll
/difficultyplus item level <n> [players]   # give the held item that Dungeon Difficulty level
/difficultyplus item clear [players]       # remove the held item's level
/difficultyplus item query                 # show the held item's level
/difficultyplus editor                     # loot rules editor (operators)
```

### Zone label — on a difficulty type

```json
"difficultyplus": { "label": "difficultyplus.label.safe_zone" }
```

A label (a translation key, or plain text) shown before the type name in the zone announcement
subtitle and above the zone name in map tooltips. The zone keeps its real level.
Difficulty+ ships `difficultyplus.label.safe_zone` ("Safe Zone") in its own lang files.

### Resistances — on a difficulty type

Keyed on damage types, so spell schools and vanilla damage use one mechanism. No dependency on
Spell Power: `spell_power:fire` is a datapack damage type like any other.

```json
"difficultyplus": {
  "mob_resistances": [
    { "damage_type": "spell_power:fire", "percent": 0.4 },
    { "damage_tag": "#minecraft:is_explosion", "percent": 0.35,
      "targets": { "type": "#minecraft:undead" } },
    { "damage_type": "spell_power:frost", "percent": -0.5,
      "targets": { "type": "~minecraft:(blaze|magma_cube)" } }
  ],
  "player_resistances": [
    { "damage_type": "spell_power:fire", "percent": -0.25 }
  ]
}
```

| Field | Meaning |
|---|---|
| `damage_type` | Exact damage type id. |
| `damage_tag` | Damage type tag, with or without a leading `#`. |
| `percent` | Fractional reduction. **Negative means vulnerability** — `-0.5` is 50% more damage taken. |
| `flat` | Flat reduction, subtracted before `percent`. |
| `targets` | Optional narrowing filter, same vocabulary as `zone_effects` below. Omitted means every entity the list covers. |

Mobs and players have separate lists because they are usually tuned in opposite directions — a zone
that armours its mobs against fire often wants players to take more of it.

Percentages combine multiplicatively (two 50% sources leave 25% through, never 0%).
`resistance_reduction_cap` bounds reduction; vulnerabilities are deliberately uncapped.

### Zone effects — on a difficulty type

Applied to entities inside the zone, and extensible by other mods.

```json
"difficultyplus": {
  "zone_effects": [
    {
      "type": "difficultyplus:status_effect",
      "targets": { "attitude": "!HOSTILE" },
      "effect": "minecraft:regeneration",
      "duration": 100,
      "linger": false
    }
  ]
}
```

| Field | Meaning |
|---|---|
| `type` | Registered effect id. Built-ins: `difficultyplus:attribute`, `difficultyplus:status_effect`, `difficultyplus:damage_over_time`. |
| `targets` | Which entities receive it. **Omitted means players only.** |
| `duration` | Ticks. For status effects this is the lingering tail. |
| `interval` | Ticks between periodic work; `0` disables ticking. |
| `linger` | Whether the effect outlives the zone. `false` ends it promptly on exit; `true` lets it drain afterwards. |

Remaining keys are read by whichever effect `type` names, so addon effects define their own shape.

#### Target filters

`targets` reuses Dungeon Difficulty's own matcher vocabulary, so the syntax is the same as
`entity_matches` elsewhere in the file:

```json
"targets": { "attitude": "HOSTILE", "type": "~minecraft:(zombie|skeleton)" }
"targets": { "type": "#minecraft:undead" }
"targets": { "type": "!minecraft:player" }
```

| Prefix | Meaning |
|---|---|
| *(none)* | Exact id |
| `#` | Tag |
| `~` | Regex |
| `!` | Negation |
| `*` | Any |

`attitude` is `HOSTILE`, `FRIENDLY` or `ANY`.

## Addon API

Difficulty+ exposes its own extension points, under
`net.pixeldreamstudios.difficultyplus.api`:

```java
// Register a zone effect type; your factory owns its config shape.
DifficultyPlusAPI.zoneEffects().register(id, MyEffect::fromJson);

// Decide levels yourself; the first resolver to answer wins.
DifficultyPlusAPI.registerLevelResolver(resolver);

// Grant resistance from equipment, progression, anywhere.
DifficultyPlusAPI.registerResistanceProvider(provider);

// Queries
DifficultyPlusAPI.levelAt(level, pos);
DifficultyPlusAPI.zoneAt(level, pos);
DifficultyPlusAPI.resistancesOf(entity);
```

Events are available for `LEVEL_RESOLVED` and `DAMAGE_RESISTED`.

## Compatibility

| Mod | Role |
|---|---|
| Dungeon Difficulty 3.6+ | **Required** |
| Mod Menu | Optional — Fabric entry point for the editor |
| EMI | Optional — a Loot by Level page for every loot rule |
| EMI Loot | Optional — marks and tooltips for loot rules on its loot pages |
| Jade + [DDxJade](https://github.com/) | Optional — shows zone, level and resistances on the tooltip |

Difficulty+ has **no dependency on Spell Power**. Its schools are ordinary datapack damage types, so
they are configurable here whether or not it is installed, as is any school added by another mod.
