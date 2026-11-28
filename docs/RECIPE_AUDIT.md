# Recipe reachability audit

Run from the `HBM-Modernized` repository root with Python 3.10 or newer. No Python
dependencies or running Minecraft instance are required for the JSON-only scan:

```sh
python3 tools/audit_recipe_reachability.py --json-out build/reports/recipe-audit/static.json
```

For the more complete scan, export the actual loaded Forge registries, expanded
tags, recipe IDs and Java-defined machine recipes from the disposable GameTest
server, then run the same script:

```sh
./gradlew -Phbm.recipeAudit=true :1.20.1-forge:verifyGameTestServer --offline
python3 tools/audit_recipe_reachability.py --runtime build/reports/recipe-audit/runtime.json --json-out build/reports/recipe-audit/report.json
```

The export is opt-in and does not change gameplay recipes or a player's world.
Gradle runs the existing dedicated-server suite in its development test world.
Regenerate the snapshot after changing recipes, tags, registries, or installed
mods. The report records the snapshot timestamp; it does not guarantee freshness.
The baseline resource JARs come from the existing Forge development build. Missing
JARs produce warnings and reduce coverage, not invented vanilla crafting routes.

## Investigating an item

```sh
python3 tools/audit_recipe_reachability.py --runtime build/reports/recipe-audit/runtime.json --target hbm_m:nuke_n2 --depth 2
python3 tools/audit_recipe_reachability.py --runtime build/reports/recipe-audit/runtime.json --target fluid:hbm_m:heavywater
python3 tools/audit_recipe_reachability.py --runtime build/reports/recipe-audit/runtime.json --require-machines --json-out build/reports/recipe-audit/with-machines.json
python3 tools/report_endgame_reachability.py
```

Target explanations list producer recipes and their unresolved ingredients.
`--depth` defaults to 3. At most eight producers per resource are printed; the
complete report retains every route. `--require-machines` also requires the
declared machine item to be obtainable, exposing machine bootstrap cycles. It
does not validate the full facility, power network, blueprints, multiblock layout,
or upgrades beyond explicitly exported ingredients.

Additional datapacks or mod resource JARs can be supplied with repeated
`--pack /path/to/pack`. Last pack wins for recipes; item tags merge unless
`replace` is true. For compatibility-mod audits, use a snapshot from a test run
with those mods enabled, and supply their resource JARs too. A JAR alone does not
enable its mod conditions or export its Java recipe handlers.

`--fail-on-invalid` exits 1 when constraint violations exist; a successful scan
otherwise exits 0 even when unresolved paths remain. Invocation/schema errors
exit 2. This is not a replacement for datagen/resource validation or GameTests.

## Meaning of the results

- `reachable`: a dependency path exists under the declared source assumptions.
- `unresolved`: no path was found. A missing adapter or non-recipe mechanic may
  supply the ingredient; this is not automatically a broken recipe.
- `invalid`: a declared machine constraint, item/fluid registry check, or empty
  ingredient check failed. Review the machine contract and source evidence.
- `disabled`: mod conditions failed, or a legacy route was shadowed at runtime.
- `not_loaded`: supplied recipe JSON did not appear in the loaded server.
- `unsupported`: serializer, ingredient or condition needs an explicit adapter.

The JSON report includes every recipe's status, source path, outputs, missing
ingredients and candidate producers, plus natural source provenance, machine
contracts, a first known producer for each obtainable resource, ranked root
blockers, and unseeded cycle groups. Cycles are investigation candidates, not
proof that every recipe in a group is independently broken. HBM totals also
include vanilla-namespace recipes producing HBM content.

## Model and coverage

The graph uses AND between required ingredients and OR within an ingredient's
item/tag alternatives. It repeatedly unlocks outputs until no further routes
unlock. An ingot → powder → ingot loop cannot create its own starting resource.
Reusable molds, stamps and speed upgrades must exist before their routes unlock.
Quantities are repeatable once a resource has a source; physical batch limits
are checked separately, including per-slot output stack limits, declared tank
sizes/slot counts and per-tick energy versus a fixed buffer. Dynamically sized
chemical-plant energy buffers are exempt from that fixed-buffer check.

The default source assumptions and manually maintained machine contracts live
in `tools/recipe_audit_sources.json`. Use `--manifest /path/to/sources.json` to
audit a different world configuration. Update contracts when changing machine
behavior; the script does not automatically prove whether arbitrary Java
machines function. Functional/placeholder flags require source inspection and
machine tests; they are not an automatic Java-code analysis.

Only configured ore-feature loot and possible vanilla mob/fishing drops are
automatically seeded. Ordinary block loot, registered items, EMC values, and
storage-block decompression are not natural sources. Ore placement, tools,
dimensions and combat access are assumptions and need independent verification.
HBM water/lava aliases normalize to Minecraft water/lava.

All ten current HBM JSON serializers are supported: assembler, chemical plant,
press, centrifuge, shredding, blast furnace, arc furnace, combination oven, anvil,
and RBMK irradiation. Vanilla ordinary crafting/cooking/stonecutting/smithing
transforms and Tinkers melting/ore-melting JSON are also recognized. Dynamic
vanilla special crafting and NBT-only smithing trims are reported unsupported.

The runtime adapter reads the actual centrifuge, crystallizer, cyclotron, mixer,
arc-welder, soldering, crucible-smelting/alloying and mold-casting registries.
Gas-centrifuge enrichment is exported using its actual stage definitions, with
internal cascade nodes distinct from transferable fluids. Cyclotron antimatter
is exported as a fluid byproduct. Legacy centrifuge alternatives are filtered
against actual runtime recipe precedence, so shadowed outputs cannot unlock a
route. Template-folder stamp conversions include their actual blank-stamp costs
and the reusable folder requirement. Runtime adapter IDs are diagnostic IDs, not
published registry IDs.

NBT-dependent items, structures/loot, salvage, reactor fuel depletion, drill
resource density, fluid collection/filling, some inline conversions and other
world mechanics remain outside this graph. JEI visibility, energy transfer,
reactor/cooling setup, EMC conservation and real machine operation are not
proved by `reachable`. Machine-construction mode is intentionally stricter and
will also expose gaps in this model.

## Initial findings and verification

The first loaded-server scan examined 3,222 recipe records: 2,599 effective JSON
documents and 623 Java routes. It reported 55 invalid routes:

- `satellite_horizons_fallback` demands 50,000,000 HE per tick, while the assembler
  has a fixed 100,000 HE buffer (`MachineAssemblerBlockEntity`).
- All 54 arc-welder routes use a machine whose completion action is commented
  out (`MachineArcWelderBlockEntity.tick`). Three welded-alloy recipes additionally
  demand 1,000,000 HE per tick against its 100,000 HE buffer.

The remaining baseline statuses were 1,715 reachable, 1,394 unresolved, 28
disabled and 30 unsupported. These are model results, not a survival-completion
percentage. The 30 unsupported records were vanilla special crafting/trim
recipes; all current HBM JSON serializers were parsed. No gameplay recipes were
changed as part of implementing this tool.

Verification: 19 Python contract tests and all 109 dedicated-server GameTests
passed, including the opt-in export. Run the Python tests with:

```sh
python3 -m unittest discover -s tools -p 'test_recipe*.py' -v
```

## Progression repairs (2026-10-04)

The initial findings above are historical. The welder now actually consumes
distinct input slots, charges the recipe's power, produces/merges its output,
pauses on backpressure or power loss, and persists the active recipe/progress.
Its Forge fluid capability supports simulation and invalidation; shift-click
does not put ingredients in utility slots. The small fuel-tank recipe that
shadowed the small thruster has been removed, retaining its scaffold recipe.

The assembler has a hand-construction bootstrap and a 100M HE buffer, sufficient
to pay the existing 50M HE/t recipe without reducing its cost. Old placed buffers
migrate on load. The welder holds 10M HE and accepts 1M HE/t. These capacities do
not promise continuous operation without a sufficiently powerful supply.

Added 29 recipes for entry machinery, the basic circuit, graphite, functional
casting molds, tungsten bolts, titanium turbine parts, chemical fallback chains,
RBMK automatic controls, and nuclear-waste packing. The explicit modern fallback
routes (not claims of legacy parity) are:

- Blast furnace: coal block + coal/charcoal -> one graphite ingot.
- Chemical plant: eight coal powder + 1000 mB water + 500 mB hydrogen ->
  1000 mB crude oil, 600 ticks at 1000 HE/t. Oil-drilling routes remain intact.
- Chemical plant: sixteen gunpowder + 500 mB peroxide -> one niter crystal,
  200 ticks at 200 HE/t; intentionally lossy recovery for the absent natural
  niter/Glyphid production slice.
- Nine tiny nuclear-waste portions <-> one waste item, connecting existing RBMK
  recycling to Custom Nuke dirty modules. In ProjectE PERMISSIVE mode waste is
  504 EMC (nine times 56), below fresh-fuel inputs and exactly reversible without
  integer-rounding profit. OFF/BALANCED policies are unchanged.

The refreshed clean-server, machine-required graph has 3276 records: 2347
reachable, 871 unresolved, 28 disabled and 30 unsupported, with zero invalid
routes. All eleven bomb shells and their fixed/reference-kit loadouts now have
dependency paths. That is not an end-to-end survival playthrough, proof of power
infrastructure, or completion of every possible Custom Nuke configuration.

The target report covers 107 registered RBMK entries and 67 engineering entries,
including creative/internal/unfinished content. Only 26 and 25 respectively have
audited paths; unported hadron/PWR/fusion systems are not silently made craftable.
The report refuses stale runtime/report pairs or scans which assume machines
available. It writes both `build/reports/recipe-audit/endgame/targets.json` and
`targets.csv`. The template-folder stamp adapter now supplies the actual UI
conversion edges rather than pretending stamps are natural resources.

Verification: 21 Python contract tests, 13 Java unit tests, and 119 clean
dedicated-server GameTests passed. All 119 also passed with ProjectE/Mekanism
under both BALANCED and PERMISSIVE policies. Dedicated compatibility tests cover
real ProjectE/Mekanism power and recipes,
including a PERMISSIVE-policy conservation regression for fresh fuel, packed
waste, and niter recovery. Headless tests exercise real machine ticking and
crafting-grid selection; they do not constitute a new manual client visual check.
All 8965 generated JSON resources validated. The exact reobfuscated release JAR
passed resource/class-link checks and booted its server smoke harness on Forge
47.4.20; the server then saved and shut down normally. No player world was edited.

### Item identity consolidation (2026-10-04)

Removed 41 confirmed duplicate item registrations while retaining explicit
Forge aliases and missing-mapping migration. Old saved stacks resolve to the
canonical item with count, damage and custom NBT intact; newly saved stacks use
the canonical ID. These aliases do not create extra creative/JEI items.

- `man_core` and the compatibility spelling `fatman_core` -> `fat_man_core`.
- `man_igniter` and `fatman_igniter` -> `fat_man_igniter`.
- `cinnebar` -> `cinnabar`; `plate_aluminium` -> `plate_aluminum`.
- `detonator_multi` -> `multi_detonator`.
- Legacy `*_legs` and `*_plate` placeholders -> functional `*_leggings` and
  `*_chestplate` for AJR, AJRO, asbestos, cobalt, hazmat, liquidator, PAA,
  security, starmetal, steel, titanium, DNT, alloy and bismuth armor.
- The four `dns_*` and four `hazmat_paa_*` placeholders -> DNT and PAA armor.

All mappings are explicit `hbm_m:*` entries. Other mods and the original
`hbm:*` namespace are untouched. Alternative recipe IDs remain available but
produce canonical items. JSON item ingredients and bomb component definitions
accept old aliases; use canonical names for new tags and commands because
Forge's holder lookup does not resolve registry aliases. The runtime audit
export includes `item_aliases` so downstream tooling can inspect these mappings.
The two folder items are not duplicates: Blueprint Folder and Template Folder
have different functions and now have distinct display names.

Verification: all 122 dedicated-server GameTests passed in the clean profile
and with ProjectE/Mekanism under BALANCED and PERMISSIVE policies. The three
alias tests cover saved-stack NBT, missing mappings, legacy item ingredients,
bomb assembly, and duplicate nuclear creative-tab entries. Thirteen Java unit
tests and 21 Python recipe contract tests passed; 8924 generated JSON resources
validated. The rebuilt reobfuscated JAR passed class/resource validation and
booted, saved and shut down on the disposable Forge 47.4.20 server. The clean
recipe graph remains at 3276 routes with zero invalid routes, and all eleven
bomb reference loadouts remain reachable. No player world was edited.

### Reactor progression and chemical-plant WIP batch (2026-10-23)

Nine explicit research recipes close U-233 and Pu-238/beryllium production:
two neutron-breeding steps, conservative thorium-fuel separation, and three
lossless nine-nugget packing/unpacking pairs. Existing bomb plutonium-separation
yields are unchanged. See [Research fuel progression](RESEARCH_FUEL_PROGRESSION.md)
for exact neutron/power costs and fallback-versus-legacy scope.

The machine-required graph now assigns shared neutron irradiation to the
craftable Research Reactor instead of silently assuming an irradiator exists.
Its operating neutron source/pool still needs runtime verification; a graph
cannot simulate that facility. The refreshed clean snapshot has 3,304 routes:
2,383 reachable, 863 unresolved, 28 disabled, 30 unsupported, zero invalid and
zero warnings. It finds paths to both automatic RBMK control variants and all
seven research fuel plates. All eleven bomb reference loadouts remain reachable.
This improves 22 recipe routes and 11 reachable resources over the preceding
research-reactor snapshot; it does not imply that the remaining unported
reactors/machines or every exotic engineering item are craftable.

The automatic rod screen now configures bounded response curves and persists
emergency shutdown. The chemical plant uses a compact 239px panel with aligned
player/upgrade slots and a slot-bounded item GUI transform; world geometry is
unchanged. The no-op Chemical Factory is no longer advertised as a working JEI
recipe catalyst. Its block ID is preserved for existing saves and future work.

ProjectE PERMISSIVE now maps actual owned item-output irradiation and the two
relevant Cyclotron nuclear outputs. Fixed neptunium/plutonium tag anchors were
removed because the new breeding route made the old neptunium value profitable.
Cyclotron item value reserves its simultaneous antimatter coproduct using
ProjectE's signed remainder coefficients. The owned naturally obtainable
thorium ingot is seeded at 2,043 EMC; all seven research fuels and their new
isotope inputs have positive recipe-derived mappings in the tested profile.
No synthetic fuel-depletion recipes, new third-party isotope overrides or fluid
irradiation mappings are added. OFF/BALANCED behavior is unchanged.

Validation: all 142 dedicated-server GameTests passed clean and with
ProjectE/Mekanism under both BALANCED and PERMISSIVE policies; 15 JVM unit tests
and 22 Python recipe contract tests passed. The new guards check positive fuel
values, breeding/separation conservation, fresh versus spent fuel, and all
priced Cyclotron routes including their antimatter. A remote control-motor
probe confirms that emergency polling does not load absent neighboring chunks.
The two-JVM restart fixture retained configured automatic curves, active
adjustment and the separate latched-SCRAM state, then resumed correctly.

The real Minecraft client passed automatic-rod mouse interactions and server
synchronization, the chemical plant's 58-slot menu/selector, JEI rendering and
actual crude-oil fractionation. Its 13,248 baked icon vertices project inside
the 16px slot, from (1.89, 1.55) to (14.11, 14.50). The final gate requires
fresh screenshots rather than accepting old files. All 8,924 generated JSON
resources and the 5,379-entry parity ledger validated. The exact reobfuscated
release JAR booted/saved on Forge 47.4.20 without modifying any player world.
Release SHA-256: `6cf154de2fece2ae06e5a0e71f737a34809284a9c5b242e72efafd39de4ba8b1`.

### Four-lane Chemical Factory and processing WIP batch (2026-10-23)

The Chemical Factory is no longer a ten-slot placeholder. Four independent
Chemical Plant lanes now have explicit recipe selection, positional ingredients,
separate process fluids, shared power/upgrades and a water-to-spent-steam cooling
loop. Forge/native proxy ports keep cooling separate from process inputs, and
clearing a lane permits recovery of leftover input fluid without voiding it.
Same-ID datapack reloads cannot consume incompatible retained fluid or retain
paid progress for a different recipe. See [Chemical Factory](CHEMICAL_FACTORY.md)
for construction, port locations, multipliers and remaining legacy exclusions.

The Assembler construction fallback adds one audited dependency route. The
machine-required clean graph has 3,305 routes: 2,384 reachable, 863 unresolved,
28 disabled, 30 unsupported, zero invalid and zero warnings. Factory construction
and all eleven bomb reference loadouts have dependency paths. These remain
graph results, not proof of an entire survival playthrough.

Factory and Chemical Plant menu telemetry now uses 16-bit transport words,
matching Minecraft's real signed-short container packets rather than truncating
large energy/progress values. Shared processing avoids reconfiguring an idle
unchanged recipe every tick. The original factory fans/frame/sound are restored;
three unrelated OBJ index repairs also restore Liquefactor, Solidifier and
Radgen models without advertising their unported behavior as complete.

Parity discovery now includes legacy local `register(field)` calls, not only
direct `GameRegistry` calls. The ledger therefore tracks 5,713 entries instead
of 5,379; the 334 additional entries are newly tracked content, not new ports.
The Factory is explicitly partial. Twenty-eight Python contracts cover recipe
analysis, discovery and the repaired OBJ indices.

A live PERMISSIVE test initially found zero-value copper pipes, which also
blocked Chemical Plant and Factory EMC derivation. A narrowly scoped foundry
adapter now composes the real first-match crucible melt with the reusable PIPE
mold's actual material cost/output, using exact integer batches. It maps only
HBM pipe outputs and works under BALANCED/PERMISSIVE, not OFF. No fixed item
price, molten-fluid price, assumed reverse recipe or broad casting rebalance is
introduced. Runtime guards require positive conservative copper-pipe values in
both policies; PERMISSIVE additionally checks every Factory construction input
and bounds the resulting value by the cheapest actual ingredient sum.

Final validation: all 161 required dedicated-server GameTests passed in the
clean profile and with ProjectE/Mekanism under BALANCED and PERMISSIVE. Seventeen
JVM unit tests and 28 Python contracts passed; 8,924 generated JSON resources
and the 5,713-entry parity ledger validated. The machine-required audit was
refreshed from that clean runtime export with the route counts above, and all
eleven bomb reference loadouts remain reachable.

The actual Minecraft client with JEI passed Factory menu/selector interactions,
independent lane selection, exact 123,456 HE container synchronization, four
rendered parts, moving fans and loop sound. Six repaired block/item models baked
with real textures. The Factory's 16,088 item vertices project inside its slot,
from (1.21, 2.11) to (14.79, 13.89); the Chemical Plant remains inside its slot
as well. Fresh GUI/world screenshots were captured and visually inspected.
The GUI capture explicitly waits for rendered frames after menu arrival.

Two standalone server JVMs retained and resumed all four Factory lanes, fluids,
coolant, energy and orientation; existing bomb/missile/Soyuz/reactor restart
checks also passed. The byte-identical reobfuscated release JAR passed internal
class/resource validation, booted on Forge 47.4.20, saved and shut down normally.
`verifyModernization` plus `verifyClientSmoke` completed successfully. These
are automated Linux/software-rendered client checks, not a full manual survival
playthrough or shader/modpack acceptance. No player world was modified.
Release SHA-256: `5235f0caadb25ea70ec00f6bc49c5d69e43682ae3011f3d6d57c81ddfe4b994c`.

### PWR facility and enrichment WIP batch (2026-10-23)

The [PWR facility](PWR_REACTOR.md) now has a variable sealed vessel, actual
layout-dependent fuel/control/reflection physics, fifteen original fuel response
curves, primary coolant heating and a working exchanger/boiler/turbine power
loop. Its ten player-facing vessel components, external Heat Exchanger and
Industrial Boiler have assembler recipes. Forty-five fresh/hot/spent fuel items
use the original artwork. Connected casing textures, printer/peripheral features,
the original spent-fuel pool and seven advanced upstream fuel chains remain
incomplete; this is explicitly partial legacy parity.

The machine-required runtime export now contains 3,380 routes: 2,431 reachable,
891 unresolved, 28 disabled, 30 unsupported, zero invalid and zero warnings.
It reaches 1,758 resources from 222 roots. All eleven bomb reference loadouts,
the complete primary/secondary PWR facility and eight fresh PWR fuels have
dependency paths. The other seven fuels lack sources rather than packing
recipes; ingot/powder round trips are not counted as repairs. Graph reachability
does not establish an entire survival playthrough.

Actual recipe execution exposed an assembler output-only selection bug: two
legitimate recipes for a heat sink could select differently with Mekanism's
recipe order. Templates now select a matching alternative, preserve its paid
identity and reject changed ingredients on reload. Both recipes remain available.

The restored uranium route makes yellowcake before UF6. Gas centrifuges complete
both original enrichment stages before fallback MEU production. All coproducts
must fit atomically, held capabilities cannot revive after removal, and explicit
paused recovery allows raw input to be retrieved without breaking the machine.
PERMISSIVE derives MEU from the coupled chemical/cascade process with exact
integer batches and reserved coproducts, not an independently rounded fluid
price. Owned mined fluorite has a 64-EMC source under either active policy,
restoring ordinary polymer-derived values without pricing finished machines or
fuels directly. A live conservation test checks the actual complete batch.

The Industrial Boiler prioritizes real thermal input. Its electrical fallback
now costs enough to prevent a steam/turbine FE feedback gain, using the worst
valid live conversion and a shared per-server-tick cache. Default 10,000 FE can
return at most 8,000 FE. Primary nuclear heat is unaffected.

PWR failures persist independently of their removed control panel, with shared
64-check/64-write per-level budgets, saved material cursors and terminal UUIDs.
Chunk unloads invalidate readiness, and absent component chunks are not forced.
Blocked hot output buffers spent assemblies rather than granting free reactor
shutdown or destroying waste. Recovery commands list/cancel both pending
reactions and submitted explosion jobs. Tests include real dry-fuel overheating,
panel removal, stale-NBT replay, partial commits, chunk readiness and safe unload.

