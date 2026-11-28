# Fusion source audit and required port order

This is a source-backed implementation map, **not a claim that fusion works**.
At the start of this audit, the published modern `torus`, `struct_torus_core`,
`klystron`, `collector`, `coupler`, `boiler_fusion`, `breeder_fusion`, `mhdt` and
`plasma_forge` IDs are plain-block placeholders without operating block entities.
Preserve those published IDs when implementing their original roles. The
separate `iter` placeholder must not be substituted for the actual torus.

Implementation update: the physical Torus, source components, Klystron,
Collector, Coupler and Fusion Boiler are now implemented, followed by actual
MHDT, Fusion Breeder and Plasma Forge implementations. Their tests deliberately distinguish
contract probes from real paid Torus operation, source neutron work, and two-JVM
persistence. This is not acceptance of every advanced gas source, unsupported
breeding row, or every original Plasma Forge recipe. See [operating instructions](FUSION_REACTOR.md) and
`RECIPE_AUDIT.md` for the final scoped verification record; the original
prerequisite inventory below describes the starting point of this audit.

## Mandatory foundations

1. Restore the actual pressure-aware Compressor. The original coolant path is
   1,000 mB normal perfluoromethyl at pressure0 to the same fluid at pressure1,
   then to 1,000 mB cold perfluoromethyl at pressure0. Each pass takes50 ticks at
   2,500 HE/t:250,000HE per cold batch. It is not a chemical-plant shortcut.
   Native transport retains pressure as a separate coordinate. Ordinary Forge
   tanks/cables cannot be interpreted as carrying pressure1 fluid.
   The [Standard Compressor slice](COMPRESSOR.md) now implements this prerequisite;
   see `RECIPE_AUDIT.md` for its scoped verification, not a fusion-completion claim.
2. Restore source BSCCO metallurgy and useful forms. The original crucible alloy
   is2 bismuth+2 strontium+2 calcium+3 copper **nugget equivalents** to1 ingot.
   Inputs already exist, but molten calcium/BSCCO and dense BSCCO wire are still
   missing. Preserve exact mass instead of rounding111mB nugget yields or
   inventing a positive finished-material EMC anchor.
3. Restore physical component manufacture and welding. The torus uses484 welded
   BSCCO components,160 blankets,280 motor/piping components and1 structural
   core. Generic unwelded metadata0 is not part of that final925-cell bill.
   Respect the original resistant-alloy, pipe, cast-plate and steel-shell mass;
   similarly named existing modern forms sometimes represent different masses.

The Compressor foundation must be implemented and validated separately before
activating a reactor that depends on its cooling loop. Neither a fluid registry
entry nor a reachable finished-reactor recipe proves this chain is functional.

## Actual torus facility

Authority: legacy `MachineFusionTorus`, `TileEntityFusionTorusStruct`,
`TileEntityFusionTorus`, `TileEntityCooledBase`, `ModuleMachineFusion` and
`FusionRecipes` under `src/main/java/com/hbm/`.

- Component-built15×15×5 layout with925 occupied cells. The structural core
  forms this same reactor; it is not a separate obsolete reactor.
- 10MHE buffer, three4,000mB fuel tanks, one4,000mB product tank and two4,000mB
  cold/warm perfluoromethyl tanks. Three inventory slots: battery, blueprint,
  item output.
- Starts293K; operates only at or below123K. Passive heating is2.5K/t. Cooling
  removes0.5K per mB, up to7.5K/t, requiring approximately5mB/t at steady state.
- Ten original reaction phases. Fuel and solenoid energy are consumed **per
  tick**; the nominal100-tick duration governs coproduct completion, not a
  single fluid charge. Full solenoid cost is25,000HE/t.
- The operating multiplier is the minimum power/fuel-buffer multiplier. Each
  reaches full speed at half capacity. Validate empty input explicitly rather
  than reproducing the source override's permissive empty-tank check.
- Actual ignition/plasma links are distinct from ordinary Forge Energy and the
  registered legacy plasma fluids. Do not represent an ignition pulse as a free
  FE fill, fluid registry alias or duplicated callback.
- Preserve recipe fingerprints, paid progress, collector bonus, temperature,
  buffers and generated HE across saves. A cached loaded-only manager must
  execute each transaction once per tick and deduplicate physical endpoints.
- Cooling, ignition, structure or tilt loss stops operation. The source does
  not implement an explosive torus meltdown; do not invent one.

## Ignition, output and extensions

