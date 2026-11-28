# Solid-fuel Firebox and Heating Oven

Both original combustion heaters now share a real thermal backend. Published
modern IDs stay `hbm_m:firebox` and `hbm_m:heating_oven`; their original names were
`heater_firebox` and `heater_oven`. The existing Heating Oven block-entity ID is
preserved. Neither heater is Forge Energy storage or a cable-powered machine.

The source-default runtime slice has passed staged dedicated-server, restart,
full client and exact release-JAR checks; see the [verification record](RECIPE_AUDIT.md)
and the `solid-heaters-91148311` release receipt. Overall parity remains
**partial** because the source configuration and optional features listed below
are not all ported. Test definitions alone are not execution evidence.

## Build and place

Use a tier-two Steel Anvil or higher and its construction interface. Materials
are counted from the player's inventory, with no Assembler/crafting shortcut.

| Machine | Source construction bill |
| --- | --- |
| Firebox | 1 Furnace, 8 Steel Plates, 8 Copper Ingots |
| Heating Oven | 16 refractory Firebricks, 4 Steel Plates, 8 Copper Ingots |

Ordinary vanilla Bricks are not refractory Firebricks. Steel plates and copper
ingots use Forge recipe tags, accepting intended material substitutes without
transferring HBM hazards. Recipe IDs remain
`hbm_m:anvil/steel/craft_firebox` and
`hbm_m:anvil/steel/craft_heating_oven`.

Each machine occupies a full 3-by-3 footprint, one block high: the controller and
eight owned parts. The facade placement offset is one block. The full footprint
must be loaded, clear and permitted. Put a thermal consumer's controller directly
above the heater's controller; putting a cable into the casing cannot supply
thermal work. For electrical heating, see [Electric Heater](ELECTRIC_HEATER.md).

Right-click the core or an owned part to open the source-style two-fuel-slot
inventory. The 176-by-168 GUI has 38 slots including the player inventory. Real
inventory viewers open the Firebox hinge or Oven sliding door; there is no
independent manual door toggle. Heat and burn gauges use synchronized word pairs,
including values above a single signed network short.

## Fuel, heat and pauses

| Property | Firebox | Heating Oven |
| --- | ---: | ---: |
| Base heat before fuel-family modifiers | 100 TU/t | 500 TU/t |
| Thermal capacity | 100,000 TU | 500,000 TU |
| Duration multiplier after fuel-family processing | 1 | 0.125 |
| Below-controller thermal donor | None | Retains 50% of actual committed draw |

Fuel starts with its actual Forge furnace burn time. Original family modifiers
then apply:

| Fuel family | Time multiplier | Heat multiplier |
| --- | ---: | ---: |
| Coal, Lignite, Coke | 1.25 | 2 |
| Solid Fuel | 1.5 | 3 |
| Rocket Fuel | 1.5 | 5 |
| Balefire solid fuels | 0.5 | 15 |
| Ordinary wood and other supported furnace fuels | 1 | 1 |

The module's duration is truncated to an integer first. The Oven's one-eighth
duration is truncated separately afterward. Fuel NBT cannot replace the HBM
items' actual registered burn values with a forged heat/energy field.

Ignition consumes one real fuel item and generates one heat pulse **without**
decrementing the newly assigned countdown. Thus an unclipped fuel yields
`(burnTicks + 1) * heatPerTick` TU. For example, one Coal gives:

- Firebox: 2,000 countdown ticks plus ignition, at 200 TU/t: 400,200 TU potential.
- Oven: 250 countdown ticks plus ignition, at 1,000 TU/t: 251,000 TU potential.

These are potential values, not a guarantee that all heat fits or becomes useful
consumer work. When the bank is full, the heater remains visibly on but holds
its remaining fuel countdown. It does not spend that held credit or generate
paid smoke. A partly fitting paid pulse fills available room and records the
clipped remainder as explicit wasted TU. With no burning fuel, idle loss is
`max(floor(heat / 1000), 1)` TU/t, bounded by the heat actually stored.

The Oven's optional below-controller donor transfer occurs before its own burn
step. It requests no more than the donor's available heat or current room,
credits half of what the donor actually extracted, rounding down, and records
the other half as transfer loss. A failed or simulated extraction creates no
heat. The donor and both combustion machines never produce FE.

There are two real fuel slots, selected in order. A consumed fuel's crafting
remainder, such as the Bucket from a Lava Bucket, must fit atomically. It stays
recoverable rather than being deleted or loose-dropped. A blocked remainder
prevents that ignition. Inventory automation uses the actual owned core/parts;
the smoke handler is output-only and cannot be used to insert a substitute fuel.

## Ash and flue gas

Place an Ashpit directly below the heater controller to retain fuel ash. This is
separate from placing an Ashpit below an Industrial Chimney for smoke capture.
At ignition, ash credit equals the modified module **base time before the Oven's
0.125 multiplier**, not the shortened countdown:

- Coal/Lignite/Coke families produce Coal Ash credit.
- Source wood families produce Wood Ash credit.
- Other supported fuel families produce Mixed Ash credit.

Each 2,000 credited units produces one corresponding ash item. Credits and
remainders persist in the real five-slot Ashpit; a full drawer retains the
credits and shares output room with existing Fly Ash/Soot capture. One Coal
therefore gives one Coal Ash in either heater. Rocket Fuel gives four Mixed Ash
plus 1,600 banked units in either heater. Without a below-controller Ashpit,
uncollected fuel ash is explicitly accounted as vented/discarded, not a hidden
inventory or free output. An invalid present Ashpit cannot accept an ignition
invoice.

The single legacy `powder_ash` item had metadata variants, not six independent
original registry IDs. Modern explicit identities map them as follows:

| Legacy metadata / `EnumAshType` | Modern item |
| --- | --- |
| 0 / WOOD | `wood_ash_powder` |
| 1 / COAL | `coal_ash_powder` |
| 2 / MISC | `misc_ash_powder` |
| 3 / FLY | `fly_ash_powder` |
| 4 / SOOT | `soot_powder` |
| 5 / FULLERENE | `fullerene_ash` |

Coal and Mixed Ash restore the previously absent source forms with their
original sprites. They are not Charcoal substitutes. The first five source ash
fuel values are respectively 100/200/100/200/100 furnace ticks; no Fullerene fuel
is invented. Existing smoke-to-Fly-Ash/Soot ratios are unchanged.

During an actual non-ignition burn-countdown decrement, a world tick divisible
by 20 emits 12 mB of ordinary HBM Smoke. This preserves source world-phase gating:
it is not a new accumulated-work clock. Ignition and full-cap-held epochs do not
emit a free pulse. The finite smoke buffer holds 50 mB; accepted, extracted and
vented quantities remain conserved. No global pollution or coal-disease mechanic
is introduced.

The original native exits are twelve horizontal boundary faces, three per side.
Owned parts also expose guarded output-smoke access except on the bottom; they
never expose electrical power. Configure actual fluid ducts for **Smoke** before
connecting them to the outward base port of a real Industrial Chimney. An empty,
unconfigured duct is not a working smoke connection. A chimney's below-controller
Ashpit captures its smoke using the existing paired Fly Ash/Soot rules.

JEI shows production fuel quotes, a real full-ash output when the credit reaches
2,000, and any banked remainder separately. Fuel input icons are not disguised
as produced ash. Fuel and recipe compatibility tags do not assign radiation,
heat, hydroactivity or other HBM item hazards to third-party items.

## Saves, old WIP blocks and recovery

Each world epoch fences fuel consumption, donor extraction, heat/loss and smoke
generation. Saved ledgers distinguish potential fuel credit, spent/generated/
clipped/idle-lost/exported TU, remaining burn, ash and smoke. Raw capability
handles do not regain ownership after a part is reparented, replaced or unloaded.
Production heaters never force-load chunks.

Old one-slot Heating Oven saves are not permission to overwrite neighboring
blocks. Valid inventory, its old thermal-labelled `energy` balance up to 20,000,
and remaining old 500-TU/t burn credit migrate into paused recovery with a raw
legacy backup. This does not create a new electrical input API. Sneak-use with an
empty hand requests a permission-checked rebuild; all nine cells must be loaded
and clear or already owned by that controller. A blocked attempt leaves the
neighbor and retained resources unchanged. Known stock can be recovered without
burning it while the machine is paused.

Unknown versions and malformed saved records stay quarantined with their raw
contents preserved; ordinary rebuilding is not a reset that heals them into new
fuel credit. Breaking a machine assigns its inventory, containers, heat, burn
credit and gas to one portable controller item, never a second loose copy.
Both plain and stateful heaters are excluded from ProjectE transmutation so paid
thermal/fuel state cannot be duplicated through EMC.

## Acceptance boundaries

Implemented coverage includes `SolidFuelHeaterProcessTest`,
`SolidFuelHeaterFuelGameTests`, natural/lifecycle GameTests, real Anvil progression,
ProjectE boundaries, `SolidFuelHeaterClientSmoke`, live JEI checks, earned-credit
snapshot/quarantine regressions in `AshpitFuelCreditGameTests`, and the separate
two-JVM `SolidFuelHeaterRestartFixture`. Execution results and the exact tested
artifact belong in the release receipts. The accepted default slice has 710
dedicated GameTests, 133 JVM tests, 84 Python contracts, a full Linux/Xvfb client
run and two-JVM restart evidence. The final JAR also boots on production Forge
47.4.20. Manual survival, arbitrary multiplayer/modpack combinations, native
Windows and shaders remain distinct and unverified.