Final acceptance: all 207 required dedicated-server GameTests passed in the
clean profile and with ProjectE/Mekanism under both BALANCED and PERMISSIVE.
Twenty JVM tests and 29 Python contracts passed, 8,974 generated JSON resources
validated, and the 5,713-entry parity ledger validated. A real fresh-fuel PWR
fixture exported 1,891,200 FE through the actual coolant/thermal/steam/turbine
handlers; another fueled dry vessel overheated without artificially primed heat.
EMC tests include the actual coupled batch and explicit output opt-outs under
all three policies, without mutating live registry tags.

The actual Minecraft client with JEI passed PWR SCRAM/reset/rod settings, all
45 textured fuel models, original exchanger rendering and reactor sound, full
23,456-operation exchanger settings and the forty-slot boiler's large tank
telemetry. The gas-recovery button completed real client/server interactions
and external-tank transfers. Its inventory transform was corrected after the
new bounds assertion caught a slight overflow. Chemical Plant icon bounds are
(1.89, 1.55)–(14.11, 14.50), and gas centrifuge bounds are
(5.62, 1.23)–(10.38, 14.74), entirely inside their 16-pixel slots. Fresh GUI/world
captures were inspected; existing bomb/missile/Soyuz/Factory client checks passed.

Two standalone server JVMs retained and resumed operating PWR state, port
ownership and the thermal loop. An independent pending meltdown survived disk
restart and panel removal, remained blocked with its persisted missing chunk
unloaded, and produced captured corium plus exactly one blast only after the
test harness explicitly loaded that chunk. Terminal state prevented replay.
The exact reobfuscated release JAR separately booted, created live facility
fixtures, saved and shut down on Forge 47.4.20; its installed copy was byte-for-
byte identical. The final `verifyModernization` and `verifyClientSmoke` gate
passed. These are Linux/software-rendered automated checks, not full manual
survival, shader or arbitrary-modpack acceptance. No player world was modified.
Release SHA-256: `66a3b343ead5bae81dc7f2815802e5d6fdd19050a353e95ee09a853b5cd586b9`.

## PUREX and fractionation follow-up

PUREX now has original paid isotope recovery, sixteen base ports, six atomic
coproduct slots, blueprint selection, upgrades, original animated geometry and
persisted work. Research fuel plates produce isotope-specific hot waste, cool
in the Chemical Plant using vanilla water and then enter recovery. Existing
generic waste is not guessed into a richer isotope. MEN/MOX/MEA blends retain
the original component mass; advanced source chains remain explicitly partial.

The audit initially exposed that kerosene had no producer. The restored passive
Fraction Tower now implements all nineteen original fractionations, stacked
fluid flow and safe recovery. The actual refinery accepts the published crude
oil resource ID. Both real refinery and Chemical Plant chains are tested through
light oil, distilled kerosene and paid PUREX recovery. This also exposed and
fixed a Chemical Plant full-drain loss and mixed-tank external adapter bugs.

Refinery and fractionation JEI categories use the actual processing tables,
including integral sulfur coproducts. Multi-row categories have separate text
footers so duration and power do not cover output slots. Oil EMC reserves the
solid coproduct before allocating shared fluid value; a test runs ProjectE's
actual hidden fractional solver, including the older chemical route, and checks
exact conservation rather than assuming every millibucket costs at least one.

The refreshed machine-required export contains 3,459 routes: 2,513 reachable,
888 unresolved, 28 disabled and 30 unsupported, with zero invalid recipes and
zero warnings. It reaches 1,810 resources from 222 declared/discovered roots.
Kerosene now has a source; all eleven bomb reference loadouts and ten of the
fifteen fresh PWR fuel types have dependency paths. HEP-241, MEA, HEA-242 and
the two BFB source chains remain blocked. The nuclear-engineering target group
has 65 reachable, 18 blocked and 33 without an audited recipe. These numbers
describe graph coverage, not a claim that every industrial system is ported.

Dedicated-server acceptance passed all 245 required tests in the clean profile
and with ProjectE/Mekanism under BALANCED and PERMISSIVE. Twenty JVM tests,
30 Python contracts, 8,987 generated JSON resources and the 5,713-entry parity
ledger passed. Two actual server JVMs retained and resumed the paid PUREX batch
with four coproducts and no replay; two Fraction Tower segments retained their
half-completed phase, feed, exact 40/60 products and recovery pause. The exact
reobfuscated release JAR booted and saved on Forge 47.4.20, and the installed
copy had the same SHA-256:
`8cc0273db81ca43fa4aa49a920a23878e7d5d68965f82193e966764931738ab4`.

The final `verifyModernization` and JEI-enabled `verifyClientSmoke` run passed.
Fresh rendered captures were inspected: Chemical Plant's icon stays within its
16-pixel slot; PUREX's six-output layout has a separate unobstructed text footer;
the Fraction Tower GUI, selector, stacked world models and passive JEI category
render correctly. Actual client/server controls selected, paused and resumed
processing; distilled kerosene then fed a 250,000-HE PUREX batch. These are
Linux/software-rendered automated checks, not full manual survival, shader or
arbitrary-modpack acceptance. Only disposable test worlds were modified.

## SILEX/FEL and safe Chemical Plant follow-up

The inert laser placeholders are now real processing machines. SILEX dissolves
solid feeds with peroxide or accepts direct fluid feeds, while a separately
powered FEL supplies single-use wavelength-dependent pulses through valid loaded
geometry. Weighted outputs retain the original deterministic cursor and queue,
not simultaneous guaranteed coproducts. Solution identity, paid progress and
recovery state persist. The Air Intake restores a true atmospheric source for
oxygen and battery construction with finite power-to-fluid accounting.

The original RBMK recovery bill could not safely be applied to the existing
mixed, lower-mass port recipes. New eight-billet assemblies now stamp versioned
source provenance; old raw-pellet assemblies remain unmarked compatibility
recipes. Only cold, partly burned proven rods yield their eight stage/Xe-specific
recycling pellets. Generic old waste is never guessed into a useful isotope.
All fifty baseline pellet variants, 52 typed waste forms and 111 original-source
SILEX routes have explicit identities, artwork, names and source-aware recipes.
The live progression tests burn/cool a real HEP-239 rod, disassemble it and
recover Pu-241 through actual paid separation. Another test obtains bismuth
from the actual centrifuge, crafts a visible crystal and separates uranium.

The gold/lead byproduct repair needed both the legacy table and the datapack
serializer path: actual machine execution prioritized JSON over the table.
Only two built-in recipes opt into the server-selected original simple profile;
client-local flags and unrelated replacing datapacks do not alter those outputs.
The eight gas-cascade tests now use a fixture large enough for their entire
machine envelope and explicitly replace controllers, preventing repeated test
worlds from reusing out-of-bounds paid state.

ProjectE composition retains charged-battery exclusions. Actual lithium-battery
chemistry is folded into actual FEL construction using exact batch ratios; dense
wire is mapped through the real crucible/mold mass ratio. Source anchors remain
owned-only and PERMISSIVE-only. The lithium floor covers the complete existing
Cyclotron beryllium/antimatter output, not only the new battery recipe. Dedicated
tests run the real collector, exercise changed bills and reject unsafe NBT,
coproduct, overflow and policy cases. All 102 earned waste/pellet states stay
unpriced; weighted separation is not treated as a guaranteed EMC conversion.

Chemical Plant selection now works before the first processing tick, including
after disk load. Incompatible retained inputs or outputs block retargeting
without losing material, paid work or power. Clear selection persists a true
recovery pause. Same-ID replacements retain fluids and use the live definition,
even if a third-party replacement does not invalidate the shared index. Eight
regressions cover those paths and authenticated menu controls.

The fresh clean, machine-required export has 3,748 routes: 2,738 reachable,
947 unresolved, 28 disabled, 30 unsupported and five dynamic JSON descriptions
handled by explicit runtime state adapters. There are zero invalid recipes and
zero warnings. The 1,959 reachable resource/state nodes include provenance and
burnup transitions, not just interchangeable item IDs. Each dynamic recycling
adapter requires all ten burnup/Xe source states; merely supplying an old runtime
snapshot cannot mark it covered. Sixty-six of the 111 SILEX feeds have dependency
paths; the other 45 still lack their genuine original upstream sources.

All eleven bomb reference loadouts retain paths. Twelve of fifteen fresh PWR
fuel types are reachable; MEA, HEA-242 and BFB-Am-Mix remain source-blocked. The
expanded engineering set has 74 reachable, twelve blocked and 33 with no audited
recipe. Original Storage Drum aging and advanced rod/WATZ progression remain
unported. The graph does not model a full survival playthrough, sufficient power,
reactor timing or every possible third-party recipe replacement.

Final acceptance passed all 288 dedicated-server tests in the clean profile
and with ProjectE/Mekanism under BALANCED and PERMISSIVE. Twenty JVM tests,
37 Python contracts, 9,089 generated JSON resources and the 5,713-entry parity
ledger passed. The ledger now records the laser, intake, spent-pellet, typed
waste and crystal work as partial rather than registry-only or missing; advanced
source gaps remain explicit.

Two standalone JVMs retained seventeen paid laser pulses and completed the
remaining 83 after restart, with exact remaining energy, 800 mB solution and
one correct isotope result. Intake restart retained 750 mB and 1,900 HE, did not
overwrite the partial tank and resumed exactly one 100-HE/1,000-mB batch. The
exact reobfuscated JAR independently booted and saved on Forge 47.4.20; its
installed copy was byte-identical.

The actual JEI-enabled client passed 47-slot SILEX/38-slot FEL synchronization,
on/off and recovery packets, finite 375,000-HE separation, retained solution and
cursor reload, original world geometry/beam/audio and strict item bounds. All
65 displayed RBMK crafting/recovery examples include their fifty burnup/Xe
states and casing remainders. Intake rendered its original fan/motor and
converted a finite 6,000 FE into 60,000 mB through normal capabilities. Fresh
GUI, JEI and world captures were inspected; headers, output footers and icons
stay inside their intended areas, including the Chemical Plant's 16-pixel slot.

`verifyModernization` and `verifyClientSmoke` completed successfully. These are
Linux/software-rendered automated checks, not full manual survival, shader or
arbitrary-modpack acceptance. No player world was modified. Release SHA-256:
`eba56b01b51d8d959238b27e5affe74db85b264800066a70ecdd490afb310887`.

## Storage Drum and HEP-241 source closure

The next slice restores the actual `machine_storage_drum` rather than adding a
generic waste-to-isotope recipe. Its shared 32-definition table covers 26 typed
fresh-to-aged waste portions and six original isotope decays. The machine,
JEI and runtime audit export use that same table and the real construction
recipe. Each of 24 single-portion slots retains its loaded aging time. Both
16,000 mB coproduct buffers must fit before a conversion commits. Oversized old
stacks are held recoverably, not truncated. Snapshot tests cover the progress
array, inventory NBT and fluid buffers remaining independent of later changes.

HEP-241 is now a working RBMK fuel, using its original physics and eight-Pu241-
billet assembly. Ten burnup/Xe-specific visible SILEX recipes preserve its
original output tables. Paid separation of earned spent pellets supplies typed
Pu-241 short-lived waste; its existing fresh-waste tables supply Am-241/Am-242.
Actual crafting tests consume a material ledger to build MEA, HEA-242,
BFB-Am-Mix and BFB-Pu241. Near-depletion/near-aged saved states are explicitly
test fixtures, not a claim that an entire fuel lifetime or three-hour decay
elapsed in real time. Other advanced RBMK families remain unported; their
missing spent tables are not invented.

The audit now exports the active RBMK fuel catalog instead of guessing working
families from item names. Original source-provenance, burnup/Xe recovery and
the Storage Drum remain explicit state/facility edges. Generic waste never
becomes a typed feed. All six stateful RBMK rod IDs are explicitly non-EMC,
including fresh/hot/spent/Xe states, in addition to all 112 typed waste and
spent-pellet item states.

Fresh machine-required results: 3,814 routes, 2,831 reachable, 919 unresolved,
28 disabled, 30 unsupported and six explicit runtime adapters; zero invalid
routes and zero warnings. There are 2,014 reachable resource/state nodes,
222 source roots and 79 unseeded cycles. SILEX has 88/121 source-reachable
routes. All eleven bomb reference loadouts and all fifteen fresh PWR fuel
types have source paths. Engineering now has 84 reachable, three blocked and
33 without an audited recipe. This is dependency evidence, not a complete
survival playthrough, facility-power budget or proof of unfinished machines.

Both optional ProjectE/Mekanism policies passed all 299 required dedicated-server
tests. The disposable compatibility profile was restored to BALANCED.
No fixed price was added for aging, earned waste, spent pellets or stateful rods.

Final `verifyModernization` plus JEI-enabled `verifyClientSmoke` passed in
6m 29s: all 299 clean dedicated-server tests, 22 JVM tests, 39 Python contracts,
9,103 generated JSON resources and the 5,713-entry ledger. The ledger records
163 behavior-complete, 493 partial, 1,521 registered-only, 3,491 missing and
45 verified entries; the full modernization is not complete.

Two actual server JVMs retained age 75 for a Pu241-tiny portion and a Pb209
nugget, plus 125 mB liquid/250 mB gas. Recovery completed exactly one decay each,
returning the same-isotope aged portion, bismuth and 175/350 mB totals, without
replay. The exact reobfuscated JAR independently booted/saved on Forge 47.4.20;
its installed copy was byte-identical. Optional ProjectE/Mekanism checks used
development profiles, not an arbitrary production modpack.

The real client rendered the original drum and 60-slot menu, reconstructed an
age above 65,535 through signed-short transport, manually recovered unfinished
material through a real shift-click, rejected premature automation extraction,
and recovered 150 mB liquid plus 500 mB gas with read-only simulation. All 32 aging
JEI definitions displayed; RBMK JEI now contains 77 actual recipe examples with
all 60 spent-state variants. Item bounds are inside 16 px, and fresh drum GUI/JEI,
Chemical Plant GUI/icon and world captures were inspected. An initially
leaf-obstructed world fixture was corrected and the full gate repeated; the
final capture visibly shows the actual drum and matching hitbox.

These are Linux software-rendered automated checks, not full-duration fuel
lifetimes, manual survival, shader or every-modpack acceptance. No player save
or external modpack was changed. Release SHA-256:
`1174db4607ae4cedf22d12c1e074bf9fa1a23fec86807311b71df4078eed3999`.

## Steam facilities and conserved thermal processing

The mini, regular and Industrial turbines now consume complete live cooling
operations, retain lower-pressure outputs and respect output/energy backpressure.
Normal steam expands from water at 100:1 and condenses back at 100:1 across the
turbine/condenser pair, rather than creating a millibucket of spent steam for
every millibucket of normal steam. The Industrial Turbine restores its original
footprint, physical ports, flywheel, body animation and loop sound. Its flywheel
and electrical buffer persist independently without dropping generated energy.

The Powered Condenser restores its original body, counter-rotating fans, six
power/fluid ports and paid conversion into vanilla water. Its material bill,
including either resistant alloy and 4,000 mB lubricant, is consumed through a
real assembler/chemical finishing sequence. The assembly item cannot be placed
or finished with an empty/wrong container. The passive condenser remains free
of electrical cost. Retained fluids cannot be relabeled; partial power pays
only for complete operations. Both condensers synchronize and survive reload.

Boiler electric pricing includes every remaining pressure stage and upstream
stored energy. The default closed loop returns 5,000 FE (mini/industrial) or
4,250 FE (85% regular/experimental Chungus) from 10,000 FE, conserving water.
The pre-existing Chungus consumer now shares these safe transactions, but its
complete original Leviathan construction, layout and peripherals remain WIP.
The separate legacy Large Turbine remains unported. The existing Chemical Plant
steam bridge now pays 4,000 FE for 10 mB water to 1,000 mB normal steam; its
validated electrical-heating identity prevents POWER upgrades from opening a
free-energy loop in either Plant or Factory. Ordinary chemistry is unchanged.

The runtime recipe export describes actual four-stage turbine conversions,
passive/powered condensation and live boiler conversions. Machine construction
is a prerequisite, so the experimental Chungus routes are not mistaken for
survival-obtainable facilities. Dependency analysis still does not simulate
continuous power, fluid networks, throughput or a complete survival run.

Fresh machine-required audit: 3,843 routes, 2,855 reachable, 924 unresolved,
28 disabled, 30 unsupported and six explicit runtime adapters; zero invalid
routes and zero warnings. The graph has 2,022 reachable resource/state nodes,
222 source roots and 79 unseeded cycles. Both Powered Condenser construction
steps are source-reachable. All eleven bomb reference loadouts still have
dependency paths. Engineering has 86 reachable, two blocked and 34 without an
audited recipe, including the deliberately unfinished turbine families. These
counts do not reclassify unresolved content as working or impossible merely
because an offline adapter is missing.

Acceptance: all 332 required dedicated-server tests passed in the clean profile
and with optional ProjectE/Mekanism under both BALANCED and PERMISSIVE policies.
The disposable compatibility configuration was restored to BALANCED. Twenty-two
JVM tests, 39 Python contracts, 9,106 generated JSON resources and the
5,713-entry parity ledger passed. The ledger records 163 behavior-complete,
498 partial, 1,520 registered-only, 3,487 missing and 45 verified entries; this
is not full-mod completion.

The full `verifyModernization` and JEI-enabled `verifyClientSmoke` gate passed
in 7m 10s. Two real server JVMs retained an Industrial Turbine's 105,000 HE
flywheel remainder and resumed to exactly 600,000 HE; mini/regular finite feeds
resumed to 2,000/17,000 HE. The powered condenser retained 9 HE and its final
one mB of steam, refused unpaid work, and completed only after receiving the
missing one HE. Passive condensation retained its fluids. No generation or
condensation replayed after completion.

A subsequent text-only English/Russian menu-caption correction reran datagen,
release validation, the exact packaged-JAR dedicated server and real client in
3m 45s, deliberately reusing the already-passed GameTest world rather than
rerunning unchanged gameplay tests. Both actual turbine screen titles and all
five supported facility block/item names resolve without raw keys or stale WIP
labels. The client checked 64-bit menu telemetry, actual idle condenser charge
synchronization, original body/fan/flywheel rendering, turbine loop sound,
physical multiblock-part hover HUD, paid fluid conversion and all fourteen JEI
definitions. The Chemical Plant icon's actual bounds remain within its 16-pixel
box. Fresh Chemical Plant, mini/regular turbine, facility-world, HUD and JEI
screenshots were inspected.

The final reobfuscated JAR booted and saved on Forge 47.4.20, and its installed
server copy is byte-identical. Release SHA-256:
`c27767e217449367dc9cb04e70184acc628874375eba9ab0414402c9a342450b`.
Client evidence uses Linux software rendering, not native Windows, shaders,
manual survival or arbitrary-modpack acceptance. No player save or external
modpack was changed. The separate Large Turbine, complete Leviathan and other
reactor/thermal families remain unfinished, as documented in the facility guide.

## Large Turbine and aimed solar follow-up

The original deprecated Large Turbine now has a real multiblock, original
body/blades, seven-slot menu, battery/container handling, four real cooling
stages and conserved 100M HE storage. Its 512k/10.24M fluid buffers, three
outward fluid ports, rear-only power port and one-block placement offset follow
the source. Complete-operation throughput is `ceil(input operations / 5)`.
Output/energy backpressure never consumes unpaid steam, and the old 5%/tick
storage deletion is intentionally not reproduced. The original had no recipe;
the paid Industrial Turbine upgrade is explicitly modern, not a guessed legacy
bill. Existing IDs and old oversized retained buffers/capacities are preserved.

The published modern Solar Boiler/Mirror IDs now implement the original aimed
reflector workflow, not anonymous nearby blocks or free base production. The
real mirror tool selects a boiler through its physical parts, records dimension
and aimpoint, links mirrors only inside the 100-block/upward-45-degree cone,
and safely clears them with shift-click. Each daylight/sky-exposed mirror
provides up to four heat; fifty heat turns exactly one water into 100 normal
steam. Thirteen full-sun mirrors are needed for a whole operation. Position-
deduplicated previous-tick samples avoid tick-order gain and repeated-tick work.
No heat is replayed from saved display metrics. Source neighborhoods are never
scanned and target chunks are never forced. Published modern buffers and old
inventory contents remain; already placed anonymous mirrors require aiming.

Boiler/tool crafting restores the source bill. The original three-mirror recipe
uses the existing steel scaffold instead of the unavailable original beam,
conservatively adding half an ingot per batch. The new Large upgrade consumes
its complete working machine and six real material inputs over 600 ticks at
500 HE/t. No fresh finished-item source anchors or fixed EMC prices were added.
Owned hazards remain separate from compatible Forge recipe tags.

Fresh machine-required audit: 3,852 routes, 2,864 reachable, 924 unresolved,
28 disabled, 30 unsupported and six runtime adapters; zero invalid routes and
zero warnings. There are 2,026 reachable resource/state nodes, 222 source roots
and 79 unseeded cycles. All four new construction recipes and the solar/large
processes have source paths. Engineering has 90 reachable, two blocked and
33 without an audited recipe. All eleven reference bomb loadouts still have
dependency paths. The solar edge explicitly requires a reusable aimed mirror
field/tool and actual daylight; no free steam source is silently seeded.

The first PERMISSIVE check exposed an existing processing gap: cast/welded steel
had no EMC despite being source-obtainable. The repaired chain maps the actual
first-match crucible melt into single/triple cast-plate molds with exact integer
batches, then the actual dry structural Arc Welder rows. Steel's 1,000 mB melt
requires two ingots per 2,000 mB cast plate; two cast plates make one welded
plate. Coefficients come from the live catalogs, not fixed finished-item prices.
State-bearing, excluded, non-HBM, fluid-bearing, multi-ingredient and impossible
structural rows are not guessed. First-match shadowing and modified source
coefficients are regression-tested. This addition is PERMISSIVE-only; OFF,
BALANCED and ordinary pipe mapping behavior are unchanged.