| Component | Source contract |
|---|---|
| Klystron | Up to1M ignition units/t, paid with HE and up to2,500AIR/t.150kAIR tank; HE capacity `max(1M,target×100)`. The already working Intake produces1,000AIR/t, so full operation needs three Intakes or buffered supply. |
| Fusion Boiler | 32k water and32k superheated-steam tanks. Actual conversion is1:1, limited by `plasma/200`, not the generic first heating step's100× normal steam. Feed the existing turbine/condenser loop for actual FE. |
| Collector | Adds0.5 coproduct bonus per collector. It is not a plasma-power receiver or generator. |
| Coupler | Converts plasma output into ignition for another torus; higher-ignition phases depend on actual coupled operation. |
| MHDT | Generates1.35× received plasma, halved below5M plasma, while consuming50mB cold PFC/t and retaining50mB warm PFC. Replace source output-buffer overwriting with bounded persistent output/backpressure. |
| Breeder |10k neutron-credit threshold; lithium ingot/dust produces1,000mB tritium. Does not count as a plasma-splitting consumer. |
| Plasma Forge | Sixteen slots: battery, blueprint, booster, twelve inputs, output.16k expandable fluid input; real ignition, paid4× booster speed and75% plasma forwarding. |

For one through four plasma consumers, the torus intentionally uses per-consumer
factors1,.625,.5,.4375. Preserve this source gameplay bonus; do not accidentally
double-apply it through BE tick order or duplicated links.

MHDT now has its literal275-cell compound body, three rotated combined
electricity/coolant ports, two4k tanks, and a fixed persistent1BHE output buffer.
An accepted new epoch consumes50coldPFC and retains50warmPFC; output-full,
wrong-fluid and schema-quarantined states do not erase contents or spend coolant.
The modern safety adaptation rejects a whole pulse when there is no output room,
rather than overwriting previously paid power or banking a blocked pulse.
Guarded native/FE views share a stable backing-store identity, and the native
network withdraws actual power before crediting recipients. Stale views stay dead
across invalidation, same-instance unload/reload and controller replacement.

The Breeder restores its60-cell body, original39-slot menu including player
inventory, five physical fluid ports (four also carry items), and two16k tanks.
Its threshold is strictly `progress > 10000`, not `>=`; it commits at most once
per received epoch and resets overshoot. It observes full neutrons without
splitting thermal output. Seventeen solid definitions include an optional actual
lithium-block tag; three fluid rows are bound. The four ordinary tar/syngas/coal-oil
rows borrowed from the original Outgasser table now operate in the actual Breeder;
this does not mean the Outgasser machine is ported. Two unavailable C4 rows and
the two-identity meteorite-sword conversion remain explicitly unsupported.
Published irradiated mushroom/stew identities are not full downstream food parity.

D–D and D–O are HBM-only starting phases using existing deuterium, oxygen,
air and external energy. DFC construction uses the late-game Balefire and
Stellar Flux phases. Helium-3 and DHC progression remain separate.

The Plasma Forge now has its literal333-cell body, ten rotated combined ports,
sixteen machine slots and twelve positional source inputs. Its energy/tank
capacities expand safely with the selected recipe, and isotope credit accelerates
paid work4× without accelerating its per-epoch HE invoice. Independent iterative
dispatch forwards exactly75% (ceiling) of live plasma while preserving neutron
flux/color; identity/epoch guards reject repeated faces and cycles. No usable
relay pulse is serialized. Local pause/backpressure preserves paid progress and
does not suppress a valid downstream link; unsupported save versions quarantine
both processing and forwarding.

The Plasma Forge has 32 of the 35 source recipes bound, including all five Dark
Fusion Core blocks. Three rows remain explicitly unsupported. Weld batches
conserve the current two-ingot cast plates and four-ingot welded plates. Two
source operations use six cast plates and produce three welded plates. The restored
normal-mode Quantum Computer has its600t/150MHE/6000coldPFC soldering bill; the
solderer now provides the source20-tick buffer needed to execute it. Schrabidate
casts, HDE and the genuine twelve-input Gerald recipe use their actual source
identities. An operating ICF supplies Stellar Flux for DFC construction and the
full-strength Stellar Torus phase. A Klystron starts a Balefire Torus, which
can supply the Stellar Torus's ignition through a Coupler. Connect the Plasma
Forge as the Stellar Torus's sole plasma consumer to deliver the required 50
million thermal plasma. The five DFC recipes preserve their source work, FE and
whole-batch flux requirements, with Osmiridium and Starmetal plate counts
adjusted to preserve ingot mass. The normal Crystal Circuit material bill runs
in the Soldering Station while the orbital circuit factory is unavailable.
Gerald still requires an earned discovery-pool state.

## Dark Fusion Core verification

The five legacy component IDs now provide the core, emitter, dual fuel injector,
receiver and powered field stabilizer. The emitter and receiver need an open,
reciprocal beam line across the core. The original optical coolant, stabilizer
lens, fuel choices, four core inserts and catalyst colors are live. The requested
balance gives the assembled machine a single paid reaction per tick. A charged
emitter in an assembled, disarmed facility holds its charge for startup.

