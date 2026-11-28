# Compatibility contract

HBM Modernized targets Minecraft 1.20.1 and requires Forge 47.4.20 or newer.
Forge 47.4.20 remains the baseline used by the release/runtime tests. Optional
integrations must not become required dependencies, alter third-party hazards,
or bypass the normal machine recipe lifecycle.

## Local smoke and solidification foundations

The restored Solidifier has six physical ports sharing one100kHE store; its
baseline batch spends25000HE. The industrial chimney and ashpit are passive,
expose no electrical capability and do not invent a power requirement. CMB and
the published Combine Steel are recipe aliases for one material, not Durasteel.
`forge:ingots/watz_mud` is a specific recipe input, not a hazard assignment.

Solidifier recipes now bind the twenty effective original static rows and27
allowlisted HBM fuel rules. Fuel quantities derive from the actual configured
`FT_Flammable` TU/bucket, including source penalty/rounding. Invalid, over24k
or energy-underfunded configurations disable that row with a visible reason.
The paid-work signature includes the source heat, even when two configurations
round to the same quantity. Published static-recipe save signatures are unchanged.

Solidifier EMC conversions use16 actual HBM-owned static output rows; the four
vanilla-output rows do not reprice vanilla items. PERMISSIVE also includes27
eligible fuel conversions; BALANCED keeps its nuclear/fuel exclusions. OFF
publishes none. The tar utility mapper uses the actual ANY_TAR Mixer invoice
and a single shared input-value budget for Pyro soot and both gases. The real
oil-sand Chemical Plant recipe reserves its16 fixed-value vanilla sand before
pricing1000mB bitumen. No finished-item price anchors are added. Missing upstream
EMC remains unpriced rather than proving a survival recipe is absent. Stateful
Solidifier/chimney/ashpit/oven items remain excluded from state-reset transmutation.

ProjectE's actual hidden-fraction division retains sub-unit results but truncates
results at or above one to an integer. For a test-only raw mercury value1/mB,
the125mB full-drop source costs125; the real nine-to-one packing graph converges
to tiny13/full117, a rounding loss, never an EMC gain. Pinning the finished full
drop to125 would instead make nine tiny drops an exploit. Integration tests use
that real solver behavior rather than a fictional unrestricted fraction model.

`forge:tar` is recipe interchangeability only: CRUDE, CRACK, COAL and WOOD tar,
not PARAFFIN. None of these tags assigns HBM hazards to another mod's items.
Normal/Balefire solid fuel uses actual Forge furnace burn times3200/32000;
only the explicit HBM Balefire item receives its source1000 radiation tier.
TU is source thermal accounting, not an FE/HE conversion rate. Rotary firing
retains its own source duration/heat rules rather than multiplying both profiles.

## Power and cables

The restored Catalytic Cracker is deliberately steam-powered, not electrically
powered. Its eight owned outward ports expose standard Forge fluid handling and
native HBM fluid networks; ordinary casing, stale wrappers and the core's sided
faces are not extra ports. Neither core nor parts accept FE or native electricity.
Supply actual HBM STEAM fluid, not an assumed equivalent chemical gas. Inputs
operate at source pressure0; recovery can preserve and drain retained native
pressure, but Forge extraction cannot launder a pressurized fluid into pressure0.
An empty recovered tank can safely return to its canonical source pressure.

Original held fluid identifiers and the authenticated GUI select among the same
twelve source feeds. Only empty tanks may retarget. Access is checked against
actual loaded owned parts, so the top of the15-high body is usable without
granting arbitrary long-distance control. Spectators cannot change selection
or recovery state. ProjectE uses the actual100feed+200steam bill and one value
pool for both fractions plus2spentsteam. New wood-oil conversion reserves fixed
vanilla charcoal value; sapling ash/oil share their one input invoice. Balefire
chemistry is PERMISSIVE-only and reserves the genuine returned powder before
pricing fluid. OFF publishes none and no finished-item anchor is introduced.

Forge Energy (FE) is the public power boundary. HBM machines that can receive or
provide power expose the standard sided `IEnergyStorage` capability, so FE/RF
cables, storage blocks, generators, and converters can connect without an HBM-
specific adapter.

The Catalytic Reformer uses six actual outward base fluid/power ports, all
sharing one1MHE bank. Core-sided energy/fluid access and ordinary casing are
not bypass endpoints; item automation is core-DOWN only. Each real100mB reaction
pays20000HE, keeps its installed converter, and backpressures all three products
together. Its original canister pairs preserve container remainders. Native
positive pressure is never stripped by Forge or canister extraction. ProjectE
maps all nine feed invoices into one shared value pool per three coproducts;
the reusable catalyst is not charged every batch, OFF emits none, and the
state-bearing machine stays excluded from transmutation.

