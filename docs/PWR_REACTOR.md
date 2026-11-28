# PWR reactor facility

This Forge 1.20.1 port restores a player-built PWR vessel, not a single-block
generator. Fuel, control columns, reflectors, neutron sources, coolant channels,
heat exchangers and heat sinks determine its behavior. Existing `pwr_*` IDs are
unchanged. Legacy computer peripherals, radio control, connected-texture casing
and the PWR printer remain unported; this is partial legacy parity.

## A controlled starter vessel

Build a closed 5 x 5 x 5 shell of PWR Pressure Vessel blocks. Put the controller
in the center of one face, facing out. Fill its 3 x 3 x 3 interior with coolant
channels, then replace these interior positions:

- Two opposing fuel columns, with one control column exactly between them.
- One neutron source below that control column.
- One reactor heat exchanger above that control column.
- Replace one exterior casing block with a PWR Access Port.

For a north-facing controller at `(0,0,0)`, the shell spans `x=-2..2`, `y=-2..2`,
`z=0..4`. Fuel is at `(-1,0,2)` and `(1,0,2)`, control at `(0,0,2)`, source at
`(0,-1,2)`, heat exchange at `(0,1,2)`, and the example port at `(0,0,4)`.
This is a reference layout, not a fixed-size formation requirement. Assembly
flood-fills a sealed interior, accepts different shapes up to 4,096 members,
requires fuel columns and a neutron source, rejects holes and conflicting
ownership, and never loads absent chunks to assemble a vessel.

Use the controller to assemble/open its screen. Insert fresh fuel assemblies
and supply ordinary HBM reactor coolant. HEU-235 can operate this small example;
MEU's logarithmic response needs more favorable geometry/scale to deliver
useful heat. All fifteen legacy fuel response curves and their original yields
are implemented, including the regularized square-root response rather than
an approximate replacement.

Rod settings are **insertion**: 0% withdrawn, 100% inserted. Set the desired
percentage and press Set. Normal travel is one percentage point per tick.
SCRAM inserts fully and latches; redstone also latches emergency insertion.
Reset clears the latch only after the redstone signal is gone.

Crucially, rods attenuate only the fuel connections that cross them. Reflectors
or neighboring fuel without intervening control columns remain uncontrolled.
A bad layout can continue fission after SCRAM. Do not treat the button as a
magical global reaction switch.

## Making electrical power

The controller itself produces no FE. The facility's energy path is:

```
PWR cold coolant -> hot coolant -> Heat Exchanger -> returned cold coolant
                                      |
                                  thermal heat
                                      v
                         Industrial Boiler + Minecraft water
                                      |
                                    steam
                                      v
                              Small Steam Turbine -> FE cable
```

The primary reactor tanks hold 128,000 mB each. Their conversion follows the
selected fluid's actual `FT_Heatable.PWR` step and moderation trait; ordinary
coolant transfers 300 TU per mB. Heat sinks increase core heat capacity up to
the original eighty-sink limit. Core-to-hull transfer depends on the reactor's
heat-exchanger columns, and hull-to-coolant conversion on its coolant channels.

The external Heat Exchanger is the restored 3 x 3 x 1 heater, not the reactor's
internal heat-exchanger column. Put the Industrial Boiler's controller directly
above its center. The heater has 24,000 mB hot/cold tanks and transfers actual
thermal heat upward. Supply vanilla water to the boiler and route its steam to
the small turbine. Drain the turbine's spent steam. Forge fluid handlers and
native HBM pipes expose the same conserved process quantities; the turbine
uses normal Forge Energy for external cables.

Normal PWR ports fill the configured cold coolant and drain hot coolant only.
Automatic PULL must not drain the startup coolant. For an intentional fluid
change, fully insert and cool the reactor below 1,000 TU in both core and hull,
enable Drain, recover its cold/hot contents, then set the fluid identifier.
Withdrawing rods or restarting fuel loading leaves maintenance mode.