The survival audit resolves 48 DFC targets with machine prerequisites from the
loaded Forge recipes. The progression GameTests forge every component using
live full-strength Stellar Flux plasma and finite inputs. A separate world
fixture charges the DFC through a live Torus and MHD, then feeds it from its
own receiver for 1,200 consecutive full-power ticks. The dedicated restart
fixture checks all five legacy IDs, the retained startup state and fresh
generation after the next paid pulse. The Survival client fixture verifies
all five operating screens, the directional models, beam rendering and the
five JEI construction recipes.

The modern screens and WhatIsIt overlay provide local telemetry. Legacy
OpenComputers, Energy Control, Redstone-over-Radio and orbital radiation-scan
hooks depend on their host systems.

## ICF implementation boundary

The408-cell inertial-confinement vessel now has50scaffolds,117welded vessel
components,240bolted structural components and one structural core. The physical
components remain authoritative; placing the published `icf` shell alone does
not supply a free facility. Six rotated ports share twelve source inventory
slots and512k/512k/24k coolant, hot-coolant and stellar-flux buffers. The modern
rebalance adds an output-only bottom port that exports electricity from cooled
pellet reactions. Laser banks still supply the ignition energy.

Real sealed laser banks expose native HE/Forge Energy only through actual PORT
cells. Cells, emitters, capacitors and turbochargers determine source capacity:
`floor(2.5M*sqrt(capacitors)+5M*sqrt(min(turbos,capacitors)))` by default. The
bounded loaded-only49-block beam spends stored electricity before attempting
to hit the actual assembled vessel; bedrock stops the path. All bank pulses
aggregate before a single source reaction/cooling epoch. Neither usable beam
energy nor an incoming pulse survives serialization.

The passive eight-slot Pellet Press consumes an actual empty lead/zirconium
capsule and1000mB of each selected gas, or one genuine ingot-unit solid for that
fuel. Thirteen source fuel identities produce312 ordinary/muon pair examples;
identical pairs and malformed or future data are rejected. Optional muons
provide sixteen sequential credits and return their actual empty particle
container. The50B depletion budget, source reaction/ignition multipliers and
paid work remain distinct from inventory stack count. Installed fuel never
becomes an EMC-resettable container.

Source CFT processing is now real: soot plus500radiosolvent produces250fullerene
in the Mixer; VISIBLE SILEX separates1000fullerene into one fullerene ash;
four ash plus1000xylene crystallizes CFT. The restored105-cell electric Pyro
Oven pays400kHE over40ticks for four tar, soot and retained gas coproducts. An
intentional modern correction retains both declared gases instead of repeating
the original single-output setter's accidental hydrogen overwrite. Its source
construction itself requires CFT: passing an admin-supplied processing fixture
does not establish a survival bootstrap. The subsequent local smoke-capture
foundation supplies a real non-CFT soot source; no finished CFT EMC anchor or
fake free-soot recipe hides this loop.

The restored bounded source foundation is actual industrial-chimney/ashpit capture,
not another chemical recipe. `TileEntityFurnaceCombination`126 already describes
a heat-driven oven: active paid work emits12mB smoke per20ticks into a50mB buffer.
The modern oven now exposes that byproduct through native and Forge fluid IO.
Its persisted clock counts distinct successful paid processing epochs, not
world-clock phase: repeated callbacks, paused ticks and compatibility recipes
cannot farm smoke. Original industrial chimney
geometry is3×3×23 above a3×3×1 ashpit; accepted smoke deposits finite credits,
yielding one soot per8000mB **and** one fly ash per2000mB (both coproducts must
survive output backpressure/restart). No global pollution, black lung, lead
poisoning or pollution mob buffs are needed. Source anvil bills are stone8,
steel plates2 and iron4 for the ashpit, and steel plates16, concrete64, steel
grates4 and coal filters4 for the chimney (`AnvilRecipes`276–281/501–508).
Filters already have their genuine assembler recipe. Grates are absent modern
forms; source crafting makes eight grates from three steel ingots, so a clearly
documented assembler adaptation can preserve mass with two chimneys per
32plates+3steel+128concrete+8filters instead of inventing a cheap substitute.
These construction bills now run in the real Assembler, with a documented
100-tick/100HE-per-tick modern envelope. The source two-chimney material bill
is unchanged. Missing drawers vent without resources; present full, invalid or
unloaded drawers backpressure. Both products and residues are retained.

The genuine pneumatic piston now crafts four parts from two iron ingots, two
copper ingots and one iron plate. Boltgun construction pays the source three
Durasteel ingots, one piston, one rubber and four modern one-ingot steel shells
(the source shell represented four ingots). Manual ICF welding/bolting now have
exact two-operation material/fuel/tool audit bills, not free NBT-credit coupons.
The laser witness uses two actual5MHE capacitor-only banks and a fresh H1/D
pellet; DNT turbochargers are not needed to start that reaction.