The Coker deliberately remains thermal: no Forge Energy or native electrical
capability is exposed on its core, casing or four dual-face proxies. Use a real
Heat Exchanger below the core, not a guessed FE-to-heat conversion. Its eight
outward faces carry the same finite fluid tanks and take-only item product.
Guarded capability lifetimes and owner checks apply to native and Forge paths;
Forge cannot launder positive native pressure. External fluid automation works
where fluid identity matches; proprietary heat APIs are not claimed supported.

Petroleum Coke retains its distinct source fuel profile and is not tagged as
coal coke. The restored coal/lignite forms share ANY_COKE recipes without
sharing that coal-specific identity. Forge recipe tags accept compatible cokes;
they never transfer HBM hazards. Iron-gem Blast compatibility is conditional on
a nonempty tag, so the ordinary ingot/plate/dust recipe has no phantom barrier.
Egg/fish/sunflower Mixer costs are actual counted ingredient invoices.
ProjectE's egg fractionation reserves the returned radiosolvent without repricing
it, avoiding a newly enabled solvent-discount loop. Coking coproducts share one
feed bill; vanilla charcoal/iron, sulfur and permissive limestone reserve their
existing solid values before fluid pricing. No finished-fuel price anchor or
new raw-fluid seed is introduced. OFF emits no new conversions.

Coal/lignite pyrolysis prices coke and all creosote from one shared raw-material
invoice. Owned directly mined lignite has a64EMC anchor in either active policy;
the1:1powder route and real thermal recipes derive all subsequent values.
No finished coke or creosote anchor is introduced. Existing steam/furnace fuel
utilities are not extra positive EMC sources, and the reusable graphite stamp
is not charged every operation. Combination process epochs now survive reload;
repeated callbacks cannot spend thermal work twice or replay a completed batch.

Vacuum Distillation and the Hydrotreater expose only their four real base
corner fluid/FE proxies, each with two outward faces. All views share one1MHE
bank per machine and never export energy. Core-DOWN item automation retains
the source container pairs; ordinary casing/core faces are not extra power or
fluid ports. Vacuum consumes native P2oil; Hydro consumes P0feed plus P1hydrogen.
Forge tanks/pipes can supply the ordinary feed and recover P0products, but
cannot manufacture or strip positive native pressure. Use the real Compressor
and native pressure channels. Deprecated canister slots deliberately reject
new insertion while historical items can still be recovered.

ProjectE maps the actual material invoices for both pressure-oil facilities,
including hydrogen, and shares each invoice across every coproduct. Compression
power is not a new material/EMC anchor; pressure is not a separate transmutable
Forge-fluid identity. Installed converters remain reusable. Both state-bearing
machines are excluded before transmutation mapping. Restored Refinery tars
share one ten-transaction source-value pool with their liquids; independently
priced sulfur remains reserved rather than receiving duplicate credit. The
three restored diesel/lye Mixer rows use their exact two-fluid or wood-ash plus
vanilla-water bills. OFF publishes none of these new conversions.

- One FE at the capability boundary is one HBM energy unit (HE).
- HBM keeps its large internal stores as `long`; FE exposes an `int`-sized window
  and callers may make repeated operations.
- Battery input, output, both, and disabled modes are honored on every face.
- `enableExternalEnergy` disables the external capability globally.
- `externalEnergyTransferLimit` limits a single external capability operation.
- HBM hazards are never inferred from an external energy capability or a Forge
  material tag.

Mekanism compatibility uses this same boundary. Universal Cables convert between
Mekanism Joules and FE according to Mekanism's own configured conversion rate.
As in Mekanism itself, a cable attached to a passive storage source must have that
face set to `PULL`; HBM does not silently force a foreign cable's mode. The
dedicated-server compatibility test places a real Mekanism Basic Universal Cable
between two HBM batteries and verifies an actual transfer. A second test uses a
real cable to deliver converted Joules to the functional Soyuz launcher.
Additional real-cable tests pay a finite100kHE through an ICF laser's physical
PORT and400kHE through the Pyro Oven's lateral port. Ordinary casing is not a
power input. The formed ICF vessel exports through its bottom core port. Use
native HBM cabling for the full rating, or extract through the standard Forge
Energy bridge in smaller transactions. The external steam loop can still use
hot coolant. These tests do not claim support for proprietary non-FE power APIs.