Acceptance: all 352 required dedicated-server tests passed in the clean profile
and with ProjectE/Mekanism under both BALANCED and PERMISSIVE policies. The
disposable compatibility configuration was restored to BALANCED. Twenty-two
JVM tests, 39 Python contracts, 9,112 generated JSON resources and the
5,713-entry ledger passed. Current ledger states are 163 behavior-complete,
503 partial, 1,517 registered-only, 3,485 missing and 45 verified entries;
the overall port remains incomplete.

The full `verifyModernization` plus JEI-enabled `verifyClientSmoke` gate passed
in 7m 31s. Actual two-JVM recovery retained a Large Turbine's 800 mB input,
two mB exhaust and 400 HE partial snapshot, then completed to exactly ten mB
exhaust and 2,000 HE without replay or idle deletion. Solar buffers, the aimed
mirror and a tool selection stored in a vanilla barrel survived disk reload.
Five actual subsequent server ticks with one mirror (at most four heat) did
not fabricate a fifty-heat operation or change the retained fluids.

Real client tool packets selected an actual boiler part and aimed thirteen
mirrors. A finite 100 mB vanilla-water supply became 10,000 mB normal steam,
then 100 mB spent steam and 20,000 HE; 200 FE was actually extracted. Original
aimed panels/beams, turbine rotor/body/loop, 43-slot menu, physical-part hover
HUD and JEI's four Large Turbine stages plus solar heat requirements passed.
A separate valid 5-billion-HE-capacity saved-state fixture verified unsigned
short transport above 32 bits; it is not generated solar energy or the default
100M HE machine rating. Genuine production state and player inventory, weather
and time were restored afterward. The Chemical Plant icon regression remained
inside its 16-pixel box.

Initial daylight tests correctly produced no heat beneath retained terrain;
opening shafts let ambient water flow back in. The permanent fixture now places
its complete field above the highest actual terrain and cleans it up on success
or assertion failure, without weakening production sunlight or 52-heat checks.
It also checks nighttime shutdown, cleared links, repeated calls, complete
output quanta, pressure, real tool interaction, stale handles and saved buffers.

A test-harness capture/cleanup follow-up reran datagen, release/JAR validation,
the exact packaged server and the full real-client sequence in 4m 18s, reusing
the already-passed server world. The dedicated Large Turbine body view, solar
field, GUI, HUD, Chemical Plant and JEI captures were inspected. Actual default
font widths for the three notes are English [118,141,135] and Russian
[118,153,116], within 160 px, with the last baseline ending at 98/102 px.
The solar JEI capture still contains the ordinary tool-hover tooltip despite
the native cursor warp; the independently checked text bounds are not a claim
that the screenshot is tooltip-free. No production physics/model change was
made for that capture issue.

The final reobfuscated release booted/saved on Forge 47.4.20 and is byte-identical
to its installed server copy. SHA-256:
`b4ac6d0f1779bc4ecc935d61365de26ec984e4168ae9b42039a62d45bd4c2b47`.
Client evidence is Linux software-rendered development-profile automation,
not native Windows, shaders, a full manual survival run or every modpack.
The exact release JAR was independently exercised on the dedicated server.
No player save or external modpack was changed. Complete Leviathan/peripheral
parity and other reactor/thermal families remain separate unfinished work.

## WATZ, Rotary Furnace and source/economic repair (2026-10-23)

The former WATZ no-op now has original 111-cell stackable segments, 24 pellets per
segment, twelve fresh/spent fuel families, physical paid bolting, a real pump
and redstone control, finite shared coolant/hot-coolant/mud pools, authenticated
inventory locks, safe recovery, and thermal rather than invented electrical
output. See [WATZ_REACTOR.md](WATZ_REACTOR.md) for construction and boundaries.
The real closed-primary/closed-secondary test exports 406,400 FE from fresh pellets,
conserves 64,000 mB primary coolant and 32,000 mB water-equivalent secondary material,
and reaches safe off recovery after 257 actual ticks without injected heat,
steam, electricity or a synthetic world clock.

Overflow captures only the original top head and pump; lower installed fuel is
retained. A versioned loaded-only journal shares a bounded server work budget,
indexes affected chunks, persists effect/product cursors and cancellation
tombstones, and participates in the existing permission-protected radiation job
commands. Aftermath is actual nonrenewable flowing mud with bucket cleanup,
full-hazmat contact protection and independently controlled local corrosion and
radiation. No removed global-pollution/coal/lead mechanics are reintroduced.

Rotary Furnace now uses its original 75-cell body, solid fuel, steam bills,
auxiliary solvent, exact 100:1 spent-steam remainder and actual molten-material
output into reusable-mold Foundry Basin casting. Twelve source rows are
represented without silently turning generic bedrock fragments into iron.
Original tier-two-anvil construction is paid. Work uses exact half-tick integer
units, so a 400-tick bill cannot silently demand a 401st floating-point step.
The restart fixture preserves 199/200 paid work, consumed coal, 37/17 unused steam,
a 75-unit compression carry, and actual stored exhaust; completion produces
exact 800/50 spent steam and two genuinely cast Saturnite ingots without replay.

Missing source steps restored include the ten original Arc Furnace solid-mode
silicon rows (liquid mode was an alternative, not a discarded coproduct), actual
WATZ fuel blends/PUREX recovery, and vanilla/Forge copper-ingot shredding into
one HBM copper powder. The latter is proven through actual paid shredding and
blade wear before feeding Rotary, rather than assigning a finished-dust price.
The published bolt recipe ID now produces canonical DURA bolts; older stock
retains lossless 1:1 compatibility conversions without competing ingot patterns.

ProjectE Rotary casting composes the actual feed/solvent/mold material bill in
PERMISSIVE, with bounded tag alternatives, exact integer batches, first-match
validation and no positive finished-item or molten-fluid anchor. Explicit zero
opt-outs protect all 24 WATZ fuel identities and stateful cores/mud buckets from
ProjectE's independent vanilla crafting mapper. New policy regressions exercise
actual mapper callbacks, not availability metadata: all eight affected mapper
registrations now have dependency-based availability and independent OFF/
BALANCED/PERMISSIVE conversion guards. In particular, an already enabled generic
machine mapper cannot leak ordinary conversions while HBM policy is OFF.

ProjectE itself persists mapper enable switches. An older first BALANCED/OFF
launch can leave `HBMModernizedRotaryCasting = false` in its mapping.toml;
changing HBM policy does not and must not override an explicit ProjectE disable.
Only the disposable QA profile's switch was explicitly enabled for integration
testing. Player/modpack configuration was not rewritten.

The source audit now understands inventory-input anvil construction, strict
deterministic PUREX output tags and reusable whole-WATZ facility prerequisites,
not just a reachable pump. Fresh clean-profile export covers 3,952 routes:
2,966 reachable, 918 unresolved, 32 disabled, 30 unsupported vanilla/dynamic routes
and six typed runtime adapters; no invalid recipes or warnings. It finds 2,074
reachable resources, 222 roots and 72 unseeded cycles. All eleven reference bomb
loadouts retain dependency paths. Engineering has 104 reachable, 14 blocked and
35 without an audited recipe; this is not a full survival-playthrough result.

WATZ's whole HBM-only survival chain remains explicitly partial: fuel columns
need hard plastic, whose chlorine chain reaches the still-missing density-NBT
Ore Slopper separation. Borax depth generation and optional foreign NQD/NQR
sources are not invented as free roots. State-bearing formed controllers and
failure/cleanup-only mud buckets are not falsely given ordinary crafting paths.

Verification: all **388 dedicated-server GameTests** passed in the clean profile
and with ProjectE/Mekanism under both BALANCED and PERMISSIVE. All 25 JVM tests,
42 Python checks and 9,251 generated JSON resources passed. The full combined
gate (`/tmp/hbm-watz-rotary-shipping-gate.log`) passed in 8m49s, including normal
two-process restarts and the exact release-JAR dedicated-server boot/save.

Real Linux software-rendered client/JEI automation passed physical Survival
placement with eight paid finishing bolts, both 60-slot WATZ menus, 32-bit heat
and double flux, shared 128k tanks, lock synchronization, hot-fuel blocking,
actual pickaxe/redstone shutdown, cooled fresh-fuel recovery and spent
automation. Both cores received actual renderer skylight 14 versus exterior 15;
the source texture and normal render light were unchanged. All 24 sprite
palettes passed pixel/alpha/desaturation checks. Actual EN/RU font bounds for all
twelve JEI kinds reached at most 122/140 pixels vertically, within 160 pixels
width. Rotary's 41-slot menu, original piston/world model, real 80,000-steam paid
operation, reusable-mold casts and linked molten-material JEI routes passed.
Chemical Plant icons and selectors were visually inspected inside their frames.
The full legacy smoke continued through missiles, Soyuz and the nuclear flash.

Release SHA-256:
`2d29a4ee78b950031e37eb3aee7ee9bbf25322ee37495b61ca01e5e86fcb1301`.
The installed server copy is byte-identical. This remains Linux development-
profile client evidence plus exact-JAR dedicated-server evidence, not an exact-
JAR client, native Windows, shader, arbitrary-modpack or complete manual survival
acceptance claim. The parity ledger remains conservative: 5,713 entries include
163 behavior-complete, 515 partial, 1,515 registered-only, 3,475 missing and
45 verified. No player save or external modpack was changed.

## 2026-10-23: Ore Slopper, typed bedrock resources and borax

The follow-up [bedrock-processing slice](BEDROCK_PROCESSING.md) restores the
original six-density resource path rather than introducing a finished-material
shortcut. The earlier "JSON-only Slopper" description was inaccurate: partial
NBT processing existed, but drill depth/negative-hardness filtering, density
scaling, whole-ore fragment yields, waste handling and terminal routes were
also broken. The four-octave source density field now agrees with the scanner
and sample factory. Naturally generated deposits are paid, repeatable drill
sources; the missing original Mining Drill assembly bill is restored.

Ore Slopper now forms its original 84-cell ownership body with eight outward
ports, 47-slot menu, seven-part source animation, level-three speed/effect
upgrades and original 600-tick/120,000HE cycle. It converts 1,000mB water into
1,000mB SLOP in separate 16k tanks. Server-owned recovery, per-family fractional
credits, validated input fingerprints, stale-handler invalidation and portable
fluid/credit state replace silent loss or transferable free work. The original
open-mouth collision and independently configurable active blade damage are
restored without passive item/asbestos hazards.

All 43 original fragment identities now appear in their real centrifuge grade
tables with actual crumbs. A fragment no longer accidentally yields an entire
ore/ingot. Crucible accounting saves exact ninth-mB credits separately by element;
JEI, audit and ProjectE casting use exact integral batches such as nine iron
fragments to 1,000mB. Coal/lignite/emerald/diamond retain their original integer
quantum yields and melt targets. The eleven paid 9:1 non-smeltable mineral washes
are explicitly documented modernization repairs, not invented legacy recipes.
Opaque samples and portable Sloppers have explicit zero-EMC exclusions; no new
positive finished-item or molten-fluid EMC anchors were added.

Borax now has actual configured/placed Overworld generation, original radius5/
fill0.8 and depth-stone shell, protected foreign blocks and a sealed bottom.
Its restart-required generation toggle does not remove recipes or retrogen old
chunks. Old saved bedrock deposits retain their stored tier/fluid metadata;
there is no silent migration of admin-customized deposits.

The genuine-machine progression fixture mines composition-bearing ore, sorts
it, washes/centrifuges typed chlorocalcite, recovers chlorine, makes four PVC,
and assembles three actual WATZ columns. It also follows earned chlorine into
radio-solvent/RAD crystal processing, real fractional borax melting, mold
casting, shredding and the original crystallizer route. All coproducts and
fractions remain accounted for. This exposed and fixed the Crystallizer's free
baseline productivity bug: input-retention probability now requires an actual
EFFECT upgrade, with the original level-three limit.

Fresh machine-required audit: 4,056 routes, 3,356 reachable, 632 unresolved,
32 disabled, 30 unsupported and six runtime adapters; 2,357 reachable resources,
225 roots, 60 unseeded cycle groups, zero invalid recipes and zero warnings.
Natural bedrock is a placed-feature state requiring a constructible paid drill
and bit, not a free generic sample. The low-tier Slopper witness represents 22
sequential sample cycles with refilled/drained tanks, not one impossible 22k
fluid operation or an EMC conversion. Engineering has 116 reachable, two blocked
and 35 without audited recipes; all eleven reference bomb loadouts retain paths.
These dependency results are not a full manual survival playthrough.

Verification: all **416 dedicated-server GameTests** passed in the clean profile
and with real ProjectE/Mekanism under both PERMISSIVE and BALANCED. The actual
ProjectE API reports zero EMC for plain/composition-bearing raw samples and
portable Slopper buffers; exact fragment-casting mapper coefficients conserve
material. The disposable compatibility profile is restored to BALANCED. All
27 JVM tests, 44 Python contracts and 9,362 generated JSON resources passed.

The full gate passed in 9m57s (`/tmp/hbm-slopper-shipping-verified.log`), including
all existing restart fixtures and the new actual two-JVM Slopper and fractional
melting fixtures. Slopper resumes paid599/600 work using the final200HE after
239,800HE before restart, preserving six ore credits and exact2,000water/SLOP.
Crucible saves111mB plus1/9mB after one paid fragment; eight further paid fragments
after disk restart produce exactly1,000mB, with no replay or foreign-element
credits. New dropped-item assertions isolate actual break UUIDs from old ambient
items in reused QA worlds; they still require exactly one portable machine and
one source item. Fresh-BE portable loading caught and fixed a real flat-tank-NBT
guard bug that same-instance reload tests had hidden.

Real Linux software-rendered client/JEI automation passed Survival placement,
native vanilla-water tank and three actual ducts, physical FE port charging,
recovery pause/resume,47slots,13-word telemetry, finite120,000HE/600tick work,
six real bases×2 and exact1,000SLOP. Seven original model groups, moving carriage/
hydraulics/bucket/cutters/fan and inert dust were rendered. All43 actual fragment
sprites passed authored-pixel/palette/alpha/16px bounds checks. Chemical Plant
oil processing, icon/selector frames and all prior reactor/weapon interactions
passed; final screenshots were manually inspected.

Manual screenshot review found that the initial166px Slopper JEI category ran
off the minimum480px window despite category-local text bounds passing. The
UI-only correction retains every note in a145px category, uses a compact
localized title inside the original44px header, and now asserts JEI's actual
whole-window bounds for both processing pages. Final EN/RU note bottoms are
144/145 and124/145; the real JEI window is198×182 at(114,45) in a427×240 logical
viewport. Fresh screenshots confirm the full bottom border and final note.

The UI-only follow-up passed in6m8s (`/tmp/hbm-slopper-ui-release-final.log`),
rerunning datagen, unit/assets checks, real client interaction and the rebuilt
exact-JAR server boot/save. It explicitly reused the just-verified416-test
server world/log because no machine, recipe, physics or persistence logic
changed. The final48,914,980-byte release JAR SHA-256 is
`6ec8ff143d5ba54e0e7b90b398630f89fc3ff243602e976cbca891ed9d9bac8e`;
the installed server copy is byte-identical.

This remains development-profile Linux client evidence plus exact-JAR
dedicated-server evidence, not an exact-JAR client, native Windows, shader,
arbitrary-modpack or full manual survival acceptance claim. Optional NQD/NQR
materials remain externally sourced. The conservative5,713-entry parity ledger
has163 behavior-complete,519 partial,1,514 registered-only,3,472 missing and
45 verified. No player save, production server or external modpack was changed.

## 2026-10-23: Standard Compressor and fusion coolant foundation

The fusion audit found that the actual torus, ignition/plasma attachments and
component construction remain unported, and its cold-perfluoromethyl supply
depended on the decorative Compressor. That dependency is now restored as an
operating source-faithful machine; it is not a fake cold-fluid chemical recipe
or a claim that an energized `iter` placeholder is a fusion reactor. See
[COMPRESSOR.md](COMPRESSOR.md) and the durable
[FUSION_PORT_AUDIT.md](FUSION_PORT_AUDIT.md) for operating instructions and the
remaining original facility requirements.

The published `compressor` ID now forms the original60-cell compound structure,
three outward base ports,40-slot GUI, piston/fan and actual nonloop stroke sound.
Its100kHE/paired16k tanks implement all five original special rows and generic
compression for every valid registered source fluid at input pressure0..4.
The cold-fluid path is two actual50tick,2,500HE/t operations, preserving a real
P1 intermediate:250,000HE per1,000mB cold coolant. The existing normal-PFC
Chemical Plant route is exercised first in the real-machine progression test.

Source construction was underpriced because legacy cast plates represented
three ingots and shells four. The existing recipe ID now uses12 modern cast
plates and8 modern shells instead of8 and2, preserving the original32steel
ingots plus4 copper plates,3 motors and1 analog circuit. Its200t/100HE bill and
actual assembler consumption are tested, without a positive finished-item EMC
anchor.

The shared native receiver previously called Forge's pressure-zero insertion,
making P1 native transport impossible. Native insertion/extraction now validates
the real pressure coordinate, type and space; raw Forge views and both drain
overloads cannot silently downgrade compressed contents. Native networks keep
P0/P1 channels separate, reject malformed pressure-range indexing and avoid
loading neighboring chunks for transfer/subscription. P0 remains ordinary Forge
fluid, including vanilla-water compatibility. Pressure-safe portable machine
buffers are excluded by both HBM mapping tags and explicit ProjectE zero values.

Paid work survives power loss, backpressure, pause and disk restart. Config or
installed-upgrade changes invalidate that cycle without refunding spent power
or consuming fluid, closing the reproducible upgrade-sharing exploit. Version2
saves validate the actual latched recipe and attainable upgrade snapshot instead
of accepting forged cheap duration/cost fields. Future schemas stop processing
with recoverable contents; oversized saved fluid amounts do not expand source
capacities or disappear during recovery.

All **433 dedicated-server GameTests** passed clean and with real ProjectE/
Mekanism under PERMISSIVE and BALANCED. The actual ProjectE API confirms that
empty/pressure-bearing Compressor items cannot acquire clonable EMC. The
disposable compatibility profile is restored to BALANCED. All30 JVM tests,
46 Python contracts and9,362 generated JSON resources passed. The complete
shipping gate (`/tmp/hbm-compressor-shipping-gate.log`) passed in10m18s, including
all existing fixtures, the new two-JVM Compressor restart and exact reobfuscated
release-JAR boot/save.

Restart evidence preserves actual earned1,000mB P1 output and paid49/50 work.
The final2,500HE completes the next batch; a native pressure-aware handoff and
250,000HE second stage yield exactly2,000mB cold P0 fluid into a real barrel,
with no replay. Independent tests use actual five-duct transport rather than
only directly calling a tank method.

The real Linux software-rendered client passed two Survival placements, five
pressure controls, rejected filled-tank retargeting, pause/recovery/refill,
five native ducts, exact250kHE/100tick cold-fluid production and Forge extraction
safety. All three original mesh groups, moving piston/fan, strict16px item
bounds and actual stroke audio channel were checked. JEI enumerates all820
valid source-fluid/pressure operations, retains distinct P1 ingredient identity
and aliases ordinary Forge focus only for P0. Both actual198×182 windows fit
inside the427×240 logical viewport; EN/RU notes end at114/140 and124/140. Five
fresh screenshots were manually inspected, including whole borders and pressure
captions. The source PFC images are deliberately very pale, not missing sprites.

The fresh clean-profile audit covers4,876 routes:3,705 reachable,1,103 unresolved,
32 disabled,30 unsupported and six typed adapters. It records2,696 reachable
resources (including distinct pressure coordinates),225 roots,60 unseeded cycle
groups, zero invalid recipes and zero warnings. Cold PFC now has a genuine
machine-required dependency path; ordinary P0 fluid cannot satisfy P1 inputs.
All eleven reference bomb loadouts retain paths. Registered-state growth is not
misreported as newly ported items or a full survival-playthrough result.

Final49,039,495-byte release JAR SHA-256:
`e903975eb0f003c642d85f54916ecd28cef8dcca6d2dbd1c999ae5aaee5d99c6`.
The installed production-Forge QA copy is byte-identical. This is Linux
development-client plus exact-JAR dedicated-server evidence, not an exact-JAR
client, native Windows, arbitrary modpack, shader or full manual survival claim.
Compact Compressor and the fusion facility remain separate unported work. The
conservative5,713-entry parity ledger contains163 behavior-complete,521 partial,
1,514 registered-only,3,470 missing and45 verified. No player save or external
production server/modpack was changed.

## 2026-10-24 — source Fusion Torus facility and calcium prerequisite

The published `torus`, `struct_torus_core`, `klystron`, `collector`, `coupler`
and `boiler_fusion` IDs now have actual source-derived behavior. This is the
925-cell component-built Torus, not the separate `iter` placeholder. It retains
484 welded BSCCO coils,160 blankets,280 motor/piping blocks and a recoverable
core; the Klystron has its184-cell body and original ports. Physical reciprocal
ignition/plasma links are cached and processed once per world tick; couplers
forward only next-epoch pulses. Source cooling, continuously paid fuels and
solenoids, collector bonus, coproduct backpressure, safe recovery, lifetime-safe
capabilities and versioned persistence are covered by real facilities.

BSCCO alloying uses exact2/2/2/3 nugget quantities rather than rounded111mB.
Crucible alloys, melting, casting, audit export and JEI agree on exact material
batches. Nugget molds cast9 nuggets from1,000mB, removing a rounding-profit loop.
Both empty-crafted torches refill through real item fluid capabilities and weld
physical coils with fuel and exact steel cost; saved paid weld credit does not
become free material. Stateful cores/tools are NoEMC. The PERMISSIVE exact-alloy
mapper uses real first-match melting and fractional ProjectE arithmetic, not
finished-material price anchors.