Heat Exchanger settings accept 1–24,000 cooling operations per step and a
1–1,200 tick interval. Full integer settings use an authenticated packet, not
Minecraft's byte-limited menu-button packet. The original 0.1% heat-buffer
decay remains. Fluid changes never silently replace incompatible retained fluid.

The Industrial Boiler now has a live forty-slot menu, including its four fluid
container slots. Tank, heat and long-energy telemetry uses the actual 16-bit
container transport. External thermal heat takes priority over electrical
heating. Electrical heating is priced from live boiler/turbine conversion data
at at most 80% recoverable efficiency. The restored whole-operation steam
ratios make default electrical heating cost 2 FE/TU; a finite 10,000 FE produces
2,500 mB normal steam, yielding 5,000 FE in the mini/industrial turbine or
4,250 FE at the regular turbine's 85% efficiency. It does not create water.
Nuclear heat is not reduced by that electrical-input correction. The worst valid conversion is
shared across boilers once per server tick to prevent cheap preheat/retype abuse.

## Fuel and construction progression

All fifteen assemblies have distinct fresh, hot and cooled-spent items with
the original artwork and names. Fresh assembly recipes use the legacy two fuel
billets plus polymer plate; the two bismuth fast-breeder variants retain their
fissile/fertile material mix. The Assembler builds all ten player-facing vessel
components plus the external exchanger. Ordinary metal/concrete recipe inputs
accept Forge tags without transferring HBM hazards to third-party materials.
The Industrial Boiler also has its original assembler material bill: eight
cast-steel plates, eight copper ingots and four polymer ingots, taking 200 ticks
at 500 HE/t. It is no longer a recipe-less link in the power loop.

Explicit modern construction fallbacks replace unavailable lead-cast/welded
forms with equivalent/conservative plate quantities, BigMT heat-sink inputs
with advanced alloy, and the missing radium-beryllium billet with radium and
beryllium feedstock. The exchanger's legacy material bill is assembled rather
than requiring the unported tier-three anvil. These fallbacks are not claims
that their original production machines have been ported.

Coolant production uses 1,800 mB water plus saltpeter powder to make 2,000 mB
coolant. Grinding a niter crystal supplies saltpeter. Hot spent assemblies cool
in the Chemical Plant/Factory for 1,200 ticks at 20 HE/t with 1,000 mB water,
then either enter PUREX recovery (below) or shred into tiny long-lived waste.
Cooling is an explicit modern processing bridge while the original spent-fuel
pool remains unported; PUREX is now a separate working facility.

The original MEN and MOX mixing recipes are restored: two U-238 billets plus
one neptunium billet make three MEN billets; two MEU billets plus one Pu-239
billet make three MOX billets. The six-nugget mixing variants conserve the same
material proportions. MEA mixing is restored too (Am-241:Am-242 = 1:2). Pu-241
now has the actual typed RBMK/SILEX source described below, opening HEP-241.
The original default centrifuge bismuth coproduct also opens BFB-Pu241. The
HEP-241 RBMK recovery cycle supplies typed Pu-241 short-lived waste; visible
SILEX separation of fresh waste produces Am-241 and Am-242. Their original
blends supply MEA, HEA-242 and BFB-Am-Mix without a generic-waste conversion.

MEU uses the restored chemical source: two uranium billets, two sulfur and
500 mB peroxide make yellowcake. Yellowcake, four fluorite and 1,000 mB vanilla
water make 1,200 mB UF6 plus two sulfur. The gas centrifuge must complete both
enrichment stages before its uncascaded MEUF6 fallback produces MEU nuggets;
that full batch also returns U-238 and fluorite. Output insertion is atomic.
Normal Forge tank access accepts input only. The explicit Recover gas button
pauses processing and allows the raw tank to drain, only after internal stages
and paid progress are empty; its state survives restart.

