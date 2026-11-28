# Placeable nuclear weapons

The Forge 1.20.1 build loads placeable-weapon behavior from versioned datapack
definitions in `data/<namespace>/hbm_bombs/*.json`. The server owns component
validation, arming, fuse countdown, defusing, component consumption, and
detonation. A client GUI is a synchronized view of that state and cannot make an
incomplete bomb ready by itself.

## Canonical definitions

The bundled format-version-1 set contains all eleven canonical placeable bombs:

| Definition ID | Published block ID | Default fuse |
| --- | --- | ---: |
| `hbm_m:gadget` | `hbm_m:nuke_gadget` | 100 ticks |
| `hbm_m:little_boy` | `hbm_m:nuke_boy` | 100 ticks |
| `hbm_m:fat_man` | `hbm_m:nuke_fat_man` | 100 ticks |
| `hbm_m:ivy_mike` | `hbm_m:nuke_mike` | 100 ticks |
| `hbm_m:tsar_bomba` | `hbm_m:nuke_tsar` | 100 ticks |
| `hbm_m:prototype` | `hbm_m:nuke_prototype` | 40 ticks |
| `hbm_m:custom_nuke` | `hbm_m:nuke_custom` | 100 ticks |
| `hbm_m:fleija` | `hbm_m:nuke_fleija` | 80 ticks |
| `hbm_m:solinium` | `hbm_m:nuke_solinium` | 100 ticks |
| `hbm_m:n2_mine` | `hbm_m:nuke_n2` | 20 ticks |
| `hbm_m:balefire_bomb` | `hbm_m:nuke_fstbmb` | 18,000 ticks |

Fat Man and Prototype retain their previously published block and block-entity
registry IDs. Saves made before the shared state machine existed load their old
inventories with the correct definition, initially disarmed.

## Component screen and old item names

The screen preserves each schematic and its slot positions. The footer shows
whether components are missing, the bomb is ready but disarmed, or the fuse is
running. Hover an empty fixed component slot to see its accepted items. Custom
Nuke has flexible, datapack-defined inputs rather than fixed slot hints. Large
schematics fit smaller windows without changing Minecraft's global GUI scale.
Normal extraction and shift-click both respect the armed inventory lock.

Fat Man's `man_core`/`fatman_core` and `man_igniter`/`fatman_igniter` are
compatibility aliases, not separate items. The same migration path maps
`hbm_m:ingot_aluminium` to `hbm_m:aluminum_ingot` and `hbm_m:plate_polymer`
to `hbm_m:insulator`; previous stack data and recipe ingredients remain valid.
Demolition Charge (Component) and Nuclear Charge (Component) are distinct from
their functional placeable counterparts, so their IDs and recipes are unchanged.
Update the server and client together for the new component-menu payload.

## Definition contract

Every definition declares:

- `format_version` (currently `1`), translation key, component slot count,
  maximum stack size, and its legacy component-GUI layout;
- a validated fixed component layout, or a Custom Nuke `scored_components`
  table with gates and yield weights;
- a named HBM server radius setting, fuse duration, mushroom-cloud type, entity
  damage, fallout, radiation, and EMP flags.

Referenced items must exist when resources reload. Invalid definitions reject
the entire reload atomically instead of leaving half-updated weapons. Datapacks
may tune HBM definitions, but they cannot use this format to assign an HBM
hazard to a third-party item.

## Arming and recovery

The Bombs creative tab contains a consumable test kit for every canonical
weapon: Gadget, Little Boy, Fat Man, Ivy Mike, Tsar, Prototype, Custom Nuke,
F.L.E.I.J.A., Solinium, N², and Balefire. Opening one gives the matching shell,
an actually valid definition-owned component loadout, an igniter, a defuser,
basic radiation instruments/treatment, and protective gear. Custom Nuke's test
loadout is declared and validated in its bomb JSON rather than hidden in item
code. Kits are an admin/testing aid; they are not survival recipes.

A valid bomb can be armed with an HBM igniter, a rising redstone edge, or an HBM
detonator. Its component inventory is locked while armed. An HBM defuser stops
the fuse without consuming components. Armed state, remaining fuse, inventory,
orientation, and definition ID are persisted in block-entity NBT.

Once armed, a bomb owns a persistent ticking Forge chunk ticket at its controller
position. The ticket survives a normal server restart and is released on safe
defusing, detonation, or real block removal. An inert shell does not force its
chunk, preventing abandoned test props from becoming permanent chunk leaks.

At fuse completion, components are consumed and one persistent explosion job is
queued in overworld saved data. The shared service applies a global operation
budget and wall-clock deadline each server tick, resumes its cursor after a
normal server restart, and clamps every radius to `maxWeaponRadius`.

For standard, F.L.E.I.J.A., Blue Rinse and Balefire jobs, the blast works outward
one voxel layer at a time. Each cell inherits the resistance already spent
reaching it; obsidian and full hardened blocks absorb pressure even if breached.
This uses a discrete grid approximation, not a terrain raycast for each block.
Occupant damage, heat, and knockback use up to three cover samples before terrain
removal, plus a final catch-up for newly loaded or moved entities. The damage
ledger, wavefront, and breached armor persist across restart. Previously
queued jobs without a wavefront finish with their original terrain order.