The survival audit exposed a missing calcium root. Actual heat-driven Combination
Oven recipes now produce calcium plus50CO2 from limestone or250chlorine from
chlorocalcite, for20,000TU paid work. A real exchanger supplies heat; no FE buffer
or free heat is invented. Gas recovery, paid-work backpressure/reload, invalid
fluid rejection and stale item/fluid handles are tested. Old published
fluid-input recipes remain explicitly labeled compatibility behavior. The
auditor now treats their input fluid honestly rather than inventing an output.

The complete headless/restart/JEI-client/release-JAR gate passed in11m50s
(`/tmp/hbm-fusion-shipping-final2.log`,51 tasks). It passed470 dedicated-server
GameTests,37 JVM tests and9,392 generated JSON checks. All48 Python tests pass.
Real ProjectE/Mekanism runs passed463 tests under BALANCED and468 under
PERMISSIVE; these runs preceded the final two menu-order regression tests.
The QA policy was restored to BALANCED. Actual PERMISSIVE values remain zero for
calcium, strontium, bismuth nuggets, BSCCO/dense wire, raw coils and Klystron;
copper nuggets have14EMC. Zero means unpriced, not a missing survival recipe.

Two real JVMs retain99/100 paid fusion ticks and collector bonus, reject saved
usable-pulse replay, and pay the final tick to earn exactly two charged pellets.
A separate two-JVM oven fixture preserves partial heat work, exchanger heat,
limestone, gas output and output blockage, then completes exact calcium/CO2 work
without replay. The GUI run also exposed and reproduced an old test-harness
close/open ordering race: vanilla ignores the old close packet's container ID.
The harness now waits for the actual server close before opening the next panel.
Heat Exchanger edits survive initial synchronization; live packets accepted both
23,456 cooling operations and7-tick delay.

The Linux/Mesa software-rendered client performed actual Survival core/raw-coil
placement, fueled welding and five attachment placements with inventory debit.
It exercised both source GUIs, all ten selector definitions, recipe clearing,
32-block access, actual cold startup, colored plasma/magnet/rotor/flanges,
source audio shutdown, physical HUD and full steam-stage processing that exports
1,904FE and returns8mB vanilla water. The capacity fixture explicitly preloads62
pellets; only the final two are earned. JEI checks real fusion phases, boiler,
exact BSCCO and calcium pyrolysis in bounded windows with English/Russian notes.
Fresh chemical-plant captures confirm the recipe icon inside its button and all
selector icons inside their frames. These are automated Linux interactions,
not native NVIDIA/Windows, shader, arbitrary-modpack or full manual survival
acceptance, nor proof of all ten advanced phases' resource chains.

The fresh machine-required audit has5,006 routes:3,773 reachable,1,165 unresolved,
32 disabled,30 unsupported and six adapters;2,709 reachable resources,225 roots,
59 unseeded cycle groups and zero warnings/invalid recipes. Torus-core and
Klystron construction now have dependency paths. All eleven bomb reference
loadouts retain paths; nuclear engineering has119 reachable, two blocked and32
without audited recipes. The conservative5,713-entry parity ledger remains
partial:163 behavior-complete,533 partial,1,512 registered-only,3,460 missing and
45 verified. MHD, Fusion Breeder, Plasma Forge, higher-phase gas sources, complete
advanced EMC coverage and broad manual survival remain separate work.

Final capture review caught a test-only timing defect: the initial selector
capture preceded its first rendered frame. The corrected fixture requires an
actual Forge `ScreenEvent.Render.Post` and eight client ticks before capture;
the fresh selector image visibly contains all ten framed icons and its controls,
with four completed frames recorded. The follow-up clean470-test/client/JEI/
exact-JAR gate passed in9m2s (`/tmp/hbm-fusion-selector-final.log`). Both fresh
chemical-plant and fusion captures were manually inspected. The prior real
two-JVM evidence is unchanged; only the selector capture helper and its mandatory
gate marker changed after the full11m50s gate.

Final49,458,868-byte release JAR SHA-256:
`8977d7dafd5287c83b2e2204ea045938c1df7e4dc687f4a3b523335adff1676a`.
The installed production-Forge47.4.20 QA copy is byte-identical and passed its
runtime check. All worlds recreated or modified by these checks were disposable
repository QA fixtures; no player world or external production server was touched.

## Fusion MHD and neutron breeding (2026-10-24)

The published `mhdt` and `breeder_fusion` placeholders now have operating source
implementations. MHDT uses the original275-cell compound body, three rotated
power/coolant ports, two4k tanks,135% plasma conversion with the source low-plasma
penalty, and a bounded persistent1BHE buffer. Backpressure preserves paid energy
and coolant instead of overwriting output. Native/FE port views keep lifetime
guards while sharing one backing-store identity; native distribution withdraws
actual energy before crediting recipients and refunds unused withdrawal.

The60-cell Breeder has the original39-slot menu, five physical fluid ports,
two16k tanks and strict `progress > 10000` neutron work. It observes full neutron
flux without taking a thermal-plasma share. The canonical table defines13solid
and3liquid rows; only15are bound in the clean runtime because no real lithium
block exists. A synthetic Forge empty-tag barrier is not a real input and never
appears as a playable JEI recipe. Six missing tar/C4 rows and one two-identity
meteorite-sword conversion remain explicitly unsupported. Irradiated food item
identities do not imply full downstream food parity.

The fresh audit initially exposed missing quantum-chip and atomic-clock
producers. Inspection of original `AssemblyMachineRecipes126-143` and the
default-false `enable528` setting proved these have ordinary Assembler routes;
the optional Precision Assembler is not mandatory. Both original normal-mode
recipes are restored with their actual plastic alternatives and material mass.
Paid tests produce16chips and16clocks, solder four existing Quantum Circuits
(40MHE plus1,000mB helium4 each from finite chargeable batteries), and construct
one MHD generator through its real1,200-tick recipe. No finished-circuit EMC
anchor, free-power recipe or substitute late-game material was introduced.

The clean dedicated suite passes487required tests. It includes all rotated
physical ports, exact conversion and backpressure, stale/unloaded capability
views, server packet guards, native three-port conservation, strict breeding
rows, actual201-epoch lithium-to-tritium followed by D-T startup, and the paid
circuit construction chain. JVM conservation tests cover under-extraction,
vanishing providers and rejected/partial receiver commits. The explicit HBM
Schrabidate dense wire retains one-ingot source hazards; compatibility tags do
not assign those hazards to foreign items. Stateful MHD/Breeder items are
explicitly excluded from EMC.

The current machine-required graph has5,043routes:3,810reachable,1,165unresolved,
32disabled,30unsupported and six adapters;2,727reachable resources,225roots,
58unseeded cycle groups and zero invalid recipes/warnings. Both new machines
have construction paths; nuclear engineering has126reachable, two blocked and
32without audited recipes. All11bomb reference loadouts retain paths. These
are dependency results, not a complete manual survival playthrough. The
5,713-entry parity ledger remains conservative:163behavior-complete,536partial,
1,512registered-only,3,457missing and45verified. Plasma Forge, advanced gas
source chains and the unsupported breeding rows remain separate work.

The full Linux/Mesa client run passed actual Survival placement of both new
machines, original model/coil motion/audio, the physical MHD HUD, the39-slot
Breeder GUI and authenticated recovery controls. Its independent final invoices
record429full D-O epochs,361,968,750FE exported into a real battery,21,450mB warm
PFC plus4,000mB unused cold from25,450mB provided,10,725,000magnet HE and
107,250,000Klystron HE plus1,072,500AIR. Gold-to-Au198 and light-oil-to-reformate
complete exactly once with real neutrons; no plasma/flux injection is used.
All three actual JEI pages fit198x182 windows inside427x240. Canonical English
and Russian notes are measured with the real font; the corrected MHD canvas
retains all required text through its145px Russian bottom. Fresh chemical-plant
checks still show a framed recipe icon and a mesh projection inside16px.

This run found and fixed an actual ordinary-packet MHD client-sync defect while
keeping disk loads unable to restore usable pulses. It also hardened the QA
helpers: actual local Shift input and empty hands are required for recovery,
source recipe IDs use exact matching, and a focused JEI debug mode cannot emit
the full-suite success marker. These are automated Linux/software-rendered
checks, not native NVIDIA/Windows, shader, arbitrary-modpack or full manual
survival acceptance. Only disposable repository QA worlds were used.

The new real two-JVM checks pass both conversion paths. MHDT retains843,750paid
HE and50mB warm PFC, exports300,000FE plus543,750native HE, and generates its next
output only after freshly paid ignition and50mB cold PFC. The Breeder retains
exactly10,000work and one lithium after200actual source epochs (50MHE and500kAIR
consumed), then spends the next epoch after restart to produce exactly1,000mB
tritium. Saved transient plasma/neutrons cannot be replayed. The older99/100
Torus fixture now refreshes its actual thermal/epoch checkpoint while waiting
for the longer parallel Breeder preparation; pausing fuel processing does not
freeze the real cryogenic loop or falsify its disk snapshot.

The final clean shipping gate passed51tasks in13minutes
(`/tmp/hbm-fusion-converters-shipping5.log`):487GameTests,44JVM tests across18
suites,48Python contracts,9,398generated JSON resources, real client+JEI,
byte-identical reobfuscated-JAR Forge47.4.20 boot and actual two-JVM persistence.
Fresh chemical, MHD, Breeder and all three JEI captures were visually inspected.

Real Mekanism10.4.16 plus ProjectE profiles independently passed all487tests in
BALANCED (2m58s) and PERMISSIVE (2m39s). The actual Mek cable exports a finite
earned100,000HE remainder through a physical MHD port; native three-port output
uses the same stored-energy owner. Both policies enforce zero EMC for fresh and
paid-state MHD/Breeder items. No arbitrary third-party material inherits HBM
hazards. Some advanced inputs, including calcium/strontium forms and BSCCO,
remain unpriced even in PERMISSIVE; this is not full advanced EMC coverage.
The disposable compatibility configuration was restored to BALANCED.

Final49,609,932-byte release JAR SHA-256:
`e034d6721a254c2a1bea9101962cb29543263b8f7c5456a43c10cf8847ef24a9`.
The installed production-Forge QA copy is byte-identical, and the hash remained
unchanged after both compatibility runs. No external production world/server
was modified.

## Plasma Forge and source circuit prerequisites (2026-10-24)

The published `plasma_forge` ID now has the original333-cell compound body,
ten rotated automation ports, sixteen machine slots and twelve positional recipe
inputs. Fifteen source recipes are bound; twenty originals tied to unported
ICF/DFC and special systems are explicitly unsupported. Selection, ignition,
per-epoch HE, whole-cycle fluid/items, output backpressure, paid fingerprints,
isotope credits and recovery are independent validated contracts. Unsupported
save versions quarantine processing and forwarding. No registered plasma fluid
or ordinary FE input substitutes for a live physical plasma connection.

The shared iterative dispatcher forwards `ceil(plasma*.75)` through the Forge
with unchanged neutron flux/color. Identity and epoch guards prevent duplicate
faces, cycles and replay; no usable transient relay pulse is saved. Local pause
or blocked production does not suppress an otherwise valid downstream link.
Actual reverse-coordinate two-Forge/Torus/MHD tests pay each machine separately.
Welding conserves the source mass using6modern2-ingot casts to3modern4-ingot
welded plates for two legacy operations, doubling duration/fluid, not HE/t.

The normal-mode Quantum Computer has its original600t/250kHE-per-tick/6000coldPFC
recipe. The solderer now scales its buffer to20recipe ticks (5M for this bill),
instead of being unable to pay one tick from its old100k buffer. Native/FE,
physical-port and fluid views have lifetime guards; input fluids can be selected
by a real supported identifier before ingredients arrive. Queries/simulation do
not change the tank, and retargeting cannot relabel retained contents. Paid
fingerprints and portable recovery preserve resources. The two installed-upgrade
effect slots remain visibly reserved and reject new items; legacy contents can
still be removed. Recipe ingredients such as SpeedIII remain genuinely consumed.

The fresh audit exposed the absent SpeedI/template prerequisites. The original
plastic/basic-circuit template variant is restored, followed by genuine SpeedI
using red-copper dust: original `MINGRADE` is red copper, not Advanced Alloy.
SpeedII/III now consume processed microchips rather than raw silicon circuits;
other upgrade families are deliberately unchanged. A dedicated paid contract
crafts the real template, shreds four red-copper ingots for1200HE/four blade uses,
then consumes earned template/dust→SpeedI→II→III→Quantum Computer. This is a
controlled machine-contract test, not an entire manual survival playthrough.

New full I131/Xe135/Cs137 powders pack/unpack exactly9tiny to1full, retaining
explicit isotope hazards and source booster durations. Natural iodine/astatine
are not substitutes. The Schrabidate cast genuinely uses2000mB and remelts to
exactly that amount. The test now proves six333mB pours cannot cast at1998mB,
then requires the last2mB; the initial four-pour failure was fixture underfill,
not permission to round the material bill. HDE and genuine Gerald use their
actual mass/identities. Their ICF-only stellar-flux/CFT and discovery acquisition
remain unported. A blank blueprint folder cannot satisfy the earned discovery
state, and the published satellite fallback is not the genuine Gerald recipe.

The real Linux/Mesa+JEI client found and fixed a live rendering crash: the
additive POSITION_TEX_COLOR buffer requires UV before color, unlike NEW_ENTITY.
Both actual BufferBuilder formats now have a fail-fast vertex regression. The
subsequent focused and complete client runs pass source mesh/ring/arms/jet,
three-layer plasma/beam/item/bolts/audio, Survival placement, GUI selection and
recovery, ordinary-FE rejection as ignition, and downstream real Boiler output.
The complete run pays75,010,000HE for iron plus boosted tungsten, uses2000oxygen,
and earns one Quantum Computer for150MHE/6000coldPFC. It records472paid D-O epochs,
11,800,000magnetHE and118,000,000KlystronHE plus1,180,000AIR.
Actual52/47-slot GUIs and all15canonical EN/RU JEI rows fit the minimum viewport.
The original Forge GUI artwork is retained; only unused gaps are compressed.
The original new template sprite is checked by hash, not replaced with a stub.

Fresh chemical-plant captures still pass all framed selector/recipe icons and
the actual item projection:1.8906,1.5463..14.1094,14.5018 inside16px. The full
client record is `/tmp/hbm-plasma-forge-shipping2.log`; its later failed restart
fixture does not invalidate or turn that log into a successful full release gate.

All500 clean dedicated-server tests pass, including the added source upgrade
chain, six Forge engine and six progression tests. All500 also pass with real
Mekanism10.4.16/ProjectE BALANCED. The50JVM tests span21suites;49Python contracts
and9429generated JSON resources validate. The machine-required HBM-only graph
has5091routes:3836reachable,1167unresolved,52disabled,30unsupported and6adapters;
2737reachable resources,225roots,58unseeded cycle groups and0warnings/invalid
recipes. Quantum Computer, Forge and Schrabidate cast have construction paths;
HDE remains blocked. Engineering has129reachable,3blocked and32without audited
recipes; all11reference bomb loadouts retain dependency paths. The5713-entry
ledger stays conservative:163behavior-complete,545partial,1509registered-only,
3451missing and45verified. None of this is full fusion or full-mod parity.

The final headless gate passes46tasks in8m44s
(`/tmp/hbm-plasma-forge-final-permissive.log`):500GameTests with actual Mekanism
and ProjectE PERMISSIVE,50JVM tests,49Python contracts, generated resources,
parity validation, a byte-identical reobfuscated-JAR Forge47.4.20 boot, and real
two-JVM persistence. BALANCED independently passes the same500GameTests
(`/tmp/hbm-plasma-forge-final-balanced.log`); its earlier failed QA warm-up check
is not described as a successful whole gate. Both policies enforce zero EMC for
fresh/resource-bearing Forge and solderer items and all six full/tiny isotope
powders. The disposable compatibility config is restored to BALANCED.

Restart testing exposed fixture assumptions rather than permission to bypass
machine physics. A temporary load expired for74Forge parts; its QA fixture now
derives and holds exactly five actual facility chunks, preserves pre-existing
forced states, and releases owned tickets. Production still pauses on unloaded
parts and does not force those chunks. It retains real24boosted source epochs,
96/100work, six unconsumed casts and36isotope credits on disk. Only the fresh25th
paid epoch produces three welded plates, paying2500HE/25credits total; no saved
plasma is replayed. All five QA chunk tickets are released after verification.

The solderer first checkpoint is explicitly300manual machine-work calls, not
300first-JVM world ticks. A genuinely charged80MHE Spark battery pays75MHE,
retaining5MHE, inputs,6000coldPFC and one real blocking stone. After the second
JVM, extraction recovers that stone and300consecutive actual world work ticks
consume exactly70MnewHE plus the retained5M. Total150MHE/6000coldPFC yields exactly
one Quantum Computer; an extra world tick cannot replay it. A bounded pre-work
ticker-attachment warm-up allows only unchanged progress/resources and zero new
funding, not manual tick calls. The one QA core-chunk ticket is released. Old
transport proofs are observed and scoped jobs cleaned before waiting for this
longer independent machine test; a moving Soyuz need not stay in its launch box.
The Gadget's genuine ticking fuse/ticket remain checked through final shutdown.

Final49,826,386-byte JAR SHA-256:
`20d6f7c511423fd0465a19540cdaf388a0d37a871fc30dd6eae5104d0db7417a`.
Its installed production-Forge QA copy is byte-identical. These are disposable
QA worlds only; no external production server/world was changed. Full manual
survival, shader/GPU combinations and the unsupported source systems remain
separate acceptance work.

Final HBM-only rerun `/tmp/hbm-plasma-forge-final-clean.log` passes all500tests
in2m42s. Its fresh runtime export contains only Minecraft/Forge/HBM/Architectury;
the regenerated default audit and endgame reports match that exact timestamp
and the clean counts above, with0invalid recipes/warnings. The separate
Mekanism/ProjectE snapshot is retained as
`build/reports/recipe-audit/projecte-mekanism-balanced-runtime.json`. Both release
JAR copies retain the final SHA-256 above after this clean rerun.

## ICF and supporting industrial slice — 2026-10-24

This is a functional creative/admin-accessible **partial port**, not complete
ICF survival progression or completion of the original roadmap.

The actual408-cell vessel, twelve-slot inventory, six physical ports, thirteen
pellet fuels, passive eight-slot Press and sealed laser banks now operate on the
server. Loaded-only world epochs aggregate actual paid optical paths before
one reaction/cooling transaction. Source heat, finite pellet depletion, retained
hot coolant/stellar flux, recovery and versioned saves are implemented. The
vessel has no direct FE input/output; the physical heat-exchanger/boiler/turbine/
condenser test exports useful FE without injecting heat or steam. Actual
Mekanism Universal Cables pay the laser PORT and Pyro lateral-port invoices.

The105-cell electric Pyro Oven and restored counted-solid Mixer produce actual
tar coproducts and fullerene; VISIBLE SILEX and Crystallizer process fullerene
ash/CFT. Source tar processing intentionally retains both declared gases rather
than copying the legacy setter's hydrogen overwrite. Genuine lead/zirconium
fine wires, dense Nd/DNT/magnetized-tungsten forms and exact foundry masses are
restored. Carbon no longer impersonates lead. Crystallizer identifiers cannot
erase retained fluid. Twelve ICF Plasma Forge rows use actual working parts:
27of35 source rows are bound, eight remain explicitly unsupported. Odd plate
counts use exact two-operation batches, and original BIGMT means Saturnite,
not CMB or Dura steel.

Real client testing found an isolated six-port Pyro machine moving its own
24k hydrogen output into its input and bypassing backpressure. The native fluid
network now uses explicit backing-store identities, shared stock/rate budgets,
strict priorities and bounded4096-pair routing for overlapping/aliased stores;
the existing unique/disjoint fast path is unchanged. Distinct A/B transceivers
still exchange their real fluid. Eight allocator unit cases and an actual
60blocked-world-tick Pyro regression cover self-routing, alias duplication,
fresh-liquid re-export, refusal and legitimate external cleanup. Chemical
Factory lane/shared/coolant views also identify their actual common owner.

Clean restart testing then caught an actual idle-laser persistence error: the
live checkpoint recorded epoch235, but both laser chunks still saved epoch35.
Heat, pellet30M depletion, hot sodium5000 and stellar1 were intact. The replay
fence now calls disk-only `setChanged()` without marking unchanged telemetry
for network updates. A dedicated paused/unpowered regression requires a dirty
chunk, exact serialized fence and unchanged client payload. The strict
two-JVM oracle was not weakened.

Verification records:

- `/tmp/hbm-icf-release-full1.log`: full default real Linux/Mesa client and
  permanent headless gate, actual Mekanism+ProjectE(BALANCED)+JEI,539GameTests,
 70Java tests across27suites,50Python checks; successful15m33s. This preceded
  the disk-only idle-fence correction and final screenshot-settling helper.
- `/tmp/hbm-icf-final-clean.log`: clean run exposed that idle-fence failure;
  this is a failed diagnostic run, not acceptance evidence.
- `/tmp/hbm-icf-final-clean2.log`: permanent headless gate passes540GameTests,
  70Java/50Python checks, exact reobfuscated Forge47.4.20 JAR boot and genuine
  two-JVM restart; focused real client also passes,10m26s. The final Mixer
  capture waits8ticks and six actual rendered frames, with consumed Soot absent
  and earned250fullerene visible. This focused run does not replace the full
  default client record above.

The client proves100actual optical epochs paid with3BHE, a genuinely pressed
D/T pellet,3B depletion, heat above signed32-bit range, earned5000hot sodium
and100stellar flux, authenticated recovery, source mesh/beam/particles and
physical-port HUD. Pyro pays400kHE and returns soot+1000CO2+250hydrogen; that
earned soot automates into a500radiosolvent/2500HE/250fullerene Mixer batch.
The real SoundManager observes the correct Pyro loop active and stopped;
human hearing is not claimed. Both canonical languages and all312ordered fuel
pair examples pass real-font checks, with four actual JEI windows inside the
427×240 GUI viewport. Chemical Plant GUI/selector icon geometry was inspected
in actual screenshots; model bounds are1.8906,1.5463..14.1094,14.5018 inside16.