The final Reformer gate also places an actual Mekanism Universal Cable at its
physical side port: a100000FE battery and500naphtha pay five exact source
reactions, retaining all250reformate/75petroleum/50hydrogen and the reusable
converter. Its six ports do not duplicate the bank or expose electrical output.

Other power mods are compatible when their cables or converters implement Forge
Energy correctly. Proprietary power APIs without an FE bridge are not claimed as
supported until they have their own optional adapter and runtime test.

The PWR's coolant ports, external Heat Exchanger and Industrial Boiler use the
same ordinary Forge fluid handlers as HBM pipes. Normal reactor extraction
exposes hot output only; cold-input recovery requires explicit safe maintenance.
The gas centrifuge likewise defaults to input-only, with a persisted paused
recovery mode rather than allowing a PULL tank to steal working input. Held
capability references remain invalid after their block entity is removed.

Native fluid routing now compares explicit backing-store identities. A machine
must not pump its output into its own input through another physical or Forge
view. Aliases share the initial supply/demand/rate budget, preventing duplicated
stock or same-tick re-export of newly received fluid. Distinct machines still
exchange fluid with pressure and priority controls. The bounded identity route
adds no chunk loads; the existing unique/disjoint-store fast path is retained.
The Chemical Factory's shared/lane/coolant views publish their actual common
owner, rather than pretending to be independent copies of its output tanks.

ICF fuel pellets, paid laser controllers, the Press, Pyro Oven and restored
Mixer are explicitly excluded from ProjectE transmutation so paid fuel, work,
inventory and fluid state cannot be reset. Ordinary empty lead/zirconium pellet
capsules remain normal recipe materials. Genuine CFT processing and visibility
are not a claim that every Java-table machine product has an EMC mapping: no
speculative finished-CFT anchor is added to hide its unported soot bootstrap.

Boiler electrical heating accounts for the live turbine return and cannot
amplify FE in a closed steam loop. Thermal input takes priority. Default water
costs 2 FE per TU after restoring whole-operation cooling stages, so 10,000 FE
returns 5,000 FE in the mini/industrial turbine or 4,250 FE at 85% efficiency.
Reactor-supplied heat does not incur that electrical-input correction.

## ProjectE

ProjectE is optional. When installed, it discovers HBM's recipe mapper through
ProjectE's public mapper API. Deterministic conversions from the assembler,
press, arc furnace, blast furnace, shredder, combination oven, chemical plant,
centrifuge, and anvil are mapped. A deterministic multi-output recipe divides
the input value across every produced item/fluid unit. Probabilistic anvil
outputs stay excluded so a chance output cannot become a guaranteed EMC loop.

The Ore Acidizer's separate `HBMModernizedAcidizer` mapper uses the live recipe
table. It charges the complete item count and acid volume, checks that each
surviving tag alternative selects that row in the machine, and excludes rows
with a productivity chance. In `PERMISSIVE`, it fills the missing plutonium
concentrate value without hardcoding a price. `BALANCED` keeps only eligible
ordinary rows, and `OFF` contributes none. ProjectE's own mapper-enable switch
in `config/ProjectE/mapping.toml` still applies.

Foundry pipe conversions compose the actual first-match crucible melt and PIPE
mold cost/output, using exact integer material batches. This covers HBM pipe
outputs under BALANCED and PERMISSIVE without pricing molten fluids or inventing
fixed pipe values; OFF disables it. Reusable molds are not consumed. The Chemical
Factory uses the same chemical recipes and assembler construction mapping; its
full component-derived value is verified under PERMISSIVE, while copper pipes
are verified positive and conservative under both active policies.

Under PERMISSIVE, exact crucible alloy mapping composes actual first-match
melting, ninth-mB material accounting and real mold casting. BSCCO keeps the
source2/2/2/3 nugget bill; no finished-material price anchor is added. Unpriced
source materials or gas coproducts can still leave an output unpriced. Source
calcium pyrolysis reserves its real CO2/chlorine coproduct instead of assigning
the same input value independently to both outputs. BALANCED does not enable
the advanced exact-alloy mapper. Stateful Blowtorches, Torus/core, Klystron and
Fusion Boiler items are explicitly NoEMC so paid fuel, weld credits, work,
stored energy and fluids cannot be reset through transmutation.