The next restored foundation is the actual36-cell Solidifier: six physical
ports, five inventory slots,24k fluid,100kHE and bounded Speed/Power upgrades.
Eleven bound static rows use100ticks at250HE baseline. Dynamic fuel-value rules,
mercury ingots, oil-sand blocks and absent tar variants remain explicitly
unsupported; notably the obsolete static250mB Balefire row was overwritten by
the original dynamic rule and is not a cheap fallback.

Real WATZ1000mB produces one genuine MUD ingot (existing explicit1rad tier),
which melts through the specific `forge:ingots/watz_mud` recipe tag. Original
CMB alloying pays6MAGTUNG+3MUD nugget-equivalents for one ingot, at frequency3.
Actual paid machine/crucible/basin tests turn two MAGTUNG and one earned MUD
into3000mB CMB, cast2000mB and retain1000mB. CMB and the published Combine Steel
ingot are the same material; aliases fix its remelting, not Durasteel substitution.

The updated clean-runtime audit now makes soot, CFT, raw/welded/bolted vessel
parts, stellar flux and Heavy Duty Element reachable with machine prerequisites.
Gerald still requires unported discovery acquisition. A fresh-world survival
assembly/fuel run remains a separate gate. The original Combination Oven's
18-cell geometry is still unported: smoke retains its single-block facade.

All new save schemas are versioned, retained outputs block work atomically,
and recovery controls expose stored inputs without refunding consumed energy.
Fine lead wire no longer points to the published carbon-wire item; carbon
retains its registry ID and carbon identity. Old recipes depending on that
malformed substitution must use actual lead wire. Crystallizer identifiers
may retarget only empty tanks; selecting another fluid cannot delete contents.
These are scoped behavior changes, not complete original ICF/industrial or
all-survival acceptance. Dedicated-server, real-client, exact release-JAR and
full survival evidence must be reported separately.

## Solidifier completion source audit (implemented follow-up)

The follow-up now binds all twenty effective static rows and27 dynamic rules
below. This supersedes the earlier eleven-row implementation boundary; it does
not make the entire industrial port complete. Original Firebox, graded-bedrock
Pyro catalog, remaining Mixer routes and Oil Sand natural world generation are
separate work. Oil Sand is currently produced by the actual SLOP Solidifier route.

The current eleven static rows are not the entire source catalog. A follow-up
name/metadata audit found that legacy `ingot_mercury` deliberately registered as
`nugget_mercury` (full125mB drop), while legacy `nugget_mercury` registered as
`nugget_mercury_tiny`. Both modern identities already exist; do not add a second
mercury ingot. `StorageDrumDecay` already preserves that distinction. The current
disabled-row diagnostic incorrectly calls the full form absent; that diagnostic
and the remaining binding should be corrected together in the next slice.

Nine remaining static rows complete twenty effective source rows: Mercury125
to the existing full drop; SLOP250 to a real falling oil-sand block; OIL200,
HEAVYOIL150, HEAVYOIL_VACUUM150 and BITUMEN100 to CRUDE tar; CRACKOIL200 to
**CRACK** tar (not CRUDE); WOODOIL1000 to WOOD tar; LUBRICANT100 to PARAFFIN tar.
Original tar metadata is CRUDE0/CRACK1/COAL2/WOOD3/WAX4/PARAFFIN5; `ANY_TAR`
includes only the first four. Existing source textures are `oil_tar.<variant>.png`
and `ore_oil_sand_alt.png`. Restore functional `chem.tarsand` and real Pyro tar
inputs with these forms rather than adding decorative-only registry entries.

The remaining27 dynamic fuel rules derive fluid quantity from actual
`FT_Flammable` energy per bucket: floor(targetTU×1250/fluidTUperBucket), then
source downward1000/100/10 rounding above10000/1000/100mB and minimum1mB.
Targets are1.44M TU normally and24M for Balefire. Reject invalid/over24k recipes
and snapshot the actual quantity in the paid-work fingerprint. Modern trait
data already exists in `ModFluidCalculatedFuel`. Source normal/Balefire fuel
burn times are3200/32000; Balefire's assigned1000radiation must remain explicit
HBM-owned data, never a Forge-tag hazard. The final dynamic Balefire rule
overwrites its obsolete static250mB row. Test trait tuning, Mercury packing,
oil/tar coproduct EMC and fuel/heat/power conservation without new price anchors.

### Acquisition boundary source audit (superseded by the implementation below)

The strict audit now monitors three additional blocked outputs. Source audit
locates their missing upstream routes rather than inventing raw-fluid seeds:

- WOODOIL: original `CombinationRecipes`58–60 uses log1→charcoal1+250mB,
  sapling1→WOODash1+50mB, wood briquette1→charcoal1+500mB. Each Combination
  Oven cycle pays20000heat; this is not a guessed fixed tick/FE recipe. The
  modern oven already supports this source thermal/solid/fluid-output shape.
- BALEFIRE: original `ChemicalPlantRecipes`388–392 pays actual Balefire shard1
  and6000kerosene for powder1 plus8000Balefire,100ticks×10000HE. Both inputs
  already have audited paths; the source row is explicitly unported in the
  current generator. Preserve both coproducts and the genuine shard identity.
- CRACKOIL: original Catalytic Cracker pays100crude+200steam for80crackoil+
  20petroleum+2spentsteam, at most two atomic operations every five world ticks,
  without electrical input. Its five capacities are4000/8000/4000/4000/800.
  Modern `cracking_tower` is still a counter-only stub; the alternate Coker
  route is likewise unported. This needs an actual machine slice, not just JSON.

Restore the two existing-machine routes first, then the genuine steam-driven
Cracker and mass-normalized source construction bill. These notes are a source
audit, not implemented or tested acquisition paths in this release.

### Implemented acquisition follow-up

The following continuation restores those two source oven/chemical routes and
the actual Catalytic Cracker, retaining the audit above as its source contract.
The published `hbm_m:cracking_tower` now has the original368cells/367parts,
eight actual outward fluid ports, five finite tanks and all12source rows.
Two whole transactions are allowed per distinct five-world-tick epoch; both
oil fractions and spent steam backpressure together. It takes no electricity.
Cached owned-part topology does not force production chunks or scan the body
for every port callback. Versioned saves retain the epoch fence; retained fluids
cannot be erased by selection, and Forge cannot strip native pressure.

The original seven-steel/eight-scaffold pattern conflicted with an existing
decorative producer. The existing `crafting/deco_steel_scaffold` recipe ID now
produces the canonical scaffold, with explicit lossless conversions to/from the
still-published decorative block. The `crackingtower` Assembler ID is preserved;
24modern one-ingot shells preserve six original four-ingot shells' source mass.
No world block IDs are renamed or old buildings automatically overwritten.

Logs/saplings now pay20000thermalwork for their real charcoal/ash and WOODOIL.
Balefire chemistry pays one genuine shard and6000kerosene,100ticks×10000HE,
for one returned powder and8000Balefire. The Chemical Plant's existing selected-
recipe capacity policy remains unchanged; its streamed invoice is tested with
no more than10000HE stored, not falsely called a fixed100k maximum buffer.
Wood briquettes, the Coker, Catalytic Reformer and natural Oil Sand deposits
remain separate work. Actual dedicated, optional-EMC, restart and client gates
are recorded individually in `RECIPE_AUDIT.md`.

### Reformer and Coker source contracts (audit before implementation)

At this audit checkpoint the next coherent slice was the Catalytic Reformer,
then the Coker. Both were placeholders; implementation follow-ups below
supersede those historical statuses.

Reformer source `TileEntityMachineCatalyticReformer`35–46/96–144 defines a
1MHE buffer,64000feed and three24000output tanks,11slots including reusable
catalyst slot10. Each server epoch pays100mB+20000HE for all three atomic
coproducts, with no heat/steam. `ReformingRecipes`25–69 has nine fixed rows.
Original176×238GUI, mesh and skin already exist. Restore the actual converter
recipe (`CraftingManager`719): six PC/PVC hard plastic, two cobalt dust and
one Bi/As—not bronze. The source construction mass corresponds to18modern
steel casts, eight copper plates, eight niobium, four TC/CDA ingots, twelve
shells,24pipes, motor1 and Bismoid circuit1,200Assembler ticks at100HE/t.
The existing slower naphtha Chemical Plant bridge stays explicit compatibility,
not a replacement for the genuine machine.

Coker source `TileEntityMachineCoker`43–55/79–109/200–224 uses no FE or steam:
20kthermalwork per batch,100kheat, floor(heat/100)work/tick and25%diffusion
from a thermal BE below. It has16kfeed/8kcoproduct, identifier/output slots,
eight fluid ports and a tall compound body with corner legs extending below
the core; use a>=25-high QA template. The source33-row catalog consists of
24trait-valued petroleum-coke rows, one dynamic WOODOIL/charcoal row and eight
static rows. Dynamic coke input is floor(820000000/max(flammableTU,
combustibleTU)) with original decimal rounding and max(10,input/10)fluid output;
WOODOIL uses340000000. Restore genuine Petroleum Coke with its source3200tick
Forge fuel/Rotary behavior, not a coal alias or a finished-item EMC anchor.
Modern source-mass construction is twelve welded steel, sixteen shells, eight
copper plates, four rubber and four niobium,200ticks at100HE/t. Preserve the
existing producer ID. Keep global pollution disabled; any local byproduct needs
an explicit finite contract. Remaining cholesterol/fish-oil/sunflower-oil
acquisition is separate from merely binding the machine catalog.