The refreshed no-Mekanism/no-ProjectE audit (HBM+JEI and required loader mods)
contains5555routes:4020reachable,1459unresolved,40disabled,30unsupported and
6runtime adapters;2890reachable resources,225roots,58unseeded cycles and
0warnings/invalid recipes. Endgame checks retain11/11reference bomb-loadout
paths. Engineering reports139reachable,12blocked and35without an audited
recipe. The ICF manual welding/bolting interactions work in runtime tests but
are not yet exported, so unresolved graph nodes are not automatically broken
recipes. Clean and Mekanism/ProjectE snapshots are retained separately under
`build/reports/recipe-audit/`.

Survival remains blocked by the genuine Chimney/Ashpit soot bootstrap and the
pneumatic-piston/Boltgun construction chain; unexported ICF world conversions
must also be added to the audit before graph acceptance. Muon production,
graded bedrock roasting, DFC and remaining source systems are separate work.
No cheap soot recipe, finished-CFT EMC anchor or opaque free-pellet node hides
these gaps. Stateful machines/fuel have actual ProjectE API0 exclusions; empty
capsules remain ordinary materials. All5713parity entries stay conservatively
classified:163behavior-complete,563partial,1500registered-only,3442missing and
45verified. Windows, shader combinations, broad modpacks and complete manual
survival remain separate acceptance work.

Final artwork-only follow-up `/tmp/hbm-icf-mixer-layout-final.log` succeeds in
3m54s. The retained modernized Mixer PNG is not byte-identical to the legacy
artwork; copying legacy coordinates misplaced its contents. Shared `MixerLayout`
now aligns actual menu slots, power/fluid gauges, progress sprite, header and
hover/recovery regions to the retained PNG. Four additional Java tests inspect
the PNG's actual bevels and progress contours: final Java totals are74tests in
28suites,0failures/errors. Runtime `HBM_MIXER_ARTWORK_FRAME_PASS` validates its
packaged hash and one-pixel frame padding, and the settled screenshot visibly
keeps the earned fullerene row inside the output gauge with no remaining Soot
item. No machine recipe, fluid simulation or survival source changed in this
artwork correction. The focused client again passes all paid ICF/Pyro/Mixer,
source audio and four JEI page checks; the exact final JAR boots successfully
on Forge47.4.20. The full default-client/compatibility and540-test clean-backend
records above remain distinct rather than calling the focused run a full pass.

Final shipping JAR: `hbm_m-0.2.1-alpha+1.20.1-forge.jar`,50,256,766bytes,
SHA-256 `96c11c7a2bb12c3dcb7d27b07b46b316c35646a9c9ede971188e3dda47ca7db9`.
The build output and installed exact-JAR QA copy are byte-identical. A stable
copy is retained under `versions/1.20.1-forge/build/verified-releases/icf-96c11c7a/`.
All testing used disposable repository QA worlds, not the user's live server.

## Local smoke, Solidifier and ordinary ICF bootstrap — 2026-10-24

This follow-up restores real precursor facilities, not another batch of inert
registry entries. It is still a partial mod port and not an end-to-end survival
playthrough.

- Industrial Chimney: original207-cell body, four base smoke ports, source mesh,
  visible owned smoke and safe unloaded/full-drawer backpressure. Ashpit:
  original9cells, five take-only slots and both capture coproducts. Every8000mB
  yields one soot and four Fly Ash, retaining both independent residues.
- Combination Oven: real12mB smoke per20 distinct paid processing epochs,
  finite50mB buffer, exact extraction/overflow accounting and saved partial
  clock. Idle work, repeated callbacks and fluid-input compatibility recipes
  cannot create smoke. Its existing single-block facade remains a geometry WIP;
  global pollution and former pollution hazards are not reintroduced.
- Genuine pneumatic piston and mass-exact Boltgun construction, source-mass
  chimney/ashpit Assembler bills and exact manual ICF conversion audit routes.
  Source grate mass is preserved in a two-chimney construction batch.
- Solidifier: original36cells, six physical ports, five slots,24k fluid and
  100kHE; working bounded Speed/Power upgrades. Eleven bound static recipes pay
  100ticks×250HE at baseline. Unbound tar/mercury/oil-sand and dynamic fuel-value
  rules remain explicit WIP; obsolete static Balefire is not a cheap fallback.
- Actual WATZ1000→MUD1, specific WATZ-mud melting and original frequency3 CMB
  alloying. Real MAGTUNG2+earnedMUD1 yields3000mB CMB; a cast consumes2000mB and
  retains1000mB. Published Combine Steel is the same material, not Durasteel.
- Two real capacitor-only5MHE laser banks ignite a fresh H1/D pellet with
  10M paid HE. This avoids an unnecessary DNT-turbo prerequisite in the audit.
  No finished CFT/HDE/stellar EMC anchor or free active-machine seed was added.

The clean runtime from the564-test pass gives5565 audited records:4130reachable,
1352unresolved,47disabled,30unsupported and6runtime adapters;2941resources,
225roots,57unseeded cycle groups and zero warnings/invalid routes. Source smoke,
CFT, raw/welded/bolted ICF cells, stellar flux and Heavy Duty Element now have
machine-required paths. Gerald discovery remains unported. The extended target
report includes the new factories/tools/materials: engineering162reachable,
2blocked (exotic depleted WATZ pellets),33without an audited route; all eleven
bomb reference loadouts retain dependency paths. Counts do not model throughput:
the first four CFT still need512000mB smoke, about11.85hours from one continuously
working original-rate oven, or parallel production.

Verified records so far:

- `/tmp/hbm-ash-gametest2.log`:553dedicated GameTests/83unit tests, successful
  paid thermal→two native ducts→capture transaction.
- `/tmp/hbm-ash-restart1.log`: actual two-JVM partial smoke19/20 interval and
  paired capture residues, final fresh paid12mB, exact outputs and no replay.
- `/tmp/hbm-solidifier-gametest2.log`:564clean dedicated GameTests,90unit tests,
  datagen and all eleven static Solidifier rows; real earned MUD/CMB casting.
- `/tmp/hbm-ash-solidifier-client3.log`: focused real Linux/Mesa+JEI client pass;
  actual Survival placement, paid100-epoch smoke, GUI output recovery, source
  particles/drawer/skins, Solidifier1000WATZ+25000HE→MUD, backpressure, source
  frames, EN/RU text and complete JEI-window bounds. All seven screenshots were
  visually inspected. This is not the complete default client gate.
- `/tmp/hbm-smoke-solidifier-python.log`:51Python contract tests passed.

The first graphical runs exposed and fixed asynchronous placement readiness
and an actual skin binding error: Forge's direct OBJ MTL path ignored the JSON
texture override. Ashpit now has a binding-only OBJ/MTL alias; all original
vertices/UVs/faces and authored PNGs are unchanged, with runtime hash/sprite
checks. The ordinary Heating Oven is untouched. Earlier failed logs are not
reported as successful runs. The previous verified ICF artifact is retained.

### Final acceptance and delivery

`/tmp/hbm-smoke-solidifier-full2.log` passes all564 actual Mekanism/ProjectE
BALANCED dedicated tests and the true two-JVM restart, including the new
Solidifier99/100 paid-work and Chimney19/20 producer/capture checkpoints. Its
later graphical step fails an obsolete static-model assumption; it is **not**
called a successful whole-gate invocation. The first full run also exposed a
QA camera drift, fixed with actual footing/motion reset and bounded diagnostics.

The final complete default Linux/Mesa+JEI/Mekanism/ProjectE client passes in
6m53s (`/tmp/hbm-smoke-solidifier-client-final2.log`). It executes all existing
scenarios and both new facilities, not a focused mode. Exact teleport/loaded-BE
acknowledgment fixes a separate one-shot capsule-click race; no gameplay reach,
retries or GUI acceptance oracles were relaxed. The model catalog now validates
each real textured Solidifier part and absence of duplicate static world quads.
Client world preparation always resets the disposable destination from the
verified source snapshot. Fresh Chemical Plant GUI/selector icons fit their
frames. All seven new facility screenshots are visually accepted.

`/tmp/hbm-smoke-solidifier-jar-final.log` passes final archive/resource checks,
90Java tests,51Python tests, parity validation and the exact production
Forge47.4.20 JAR boot in2m44s. An archive comparison confirms only the opt-in
`ClientSmokeTest`/`FactoryModelChecks` class bytes changed after the backend run;
gameplay class bytes are identical. Generated cache and equivalent set-order
differences are recorded separately. Complete fresh-world survival, native
Windows and shader-specific acceptance remain unverified.

Final artifact:50,495,328bytes,
SHA-256 `339330072c601692bd46c7d3c56a3bb9733015550b3bcc7338ea137305c16d64`.
Stable copy and verification receipt:
`versions/1.20.1-forge/build/verified-releases/smoke-solidifier-33933007/`.
It matches both build/libs and the installed exact-JAR QA copy. Previous releases
remain preserved. The canonical reports use the actual retained clean runtime
timestamp `2026-10-24T14:14:45.211925415Z`; optional compatibility snapshots are
retained separately, not relabeled as clean-server data.

## Complete Solidifier catalog and useful tar outputs — 2026-10-24

This continuation supersedes the earlier eleven-row Solidifier boundary, not
the remaining full-mod roadmap. It restores twenty effective source static
rows and27 explicitly allowlisted HBM fuel rules. The obsolete constant250mB
Balefire row remains absent: the original dynamic registration overwrote it.

Mercury125mB yields the existing FULL `nugget_mercury`, not the tiny form or a
new duplicate ingot. Nine tiny drops pack/unpack exactly. SLOP250mB creates a
real falling Oil Sand block with self-loot and the unchanged alternate source
texture; natural world-generation deposits are still unported. Distinct
CRUDE/CRACK/WOOD/PARAFFIN tar outcomes preserve the published COAL tar identity.
Recipe-only ANY_TAR includes the first four source families, never paraffin.

Useful processing is restored alongside those resources:

- The actual Mixer pays20ticks×50HE for1ANY_TAR→50mB BITUMEN, with no input fluid.
- The actual Chemical Plant pays200ticks×100HE for16OilSand+1ANY_TAR→16vanilla
  sand+1000mB BITUMEN; neither coproduct can be released if the other is blocked.
- The existing40tick×10000HE Pyro tar route now accepts every genuine tar
  family, paying4tar for1soot+1000CO2+250hydrogen, not an independent full-value
  input bill per output.

Dynamic Solidifier quantities use actual configured `FT_Flammable` TU/bucket:
floor(targetTU×1250/fluidTU), then the original decimal down-rounding and minimum
quantity. Normal/Balefire targets are1.44M/24M TU. Invalid, nonpositive, over24k
or underfunded extreme rounded configurations disable with diagnostics. The
existing Pyro dynamic formula intentionally remains target×500/fluidTU, with
its distinct60tick/600kHE advanced-machine envelope. TU is not an invented FE
conversion. Actual source heat joins dynamic paid-work fingerprints even when
two tunings round to the same mB; old static signatures remain compatible.

The resulting normal/Balefire items are real Forge furnace fuels3200/32000ticks;
their pre-existing Rotary profiles are not double-scaled. Forged fuel NBT cannot
change those contracts. Only the explicit HBM Balefire fuel receives its original
1000radiation tier; shared recipe tags transfer no hazards.

ProjectE maps16 owned static Solidifier rows under BALANCED and additionally27
eligible dynamic fuel rules under PERMISSIVE; OFF maps none. No vanilla output
price is overwritten. The new tar mapper shares one actual Pyro input-value
pool across all three coproducts. Oil-sand chemistry reserves its16 fixed-value
vanilla sand before assigning the remaining budget to bitumen. No finished-item
anchors conceal missing raw EMC or upstream survival sources. Dedicated, actual
ProjectE fractional-graph, real-client and final-JAR acceptance are recorded
separately below once verified.

The fresh no-optional-mod runtime is `2026-10-24T15:47:45.505993684Z`.
Its machine-required graph has5598records:4157reachable,1365unresolved,
40disabled,30unsupported and6runtime adapters;2944reachable resources,
225roots,57unseeded cycle groups and zero warnings/invalid routes. All eleven
bomb reference-loadout paths remain reachable. Expanded engineering coverage
reports168reachable,5blocked and33without an audited route. Three of those
blocked targets are newly monitored CRACK tar, WOOD tar and Balefire fuel:
their upstream source-fluid acquisition is still incomplete, not a claim that
the new machines can bootstrap raw fluids. The other two remain exotic depleted
WATZ pellets. Clean snapshots are retained as `tar-completion-clean-*`; later
optional-mod snapshots must stay separately labeled. No complete fresh-world
survival or all-original-recipes claim follows from a47-row machine matrix.

### Acceptance records

- `/tmp/hbm-tar-completion-clean2.log`: clean Forge server, all578required
  GameTests passed,3m38s. All47default Solidifier rows execute in the actual
  machine; exact four-family tar/Mixer/Pyro/chemistry, real furnace/Rotary fuel,
  same-rounded-quantity trait changes and actual falling-entity reload/loot pass.
- `/tmp/hbm-tar-completion-full2.log`: full headless gate passes94Java tests,
  52Python checks, datagen, parity, actual578Mekanism/ProjectE/JEI tests, exact
  reobfuscated-JAR boot and two distinct dedicated-server JVMs. The kerosene
  checkpoint retains700mB at2560000TU/bucket,24750HE paid/99ticks, then spends
  one fresh250HE for exactly one recoverable normal fuel without replay. Old
  static WATZ99/100 save signatures still pass. Its complete default graphical
  scenario also reaches the actual success marker and saves all eight selected
  JEI pages, but the overall invocation fails a new build-side counting mistake:
  a shared viewport probe emits one earlier `selected=null,frames=0` record in
  addition to the eight real pages. The corrected gate requires exactly the
  eight expected selected recipe IDs with at least two actual drawn frames,
  not a count of every generic viewport probe. No Java/JAR byte changed.

An attempted postcondition-only recheck deliberately skips Minecraft and is
correctly rejected by the existing screenshot-freshness guard; that guard is
not bypassed. The final default-client rerun uses fresh world synchronization,
fresh log/captures and the corrected exact-page gate. Its server dependency is
explicitly skipped because the same unchanged578-test backend already passed;
this is not relabeled as another fresh combined headless invocation.

The failed first clean run blocked only one of three pooled Chemical Plant
output slots; that was not genuine backpressure. The corrected fixture blocks
all three, probes atomicity before paid work and retains the existing machine
lifecycle. No global blocked-progress behavior was changed. The first optional
profile exposed a second QA assumption: ProjectE truncates division results
at or above one. A raw-mercury test value1/mB gives full125 initially, then
real nine-to-one packing settles to tiny13/full117. The final test explicitly
proves that8EMC rounding loss and exact9:1 pricing, never a gain or a fictitious
125/9 item value. Neither failure was hidden as a successful run.

Existing optional-pack ProjectE warnings about unrelated vanilla/material
conversions remain separate from the scoped new tar/mercury conservation tests.
This is not a warning-free or globally exploit-free arbitrary-modpack claim.

### Final graphical acceptance and artifact

`/tmp/hbm-tar-completion-client-final.log` passes the complete fresh DEFAULT
Linux/Mesa+JEI/Mekanism/ProjectE client and corrected Gradle gate in7m49s. It
executes all existing scenarios, not a focused mode. All eleven restored source
routes finish with275kHE and natural paid ticks; earned tar mixes into50bitumen,
earned Oil Sand is placed and falls, and both earned fuels smelt actual iron.
All47rows pass both canonical fonts; eight exact selected JEI pages draw5–6
frames each and fit their entire windows. Five new machine/world and eight
JEI screenshots are visually accepted. Fresh Chemical Plant GUI/selector/JEI
icons are contained. No Java/JAR bytes changed after the headless gate above.

Final JAR:50,588,439bytes,
SHA-256 `b61d414aeafd882ed28ecbe49db82ffb26e90d3e52821ada1ce45bb4f908f419`.
Stable copy and verification receipt:
`versions/1.20.1-forge/build/verified-releases/tar-fuel-b61d414a/`.
It matches build/libs and the production-JAR QA copy. Previous verified releases
remain preserved. Parity remains conservatively classified across5713entries:
163behavior-complete,575partial,1497registered-only,3433missing,45verified.
No live user world/server was touched. The full mod port remains ongoing.

## Catalytic Cracker and actual oil acquisition — 2026-10-24

This continuation replaces the published counter-only `cracking_tower` with
the original368-cell/367-part Catalytic Cracker, eight outward physical fluid
ports, five finite tanks and all twelve source recipes. Original source mesh
and skin replace the unrelated older cracking-tower model. No source audio
existed; none is invented. The source had a five-line look HUD, not an inventory
GUI; the contained five-gauge/36-player-slot screen is a modern usability aid.

One batch consumes100feed+200HBM STEAM, yields the exact source fractions and
2spentsteam, and needs space for every coproduct before consuming either input.
At most two batches execute per distinct five-world-tick epoch. The epoch fence
is saved, repeated callbacks cannot replay it, and production forces no chunks.
Selection via held identifier or authenticated GUI cannot relabel retained
fluids. Empty recovered tanks can return safely to pressure0; filled native
pressure is preserved and Forge cannot launder it. Spectator/remote controls are
rejected; actual owned upper-body access works beyond eight blocks from the core.

Restored log/sapling pyrolysis uses20000thermalwork for charcoal+250WOODOIL or
Wood Ash+50WOODOIL. Four real paid logs feed one WOOD tar. Balefire chemistry
consumes a genuine shard plus6000kerosene, pays100actual10000HE ticks and
retains powder1+8000Balefire atomically; the test streams no more than10000HE
at once rather than pretending the selected-recipe capacity is fixed100k.
Those sources and real cracking now make all three former oil-family targets
reachable without a new raw-fluid seed or finished-item EMC anchor.

Canonical scaffold construction exposed a competing seven-steel crafting grid.
The sole producer retains `crafting/deco_steel_scaffold` and yields eight
canonical scaffolds. Both published block IDs remain available through lossless
one-to-one conversion. Tests consume fourteen steel for sixteen canonical
scaffolds, reject duplicate matching producers, round-trip the decorative form
and pay the source-mass24modern-shell/16scaffold/12Desh/4niobium Cracker bill.
The existing `crackingtower` Assembler recipe ID is preserved. Existing solar
construction now uses the real decorative conversion, not a fabricated fixture.

ProjectE sees one shared cracking input-value pool across both fractions and
spent steam. Wood pyrolysis reserves existing vanilla charcoal before pricing
wood oil; sapling ash/oil share their one input bill. Balefire's whole chemical
row is PERMISSIVE-only and reserves the actual returned powder, avoiding a
second independent credit or artificial devaluation of the powder/shard chain.
Four optional tests exercise real collectors, fake groups and hidden arithmetic
with actual recipe definitions and primary-source fixture values. The state-
bearing Cracker is explicitly excluded in the tag and real ProjectE API like
the other fluid-bearing machinery; this exclusion is verified separately after
the initial combined pass, as recorded below.

The retained clean snapshot `2026-10-24T16:44:36.871584291Z` has5617audited
records:4237reachable,1304unresolved,40disabled,30unsupported and6adapters;
2993resources,225roots,57unseeded cycle groups, zero warnings/invalid routes.
Engineering173reachable/2blocked/33without a route and all11bomb reference
loadouts retain paths. The two blocked engineering targets are still exotic
depleted WATZ pellets. Optional snapshots are retained separately. The discovery
script now records the twelve actual original `cracking.put(Fluids...)` source
rows instead of hiding them behind the NEI helper or counting dynamic config
insertion as a concrete recipe. Parity5725entries remains conservative:
163behavior-complete,592partial,1497registered-only,3428missing,45verified.

### Verification records

- `/tmp/hbm-cracker-clean2.log`:592clean required GameTests,4m5s. The later
  identifier/upper-body/authentication regression is covered by the593-test
  optional profile, not falsely included in that earlier clean record.
- `/tmp/hbm-cracker-focused1.log`: real production/GUI/tar passed; HUD failed
  because the fixture's source barrel occluded its camera. A new exact camera
  bypasses that barrel without weakening the fresh-owned-part HUD oracle.
- `/tmp/hbm-cracker-focused2.log`: HUD now passes; real-font Russian text needs
  147px against a140px JEI canvas. The actual canvas is expanded to150; no
  text truncation or inflated validation tolerance hides the issue.
- `/tmp/hbm-cracker-focused3.log`: focused actual Linux/Mesa+JEI/Mekanism/
  ProjectE client passes1m16s. Survival368-cell placement, two real native ducts,
  1000crude+2000steam→800crack+200petroleum+20spent, authenticated recovery,
  actual200crack+25000HE→oneCRACKtar, original model/skin, all five HUD rows,
  EN/RU notes and all12actually drawn JEI pages pass. Focused acceptance is not
  called the complete default client gate.
- `/tmp/hbm-cracker-full1.log`:593combined-mod required GameTests and the
  complete headless component gate pass, including production-JAR boot and
  two actual server JVMs. Real initial500oil/1000steam pays two batches, saves
  every input/coproduct/pause/epoch, resumes three remaining batches, recovers
  exact400crack/100petroleum/10spent through a real port, and observes later
  empty epochs without replay. Its two QA-owned tickets are released.

Final default-client and final state-exclusion artifact evidence is recorded
below after completion. Full original parity, complete fresh-world survival,
native Windows, arbitrary modpacks and shader-specific acceptance remain separate.

### Final Cracker acceptance and artifact

`/tmp/hbm-cracker-full1.log` completes the whole combined modernization and
DEFAULT-client gate in19m27s. Every existing client scenario executes, plus
the real Cracker native invoice, GUI recovery, original model, actual owned-
part HUD, earned CRACK tar and twelve drawn JEI rows. All seven fresh Cracker
captures are visually accepted, including actual drawn extents—not merely the
JEI area metadata. Both canonical languages fit without text truncation.