Fresh deterministic assemblies are ProjectE-PERMISSIVE opt-ins. BALANCED still
excludes nuclear fuels, and hot/spent assemblies remain non-transmutable state
products. No synthetic fresh-to-spent depletion recipe or blanket isotope price
is added. PERMISSIVE derives MEU from the actual chemical source and both gas
stages, reserving every coproduct's value. Intermediate UF6 is not independently
priced using lossy per-mB rounding. Mined HBM fluorite has a 64-EMC source value
under either active policy, restoring ordinary polymer processing without a
fixed finished-fuel or machine price. Installed fuel is stored in the controller
and does not emit player inventory radiation. Removed fuel has explicit owned radiation tiers; hot spent
assemblies also have the independently configurable hot hazard.

## PUREX recovery

The PUREX Reprocessing Plant is an original 5 x 5 x 5 machine with sixteen
automation ports around the base ring. Place it in a clear area, supply power
through Forge Energy or HBM cables, and open its recipe selector. It has three
positional solid feeds, three 24,000 mB input tanks, six solid coproduct slots
and one 24,000 mB fluid output tank. All coproducts must fit together; blocked
outputs pause paid progress without consuming more power or voiding material.

Each cooled PWR assembly takes 100 ticks at 2,500 HE/t, 500 mB kerosene and
250 mB nitric acid. All fifteen original recovery bills are implemented. For
example, one spent HEU-235 assembly yields three neptunium nuggets, three Pu-238
nuggets, one technetium nugget and five tiny nuclear waste. The original MEP
recipe totals eleven nugget-sized units; no extra product is invented to make
it twelve. BFB recovery retains its larger eighteen-unit material bill.

Six typed Zirnox wastes have their original recovery recipes. Depleted rods
unpack into two waste units; U-233/U-235 rods have direct double-size batches
because their loose-waste item IDs are absent. The already-published modern
natural-uranium/MEU rod conflation is not treated as extra isotope information.
No generic nuclear waste is reinterpreted as a particular spent isotope.

All seven Research Reactor plates now deplete to their own hot waste items.
The existing cooled IDs remain unchanged, and old generic waste stays generic.
Cool a hot plate for 1,200 ticks at 20 HE/t using 1,000 mB vanilla water in the
Chemical Plant/Factory; it returns a cooled plate plus 1,000 mB steam. Only the
cooled plate enters PUREX, for 100 ticks at 1,500 HE/t with the same 500/250 mB
solvents. Hot plates retain the original heat-overlay artwork and explicit
owned heat/radiation hazards; installed machine contents do not become passive
player-inventory exposure.

Clear the selected PUREX recipe to pause and recover raw fluid with a tank or
pipe. Choosing a recipe resumes operation, but incompatible retained input or
output fluid prevents retargeting. A same-ID datapack edit invalidates paid
work through a complete fingerprint of counts, costs, fluids and all six
coproducts. Ordinary restart preserves matching paid work and recovery state.

Original speed, power-efficiency and overdrive multipliers are retained, each
capped at level three. The original assembler construction takes 300 ticks at
100 HE/t: four steel shells, one Desh motor, four basic circuits, 24 rubber
ingots and twelve lead plates. The last two substitute missing rubber-pipe
and cast-lead-plate forms at their full legacy material cost (three ingots each),
not at one item per missing form.

PUREX recipes appear in their own synchronized JEI category. Construction and
fresh blends remain recipe-derived under ProjectE PERMISSIVE. Hot/cooled spent
assemblies, research plates and typed Zirnox feeds are explicitly non-EMC state
products. PUREX does not add fixed isotope anchors or bypass nuclear fuel policy.
WATZ, molten-salt and vitrification recipe groups and legacy computer/radio
control remain unported; this is not complete PUREX legacy parity.

## Supplying PUREX solvents through oil processing

Kerosene now has a real production route. The Fraction Tower restores all
nineteen original passive fractionations, not an invented chemical shortcut.
Each 3 x 3 x 3 segment holds three 4,000 mB tanks and converts 100 mB every ten
working ticks. It has no power or heat requirement and does not advertise an
energy capability. Light oil separates into 40 mB diesel and 60 mB kerosene;
both fractions must fit before the feed is consumed.