Fusion ignition/plasma are distinct server-side physical connections, not FE
or ordinary Forge fluids. The Torus accepts ordinary FE for its solenoids and
the Klystron accepts FE plus AIR. Useful output goes through a real Fusion
Boiler and turbine chain. Collector, Coupler, Fusion Boiler and heat-only
Combination Oven do not expose fictitious FE storage. See
[Fusion Torus](FUSION_REACTOR.md) for construction and thermal requirements.

PERMISSIVE additionally derives cast plates from the real single/triple casting
molds and welded plates from eligible dry structural Arc Welder recipes. This
repairs the previously unpriced welded-steel construction input without fixed
plate or machine prices. Complete material batches, actual first-match recipes,
owned plain outputs and exclusions are respected; state-bearing or fluid-based
rows are not guessed. OFF/BALANCED behavior is unchanged. The restored solar
facilities and paid Large Turbine upgrade have positive, conservative
component-derived values under PERMISSIVE.

Mined HBM fluorite has a 64-EMC source value under both active policies (not
OFF), allowing ordinary polymer recipes to derive values. PERMISSIVE also maps
MEU from its real yellowcake-to-UF6 recipe and complete two-stage gas cascade.
Signed remainder coefficients reserve all simultaneous coproducts using exact
integer batches. The intermediate UF6 fluid is deliberately not independently
priced by HBM: per-mB integer rounding cannot represent this coupled process
safely. Fresh PWR assemblies derive from their materials in PERMISSIVE only;
hot/spent assemblies remain non-transmutable state products.

PUREX is a separate recipe type and synchronized JEI category, retaining up to
six simultaneous solid coproducts. Its nuclear recipe mapper is PERMISSIVE-only;
construction and authentic MEN/MOX blends derive values from their actual
materials. All hot/cooled PWR and Research states, eight depleted Zirnox rod IDs
and six typed Zirnox wastes have explicit `projecte_no_emc` membership. These
time-earned states cannot be bought directly to bypass reactor operation.
Old generic waste is not assigned an invented isotope on upgrade.

SILEX preserves weighted outcomes and does not map them as simultaneous,
guaranteed EMC conversions. All 52 isotope/age-specific waste forms and sixty
burnup/Xe-specific spent pellets are explicit non-EMC states. Original-composition
RBMK rods have versioned provenance; older mixed rods sharing published IDs do
not gain access to pure-isotope recovery. Construction stays recipe-derived.
PERMISSIVE assigns the owned atmospheric AIR source one EMC/mB, like pumped
crude oil, and the owned first recovered tiny lithium portion 213 EMC. Nine tiny
portions make a full powder; its value plus a lithium particle covers the
existing Cyclotron's beryllium **and** antimatter coproducts. Oxygen and battery
feedstock therefore participate without a fixed laser/separator price.
Stateful batteries remain unpriced: the FEL mapper composes the actual battery
chemical bill into the actual assembler bill using exact integer batches.
Dense wire uses its actual first-match crucible and reusable-mold mass ratio.
OFF/BALANCED add neither new source anchor nor the FEL/dense-wire composition.
Air Intake, FEL and SILEX retain normal Forge Energy/fluid contracts without
native third-party API dependencies.

The Storage Drum shares its actual 32 decay definitions between processing,
JEI and the reachability export. Aging is not an EMC recipe: time-earned typed
waste stays non-transmutable, and generic waste never gains an isotope. Its
Forge/native fluid ports are output-only; automation accepts supported fresh
feeds and extracts completed material, without venting blocked coproducts.
HBM-owned isotope definitions do not opt Forge-tagged third-party items into
decay or hazards. Stateful RBMK rods remain unpriced, including hot/spent/Xe
states that share the fresh rod's item ID.

The restored gold/lead centrifuge profile is explicitly opted into by only the
two built-in recipe JSONs. The server chooses the profile on load, then sends
the resolved four outputs to clients; a client's local toggle cannot rewrite
them. A replacing datapack without `simple_byproduct_results` keeps complete
control. No arbitrary Forge-tagged recipe is rewritten. Configure an external
air tank's connected face as input-only for prompt intake delivery; a genuinely
bidirectional buffer also supplies the network and balances more slowly. Both
paths have separate live tests requiring exact source/receiver mass accounting.

Refinery/Fraction Tower oil mappings also reserve the real solid coproduct
before dividing the fluid pool. ProjectE retains hidden positive fractional
fluid values below one EMC/mB; they must not be rounded to zero by HBM code.
The actual ProjectE solver is tested against the former chemical alternative
and the new refinery route, without changing source anchors. With default
PERMISSIVE values, 1,000 mB crude (1,000 EMC) becomes 1,000 mB fractions at
117/125 EMC/mB plus sulfur (64 EMC), conserving the exact input budget.