The final explicit state-bearing Cracker exclusion is then rebuilt and tested
in `/tmp/hbm-cracker-final-policy.log`:98Java tests in36suites,53Python checks,
593required actualMekanism/ProjectE/JEI server tests, final archive validation
and exact production-JAR boot pass in7m13s. The current QA profile is BALANCED;
collector/graph regressions also exercise OFF and PERMISSIVE. A byte comparison
to the full-client candidate finds only ProjectECompat, ModItemTagProvider and
IcfProjectEGameTests classes changed. All machine/simulation/render/menu/network/
restart/client-harness classes match. The generated exclusion tag adds only the
Cracker; other differences are equivalent raw-material/shuttle-part sets and
build caches. The missile loader consumes a Set, so that part order is not an
override-priority change. No second fresh client/restart is falsely claimed.

Final JAR:50,771,790bytes,
SHA-256`3f64be3a54c88db7a2e856c2810cb8376120c78b217a30dbca4b51120c5ce342`.
Stable copy and verification receipt:
`versions/1.20.1-forge/build/verified-releases/cracker-3f64be3a/`.
Stable/build/libs/installed production QA copies match. Previous releases remain
preserved. The final optional snapshot and endgame report use separately labeled
`cracker-final-compat-*` files; canonical reports restore the retained clean
runtime timestamp above. No live user world/server was modified. The full mod
goal stays ongoing; the source-audited next facilities are Reformer and Coker.

## Catalytic Reformer — 2026-10-24 continuation

This slice replaces the published counter-only Reformer with its original85-cell
compound, six physical fluid/power ports,1MHE store,64000feed/three24000output
tanks,11machine slots and nine genuine three-coproduct reactions. Every distinct
world epoch may pay100feed+20000HE with an installed reusable converter. All
three outputs backpressure atomically; no steam, heat or free chemical shortcut
is substituted. Genuine hard-plastic/cobalt-dust/elemental-Bismoid converter
crafting and72steel-ingot-normalized source construction are restored. The
published block/item IDs remain unchanged; the item was already registered in
`ModItems`, not missing or replaced by a duplicate block-item registration.

The original176×238GUI/47slots, actual silhouette slots,52px energy frame,
mesh and skin are restored. Normal rendering remains static/silent; optional
polaroid11 graphics and original recipe-file tuning remain separate work. The
selector, recovery, HUD and core-underside item capability are explicit modern
adaptations. Native fluid pressure is retained through recovery and cannot be
stripped by output containers or Forge extraction. Old6slot saves preserve
their items/legitimate paid energy; portable state does not duplicate dropped
inventory or banked power. Unknown schema cannot accept new paid work.

ProjectE publishes27coupled conversions for nine actual100feed invoices. Each
three-product set shares one input-value pool; the reusable catalyst is not a
per-reaction charge. Stateful machine transmutation stays excluded. The audit
models the catalyst as required installed facility equipment, not a consumed
input nor a free seed. New report targets show machine and catalyst separately.

Validation chronology (completed layers only):

- `/tmp/hbm-reformer-compile1.log` caught a nonexistent copper enum in a new
  test and a not-yet-landed shared test helper. Both were fixed before runtime.
- `/tmp/hbm-reformer-clean1.log` still saw the copper test before its fix landed;
  it does not count as a server run.
- `/tmp/hbm-reformer-clean2.log` compiled but datagen caught a duplicate existing
  Reformer container translation. The original duplicate entries were removed;
  no runtime tests are claimed for that failed run.
- `/tmp/hbm-reformer-clean3.log`:101JVM tests/37suites and606clean required
  dedicated GameTests pass in4m27s, including all nine actual paid triples,
  all-three-output backpressure, duplicate/reload epochs, catalyst removal,
  real barrel/remainder handling, pressure safety, all four orientations,
  six guarded ports, stale views, old saves/future schema, unloaded topology,
  held identifiers and authenticated menu controls. Optional EMC/Mekanism
  bodies are skipped in this clean profile and require the separate real-mod run.
- 55Python checks pass, including required installed-catalyst and separately
  reported machine/catalyst producer regressions. Parity5725entries is
 163behavior-complete/603partial/1497registered-only/3417missing/45verified;
  Reformer records stay partial rather than claiming complete upstream/config/joke parity.

Canonical clean runtime timestamp`2026-10-24T17:46:27.407964289Z` is retained in
`reformer-clean-runtime.json` and `reformer-clean-with-machines.json`. Strict
graph:5628records,4246reachable/1306unresolved/40disabled/30unsupported/
6adapters,2995reachable resources,225roots,57unseeded cycles, zero warnings
or invalid rows. Engineering175reachable/2blocked/33noauditedroute;11/11
bomb reference dependency paths. This graph does not prove raw-fluid acquisition,
sufficient infrastructure, a full fresh-world survival run or overall mod parity.

Two-JVM, optional-mod, exact-artifact and real default-client evidence follows
only after those layers actually complete. Previous stable Cracker artifact
remains untouched until the new candidate passes acceptance.

`/tmp/hbm-reformer-focused1.log` verifies the new and existing two-server-JVM
restart fixtures. The actual Reformer checkpoint retains400naphtha/80000HE,
50reformate/15petroleum/10hydrogen and its catalyst, completes the remaining
four natural paid reactions, recovers exact250/75/50products and observes empty
epochs without replay. Its two QA-owned chunk tickets are released in both
JVMs. Slow shutdown was inspected: the IO worker was writing region headers,
not deadlocked or performing extra machine work.

The same invocation's focused client subsequently fails a test-only search
expectation: `hbm_m:naphtha` legitimately substring-matches three real feeds,
not one. Genuine nine-ingredient crafting, Survival85-cell placement, original
mesh/skin/GUI hashes, actual16px icon bounds,47slots and1MHE synchronization
already pass. The corrected test checks all three real matches plus the exact
visible cell resource ID; it does not change normal substring search. The fixture
also starts at empty HEATINGOIL so the real selector must acknowledge a genuine
nondefault NAPHTHA change. No full client pass is claimed from this failed run.

`/tmp/hbm-reformer-focused2.log` passes genuine catalyst crafting and selection,
native16k+portable16kfeed,320natural paid epochs/6.4MFE, exact16kreformate/
4800petroleum/3200hydrogen, pause/recovery/no-retagging, retained catalyst and
real full16kproduct-barrel recovery. Its strict HUD stage then times out because
the new overlay existed without the block's `ILookOverlay.printHook` wiring.
The real cursor already hit an owned physical part; no camera/tolerance change
is used to hide that missing hook. The production hook is added and archive
validation now explicitly requires the real GUI and HUD classes as well.

`/tmp/hbm-reformer-focused3.log` passes the focused real Linux/Mesa client in
1m16s: all prior real production/container invoices plus the owned-part HUD,
all9actually selected JEI draws, both canonical languages (notes bottom113),
and real draw-canvas118,83..308,223inside427×240. All seven fresh captures are
visually inspected. This is not called the full default client gate.

Review of those captures also finds the new usability HUD drawing behind open
screens. `/tmp/hbm-reformer-full1.log` is deliberately interrupted at its
identified QA wrapper after about1m, before acceptance; its wrapper, test JVM
and own Xvfb are confirmed exited. No user process/world is targeted. A narrow
per-Reformer screen-open guard removes the clutter. A real screen-render oracle
now requires an unchanged HUD draw counter throughout GUI/selector/JEI sessions,
alongside the positive actual gameplay-HUD check. Full2 reruns the complete gate
from those final sources; no pass is claimed for the interrupted invocation.

### Final Reformer acceptance and artifact

`/tmp/hbm-reformer-full2.log` passes the complete combined modernization and
DEFAULT Linux/Mesa/Xvfb client gate in21m41s. Final101JVM/37suites,55Python,
606actualMekanism/ProjectE/JEI required server tests, datagen/parity/archive,
exact production-JAR boot and two real server-JVM restart checks all pass.
The actual Mekanism cable pays100000FE for five500mB-total feed reactions,
retaining250reformate/75petroleum/50hydrogen and the converter. Real ProjectE
callbacks/solver verify27conserved conversions and all runtime policies.

Every existing default client scenario runs. The Reformer earns its exact
32kfeed/6.4MFE/320natural-epoch invoice, recovers the real16kproduct barrel,
retains its catalyst, and passes all9JEIdraws/canonicalENRU/font/canvas checks.
The final HUD screen-isolation oracle records304GUI/7selector/84JEIframes
without hidden HUD draws, alongside the real owned-part gameplay HUD. Seven
fresh Reformer captures are visually accepted. Fresh Chemical Plant GUI/selector/
processing/JEI also pass; actual machine icon bounds1.8906,1.5463..14.1094,
14.5018fit16×16, and recipe/ingredient frames are visually contained.

Final JAR50,946,526bytes, SHA-256
`2be6ba3c806a31d7c57e7f381b895cec9abcc95aba7f702df070140dc03d8815`.
Stable candidate and receipt:
`versions/1.20.1-forge/build/verified-releases/reformer-2be6ba3c/`.
Candidate/build/libs/installed production-QA copies match; no post-gate
production changes. The prior Cracker release remains preserved.

Final actual-mod export timestamp`2026-10-24T18:08:04.197732257Z` is retained
under `reformer-full2-compat-*`:7361records/4247reachable/1396unresolved/
40disabled/1672unsupported/6adapters,3004resources,225roots,57cycles,
zero warnings/invalid rows. Canonical runtime/ordinary/strict/latest/endgame
reports restore the retained matching clean timestamp above. Unsupported third-
party audit serializers are not called broken gameplay recipes. Engineering
remains175reachable/2blocked/33noauditedroute;11/11bomb reference paths.

All source records stay honestly partial for omitted configuration/joke/upstream
content. The source egg/radiosolvent Mixer omission and genuine thermal Coker
are the next coherent acquisition follow-ups, not fabricated recipe bridges.
Full fresh-world survival, native Windows, arbitrary modpacks/shaders and overall
mod completion remain separate. No live user world or server was modified.

## Thermal Coker and original biological Mixer feedstocks — 2026-10-24

This continuation restores the source307-cell Coker, four inventory/fluid proxies
with eight outward faces,16000feed/8000liquid tanks,2machine slots and the full
33-row behavior catalog (24trait-valued petroleum-coke fuels, one wood/charcoal
rule and eight static material conversions). It has no FE capability. Real
below-core thermal extraction,100kTU bank,20kTU work, floor(heat/100)rate,
source loss and paid final-tick carry remain physical heat state. All products
backpressure together. Native pressure, loaded ownership, stale capabilities,
paid fingerprints, epoch fencing, partial saves and exclusive portable state
have explicit tests; ordinary casing cannot become another source port.

Published `hbm_m:coker` and Assembler producer IDs are unchanged. The ordinary
WIP block-item becomes a multiblock item under the same ID. Construction preserves
64steel ingots: original8six-ingot welds+4four-ingot shells become12four-ingot
welds+16one-ingot shells. Copper8/rubber4/niobium4 and200t×100HE stay unchanged.
Petroleum Coke regains its exact sprite,3200Forge furnace ticks and original
2000tick/heat1 Rotary profile. It is not coal or the coal-coke reductant and
receives no invented radiation/dust-disease hazard.

Original Mixer rows51–53 now work: egg1+500radiosolvent→1000egg fluid; one of
four raw vanilla fish→100fish oil; sunflower1→100sunflower oil, each50ticks at
50HE/t. No phantom NONE ingredient is exported or displayed. Ten real passive
fractionation cycles yield500cholesterol and return500radiosolvent; five real
Reformer reactions then pay100kHE and retain the converter/all three products.
Earned thermal coker naphtha also feeds real fractionation and the Reformer.

New ProjectE callbacks use the actual invoices. Petroleum/material coproducts
share value, while vanilla charcoal/iron, refinery sulfur and permissive anchored
limestone reserve their existing solid value. Egg fractionation reserves the
returned solvent instead of repricing it as newly manufactured radiosolvent.
Actual hidden-fraction graphs verify the complete egg/solvent transaction and
late products; source trait edits rebuild coking quantities. OFF emits no new
conversions. The state-bearing Coker is excluded before candidate packaging.

Validation chronology (only completed layers are claimed):

- `/tmp/hbm-coker-compile1.log`: only two missing references to the not-yet-landed
  shared Coker test helper; completed foundation compiled on the next invocation.
- `/tmp/hbm-coker-clean1.log`:107JVM tests/38suites and621clean required server
  GameTests pass in6m6s. All33real thermal rows, both output backpressures,
  semantic trait tuning, native/Forge port ownership/pressure, drop UUID isolation,
  portable work, negative/duplicate epochs, future saves, source item fuels,
  actual construction and both paid downstream chains pass. Optional EMC bodies
  are not called executed in this clean profile.
- 57Python contracts pass, including source helper discovery:33Coker defaults and
 40explicit Mixer rows are now individually visible in the parity ledger.
  Ledger5798entries:163behavior-complete/643partial/1497registered-only/
 3450missing/45verified. Restored rows remain partial for full original
  configuration/upstream/source-system acceptance, not registry-only completion.
- `/tmp/hbm-coker-focused1.log`: actual two-server-JVM persistence and first real
  Linux/Mesa focused Coker client pass in5m50s. A naturally paid partial thermal
  checkpoint survives exact source/receiver/fluid/fingerprint/epoch serialization,
  completes only two finite feed batches and recovers both petroleum coke and
  naphtha through actual output ports. The exact receiver ledger includes paid
  carry/idle loss; HeatEx's independent0.1%decay is measured separately, not falsely
  called lossless. Two QA-owned chunk tickets are released in both JVMs.
- The focused client genuinely places307cells, uses a native feed duct and real
 1000hot coolant→300kTU/1000cold source, earns coke and liquid, recovers via GUI
  and automation, and processes earned100coker naphtha with20kFE into50reformate/
 10reformgas/5hydrogen. Original204pxGUI/38slots, static mesh/skin, active-only
  source200–249tick smoke and screen-isolated owned-part HUD pass. All33actual
  JEI pages fit: canvas118,83..308,233inside427×240. Eight captures accepted.
- `/tmp/hbm-coker-focused2.log`: final focused client passes1m20s with the added
  three actual Mixer JEI pages. Egg has one real fluid+one solid input; raw-fish
  and sunflower are solid-only, with all four raw fish alternatives and no NONE/
  barrier ingredients. EN/RU notes bottom97, actual canvas118,83..308,218 and
  complete windows pass. All eleven Coker/Mixer captures are visually accepted.
- `/tmp/hbm-coker-full1.log` has completed all621required actualMekanism/
  ProjectE/JEI server tests, including the real collector/solver bodies. Full
  packaged/restart/default-client completion is recorded below only once done.

Canonical clean timestamp`2026-10-24T18:51:54.398006153Z` is retained under
`coker-clean-*`. Strict graph5664records:4323reachable/1265unresolved/40disabled/
30unsupported/6adapters,3044resources,225roots,57unseeded cycles, no warnings
or invalid rows. Engineering177reachable/2blocked/33noauditedroute;11/11bomb
reference paths. Both previously missing Reformer feeds now have genuine routes.
The Coker itself reaches23of33feed routes; the ten upstream gaps are listed in
`COKER.md`. Raw vanilla fish roots were already discovered from the actual loaded
Minecraft fishing loot; explicit declarations clarify them without adding fake
finished-item sources or changing root count.

Separate final actual-mod timestamp`2026-10-24T19:08:16.963802479Z` is retained
under `coker-full1-compat-*`:7397records,4324reachable/1355unresolved/40disabled/
1672unsupported-by-this-audit/6adapters,3053resources,225roots,57cycles,
zero warnings/invalid rows. It is not mislabeled a clean-world graph. The frozen
candidate SHA-256 is`3c7f0660ae144a0237c4ad94297320276c2bf3226632ed3c266d1fa02cd4a97c`,
51,115,768bytes. Prior verified Reformer release stays preserved pending the
complete final gate. No live user server/world was targeted.

The first combined final invocation did **not** finish green: it stopped after
21m29s in the existing Reformer client container-recovery assertion, before the
default Coker scenario. The saved authoritative region proves barrel16,000mB
reformate, empty feed/primary tanks, petroleum4800, hydrogen3200, zero HE and
retained catalyst. Menu stacks update every tick while BE tank packets update
every five ticks; the harness wrongly required simultaneous arrival. Only the
client harness was repaired: exact server invoice plus bounded independent
client item/tank acknowledgement, with a required permanent-gate marker. The
old candidate hash above is retained as historical evidence, not promoted as a
fully verified release. A focused acknowledgement run and fresh combined final
gate are required after that harness change.

`/tmp/hbm-coker-reformer-ack1.log` subsequently passed in7m4s: all621required
actual-mod server tests and focused real Reformer client processing, exact
authoritative/client container acknowledgement, GUI/HUD isolation and all nine
JEI pages. No production-machine change was made to fix the test race. The
fresh combined final invocation is recorded under`/tmp/hbm-coker-full2.log`;
its final outcome must be checked before promotion.

Final acceptance: `/tmp/hbm-coker-full2.log` **BUILD SUCCESSFUL in22m8s** for
the complete combined modernization/default-client gate. All107JVM/38suites,
57Python contracts and621required actual-mod server tests pass. Exact packaged
JAR startup and two-server-JVM recovery pass; the final default graphical run
passes all prior scenarios plus Coker, all33selected Coker JEI pages and all
three new actual Mixer pages. Reformer independently acknowledges the exact
server/client barrel/tank invoice. Fresh Chemical Plant processing/selector/JEI
and16pxicon containment pass again. No post-gate production edits.

Frozen verified artifact:
`versions/1.20.1-forge/build/verified-releases/coker-084b3c21/hbm_m-0.2.1-alpha+1.20.1-forge.jar`.
SHA-256`084b3c21b551818b4e000752683f7856147154ebd71258cce0da39147d3ab9aa`,
51,116,920bytes. Candidate/build/libs/installed-server/verified-copy hashes
match; its `VERIFICATION.md` records scope and the failed first-run chronology.
The prior verified Reformer hash remains unchanged.

Final actual-mod snapshot`2026-10-24T19:40:38.312736960Z` is preserved under
`coker-full2-compat-*` and has the same7397/4324/1355/40/1672/6counts as
full1 above. Canonical clean runtime, ordinary/strict/latest/endgame reports
are restored to the matching18:51:54clean snapshot. Coker's ten upstream feed
gaps, original recipe-file tuning, full fresh-world survival, native Windows,
arbitrary modpacks/shaders and whole-mod completion remain separate work.

Final visual review accepted all eleven fresh Coker/Mixer captures and Chemical
Plant GUI/JEI. The final-night world view retains ordinary dark lighting; source
mesh/legs/catwalks remain fully in frame. Fluid output sprites are present on all
three biological Mixer pages, including the intentionally dark fish oil.

## Pressure-oil facilities and genuine upstream repairs — 2026-10-24

This continuation replaces the no-op Vacuum/Hydro block entities under their
published IDs. The source81/63-cell bodies, four dual-face fluid/power proxies,
1MHE banks and source48/47-slot176x238menus are implemented. Vacuum requires
P2oil and10kHE per100mB/four-output reaction each distinct world tick. Hydro's
six original rows require P1hydrogen plus ordinary feed, reusable converter and
20kHE every two distinct world ticks. Ordinary Forge containers cannot bypass
the source-deprecated pressure slots. Cached loaded ownership, stale raw views,
future-state quarantine, exclusive portable state and epoch/cadence persistence
have dedicated tests. Runtime acceptance is recorded only as completed below.

Construction bills normalize genuine source metal mass, preserving producer
IDs. Three source Mixer rows restore900:100diesel/reformate blends and actual
woodash1+100vanilla water→100lye. The Refinery now retains CRACK/PARAFFIN tar,
blocks its due tenth transaction atomically, and binds persisted partial solid
credit to the actual reaction. Safe legacy credit migration needs retained
unambiguous feed. All30typed roasting IDs produce50vitriol for20kthermalwork
instead of incorrectly consuming vitriol. No coal/petroleum coke alias is added.

New EMC mapping uses actual source material invoices, all coproducts and exact
hydrogen, without pressure-fluid/electricity/finished-item anchors. Restored
owned Refinery tars share their liquids' full ten-batch pool; sulfur remains
independently reserved. Stateful machines are explicitly excluded before mapping.
Optional actual collector/hidden-fraction tests cover these contracts.

Validation chronology so far:

- `/tmp/hbm-oil-upgrade-compile1.log`: Java passes; datagen catches duplicate
  existing Vacuum container language registration. Duplicate is removed,
  retaining one localized key per language. The later datagen run passes.
- `/tmp/hbm-oil-upgrade-clean1.log`:642server tests complete with641passing.
  The only failure is a new automation test offering an empty Spark battery,
  which correctly has no extraction capability. The fixture now really charges
  5FE, checks provider recognition and tests each insertion separately; no
  production acceptance rule is loosened. Late-added portable tests and restart
  fixtures are not claimed covered by that first compile.
- Initial runtime export`2026-10-24T20:19:56.420130007Z` is retained as
  `oil-upgrade-clean1-runtime.json`. With unchanged225roots the strict graph
  reaches4502of5707records and31of33Coker feeds. Redmud traces to an audit-only
  missing sapling source, not a new missing recipe.
- Minecraft's actual loaded `client-extra-1.20.1-47.4.20.jar` leaf loot contains
  the ordinary oak-sapling drop. Audit discovery now accepts only a matching
  vanilla sapling entry whose natural leaf source is already declared; it never
  seeds finished HBM ash/lye/redmud. New positive/negative regression passes.
  With this genuine additional natural root(226total), the same strict snapshot
  reaches4531records/3180resources,1100unresolved/40disabled/30unsupported/
  6adapters,57cycles,zero warnings/invalid rows. Coker32/33, only coalcreosote
  unresolved. All58Python contracts pass. These are graph claims, not full
  survival-play acceptance or a green run for the failing first fixture.
- `/tmp/hbm-oil-upgrade-clean2.log` is the next clean server/JVM run with all
  final source tests and corrected fixtures. Outcome remains to be checked.