Stack controllers exactly three blocks apart vertically. Feed moves upward and
fractions move down, retaining their types and quantities. Four cardinal base
ports expose native/Forge fluid access. Configure the bottom segment using its
fluid selector. Recover fluids pauses the loaded stack for extraction, then
Resume restarts fractionation. Incompatible filled segments cannot be relabeled
or silently emptied; absent chunks are not loaded to examine another segment.
The ten-tick working phase and recovery state persist across restart.

The existing refinery now accepts the published `crude_oil` ID as well as its
existing cold `oil_base` compatibility feed. It retains its original modern
cost of 5 HE per 100 mB operation: 6,000 mB crude plus 300 HE produces 3,000 mB
heavy oil, 1,500 mB naphtha, 900 mB light oil, 600 mB petroleum and six sulfur.
The tower turns that light oil into 360 mB diesel and 540 mB kerosene, enough
for a PUREX batch with 40 mB left over. The existing Chemical Plant crude
fractionation route is also usable. This does not claim that the original
hot-oil heating loop or all refinery legacy behavior has been restored.

Fraction Tower construction keeps the original vertical welded-plate/grate/
welded-plate shape. The unavailable steel grate is replaced explicitly by the
existing steel scaffold, which costs more steel, not less. The working tower
is in Machines, with separate synchronized JEI recipes for refinery and passive
fractionation. The original tower/spacer artwork is retained.

Oil EMC uses the actual refinery's complete solid-byproduct cycle. Sulfur is
reserved before allocating the remaining value among all fluid coproducts;
ProjectE's hidden fractional arithmetic preserves sub-unit fluid values. With
the existing PERMISSIVE source values, each fluid fraction receives 117/125
EMC per mB, so 1,000 mB of coproducts plus sulfur exactly conserve the 1,000-EMC
feed. Passive fractionation retains that budget. No source anchor is changed;
some derived oil-item values can be lower because the real cheaper route now
participates. OFF publishes no mapping.

## SILEX, lasers and typed RBMK recovery

The SILEX separator now dissolves one solid feed every 21 ticks into a 16,000 mB
solution buffer, consuming the recipe's exact peroxide amount. Direct fluid
feeds load at up to 50 mB/t instead. It has no internal energy capability:
separation requires a powered, aligned external Free Electron Laser. Clear an
air path at chamber height, one block above the controllers. The first chamber
center must be at least six blocks forward from the FEL; later centers must be
at least four blocks apart. Chamber facing must share the beam's horizontal
axis. Tracing stops at obstacles or unloaded chunks and never loads terrain.

The FEL stores 20,000,000 HE. Its owned crystals retain the original wavelengths:

| Crystal | Wavelength | HE per operating tick |
| --- | --- | ---: |
| CO2 | Infrared | 3,750 |
| Bismuth | Visible | 11,250 |
| CMB | Ultraviolet | 33,750 |
| DNT | Gamma | 101,250 |
| Digamma | Digamma | 303,750 |

The matching minimum wavelength advances a draw in 100 paid pulses. Each higher
wavelength doubles processing speed. One weighted result is produced per draw,
not every listed isotope at once. The original deterministic cursor advances by
137; its persisted position cannot be reset by changing solution. Seven output
slots retain staging and queued products. Pause recovery to extract raw tank
fluid without deleting dissolved material. Paid progress pauses on power loss
or obstruction. A changed same-ID recipe holds incompatible solution rather than
silently applying new yields. Returning the original definition permits recovery
to continue. Laser effects honor individual hazard toggles, use finite blindness,
and have bounded block/entity work; invalid alignment stops the beam rather than
destroying the separator.