### Catalytic Reformer implementation follow-up

The published `hbm_m:catalytic_reformer` block and separately registered item
are preserved. Its actual source compound occupies85cells/84parts, within the
rotated5×3 base and seven-block height. Six real outward base proxies carry
fluids and power; core underside inventory automation is a documented modern
adaptation to sided capabilities. Ordinary casing is not an endpoint, and the
core does not expose sided energy/fluid bypasses. Loaded owned-part checks and
bounded cached topology do not force production chunks.

All nine source reactions pay100feed+20000HE per distinct world epoch, require
but do not consume the exact converter, and retain all three products atomically.
The64000feed/three24000outputs,1MHE bank and eleven-slot layout remain source
quantities. Original barrel input/remainder and paired output containers work;
positive native pressure cannot be laundered through Forge or container IO.
Selection cannot erase retained fluids; recovery pauses reactions and exposes
retained inputs for actual-pressure extraction. Saved epochs prevent duplicate
callbacks/reload replay; unknown schema is quarantined and old six-slot stub
inventory/legitimate paid HE migrate without being turned into free progress.

The genuine converter and mass-normalized Assembler construction recipes are
implemented with the source alternatives above. The unchanged176×238source GUI,
mesh and skin are reused. The authored energy frame is52px: the old54px fill
calculation is clamped to the actual frame, not copied as an overflow. Two source
special-purpose slots have silhouettes rather than ordinary bevels. Normal source
rendering is static and silent. Optional polaroid11 joke graphics and original
runtime recipe-file tuning are not claimed ported. The added selector/recovery
and owned-part HUD are explicit usability adaptations, not legacy GUI features.

JEI exposes nine simultaneous three-output recipes with a reusable catalyst.
Checks include actual rendered draw-pose canvas bounds, full window, original
slot artwork and canonical EN/RU font extents. ProjectE shares each100feed bill
across the total three-output quantity, never consumes/reprices the catalyst,
and excludes the state-bearing machine item. Exact runtime acceptance is tracked
in `RECIPE_AUDIT.md`, separately from full fresh-world survival and Coker work.

#### Exact remaining Reformer feed boundaries

The current strict graph leaves NAPHTHA_COKER and CHOLESTEROL unresolved.
They have independent missing producers, not one shared fish-oil/Coker chain:

- Original `MixerRecipes.java:51` pays egg1+500RADIOSOLVENT for1000EGGfluid,
  50ticks at the source Mixer's50HE/t (2500HE). This row is currently omitted
  from the otherwise working modern Mixer. Original `FractionRecipes.java:39`
  and the existing modern `FractionRecipes.java:29` split each100EGG into
  50CHOLESTEROL+50RADIOSOLVENT. Ten actual cycles yield500cholesterol and return
  the500solvent. Radiosolvent itself already has a genuine reachable Chemical
  Plant recipe. The smallest follow-up is that original Mixer row and a paid
  Mixer→Fraction→Reformer witness, not a new machine or guessed ingredient.
- NAPHTHA_COKER genuinely awaits the Coker: source `CokerRecipes.java:35,39–44`
  has seven appropriate feeds, including already reachable naphtha, reclaimed
  oil, cracked naphtha and diesel. Source mass/heat-derived coke output and the
  full thermal facility remain required; existing naphtha-coker fractionation
  is a consumer, not a producer.

Original Mixer rows52–53 separately turn raw fish/sunflower into their respective
oils. Neither is required for the egg/cholesterol or naphtha-coker routes. These
notes are a verified source audit for subsequent work, not implemented recipes
or new resource seeds in this release.

### Coker and biological feedstock implementation follow-up

The next continuation implements the actual307-cell Coker and all33source
behaviors, preserving `hbm_m:coker`. Independent source/mesh audits correct the
earlier shorthand: its four outer feet are at coreY0, not below the core; four
inventory/fluid proxy cells each expose two faces. Eight connections do not mean
eight distinct proxy blocks. A real Heat Exchanger fits below the unobstructed core.

The original100kTU bank,20kTU work, floor(heat/100)rate,25%diffusion, passive
loss and paid final-tick carry remain thermal state, not FE. The source33-row
catalog binds24petroleum-coke fuels, one wood/charcoal rule and eight material
rows. Quantities follow actual allowlisted HBM fuel traits and original decimal
rounding; invalid rows report a reason rather than create zero-cost output.
Both coproduct destinations backpressure. Cached loaded-owner ports, epoch/
fingerprint persistence, safe recovery and exclusive portable state are tested.