PUREX base-ring ports forward the controller's guarded item, fluid and energy
interfaces. Active input fluid cannot be extracted by a tank in PULL mode;
clearing the recipe explicitly pauses work for recovery. Recipe IDs, paid
fingerprints, solvents and paused state survive restart. Blank selection tags
remain null rather than being reinterpreted as an empty-path `minecraft:` ID.

Assembler templates can resolve multiple legitimate recipes with the same
output. Selection matches the actual inputs, keeps a valid paid variant stable,
and persists its identity/fingerprint. Optional mods changing recipe iteration
order no longer make the alternative PWR heat-sink recipe unusable.

The server setting `projectEPolicy` has three values:

- `OFF`: publish no HBM machine mappings.
- `BALANCED` (default): map ordinary deterministic processing while excluding
  weapons, templates, batteries, nuclear fuels/waste, and exotic materials.
- `PERMISSIVE`: allow the extra materials explicitly tagged
  `hbm_m:projecte_permissive_emc`. The built-in tag opts in deterministic fixed
  missiles, custom-missile part outputs, and the eleven empty bomb shells plus
  their deterministic loadable components.

`PERMISSIVE` also registers conservative source EMC anchors for HBM-only
processed ores, reactor products, and fluids through ProjectE's public IMC API.
Finished bomb parts and shells remain recipe-derived, while bomb kits remain
untransmutable. Forge-tagged metal anchors give equivalent third-party ingots
the same EMC without assigning them HBM hazards.

Datapacks can add outputs to `hbm_m:projecte_no_emc` to prohibit mapping. Machine
recipes remain authoritative; ProjectE receives conversions but does not replace
or mutate those recipes. Tagged/NBT-bearing outputs are always rejected before
policy checks, so the component-dependent `hbm_m:missile_custom` can never be
collapsed into one unsafe generic EMC conversion.

The Cyclotron uses a legacy runtime recipe table and produces an item plus
antimatter in one operation. PERMISSIVE maps the actual neptunium/plutonium
item routes using ProjectE's signed remainder coefficients to reserve the
simultaneous antimatter value; this replaces their old fixed anchors. Unrelated
Cyclotron routes are not broadly remapped, and the live table is checked for
EMC conservation. Actual owned item-output neutron irradiation is also mapped
under PERMISSIVE; fluid irradiation and synthetic depletion mappings are not.
Press recipes omit their reusable stamp from consumed EMC. Bomb kits,
frequency-bearing detonators, and template items are in `projecte_no_emc` under
every policy. The full production and policy graph is documented in
`docs/BOMB_PRODUCTION_AND_EMC.md`.

## Water and material interchangeability

`minecraft:water` is the canonical plain-water identity in generated and
runtime machine recipes. The published `hbm_m:water` registry entry remains as
a save-compatibility alias: tanks accept it, normalize it to vanilla water, and
continue to work with vanilla buckets, Forge fluid pipes, and ProjectE's water
EMC definition.

Ordinary HBM material forms publish material-specific Forge tags for ingots,
plates, wires, nuggets, dusts, storage blocks, and circuit tiers. Generated
assembler, chemical-plant, centrifuge, shredder, blast-furnace, and press inputs
consume those tags. Bomb shells, body parts, and Custom Nuke components do the
same in crafting recipes, while every tag also contains an HBM-only fallback so
a clean installation remains playable. Both aluminum spellings and both the
modern `forge:dusts/*` and legacy `forge:powders/*` conventions are published.
Specialized red-copper, fine, and dense wire stages stay explicit; magnetized
tungsten is interchangeable only through its own dedicated tag. Forge tags
affect recipes only; they never transfer HBM hazards to a third-party item.

JEI's plugin is initialized before a client world and its datapack recipe
manager exist. HBM therefore performs a second, server-authoritative category
sync after joining a world and replaces those entries when the client changes
servers. This covers the anvil, assembler, chemical plant, press, shredder, and
blast furnace instead of leaving apparently empty machine categories.

## Recipe reload and machine safety

Machine recipe indices are invalidated after the server's recipe-reload barrier.
An in-progress machine operation stores its recipe resource ID and a fingerprint
of inputs, output, duration, power, and relevant fluid fields.

- An equivalent datapack reload preserves progress.
- A changed or removed recipe cancels the pending operation before crafting.
- Inputs are not consumed until completion, so cancellation does not eat them.
- Restarted machines resume only when the persisted ID and fingerprint still
  match the current recipe.