Six RBMK rod recipes now use their original empty casing plus eight
fuel billets. These rods carry versioned source provenance. After at least 1%
burnup and cooling both core and hull below 50 C, disassembly returns the casing
and eight recycling pellets with the original five burnup stages and xenon
state. Peroxide/FEL processing preserves each stage's original isotope weights.
The older four-ingot raw-pellet assembly remains an explicit compatibility
recipe for the five previously working fuel families, producing an unmarked
mixed rod. HEP-241's old placeholder pellet has no such assembly shortcut.
Unmarked rods can only take their old
generic-waste recycling route; they never become pure-isotope recovery feeds.

SILEX includes 121 original-source separation routes: sixty spent
pellets, forty-eight typed fresh/decayed waste forms and thirteen basic feeds.
Tiny/whole waste packs 9:1 without losing isotope or decay identity. Generic
published waste is deliberately not assigned a source. HEP-241 retains its
original 100-million yield, linear response of 40, heat coefficient 1.75 and
2,744 C melting point. Its ten spent-pellet variants have the original visible
600/100 mB separation tables. Other advanced RBMK families and WATZ recovery
sources remain unported; an item entry is not evidence of a working fuel cycle.
Removed rods still use the port's shared inventory-radiation interpolation and
heat modifier; exact legacy xenon-dependent rod emissions are not part of this
slice. HEP-241's fresh/depleted radiation endpoints and spent-pellet stage/Xe
levels are explicitly assigned; installed rods remain shielded reactor state.

The Air Intake supplies the missing atmospheric source for oxygen and lithium
battery production. Its original 2x1x2 footprint has eight exterior horizontal
ports, 2,000 HE storage and a 1,000 mB AIR tank. An empty tank converts exactly
100 HE into 1,000 mB AIR. A full or partially drained tank does not waste power
or overwrite retained air. Native HBM ducts and Forge fluid tanks can extract
it; there is no vertical access or FE export. Quartz glass and lithium-battery
inputs now have actual processing recipes. The original default simple
centrifuge gold/lead ore byproducts supply bismuth for the visible crystal;
`enableSimpleCentrifugeByproducts=false` restores the former ore outputs after
a server restart. This setting affects recipes, never third-party hazards.
Disabling it removes the early bismuth bootstrap; the Storage Drum's original
Pb-209 decay and aged Pu-241 waste separation supply later alternatives.

## Storage Drum and waste aging

Craft a Storage Drum from eight lead plates around a steel tank. Its original
24 slots each hold one portion. It needs no power. Insert isotope-specific
fresh long- or short-lived waste; aging preserves its isotope and portion size,
returning the corresponding depleted waste. Generic published waste has no
guessed isotope and is not accepted as a substitute.

The two 16,000 mB output tanks retain the original waste liquid and gas yields.
Both products must fit before a decay commits. A full tank holds the completed
portion and its age without discarding fluid; drain it through Forge handlers
or HBM ducts to resume. Automation accepts only supported fresh feeds and
extracts completed products, while the player can retrieve an unfinished feed.
Removing/replacing a portion resets that slot's age; restart retains it.
Drain both tanks before dismantling: the dropped block does not retain fluids.

Six original isotope decays also work: Au-198 to mercury, Pb-209 to bismuth,
and Sr-90 to zirconium, in their original full/tiny forms. The published
`nugget_mercury` item is the original full-unit mercury output despite its name;
`nugget_mercury_tiny` is the nugget-sized output. No duplicate mercury ingot is
introduced.

Unlike the legacy random per-tick roll, aging is deterministic loaded time.
Default full long/short waits are 216,000/18,000 ticks (three hours/fifteen
minutes at 20 TPS), retaining the original normal-profile mean wait. Tiny
waste takes one tenth; isotope decays retain their original divisors. Server
settings `storageDrumLongDecayTicks` and `storageDrumShortDecayTicks` tune these
base durations live. The drum never forces chunks or simulates offline age.
It shields installed inventory; it does not recreate the legacy unbounded
32-block passive radiation scan. Removed products retain explicit owned hazards.
Typed waste and spent recycling states remain non-transmutable in ProjectE.