Petroleum Coke regains its source sprite,3200Forge furnace ticks and2000Rotary
profile without being aliased to coal or the coal-coke reductant. Existing
Assembler producer ID and source64steel-ingot construction mass are preserved.
The three genuine biological Mixer rows above are also restored. Their paid
Mixer→Fraction→Reformer witness returns all solvent and retains every product.
EMC reserves returned solvent, fixed vanilla solids, refinery sulfur and the
existing permissive limestone anchor instead of duplicating their value.

Original176×204GUI/38slots and orientation-independent static mesh/skin are
restored. Source-style smoke has its actual200–249tick lifetime and bounded
active-only rendering. Selector/recovery and the screen-isolated gameplay HUD
are explicit modern additions. No source audio loop or global pollution is invented.
Exact dedicated/restart/client acceptance is recorded in `RECIPE_AUDIT.md`;
operating instructions and the remaining ten upstream graph gaps are in `COKER.md`.

The ledger now discovers all33typed Coker helper registrations and40explicit
Mixer fluid rows. Restored entries are partial, not falsely marked full-source
parity while original recipe-file tuning and other Mixer rows remain absent.

#### Historical Coker084b3c21 follow-up audit: ten feed gaps

The Coker084b3c21 release did not silently fill these gaps with Chemical Plant
substitutes. The following source findings guided the subsequent pressure-oil
restoration now tracked in `RECIPE_AUDIT.md` and the updated `COKER.md` guide.
Descriptions of missing/no-op facilities below refer to that earlier baseline:

- Vacuum Distillation (`VacuumRefineryRecipes.java:20–41`,
  `TileEntityMachineVacuumDistill.java:35–76,158–175`) uses P2oil,100mB and
  10000HE per server tick to yield40heavy vacuum oil,25reformate,20light vacuum
  oil and15sourgas (reformgas for oilDS). Existing fractionation then supplies
  heating vacuum oil. The modern BE remains network-only. Its normal source
  construction preserves24modern casts/36pipes plus16Cuplate,4resistant alloy,
  steel sphere1,Desh motor3,Bismoid chip4,200t×100HE.
- Hydrotreater (`HydrotreatingRecipes.java:26–60`,
  `TileEntityMachineHydrotreater.java:34–45,58–65,98–122`) has six actual rows.
  Ordinary oil100+P1hydrogen5 produces oilDS90+sourgas15 for20000HE once per
  two world ticks. Existing Compressor/Reformer can supply genuine pressure1
  hydrogen; pressure must not become a Forge-fluid alias. The modern BE is still
  a no-op. Source-mass construction normalizes to12welded steel,6castCu,8shell,
  24pipe,8Nb,4resistant alloy,Desh motor2,Bismoid circuit1. The existing Refinery
  recognizes oilDS but still needs its omitted original paraffin coproduct restored.
- Original Mixer rows89–90 already give real alternatives for both diesel blends:
  diesel/cracked diesel900+reformate100→1000,50t×50HE. Row98 supplies wood ash1+
  water100→lye100,100t×50HE. Those rows are omitted; existing bauxite-solution
  processing and fractionation can then provide red mud without another facility.
- Coal creosote belongs to the thermal Combination Oven: original
  `CombinationRecipes.java:41–47` produces distinct coal/lignite coke plus
  creosote100/50. It is not a reason to alias Petroleum Coke to coal coke.
- There is also a concrete inverted vitriol producer: the thirty current typed
  Combination roasting JSONs use `fluid` (an input) for50vitriol. Original
  `CombinationRecipes.java:71–75` and `PyroOvenRecipes.java:72–76` OUTPUT that
  fluid beside the matching roasted grade. Preserve their published IDs and
  actual20000thermalwork when repairing the output semantics; do not merely
  seed vitriol or call an input cycle a source.

These were source/worktree findings for the next coherent slice, not evidence
of complete upstream survival in the older Coker release. The later continuation
restores both facilities, the omitted Mixer rows, Refinery coproducts and typed
vitriol roasting; coal/lignite coke production and complete survival remain separate.

Additional source interaction constraints for that next slice:

- Both original screens are176x238 and fit the427x240 logical viewport.
  `ContainerMachineVacuumDistill` has12machine+36player slots; its input
  canister slots1/2 are deliberately deprecated because the feed requires
  pressure. Outputs occupy paired slots3/4,5/6,7/8,9/10; identifier11.
- Hydrotreater has11machine+36player slots. Ordinary oil containers1/2 work;
  pressurized hydrogen containers3/4 are deliberately disabled. Products use
  5/6 and7/8, identifier9 and reusable converter10. Do not silently import
  pressure0 Forge hydrogen through the removed source canister slots.