The existing verified Coker084b3c21artifact remains preserved. No new pressure-
oil candidate is promoted until its complete dedicated/restart/client gates pass.

`/tmp/hbm-oil-upgrade-clean2.log` subsequently **passes7m28s**, all646required
clean dedicated tests and110JVM tests/39suites, zero JVM failures/errors/skips.
This includes final portable/legacy tests; optional EMC/Mekanism test bodies are
not claimed executed in the clean profile. Stable clean snapshot timestamp is
`2026-10-24T20:29:09.822605704Z`, saved under`oil-upgrade-clean2-*`; strict
counts remain4531reachable/1100unresolved/40disabled/30unsupported/6adapters,
5707total,3180resources,226roots,57cycles and zero warnings/invalid rows.
Engineering179reachable/2blocked/33noauditedroute;11/11bomb reference paths.

`/tmp/hbm-oil-upgrade-focused1.log` then runs actual compatibility dependencies.
Both new actual Universal Cable tests pass with finite10k/20kHE corner-port
invoices. Its optional hidden-fraction assertion initially expects unrounded
110/105EMC rather than actual1. Installed ProjectE1.0.1 bytecode confirms
`HiddenBigFractionArithmetic.div` preserves[0,1)fractions but converts values
>=1through`longValue()`. Expected oilDS/diesel blends/lye are corrected to
1/3/4/1; production invoices remain110/3700/4600/132with no anchor change.
Exact collector/co-product/policy checks remain intact. Full compatibility,
restart and graphical outcomes after that test-only repair remain pending.

`/tmp/hbm-oil-upgrade-focused2.log` then passes all646actual-mod server tests
and real two-JVM pressure-oil restart. Three natural Compressor stages pay750kHE;
the two facilities pay300kHE for10reactions each, retain950P1hydrogen and the
converter, recover all products and observe10idle epochs with no replay. Its
first graphical placement stops the combined invocation after12m17s: client
still sees AIR where the newly built floor should be and has fallen to68.84,
while server stands at69.00. This is a fixture floor/teleport acknowledgement
race, not an offset/geometry correction. The test now freezes client gravity
before teleport and requires real3x3STONE support, clicked/actor footing, tight
XYZ/rotation acknowledgement and one actual Survival click, with diagnostics.

`/tmp/hbm-oil-upgrade-focused3.log` **passes1m46s**, explicitly client-only using
the already646-pass compatibility world (not mislabeled another server run).
Both placement ACKs pass. Real native routes earn P1H2,20Hydro reactions produce
1800oilDS/300sourgas, two further actual Compressor stages earn P2oilDS,10Vacuum
reactions retain400heavy/250reformate/200light/150reformgas, then actual passive
fractionation makes140kerosene/60reformgas. Three250kFE compression bills plus
400kHydro/100kVacuum total1.25MFE;800oilDS/900P1H2and catalyst remain finite.
Original assets/48+47slots238pxGUI, active/stopped boiler voice, screen-isolated
HUD,8selected facility JEI pages and3source Mixer pages pass. Source recipe
coefficients/processing/geometry are not changed to accommodate either QA fix.

Frozen final default modernization+client gate is now running under
`/tmp/hbm-oil-upgrade-full1.log`. Its final outcome must be checked before any
verified-artifact promotion. The previous Coker release remains unchanged.

Visual review of all22focused captures accepts original panels, models,
selectors and eleven JEI pages, but finds the long Vacuum gameplay HUD overlaps
vanilla hunger icons at854x480 despite remaining inside the viewport. Full1
is deliberately cancelled before completion (exact QA wrapper2126574, exit130;
child JVM exit confirmed, reusable daemon untouched). It is not a failed machine
test or a verified final gate. A narrow Oil-only adaptive vertical anchor and
stronger reserved-vanilla-HUD bounds proof are required before final promotion;
no shared HUD renderer, original GUI artwork or source-machine invoice changes.

`/tmp/hbm-oil-upgrade-focused4.log` passes in1m40s using the prior successful
client QA world, explicitly excluding server verification and world preparation.
This is a graphical diagnostic, not another fresh server gate. All eight full
64k/24k-tank,1MHE profiles fit canonical EN/RU at427x240, maximum bottom180.
Actual Hydro and Vacuum HUD draws end179/180, above the reserved bottom60pixels;
both fresh screenshots are visually accepted without survival-bar overlap.
All paid native processing, source assets, controls and eleven selected JEI
pages still pass. Production source is frozen for the new complete default
gate `/tmp/hbm-oil-upgrade-full2.log`; no artifact promotion before its outcome.

That final default full2 gate **passes24m55s**:646required actual-mod server
GameTests,110JVM tests/39suites,58Python contracts, exact production release-JAR
linkage, all real two-JVM restart fixtures and the complete default client run.
No focused flags or exclusions. New Oil restart proves the1.05MHE invoice,
exact saved epochs/cadence,950retainedP1H2 and no replay; actual client chain
proves1.25MFE and earned downstream kerosene. Original assets, both physical
corner-port cable tests, actual EMC mapper collection/solver, all eight Oil and
three new Mixer JEI pages, both bounded HUD draws and all prior scenarios pass.
All22Oil captures and fresh Chemical Plant GUI/selector/JEI are visually accepted;
Chemical Plant's actual icon remains wholly inside16px bounds.

Promoted exact51,538,276-byte JAR:
`versions/1.20.1-forge/build/verified-releases/oil-upgrade-6b47dc5e/`, SHA256
`6b47dc5e69d79ec2ef1c99992a8ad4c7803122b2ff70d8dda62d74b3f385e6de`.
Its receipt, full gate log and25fresh reviewed captures are preserved beside it.
Previous verified releases remain unchanged. Final actual-mod export timestamp
`2026-10-24T21:15:24.534142798Z` is saved separately as
`oil-upgrade-full2-compat-*`:7440records,4532reachable,1190unresolved,
40disabled,1672unsupported-by-audit,6adapters;3189resources,226roots,
57cycles, zero warnings/invalid rows. Unsupported external serializers are not
declared broken. Canonical clean2 runtime/strict/latest/ordinary/endgame reports
are restored with their matching20:29:09timestamp and unchanged4531strict paths.
Full fresh-world survival, whole-mod parity, source-file tuning, native Windows,
shaders and arbitrary/reobfuscated optional-mod sets remain unverified. Next
coherent source slice is coal/lignite coke and ANY_COKE acceptance, not another
batch of inert registrations. The overall port goal remains active.

## Coal/lignite coke continuation — verified slice

The previous Oil6b47dc5e artifact remains preserved. The next candidate restores
distinct original coal/lignite coke, four20kthermal Combination recipes with
100/50mBcreosote outputs, source ANY_COKE consumers and original fuel profiles.
It also adds a persisted Combination process-epoch fence: smoke alone previously
deduplicated its clock while repeated callbacks could advance heat/work again.
Unknown epoch data stays quarantined; overflow is rejected before committing a
reaction. The modern one-block Combination facade is still explicitly partial.

Actual source coke/creosote recipe callbacks share their complete material pool,
instead of negatively reserving an unpriced new coproduct. Owned directly mined
lignite receives a64EMC source anchor; finished coke/creosote/power do not.
Optional tests include real ProjectE collector/hidden-fraction/global prices and
actual graphite/steel consumers, not only an asserted mapping table.

The parity discovery correction finds52previously hidden Blast Furnace/Press
typed declarations, without counting lowercase config/helper calls. Total5850
entries now include163behavior-complete/675partial/1497registered-only/
3470missing/45verified. This is more complete accounting, not newly broken
recipes or a fabricated improvement in whole-mod completion. Two new discovery
regressions plus a coke-target report regression bring Python contracts to61.

`/tmp/hbm-coal-coke-compile1.log` passes32s:main compilation, datagen and110JVM
tests. Preliminary clean dedicated tests are running in
`/tmp/hbm-coal-coke-clean1.log`. They predate the final overflow-only tightening;
all final source still needs fresh runtime/client/restart acceptance before any
verified candidate is promoted. No full survival or original Combination body
claim follows from a successful ordinary coal recipe.

Clean1 stops after6m49s. Primary local Minecraft source and the failure pattern
identify QA scheduler reentrancy: nested `onEachTick` inserted entries while
GameTestInfo iterated its fastutil map, rehashing before iterator removal and
replaying stages. Cold assertions therefore ran again after their first call
had already installed real heat; the stale-cap crash also repeated a replacement
stage. A single initially registered driver now owns private snapshot queues;
no clock mutation or relaxed cold-work assertion is introduced. Other stale
fixtures expected1000instead of source1200lignite ticks, or expected only300kTU
when HeatEx legitimately converted all4000hot coolant to1.2M. Those oracles are
corrected. Overflow is additionally tested against an authentic near-complete
reaction fingerprint and balanced Long.MAX_VALUE smoke ledger, before commit.

`/tmp/hbm-coal-coke-clean2.log` passes8m45s, all656required clean tests.
`/tmp/hbm-coal-coke-clean3.log` then passes8m31s, all658after adding actual
Forge optional-iron-gem loading and a separately gated real-Mekanism dust test.
The clean profile does not claim to execute optional ProjectE/Mekanism bodies.
110JVM tests/39suites and62Python contracts pass. Fresh clean3 timestamp
`2026-10-24T22:24:34.603706945Z` is retained under`coal-coke-clean3-*`:
5719records,4554reachable,1088unresolved,41disabled,30unsupported,6adapters,
3188resources,226roots,57cycles, zero warnings/invalid rows. All33Coker feeds
have machine-required graph routes; engineering182reachable/2blocked/
33noauditedroute,11/11bomb reference paths. No finished creosote source is seeded.

The first graph also found an optional empty`forge:gems/iron` alternative in
the new primary Blast row. Primary ingot/plate/dust acceptance is kept; iron-gem
compatibility moves into a separate Forge NOT(tag_empty) conditional recipe.
Its absent-tag branch is actually omitted by the clean server, not displayed
as a barrier. A parser regression covers both absent and supplied tag branches.

`/tmp/hbm-coal-coke-client1.log` stops1m22s after all four real GUI feeds and
recoveries. Saved entity data proves a naturally spawned creeper occupies the
intended Coker collision volume; block space, held item and pose are correct.
Normal Survival placement properly rejects it. The disposable fixture is now
spawn-proofed with a luminous floor while retaining real stone clicked/footing
pads; pre-existing non-player entities are cleared only inside its own bounded
prepared volume. Both real placement contexts must acknowledge source geometry,
support, authoritative pose and unobstructed collision before one single click.
No production geometry, reach or collision bypass is added.

`/tmp/hbm-coal-coke-client2.log` passes1m36s: four GUI-fed input forms earn
22CoalCoke/22LigniteCoke/3300creosote for880kTU process work; actual Coker
consumes3200earned creosote and retains100, yielding PetroleumCoke1 plus320
Coker Naphtha. Injected hot coolant is finite9000mB, with actual cold fluid,
remaining heat and documented passive loss accounted separately from work.
All13captures are visually accepted. These focused diagnostics explicitly skip
server verification and copy the previous successful646-test compatibility
world; they are not mislabeled fresh backend/full-default acceptance.

An added quantitative check then catches an inherited Combination Oven item-icon
overflow in`client3`(56s): x=-2.861..18.861,y=1.924..20.398. Only the generated
item GUI transform is corrected to scale.20/translationY-1, same rotation;
world OBJ, block transform and hand displays are unchanged. `client4`passes
1m27s with actual vertices1.2118,2.2339..14.7882,13.7798 inside16px. All paid
processing/placement oracles remain green. Four selected JEI pages fit the
201x182window at113,45; canvas123,94..289,206 at427x240; EN/RU note bottoms85/95.

Frozen final default modernization+client gate now runs in
`/tmp/hbm-coal-coke-full1.log`, with real JEI/ProjectE/Mekanism and no focused
flags/exclusions. Exact candidate51,633,068bytes, SHA256
`d7155a1e1fbb1901a1e0c369ab613cef182c72c33f0c8babc45fd1cff1e744e2`, is
preserved separately and its archive validated; no verified promotion before
the complete gate outcome. Earlier verified releases remain unchanged.

Full1 stops after28m24s in the older Solidifier completion client fixture,
before the new Coke client stage. All658actual-mod GameTests, production-JAR
boot/linkage and both real restart JVMs passed, including both new Coke and
retained Combination restart markers. Fresh Chemical Plant GUI/selector/JEI
also pass, with the actual icon inside16px; no complete-client pass is claimed.

Saved authoritative NBT conclusively identifies another QA acknowledgement race:
player inventory has no cracked tar while Solidifier output0 still holds the
correct cracked tar1, with zero tank/energy/progress and the correct paid
fingerprint. Nothing was destroyed or duplicated. The client predicts its
shift-click locally; a directly queued server assertion can overtake the
network click. Evidence is preserved under
`/tmp/hbm-solidifier-recovery-evidence.rMj30i` alongside the failed full1 log.
The fixture must await both exact authoritative inventory and an empty server
output before advancing its invoice. The same predicted-slot/immediate-assert
pattern in the new Coke fixture is being fenced, without replaying clicks,
injecting products, changing machine behavior or weakening exact quantities.
No candidate is promoted on this failed gate.

`/tmp/hbm-coal-coke-solidifier-ack1.log` passes2m27s: exactly nine
authoritative GUI ACKs, eleven distinct naturally paid25kHE invoices and the
full completion marker, followed by normal saves. This focused run uses the
already-successful658-test compatibility world and explicitly excludes the
server verification dependency; it is not a new full gate. No delayed-PENDING
probe happened in this run, so an artificially delayed retry is not claimed.
Both helpers keep ACKs latched and suppress redundant queued probes; permanent
default verification now requires nine Solidifier and nine Coke ACK markers.
The final Coke-focused check and a fresh default full2 gate remain required.

`/tmp/hbm-coal-coke-client5.log` passes1m11s with exactly nine authoritative
inventory ACKs, all four GUI source forms,880kTU,22CoalCoke/22LigniteCoke,
3300earned creosote,3200actual Coker feed/100stored leftover, PetroleumCoke1
and320Coker Naphtha. Placement, original sprite hashes, actual16px controller
bounds and all four selected JEI pages remain green. Thirteen fresh captures
are retained under`/tmp/hbm-coal-coke-client5-captures`. Sources are refrozen;
the complete default full2 gate now runs in`/tmp/hbm-coal-coke-full2.log`,
with real JEI/ProjectE/Mekanism and no focused flags or exclusions. The two
QA-class repairs change packaged bytes, so the earlier d7155a1e candidate is
not promoted and its previous hash must not be reused for the final artifact.

### 2026-10-29 verification resume

The previous full2 process handle is gone, and its surviving client log ends
with normal server shutdown during the Chemical Plant phase, without final
client/build success. This is interrupted verification, not proof of either
gameplay failure or release acceptance. Its persistent dedicated log still
proves658required tests passed, and its restart log retains the final restart
PASS. The current51,635,151-byte JAR hashes to
`a5e2040713e1ef6eaf91e9abf633182510940415a96d50ec29ee2e0da5e86b03`.
No Coke release was promoted.

Before rerunning, surviving client/restart/GameTest logs and the exact candidate
were copied into`build/reports/porting/coal-coke-resume-2026-10-29/`.
The fresh complete default invocation is recorded there as`full3.log`, with
JEI/ProjectE/Mekanism and no exclusions/focused flags. The initial sandbox-only
Gradle lock-file refusal is retained separately as`bootstrap-sandbox.log`;
the authorized cache-enabled invocation actually starts the dedicated suite.
All62Python contracts,5850-entry parity validation and whitespace checks pass
again. Runtime/client acceptance still gates promotion.

Read-only follow-up audits identify two next-slice contracts to test explicitly:
the common recipe selector must not overwrite server selection merely by
closing an unchanged stale snapshot, and Combination native fluid provision
must continue after the last input is consumed. The latter is source behavior
independent of active recipe presence; the current adapter's recipe-gated
export does not restore that behavior. No speculative production edits were
made during the running verification gate.

Fresh full3 again passes all658required actual-mod dedicated tests. Archive
validation produces a51,635,149-byte JAR, SHA256
`c60038d41e35e63700dab93f26ef6b84bdd9650893f1c6260f16d8570c516e9a`,
preserved as`candidate-full3.jar`in the resume evidence directory. Comparison
with a5e20407 finds no added/removed entries or changed classes: only model-part
ordering in`missile_shuttle.json`, material-tag ordering and their two datagen
cache records differ. The exact new bytes, not the previous candidate, are
used for production linkage/restart verification. Graphical acceptance remains
pending; no promotion follows from the dedicated/archive results alone.

Full3 subsequently passes production linkage, all restart assertions and the
modernization task. Its default client passes Chemical Plant's exact oil
fractions, all three fresh visual checks, the restored nine-ACK Solidifier
suite, Coker/Reformer and pressure-oil chains. The outer command then exits143
during Coke phase20, without an assertion/error or final client result. A host
process check confirms no Minecraft/Gradle-wrapper child remains; the idle
Gradle daemon and unrelated Xvfb service are left untouched. No inference of
gameplay failure or completed Coke acceptance follows from termination.

All full3 client logs/screenshots are preserved in the resume directory before
another invocation. The remaining complete DEFAULT client gate runs separately
as`default-client4.log`, against the just-verified658-test world. It excludes
only duplicate execution of`verifyGameTestServer`and`runData`; the exact frozen
sources/resources already passed those checks in full3. No focused mode or
client scenario is skipped. This is staged acceptance, not a claim that the
terminated full3 invocation returned BUILD SUCCESSFUL. Promotion still requires
every client marker and the separate client's final successful result.

Client4 actually fails9m15s in the Solidifier completion helper's global
2000-client-tick watchdog: phase18is reached at1993and the final phase19server
acknowledgement has only eight client frames left. All eleven paid25kHE
reactions and nine exact GUI recoveries already passed. The unchanged helper
in full3 reached phase18at1684and completed at1795, demonstrating scheduling
variance rather than a lost product or missing work invoice. Logs, crashes,
screenshots are preserved under`client4-*`in the resume directory.

Only the QA watchdog is adjusted to a finite derived4000client ticks:
two times(11x100reaction ticks+2x200furnace ticks+500UI/transport/render slack).
Client ticks keep advancing when the integrated server lags; the old budget
did not leave sufficient acknowledgement/render margin. All original work,
fuel, quantity, recovery, JEI and screenshot oracles remain strict. The focused
real-client regression is recorded as`solidifier-budget5.log`; no corrected
candidate is promoted before it and the complete default client gate pass.

The focused budget5 check passes2m10s with exactly11paid reactions,nine GUI
ACKs and the complete downstream/JEI/screenshot marker. The new staged final
invocation is`release-client6.log`: JVM tests, exact release archive validation,
production-JAR runtime and the complete DEFAULT client suite. It reuses the
full3server snapshot/resources, omitting only duplicate GTS/datagen execution.
New51,635,203-byte candidate SHA256:
`a7220367ab347e10accb5b3dde80b36351fece782fe50fc491e7902d3138d734`.
Binary comparison against the common/restart-verified c60038d4 JAR finds exactly
one changed entry,`com/hbm_m/gametest/SolidifierCompletionClientSmoke.class`.
Every production class, recipe and resource is byte-identical; no runtime work,
fuel, fluid or recovery rule changed with the watchdog. The exact new candidate
is preserved as`candidate-release6.jar`. Final client acceptance remains open.

Final release-client6 **passes13m42s**, including new exact-JAR production
startup and the entire default client suite. Exactly nine Coke inventory ACKs,
nine Solidifier recovery ACKs, four genuine inputs, four selected Coke JEI
pages and all prior client scenarios pass. Actual Coke invoice remains880kTU,
22CoalCoke/22LigniteCoke,3300earned creosote→3200Coker/100retained,
PetroleumCoke1+320Coker Naphtha; finite9000mBhot coolant. All16fresh Coke and
Chemical Plant captures are visually accepted; both corrected controller/item
bounds remain inside16px. No focused client scenario is skipped.

The staged proof is explicit: full3common/dedicated/restart gates completed
before its external termination; final110JVM/archive/exact-production/default-
client checks run again in release-client6. The only intervening binary change
is the QA watchdog class. This is not mislabeled a single uninterrupted green
full3 invocation. Artifact51,635,203bytes, SHA256
`a7220367ab347e10accb5b3dde80b36351fece782fe50fc491e7902d3138d734`,
is promoted under`verified-releases/coal-coke-a7220367/`with its receipt,
both gate logs and16screenshots; older verified releases remain unchanged.

Actual-mod full3 timestamp`2026-10-29T15:58:24.874067025Z`is retained separately
as`coal-coke-full3-compat-*`, with the same7452/4555/1178/41/1672/6counts and
zero warnings/invalid rows. Canonical clean3runtime/strict/latest/ordinary/
endgame reports are restored to their matching22:24:34snapshot. Final62Python,
5850-entry parity and archive checks pass. Full survival, whole-mod parity,
arbitrary packs, shader/native-Windows/performance acceptance remain separate.
Next coherent implementation is the original full Combination facility/all53
defaults, plus explicit unchanged-selector and retained-fluid-export contracts.
The broad port goal stays active.

### Full Combination facility and selector intent (2026-10-29, candidate)

The next candidate restores the original3×3×2 Combination Oven body, facade
offset1, seventeen owned proxies, thirty-three lateral/top provision faces
and four machine slots. Fluid-container slots are real slots2/3 at136,18 and
136,54; automation intentionally sees only processing slots0/1. It remains
thermal-only, with no invented electrical input. Retained fluids export on
natural twenty-tick provision epochs even after the final feed is consumed.

All53 default source rows are represented:47 paired, five item-only and one
fluid-only. Fifteen newly restored rows include briquettes, mineral roasting,
sodium melting, four tar conversions, sugar cane and clay. Each pays20kTU.
Absent outputs are absent, not AIR placeholders or free compatibility recipes.
Explicit recipe modes distinguish thermal work from published fluid-input
compatibility. Existing IDs remain unchanged. The flat-stamp briquette and
log/plank-to-sawdust supply routes preserve original yields and fuel values.