This contract applies whether recipes use HBM items, vanilla items, or compatible
`forge:*` material tags.

## Reproducible checks

Run these from the repository root:

```text
./gradlew :1.20.1-forge:test
./gradlew :1.20.1-forge:verifyGeneratedResources
./gradlew :1.20.1-forge:verifyGameTestServer
./gradlew :1.20.1-forge:verifyGameTestServer -Phbm.projecteRuntime=true
./gradlew :1.20.1-forge:verifyGameTestServer -Phbm.mekanismRuntime=true
./gradlew :1.20.1-forge:verifyGameTestServer -Phbm.projecteRuntime=true -Phbm.mekanismRuntime=true
./gradlew :1.20.1-forge:verifyClientSmoke -Phbm.jeiRuntime=true
./gradlew :1.20.1-forge:verifyServerRestartPersistence
./gradlew :1.20.1-forge:verifyParityLedger
./gradlew :1.20.1-forge:verifyReleaseJar
./gradlew :1.20.1-forge:verifyReleaseJarRuntime
./gradlew :1.20.1-forge:verifyModernization
```

Each optional-mod profile uses a separate disposable world. The verification
task deletes stale log evidence first and requires Forge's dedicated GameTest
success marker, so a pre-test mod-loading crash cannot be mistaken for a pass.
The combined ProjectE+Mekanism profile is the strongest interoperability check:
it requires both mods to finish loading together, all supported HBM machine
recipes to map without a fatal EMC conversion, the real Mek cable transfer to
complete, and every required test to pass.

Full-tank Chemical Plant extraction now captures the fluid type before draining
the last millibucket. Both Forge drain overloads preserve the complete final
batch, including simulated extraction. Shared external fluid adapters now
request the matching fluid explicitly instead of accepting whichever fluid a
multi-tank handler exposes first. Acid cannot replace a kerosene request, later
matching output tanks remain discoverable, and the existing HBM/vanilla water
alias remains usable with handlers that normalize simulation results. Dedicated
regressions check exact transferred mass without changing third-party tags.

Plain Chemical Plant selection now binds the world before its first processing
tick, including freshly reloaded machines. All six tanks must be compatible
before a recipe change is accepted; rejection preserves the old selection,
paid work, energy and fluids. Clearing selection is a persisted recovery pause,
not an automatic restart: raw inputs can be drained, and containers/pipes cannot
refill them until a recipe is chosen. Same-ID recipe replacements use the live
definition, retain incompatible outputs, and retry safe configuration after
recovery. The public void selection method remains available; the network path
requires the matching nearby live menu and reports rejected changes.

The restart verifier uses two standalone dedicated-server processes and an
ephemeral network port. It proves an armed bomb block entity, the shared
explosion cursor, an in-flight missile, an orbital satellite, an active Death
Ray warning, and a Soyuz ascent are written by a normal shutdown, loaded from
the same world, and resumed without duplicate work, entities, strikes, or
payload delivery.

The release-JAR runtime verifier installs a disposable production Forge 47.4.20
server, copies only the exact reobfuscated JAR that passed archive validation,
and boots it under Java 17. It requires that packaged code create an armed bomb,
an in-flight missile snapshot, and a resumable explosion job before a normal
shutdown. This catches packaging, nested-dependency, mixin, and production-classpath
failures that a development run cannot expose.

On a workstation with a graphical display, `./gradlew
:1.20.1-forge:verifyClientSmoke` additionally launches a real Forge client,
quick-joins a disposable integrated world, places an HBM battery on the server,
loads and arms a component-complete Gadget, and requires the client to observe
the inventory, FE capability, machine recipes, bomb state/fuse, server-side
defuse, and a real right-click opening the bomb GUI before Minecraft exits
normally. The same run renders all eleven canonical bomb block and item models
plus all 30 fixed missile items and 117 physical custom-missile parts. It stages
a powered/fueled custom missile on a launch pad, launches it 500 blocks, observes
the synchronized entity and independent radar track, and requires the multipart
world renderer to draw it. The run saves both
`run-client-smoke/screenshots/hbm-client-smoke-gallery.png` and
`run-client-smoke/screenshots/hbm-client-smoke-bomb-gui.png` after real world
and menu render frames. It also renders all thirteen satellite payload models,
observes the functional Soyuz launcher inventory and fluid/power state, launches
and renders a real Soyuz entity, and opens its GUI through normal right-click
interaction.