- Both source bodies expose four base corner proxies/eight outward
  connections. Derive complete source offset geometry rather than assigning
  every shell cell the core capability. Their original power/fluid connection
  tests reject DOWN and UNKNOWN.
- Vacuum's `TileEntityMachineVacuumDistill.java:90–119` retains an active
  boiler sound with20tick grace, volume0.25 and15block distance. Hydrotreater
  has no corresponding loop. Coker's lack of audio is not a shared oil-machine
  template. Source GUI electricity uses a54pixel multiplier against52pixel
  artwork; the modern draw must stay inside the actual frame, not reproduce
  that historical overflow.

#### Next coal/coke slice correction

Primary source rechecked2026-10-24:
`RotaryFurnaceRecipes.java:39,42,43`, `BlastFurnaceRecipes.java:49,51` and
`PressRecipes.java:66` consume `ANY_COKE`, not only coal coke. Petroleum Coke
must remain its own item and outside the **identity** `forge:coal_coke` tag,
but recipes must accept the real shared `forge:gems/coke` group where the source
uses ANY_COKE, plus legitimate external coal-coke compatibility. The previous
modern Coker regression rejecting petroleum coke for steel is a known overly
narrow recipe contract, not evidence of original reductant parity. Restore
separate source coal/lignite coke forms and their20kthermalwork creosote invoices
alongside that recipe/test correction; do not hide it with a PET-to-coal alias.

The bounded next implementation is two ordinary items (`coke_coal`,
`coke_lignite`, preserving `coke_petroleum`) and four existing Combination
transactions. Primary`CombinationRecipes.java:41–47` gives one coal/coal-dust
→one Coal Coke+100creosote, one lignite/lignite-dust→one Lignite Coke+50creosote.
All pay20kthermalwork; noFE, fixed200tick free route, charcoal input or new
machine. Current inputs are vanilla coal and owned`coal_powder`, `lignite`,
`lignite_powder`; `minecraft:coals` is too broad because it includes charcoal.
Original`ItemEnums.java:11–15`keeps COAL/LIGNITE/PETROLEUM distinct.

`FuelHandler.java:19,38`gives all three coke forms3200Forge furnace ticks;
Rotary's source1.25/2factor makes2000ticks atheat1. Current Rotary modifier
must recognize all actual forms. Original lignite fuel1200 versus current1000
is another source mismatch to repair, not a reason to retag it as ordinary coal.
Original coal/lignite sprites are`textures/items/coke.coal.png` and
`coke.lignite.png`, hashes`11180064b80ba61ee1bcd77987514b0dac2dd2c5e9ebcdc63b61328e0d7bcf02`
and`6402be7e600e49fe12cd00deb87f39fa62154e34bd45ca4e3836b9facfddaa5c`.

Current correction points: `RotaryFurnaceRecipes.java:52,55–56`,
`MachineRotaryFurnaceBlockEntity.java:173`, misleading tag comment near
`ModItemTagProvider.java:529–531`, and `CokerUpstreamGameTests.java:109–110`.
Keep the valid PET-is-not-COALCOKE identity assertion, reverse only the incorrect
PET-cannot-reduce-steel assertion. Restore omitted Blast Furnace/flat-press
ANY_COKE recipes. Existing Pyro Coke+steam/heavyoil rows already consume the
shared Coke group as recipe material (not furnace fuel). Complete coke+creosote
invoices must share EMC without finished-coke anchors or transferred hazards.
Coal/lignite briquettes are another real but unnecessary follow-up; source
flat-press briquettes give150/100creosote and must not be silently invented
inside these four ordinary coal/dust reactions.

## Visual and interaction fidelity

Most existing modern OBJs preserve the original geometry; their extra MTL lines
do not mean the default static composite models reproduce reactor behavior.
The torus needs a static body, rotating magnet, four connection-dependent bolt
groups and recipe-colored animated additive plasma. Klystron rotates its actual
rotor; MHDT animates its coils. Boiler/coupler/collector retain original static
meshes and occasional/absent sound behavior, not invented loops.

Body/plasma textures match the source, but some copied fusion GUI images were
repainted. Use the original GUI assets for actual source fidelity. The original
torus screen230×244 exceeds the minimum427×240 logical viewport: preserve its
controls and compress the unused inventory gap by6px to230×238. Klystron's
194×200 screen already fits. Use lossless split-word telemetry and authenticated
nearby controls; preserve the torus's32-block interaction allowance for its
large physical body.

Required acceptance includes real physical assembly and all attachment
orientations, actual coolant/air/fuel costs, safe shutdown, turbine/FE export,
coupled ignition, independently validated bonus/breeding, restart/no-replay,
native pressure safety, original dynamic rendering and actual GUI/JEI window
bounds at854×480. Client development, exact-JAR server, arbitrary modpack and
native Windows acceptance remain distinct.