## Steam stages, turbines and condensers

Turbines now use the actual fluid cooling definitions instead of fixed
per-millibucket prices and equal-volume spent-steam output. These are full
operations, before the regular turbine's 85% efficiency:

| Input | Output | Generated HE |
| --- | --- | ---: |
| 100 mB normal steam | 1 mB spent steam | 200 |
| 1 mB hot steam | 10 mB normal steam | 2 |
| 1 mB superheated steam | 10 mB hot steam | 18 |
| 1 mB ultraheated steam | 10 mB superheated steam | 120 |

Route the lower-pressure output onward through another stage, or let an empty
turbine accept the next grade. Retained incompatible input/output prevents
retargeting; a fluid identifier or pipe cannot relabel or void it. The mini
processes up to eight complete operations per tick. The regular turbine consumes
up to 6,000 mB per tick, has 64k/128k fluid tanks and 1M HE storage. Both charge
batteries from generated electricity; they never receive input electricity.

The Industrial Turbine restores its three-wide/seven-deep/three-high footprint,
rear electrical port, four lateral and two upper fluid ports, original animated
flywheel/body/gauge and loop sound. Normal-steam tank sizes are 750k/3M mB;
hot/superheated/ultraheated modes compress these by 10/100/1,000 respectively.
Only empty compatible tanks change size. Existing filled buffers and their
configured capacities are retained on reload. Bulk throughput is 20% per tick,
with at least one complete operation for finite tails; sub-100 mB normal-steam
remainders stay buffered until more arrives. Its 50M HE flywheel controls spool-up
and transfers into a persistent 50M HE output buffer. Full buffers apply
backpressure instead of discarding generated power or consuming unpayable steam.

The client keeps the Industrial Turbine's three meshes on the GPU instead of
resubmitting their OBJ faces every frame. The gauge and flywheel still use
their original transforms. Turbines outside the camera view skip color-pass
work, but can still cast shader-pack shadows. The normal buffered renderer
remains the fallback when the GPU or shader path is unavailable.

The `hbm.turbineRenderOnly` client smoke places sixty turbines and compares
the legacy and GPU rendering paths. The Oculus 1.8.0 + Embeddium test with
Complementary Unbound r5.7.1 (High) showed 47 visible instances, active
animation and no immediate-mode turbine quads after switching to the GPU
path. Software rendering was used for compatibility, not an FPS benchmark.

Run `verifyTurbinePipeClient` with `-Phbm.turbineRenderOnly=true
-Phbm.mekanismRuntime=true -Phbm.gameTestNamespaces=hbm_m_industry
-Phbm.gameTestLabel=turbine-mechanical-pipe` for the interaction test.
It places the Mechanical Pipes first, uses the actual turbine item, feeds
hot steam through the pipes and captures the connected machine both centered
and off-center. For Oculus, prepare the GameTest world without shader mods
first, then rerun the client task with the Oculus/shader-pack options and
`-x :1.20.1-forge:runGameTestServer` (Oculus is client-only).

The Powered Condenser and Large Turbine casing share the same kind of cache
with the Coker, Cracking Tower, Catalytic Reformer, Vacuum Distiller and
Hydrotreater. The condenser's counter-rotating fans use cached meshes; the
Large Turbine's small full-bright rotor keeps its original lighting path.
The `verifyFacilityRenderClient` task with `-Phbm.facilityRenderOnly=true`
compares the buffered and cached paths on a mixed 37-machine scene.

The passive condenser converts spent steam 1:1 into Minecraft water without
power. Its published 8k buffers are retained. The restored Powered Condenser
is seven blocks wide, three deep and three high, with six combined power/fluid
ports at height one. It stores 1M mB per tank and 10M HE, and consumes exactly
10 HE per returned mB. Partial paid batches are allowed; full output or less
than one mB's energy pauses conversion. The legacy unpaid 95% tolerance is not
reproduced. Both buffers and energy survive restart, and idle charging updates
the client even when no steam is being processed. Look at a body/port block
for controller telemetry; the original powered condenser has no GUI or loop.