Legacy optional control/muffling integrations, every original fuel identity and
every downstream ash chemical use are not all ported by this slice. Defaults
described above are the implemented source defaults. Forge fuel/item/fluid interfaces support intended
interchangeability; complete external-mod and modpack combinations are not
claimed verified. Hazards remain explicitly assigned HBM behavior, never a
side-effect of an interchangeable material tag.

## Live source-derived heater settings

The candidate configuration extension exposes 39 server-authoritative settings
in the existing native `server.json`, not a second independently loaded machine
file. Both `firebox.*` and `heatingOven.*` have `baseHeat`,
`burnTimeMultiplier`, `heatCap`, and separate `timeLog` / `heatLog` pairs for
Log, Wood, Coal, Lignite, Coke, Solid, Rocket and Balefire. Only Heating Oven has
`heatPullEfficiency`. All are LIVE settings with English/Russian field labels
and tooltips. The source defaults above remain unchanged.

The file is `<game>/config/hbm_m/server.json`, shared across that server's worlds,
not a per-world `serverconfig` TOML file. For example:

```json
{
  "firebox.baseHeat": "100",
  "firebox.heatCap": "100000",
  "firebox.timeLog": "1.0",
  "heatingOven.heatPullEfficiency": "0.5"
}
```

Merge these keys into the existing file; do not replace unrelated settings.
Manual file edits are read at server startup. LIVE refers to authenticated
in-game/API changes; there is no automatic file watcher for external JSON edits.
Both JSON primitives and canonical string values are accepted. Supported bounds
are base heat 0..1,000,000, capacity 1..1,000,000,000, multipliers 0..1000 and
Oven efficiency 0..1. Nonfinite values are rejected. Fuel quotes that overflow
their integer duration or 1,000,000,000-TU/t rate limit are rejected before payment.

Legacy-shaped objects in that same file accept `firebox` and `heatingoven`
(or `heatingOven`), `I:baseHeat`, `I:heatCap`, `D:burnTimeMult`,
`D:heatPullEff` and `M:burnModule` family entries. The original
`D:heatBalefie` spelling is accepted as an alias. A flat canonical native key
wins over its source-shaped alias; saving emits the canonical native keys.

New ignition captures one immutable fuel quote. Changing settings cannot
retroactively change its paid duration, rate, potential heat or ash credit.
Lowering capacity retains already-earned heat above the new cap and pauses the
active burn; it neither deletes that heat nor generates additional heat while
held. New fuels use the new profile. Family time is truncated before the
machine-duration multiplier; a zero family duration/rate disables new ignition,
whereas a zero machine-duration multiplier permits only the paid ignition epoch.
Oven transfer efficiency applies only to heat actually committed from below.
As in the source, efficiency zero records the entire committed draw as transfer
loss; it is not an off switch. Ash uses the family-adjusted duration before the
machine-duration multiplier, so deliberate tuning also changes production
balance; no automatic EMC price anchors are invented for customized profiles.

New saves use heater state version 2. Version-1 saves are validated against the
original fixed bounds and migrate without resetting their epoch or balances.
Version-2 validation is independent of the current capacity, so lowering a cap
cannot turn legitimate retained heat into a malformed record. Back up worlds
before changing builds; older heater readers do not support version-2 records.

For an integrated server, received client snapshots cannot overwrite the shared
authoritative server config. Remote clients still apply received server values.
JEI and GUI values follow the server profile; clients do not set machine prices
or rewrite an active burn quote.

JEI captures capacity, fuel, whole ash, banked ash and containers from the same
profile snapshot. A profile change refreshes those informational rows even
without a recipe reload; unchanged profiles do not rebuild the catalog each
tick. These are still fuel/heat information, not free crafting or EMC conversions.
The extension passed its separate acceptance within the 2026-11-16 RBMK-cooler
release: all 725 dedicated tests, 152 JVM tests, 84 Python checks, exact production
JAR startup, changed-configuration two-JVM recovery and the full unfocused client
workflow. Actual stale/current config packets, retained over-cap GUI data, six
selected JEI pages, stable unchanged catalog caching and restoration of all 39
settings/player state passed. Eight fresh profile captures were independently
reviewed; exact retained quantities are runtime assertions, not values visible
in non-hover screenshots. The restart profile witness samples positive resumed
paid work after a 12-tick observation window; it does not independently prove
twelve distinct consumer epochs or close a separate receiver-buffer loss ledger.

The full client completed all runtime assertions. Its old text-counter verifier
then needed a build-script-only correction: default and live-profile suites each
perform one EN/RU text check, giving four markers rather than two. Read-only
revalidation passed using the original run's timestamp; all 314 captures were
fresh and the production JAR hash was unchanged. The detailed receipt is under
`versions/1.20.1-forge/build/verified-releases/rbmk-cooler-062cddf0/`.