Older compact machines pause safely until the player clears the larger
footprint and explicitly sneak-uses an empty hand to rebuild. A neighboring
block is never silently replaced. Inventory, heat, smoke and equivalent paid
fingerprints remain owned by one controller. Unknown assembly/fingerprint
schemas preserve their raw data and cannot start fresh production. A broken
controller owns all four slots and fluid exclusively; it does not also eject
a second loose inventory.

Shared recipe selectors now distinguish their displayed snapshot from actual
user intent. Closing an untouched stale Chemical Plant, Advanced Assembler or
Chemical Factory selector submits no write. Explicit entry/icon edits submit
once, including clear; repeated or reentrant closure cannot replay a packet.

Initial diagnostic dedicated run:669/670 passed, including all fifteen real
thermal reactions and five facility tests. The sole failure was the older
smoke fixture whose pipe overlapped the newly restored body; its geometry has
been corrected for the next run. Six stronger facility cases, actual GUI
container recovery, all53 selected JEI pages, ProjectE callbacks and restart
checks are pending final acceptance. This candidate is not a promoted release;
the verified coal-coke-a7220367 artifact remains untouched.

ProjectE maps fluid-only sodium directly and reserves already-priced solid
coproducts before mapping briquette/cane fluid residuals. Finished products and
vanilla items receive no new anchors. Some original yields, notably cane to
two sugar and the wood/sawdust/briquette route, conflict with fixed vanilla
prices; infeasible residuals must remain unresolved rather than hide that
conflict by changing original quantities or repricing vanilla.

Focused client acceptance now passes on the compile4b candidate:
`selector-focused2-compile4b.log` finishes1m27s with all three real proxy/menu
opens, six naturally observed no-op closes, nine single-write edits and three
captures. The initial diagnostic failed because menu travel/opening was not
synchronized; the regression now waits for actual ownership, empty hand and
client/server pose, without fabricating BE selections or work.
`combination-focused2.log` finishes1m56s with real Survival18-cell placement,
all four slots,640kTU for32charcoal+16kwood oil recovered in a real barrel,
then20kTU each for item-only tar and fluid-only sodium. Total680kTU is paid
from finite5000mBhot coolant/1.5MTU, with523675TU explicit decay and296325TU
retained at the final invoice. The source flame is actually drawn, the short
sound is observed active and both stop while idle. Human hearing is not
claimed. All53 selected JEI pages and canonical EN/RU bounds pass, with59
captures. Initial use-after-placement synchronization was likewise corrected
in the new QA helper; no processing quantity or work oracle was weakened.

116JVM tests,63Python contracts and9578generated JSONs pass. Exact candidate:
51,811,044bytes, SHA256
`e30403d517b6897aaaf76a72b6f58a69a6fe3f6c3cd8c170496dd114d4397e80`.
The archive validator requires the53-row47/5/1 optional-output partition and
the new classes/assets. A complete modded common/restart gate and the full
unfocused client remain required before promotion. Matching client/server
builds are required for the extended custom recipe packet; registry IDs and
world-save migration remain separate compatibility contracts.

The complete common2 compatibility run finishes10m30s with673/674 tests
passing. All six stronger facility tests and all three isolated EMC tests
pass, but the live global ProjectE graph exposes Coal Coke0 instead of its
prior positive source-derived value. This candidate is therefore rejected.
Tracing reveals an existing infeasible wood/vanilla-charcoal residual becoming
zero, then new wood-tar coking carrying that zero into Coal Coke. ANY_TAR to
bitumen to crude tar can likewise contaminate petroleum-coke inference.
The correction omits independent EMC inference for wood-tar and crude-tar
coking, retaining their exact physical source recipes. Coal-tar, cracked-tar
and clay inference remain supported. No finished-item anchors, vanilla
repricing or recipe-quantity changes are used. A fourth EMC regression now
maps the actual53-row thermal catalog together with real Solidifier, ANY_TAR,
Coker and Cracking callbacks, and checks the coupled graph rather than only
isolated invoices. Full common3 acceptance remains pending.

Common3's dedicated stage now passes **all675required tests**, including the
four actual ProjectE contracts and the original live-price regression.
Coal Coke/Lignite Coke both remain1EMC; raw coal/lignite remain128/64. The
coupled completion graph retains creosote63/100 and coal tar126 without any
finished-coke anchors; infeasible wood products remain unpriced rather than
reinfecting coke. Candidate5 archive passes at51,811,059bytes, SHA256
`267892c9d46ae7ace188ecc1ea30d3b986042b2ed4942694fde8491249d18f8e`.
Named matching runtime/strict/endgame compatibility snapshots are preserved
as`combination-common3-compat-*`:7487recipes,4618reachable,1150unresolved,
41disabled,1672unsupported,sixruntime-adapter rows,3230reachable resources,
226source roots,57unseeded cycles and zero warnings. These are structural
modded-profile counts, not whole-mod manual-survival proof. Production-JAR
startup, real restart and final default client acceptance are still pending.

Candidate5 production Forge47.4.20 boot reaches`HBM_RELEASE_LINKAGE_READY`
and passes`verifyReleaseJarRuntime`. Both real restart JVMs now pass the
existing smoke suite plus`HBM_COMBINATION_FACILITY_RESTART_PASS`: three actual
eighteen-cell facilities, seventeen owned proxies and thirty-three faces each,
four inventory slots, unchanged finite calcium/coal/lignite invoices, explicit
non-earned container baselines retained across disk/recovery and ten fresh
idle epochs without replay. Final full default client acceptance remains open.

Final default client5 **passes13m49s**, with no focused scenario skipped.
Fresh Chemical Plant GUI/selector/JEI captures pass visual review and its
actual icon remains inside16px at`(1.8906,1.5463)..(14.1094,14.5018)`.
The six no-op selector observations, nine intentional edits, four prior
coal/lignite routes and the new680kTU/16k-barrel facility all pass. Every one
of the53 selected source JEI pages renders. All59 fresh oven captures pass
direct review, including an unobscured active-world shot and flame-free idle.
All previous default scenarios, armor and final flash/gallery checks pass.
The final JAR remains byte-identical to common3's production/restart-tested
candidate5. It is promoted under`verified-releases/combination-facility-267892c9/`
with the staged receipt, logs, matching audit snapshots and fresh captures.
Earlier verified releases are unchanged. The next coherent slice is the
original Electric Heater; the broad port goal remains active.

Final canonical`runtime.json`,`report.json`,`with-machines.json`,`latest.json`
and endgame targets now match the common3 ProjectE/Mekanism compatibility
snapshot. Ordinary reachability is4622reachable/1146unresolved; strict
machine-aware reachability is4618/1150. Both have zero warnings. Prior
canonical report files are retained under
`build/reports/porting/combination-prior-canonical/`; earlier named clean and
compatibility snapshots are unchanged. The verified release preserves65fresh
captures (59oven, three Chemical Plant and three selector-intent), both full
gate logs, matching named audit snapshots and all116JVM-test XML results.

## Electric Heater and resource-priority repair (2026-10-29)

The source twelve-cell Electric Heater is implemented under the existing
`hbm_m:electric_heater` ID. Its tier-three Desh Anvil bill uses four plastic
ingots, eight copper ingots, eight steel plates, eight ordinary Tungsten Coils,
and one Integrated Circuit. Counted ingredient alternatives now work through
the same overlap-safe finite-inventory allocator used by the actual anvil.
Legacy exact bills retain their NBT semantics and network counts above127.
Clients and servers must update together for the extended recipe packet.

Strict audits now require one actual anvil in the allowed tier interval;
they do not seed a free anvil. Both Desh Anvil and Electric Heater are reachable
in the current compatibility snapshot. Combination/Coker thermal routes may
use HeatEx or Electric Heater, but still need the physical source; hot-fluid or
live electrical supply, finite heat, placement and operation remain runtime
obligations rather than consequences of graph reachability.

A diagnostic client invocation exposed a resource-copy ordering bug, not a
reason to change source material bills. A cached generated overlay ran before
`processResources`, which restored raw Carbon-as-Lead and PVC/PC-as-Plastic tags.
This broke the real ICF capsule and Solidifier construction tests. Generated
resources now win ordinary resource processing; the overlay always runs after
that writer and compares every generated file byte-for-byte. Release validation
also compares every generated JSON with its final JAR entry. A forced ordinary
`processResources` run without datagen/overlay matched the generated pack.
This establishes consistent precedence, not a claim that every generated model
or unrelated tag is complete. For example, the generated uranium-ore tag still
omits the registered deepslate ore variant; direct smelting exists, while its
tag-based Centrifuge/Crystallizer admission remains a separate follow-up.

Focused client diagnostic5 passes original rendering/HUD/audio, all eleven
screwdriver settings, finite4000FE→2000TU, compact old-block recovery, blocked
neighbor preservation, explicit twelve-cell rebuilding, and the actual selected
Anvil JEI page. The shared category now uses its translated Industrial Anvil
title rather than incorrectly advertising Steel tier for every recipe.
`electric-heater-common1.log` passes the full headless gate in19m31s:691 actual
dedicated GameTests,123 JVM tests,71 Python contracts,9579 generated JSONs,
archive/internal-link validation, exact production Forge47.4.20 boot and the
two-JVM restart suite. The subsequent tool-only anvil-tier additions pass79
Python contracts, including the explicit gate in the final client invocation;
they do not change production Java or resources. Actual Mekanism Cube/Cable
transport conserves25000J→10000FE→5000TU. Actual ProjectE leaves both plain and
genuinely charged portable heater items unpriced under all tested policies.

The two-JVM heater witness uses two finite400000HE native batteries and wires,
two full heaters and real Combination/Coker bodies. It retains partial paid
work and exact source state, resumes to three Petroleum Coke plus paired
naphtha, recovers products through actual ports, retains3183HE per heater,
and stays idle for ten fresh epochs without replay. Four QA-owned chunk tickets
are released without removing any prior forced state.

Candidate JAR:51984323bytes,
SHA-256`7ee65ae540cdbc461f07fb76780686aedd55401d2831b1a1d8b6f49415d7e41d`.
The complete UNFOCUSED final client gate passes in13m06s, including fresh
Chemical Plant icon/GUI/selector/JEI, all prior machine/selector scenarios,
the new heater and final armor/visual checks. Five new heater captures were
independently reviewed: full source body/viewport-safe HUD, compact amber
legacy preview, Industrial Anvil title, source4/8/8/8/1 inputs, Desh catalyst
and one output. Ordinary effect particles/dropped-item clutter is visible but
does not obscure the checks or represent extra recovery block entities.

The candidate, build/libs, installed production-test and promoted copies all
match the hash above. Accepted artifact and staged receipt are preserved under
`verified-releases/electric-heater-7ee65ae5/`, with70fresh scoped captures,
full headless/client logs, matching compatibility audit snapshots and123JVM
XML results. Earlier verified releases remain untouched. See
`docs/ELECTRIC_HEATER.md` for controls and safe old-save recovery. The broad
port goal remains active; this does not certify the remaining missing content.

## Solid-fuel heaters and deepslate uranium (2026-10-29)

The published Firebox and Heating Oven IDs now have shared, finite combustion
and thermal operation rather than registry-only/fake electrical behavior. Their
source tier-two Anvil bills use Furnace/Steel/Copper and refractory
Firebrick/Steel/Copper respectively. Both original nine-cell bodies, two-slot
inventories, viewer-driven doors, smoke exits and ash collection are restored.
The Oven retains its separately truncated one-eighth burn duration and 50%
committed below-source transfer. Paid fuel, potential/generated/clipped/exported
heat, native Smoke and real Ashpit credits have independent conservation and
restart witnesses. Neither heater exposes an invented FE input.

Source fuel restoration includes Coal and Mixed Ash as actual item identities.
JEI shows complete single-fuel quotes and distinguishes whole ash from fractional
credits; its fuel pages are informational, not crafting recipes or EMC price
anchors. The reachability export uses exact complete sequential ash recovery,
including large batches and genuine container returns. Strict machine audits
require an actual Ashpit and one actual Firebox or Heating Oven. The four usable
thermal-source alternatives are HeatEx, Electric Heater, Firebox and Heating
Oven; graph reachability still does not establish placement, power or runtime
behavior. The endgame report now includes all three new heater facilities and
their ash resources.

The deepslate uranium omission noted above is repaired in the generated block
and copied item tag. Dedicated natural-world tests pay the actual Acidizer and
Centrifuge invoices for both registered ore strata; it is not a seeded-resource
workaround or a claim that unrelated ore tags are complete.

Focused client diagnostic3 passes both survival placements, real mouse/shift
inventory interaction, complete natural Coal burns (400,200/251,000 TU
potential), finite Combination consumers, native duct/chimney capture, earned
Ashpit recovery and safe legacy rebuilding. All 36 selected live JEI pages draw
and produce fresh captures. Independent inspection of 18 captures across both
machines and nine fuel families found no clipping. Russian coverage is actual
font/layout validation, not manually reviewed Russian screenshots.

`solid-heaters-common2.log` passes the complete headless gate in 19m28s: 710
actual-mod dedicated GameTests, 133 JVM tests, 84 Python contracts, 9,586 generated
JSONs, final-JAR resource/internal-link validation, exact production Forge
47.4.20 boot and separate two-JVM restart verification. The new restart witness
uses one finite Rocket Fuel per heater, real below-controller Ashpits and
Combination/Coker bodies, exact retained combustion/heat/smoke/ash/epoch/queued
stock, partial paid consumer work, actual item/paired-fluid recovery and ten
post-completion epochs without material replay. Remaining burn is explicitly
not called idle or fully exhausted. QA-owned tickets are released. The earlier
common1 invocation was interrupted by its command-session disconnection before
completion; it is retained as diagnostic evidence, not an accepted gate.

Matching compatibility audit: 7,517 recipes, ordinary 4,639 reachable/1,159
unresolved, machine-required 4,635/1,163, 41 disabled, 1,672 unsupported and six
runtime adapters; 3,234 reachable resources, 226 source roots, 57 unseeded cycle
groups and zero warnings/invalid rows. All three heater facilities and Wood,
Coal and Mixed Ash have actual audited producer paths. Eleven reference bomb
loadouts have dependency routes; this still does not prove a full survival run
or every component variant. Canonical reports match the named common2 runtime;
prior canonical files and earlier verified releases are preserved.

Candidate: 52,157,928 bytes, SHA-256
`f712100dd73c11c98b51bd30eba8f44a65f82daf68d8f1adb08fe53ae608c1a9`.
This is the preserved headless/restart baseline, not the final promoted hash.
See [the operating guide](SOLID_FUEL_HEATERS.md) for migration and the remaining
source-configuration/integration limits.

The first default client diagnostic exposed a pre-existing ICF test race: its
fixed delay elapsed before delayed server setup, so the click preceded client
facade/teleport acknowledgement. Only `IcfClientSmoke` changed: both Pyro opens
and the Mixer open now observe genuine target ownership/role, position/motion,
empty hands and initial finite stock on both threads before one real use. The
original 1,500-tick budget and all paid-processing assertions remain intact;
off-thread server diagnostics were replaced with authoritative snapshots.
Default diagnostic2 completed every runtime scenario and produced
`HBM_CLIENT_SMOKE_PASS`, but a newly added postprocessor incorrectly treated
repeated readiness observations as repeated clicks. The validator now requires
readiness for each interaction and exactly one resulting menu-phase transition.
Diagnostic3 reruns the complete unchanged scenario; no replay/bypass mode or
relaxed gameplay assertion was added.

`solid-heaters-default-client3.log` passes the final combined stage in 19m03s:
the complete UNFOCUSED Linux/Xvfb client gate, all 133 JVM tests, archive checks
and clean production Forge 47.4.20 boot of the exact rebuilt JAR. Python/parity
validation also passes. The staged invocation reuses the exact 710-test server
world and unchanged generated resources; it does not rerun datagen or the
dedicated suite. Archive comparison proves the **only** entry changed from the
headless/restart baseline is `com/hbm_m/gametest/IcfClientSmoke.class`; every
other class and resource is byte-identical. The updated client and exact final
production JAR were tested again, not inferred from that comparison alone.

Final release: 52,160,591 bytes, SHA-256
`911483119e7695a5ef46b51241dcc7c9085552befb562141f3f4e9a6218bd439`.
Candidate, build/libs, installed production-test and promoted copies match.
Accepted artifact and receipt are under
`versions/1.20.1-forge/build/verified-releases/solid-heaters-91148311/`.
The receipt preserves 304 fresh captures from the final full run, matching named
audit snapshots, JVM XML reports and full gate logs. Independent final visual
review covers the three Chemical Plant captures and both settled legacy heater
previews; 18 earlier focused heater JEI captures were separately reviewed.
The remaining captures are available evidence, not a claim of manual review.
Actual Chemical model bounds remain x=1.8906..14.1094, y=1.5463..14.5018 inside
16 pixels. Both recovery captures now show the old consumer mesh removed,
one-cell original previews and bounded translated HUDs without stale messages.
No claim is made for a full manual survival playthrough, native Windows,
shaders or every modpack/multiplayer combination. The broad port remains active
and source configuration/optional integration parity remains partial.

## 2026-11-16 — RBMK active cooler and heater-profile acceptance

The active RBMK Cooler now consumes actual cold PFC and retains actual warm PFC,
with source 50 mB batches, 5x5 cooling, native/Forge ports, live telemetry and
versioned save safety. Source beam/grate/cooler crafting is registered and tested
without finished-machine/material EMC anchors. Upper-column Forge adapters and
native endpoints share a finite backing-store identity; the physical two-duct
regression passes exactly 600 mB cold -> 600 mB warm from empty starting stores.

`rbmk-cooler-common2.log` passed in 21m 22s: all 725 required GameTests, 152 JVM
tests, 84 Python checks, 9,604 generated JSON resources, exact reobfuscated JAR
startup on Forge 47.4.20 and separate two-JVM restart recovery. Cooler restart
retains an exact full-output checkpoint earned over 80 natural epochs, queued
cold coolant, and two freshly paid recovery epochs. The first server run's
single 600->1200 pipe failure is retained as rejected evidence, not hidden.

The full unfocused client reached `HBM_CLIENT_SMOKE_PASS` and normal shutdown;
314 fresh captures include cooler GUI/backpressure and eight live heater-profile
views. The initial post-run Gradle gate failed only its old two-text-marker
expectation: default and live-profile fuel catalogs each now emit an EN/RU pair.
The corrected verifier requires both pairs separately and keeps fresh-capture
checks. Explicit read-only revalidation of the same completed run passed in 7s
with its actual original timestamp. No Java/resource/JAR change or second client
launch is implied by that recheck. Independent visual review covered the two
cooler frames, Chemical Plant GUI/selector/JEI and all eight new profile frames;
remaining captures are retained evidence, not a claim of manual review of all.

Fresh runtime-matched named reports are `rbmk-cooler-common2-{runtime,report,
with-machines,endgame-targets}.json`. The graph has 7,520 entries, 3,237 reachable
resources and 226 roots: 4,642 reachable recipes normally, 4,638 with machine
construction required, zero warnings and 57 unseeded cycle groups. All eleven
reference bomb loadouts retain dependency paths. These graph results do not
make all registered reactors, optional content or recipe chains playable.

Accepted artifact: 52,290,936 bytes, SHA-256
`062cddf00b2c8ef0e099e384e05295bebfd158910e3dfe3bd7340a95ba315682`, under
`versions/1.20.1-forge/build/verified-releases/rbmk-cooler-062cddf0/`.
The previous `solid-heaters-91148311` release is preserved. Loader/crane/computer
extensions, placeable beams and special/wide grate variants remain partial;
the existing green hotbar-tool model overhang is not fixed by this layout work.

## 2026-11-17: reactor power logic acceptance

See [reactor power paths](REACTOR_POWER.md) for the supported families and scope.
Restored the RBMK Heater's source thermal-fluid processing, counted construction,
original GUI and two-fluid recovery. Fixed residual-heat/cache isolation, guarded
boiler/irradiation saves and retained capabilities, PWR shared-port double-credit,
and ZIRNOX vessel/epoch/fuel/fluid ownership, container routing, control authorization
and idle synchronization. ZIRNOX's original tall GUI now fits locally with mapped
mouse input, without changing the player's global GUI scale.

Final `reactor-power-common2.log` passed 755 dedicated cases, 159 JVM tests,
84 Python contracts, 9,605 generated JSON resources, reobfuscated-JAR validation,
production boot and development two-JVM recovery. The same packaged JAR also
passed production restart recovery in `reactor-power-production-restart.log`.
Final `reactor-power-client-full1.log` passed the complete actual-client gate
with JEI/ProjectE/Mekanism and 321 fresh captures. No skipped/failed JVM tests.
The initial 754/755 run is retained: Coker's arbitrary global-65 observation was
corrected to 65 distinct ready machine epochs, retaining the 160-tick cap and exact
resource bills; diagnostics confirmed delayed controllers had only 33 epochs.

RBMK naturally exported 55,600 FE from fresh LEU over 132 world epochs and physically
SCRAMmed. ZIRNOX's finite cold-start/client exported 1,000 FE and stopped, with an
exact 18 HE-per-superhot-mB first-stage invoice and retained hot steam. These are
finite witnesses, not proof that one turbine can continuously cool any reactor.
The runtime graph has 7,521 recipes, 3,238 reachable resources, 226 roots, 57 unseeded
cycles and zero warnings/invalid recipes. Strict machine-aware reachability
includes `hbm_m:rbmk_heater` and `hbm_m:zirnox`; unported advanced chains remain.

Accepted JAR: 52,448,610 bytes, SHA-256
`d8db93cc47b11ff7c5629372e702f95c6ce83893cdd77478787019bb7f644c66`, under
`versions/1.20.1-forge/build/verified-releases/reactor-power-d8db93cc/`.
Earlier releases are preserved. Legacy ReaSim/ITER/peripheral parity, full
survival playthroughs, production-client-JAR launches and shader/modpack soak
are not promoted by these results.