Its full original solid bill is eight welded steel plates, four welded
technetium/cadmium-alloy plates, sixteen copper plates, three Desh motors and
24 steel pipes. The modern assembler has no fluid input, so it builds an
unlubricated assembly in 500 ticks at 100 HE/t; finish that unplaceable assembly
in the Chemical Plant/Factory with 4,000 mB lubricant for another 100 ticks at
100 HE/t. This preserves the original total 600 ticks, 60,000 HE and lubricant
bill without pretending an empty/wrong portable container is lubricant.
Both resistant-alloy alternatives are accepted. The regular turbine's existing
construction now accepts `forge:ingots/rubber`, not an unobtainable biorubber-only
input. Recipe compatibility never transfers hazards to third-party materials.

The pre-existing experimental Leviathan/Chungus consumer also uses the shared
cooling stages at 85% efficiency, with safe FE/flywheel backpressure and retained
buffers. This closes its former fixed-price/equal-exhaust bypass. It is not a
claim of full Leviathan parity: its complete original capacities, layout,
construction and programmable interfaces remain separate work. The regular
turbine retains its published modern body around the original regular turbine
core. The separate legacy Large Turbine is described below.

The existing Chemical Plant steam bridge keeps its recipe ID, but now converts
10 mB vanilla water to 1,000 mB normal steam over ten ticks at 400 HE/t. This
pays the same default 4,000 FE heating bill as the boiler. Its validated
water-only electrical-heating identity prevents POWER upgrades from reducing
the configured per-craft energy floor in either the Plant or Factory; SPEED
raises minimum instantaneous power accordingly. Ordinary chemical reactions
retain their upgrade behavior. Replacing this explicit bridge or tuning thermal
traits in a datapack requires keeping its configured energy bill adequate;
this is not blanket pricing of chemical reaction energy.

JEI shows all four stages for each of the four supported turbine interfaces plus both condenser
processes. Electrical boiler pricing includes the entire remaining cooling
cascade, including stored upstream-steam energy, not just the first stage.
Malformed/cyclic traits fail closed for electrical heating. A cached global
price is shared across boilers each server tick; component chunks are never
forced by turbine/condenser discovery. Drain fluids and extract electricity
before dismantling; dropped blocks do not retain those buffers. Previously
placed malformed industrial footprints have best-effort migration and may need
safe rebuilding. Legacy programmable peripherals and other turbine/reactor
families remain separate unfinished work.

### Large Turbine and aimed solar collection

`hbm_m:machine_large_turbine` is now the actual original Large Turbine rather
than a plain registered block. It is distinct from the existing regular
`hbm_m:turbine`: a three-wide, five-long, two-high body, three fluid ports
(front and two sides), rear-only electricity, 512,000 mB input, 10,240,000 mB
output and 100,000,000 HE storage. Its controller is one block behind the
placement facade. It uses 100% of each turbine cooling stage, processing
`ceil(complete input operations / 5)` per tick subject to output and electrical
space. Its seven-slot menu handles a fluid identifier, input/output containers
and battery charging. Original body/blades and the large-turbine loop animate
with actual operation. Filled buffers and oversized old saved capacities are
retained; full output or energy storage pauses work without voiding steam.
Unlike the deprecated original implementation, stored energy is not silently
deleted by 5% every tick. Legacy programmable peripherals remain separate work.

The original Large Turbine was deprecated and had no crafting/assembler recipe.
The explicitly modern survival upgrade consumes one complete Industrial
Turbine, eight welded steel plates, eight titanium plates, 32 steel pipes,
16 dense gold wires, four integrated circuits and four motors in 600 assembler
ticks at 500 HE/t. It does not pretend to be a recovered legacy material bill.