Concurrent jobs rotate their first processing slot under the same global
terrain budget. Other crater profiles still use the existing immutable planning
worker for large jobs. World reads and mutations stay on the server thread.

Nuclear shockwaves no longer set surviving mobs on fire. Active and completed
nuclear surface zones persist the nuclear-winter sunlight rule, including clean
N² detonations with no radioactive residue, so exposed undead do not ignite
merely because the crater opened the sky. Actual fire, lava, hot HBM hazards,
incendiary weapons, and other explicit ignition sources still work normally.

The effect profile is persisted with the cursor. Standard nuclear weapons use
the spherical terrain profile with their own configured radius and secondary
flags. F.L.E.I.J.A./Prototype use complete-erasure terrain and a cyan cloud,
Solinium uses selective Blue Rinse terrain mutation and its alternate cloud,
and Balefire cuts a shallower bowl with a Sellafield-slaked subsurface layer.
EMP scanning shares the same resumable cursor and drains only blocks that
explicitly implement HBM's energy-device contract; exposing FE/Joules does not
make a third-party machine an HBM EMP target.

True nuclear definitions also declare `breaks_bedrock`. When enabled on the
server, they may remove only `minecraft:bedrock` inside
`min(floor(blastRadius * 0.10), maxNuclearBedrockRadius)`, with a minimum of one
block for an enabled payload. Other unbreakable blocks retain their protection.
Matching nuclear missile payloads use the same rule, while a conventional-only
Custom Nuke never receives it. N2 remains a clean thermonuclear blast with no
fallout or radiation and with an EMP pulse.

The N2 mine occupies the full 2x2x7 envelope of its OBJ model, and twelve
`hbm_m:n2_charge` items fill its component screen. Each charge has a survival
recipe using two demolition-charge blocks, two duct-tape rolls, and a redstone
block.

On the first title screen, the client presents a photosensitivity choice. “No
Flash” is the safe default and replaces the bright detonation flash with a
smooth two-second dark pulse; closing the prompt makes that choice for the
current session. Checking “Remember my choice” persists either selection. The
same setting is available in HBM's Rendering category and is injected into
Embeddium's Quality page when Embeddium is installed.

Permission-level-2 recovery commands are available under `/hbm radiation`:

```text
/hbm radiation player <target> get
/hbm radiation player <target> set <dose>
/hbm radiation player <target> clear
/hbm radiation area get <radius>
/hbm radiation area clear <radius>
/hbm radiation chunk clear [radius]
/hbm radiation jobs list
/hbm radiation jobs cancel <uuid>
```

Area and chunk radii are clamped by `radiationCommandMaxRadius`. Job cancellation
removes only the selected pending explosion job.

## Server settings

The current safety and effect settings are:

- `explosionWorkBudget` (default `16384`) and `explosionTickTimeMs` (default
  `20`, doubled from the earlier port defaults);
- `maxWeaponRadius`, `falloutRangePercent`, and
  `radiationCommandMaxRadius`;
- `nuclearWeaponsBreakBedrock` and `maxNuclearBedrockRadius`;
- independent `enableNuclearFallout`, `enableNuclearRadiation`, and
  `enableNuclearEmp` toggles;
- the existing per-weapon radius settings selected by each definition.

## Milestone 1 acceptance evidence

The Forge dedicated-server suite runs the required GameTests across bombs,
missiles, hazards, recipes, and compatibility. Its bomb coverage validates all
eleven definitions and component layouts, data-scored Custom Nuke outcomes,
manual/igniter and rising-edge redstone arming, safe defusing, published Fat Man
and Prototype save IDs, every canonical bomb's real fuse-to-detonation path,
profile-specific terrain/cloud state, persistent/budgeted EMP, fallout and
radiation cleanup, and every recovery command. Tests deliberately apply a small
`maxWeaponRadius` while exercising all eleven paths so CI proves the safety cap
and completion semantics without allocating production-size craters.

`verifyServerRestartPersistence` starts two real dedicated-server JVMs against
one disposable world. The first normally saves a component-complete armed
Gadget, an unfinished radius-48 job, and an in-flight missile snapshot. The
second verifies the same armed block entity and job UUID, advances the recovered
cursor under the configured work budget, reconstructs exactly one missile, rejects
duplicate jobs/entities, and shuts down normally.

`verifyClientSmoke` launches a headed Forge client, joins an integrated world,
observes synchronized FE, inventory, recipes, armed/defused bomb state, and
opens the component GUI through a real right-click. It also bakes both block and
item models for all eleven bombs and writes a HUD-free daylight gallery plus a
separate rendered bomb-GUI screenshot so restored schematic artwork and slot
layouts cannot silently regress to an empty panel.

The survival-production slice now covers all eleven empty shells, every required
loadable component, their bomb-support machines, isotope/exotic-material stages,
reactor-backed tritium and waste, and the N2 charge/magnetized-tungsten path.
Machine and crafting recipes are visible through JEI, accept compatible Forge
material tags, and are checked as one dependency graph by dedicated-server
GameTests. ProjectE's exact policy and derived-EMC graph are documented in
`docs/BOMB_PRODUCTION_AND_EMC.md`. Large-radius crater balance remains
server-configurable and can be profiled separately without changing the verified
detonation contract.