The working solar IDs remain `hbm_m:solar_boiler`, `hbm_m:solar_mirrors` and
`hbm_m:mirror_tool`; the old registry-only names are not duplicate working
machines. The boiler retains its published modern 16,000 mB water and
1,600,000 mB steam buffers, four old automation/container slots and 3x3x3 body.
Its top and bottom ports accept ordinary Minecraft water and output normal
steam. It has no GUI or electrical input. Look at a body part for telemetry.
The original shell/steel/black-dye crafting bill is restored. Existing boilers
and fluid contents survive; previously placed anonymous mirrors need aiming.

Craft the original aluminium/iron mirror tool, then right-click a boiler body
to select its receiver point. Right-click each mirror to aim it; shift-right-
click a mirror to safely clear its target. Selection includes its dimension,
so coordinates cannot silently link across worlds. A link must be at most
100 blocks in three-dimensional distance and point upward inside the original
45-degree cone: horizontal separation cannot exceed receiver height above the
mirror. Raise the boiler above the mirror field, rather than placing both at
ground level. Loaded mirrors retain their targets while a receiver chunk is
unloaded, but produce no heat and never force it to load.

Each aimed, sky-exposed reflector supplies zero to four heat units per tick,
following daylight and sky darkening. Fifty heat units boil one mB of water
into exactly 100 mB normal steam. At full sunlight at least thirteen linked
mirrors are needed for a whole operation; there is no free base production or
anonymous nearby-mirror bonus. Sub-operation heat is not accumulated, matching
the original. Rain, darkness and covers reduce or stop heat. Original aimed
panels and reflected beams show the actual server-approved links.

Position-deduplicated previous-complete-tick samples make ordinary operation
independent of block-entity tick order, with a one-tick startup delay. No
neighborhood volume scan or forced-chunk lookup is used. Water/output/pressure
and whole-operation room are checked together: fewer than 100 mB free output
space cannot consume water or create a partial steam quantum. Retained
unsupported fluid pauses work and remains recoverable. Installed fluid and
item capability views cannot be resurrected after removal/revival.

The original mirror recipe yields three mirrors using aluminium plates, steel
ingots and a steel beam. The unavailable beam (3/8 steel ingot) is replaced by
the existing steel scaffold (7/8 ingot): a documented conservative extra half
ingot per three mirrors, not a new material source. Forge recipe tags permit
compatible materials without assigning HBM hazards to third-party content.

## Waste, failure and recovery

Blocking the hot output does not stop fission or erase waste. Depleted products
enter a bounded persistent internal buffer; existing fuel keeps reacting while
new loading waits. Free output room to flush them. Hover the output for its
retained count. Safe unloading requires a cold, fully inserted reactor; it
enters maintenance so freshly unloaded assemblies cannot immediately reload.

An overheated core commits an irreversible reaction centered on its fuel
columns. Corium and the shared radius-15 blast are saved independently of the
control panel. Removing that panel cannot refund installed fresh fuel or cancel
the pending failure. Reaction-product work is bounded per level to 64 chunk
checks and 64 material writes per tick, with round-robin entry scheduling.
Neither vessel validation nor the pending-product service forces component
chunks to load. A paused incident resumes when its required chunks are loaded
externally; operating vessels also pause if their component chunks unload.

Corium is visible, hot and explicitly radioactive. It survives its own PWR
meltdown blast but is not globally immune to other nuclear weapons. Remove the
physical source with protection before clearing the remaining area radiation.
Permission-level-two recovery commands include pending PWR incidents:

```
/hbm radiation jobs list
/hbm radiation jobs cancel <uuid>
/hbm radiation area clear <radius>
```

Job cancellation stops future processing; it does not undo already-created
corium or restore consumed reactor fuel. Terminal/cancelled IDs persist so old
controller NBT cannot recreate a completed reaction. The reactor and thermal
facility have dedicated-server, real-client and two-JVM persistence fixtures;
final validation evidence is recorded in [the recipe audit](RECIPE_AUDIT.md).
