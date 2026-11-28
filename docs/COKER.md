# Thermal Coker and biological feedstocks

This is the original heat-driven Coker, not an electric Chemical Plant substitute.
Its published `hbm_m:coker` block/item ID is preserved. Replace old plain WIP
blocks to form the restored body; the port does not build over nearby structures.

## Construction and placement

Use the existing Assembler recipe:12welded steel plates,16modern steel shells,
8copper plates,4rubber and4niobium,200ticks at100HE/t. This preserves the original
64steel-ingot mass despite different modern plate/shell yields. Compatible Forge
material tags are accepted by the recipe without transferring HBM hazards.

The body occupies307cells: a3×3tower from coreY0through22, a5×5lower body at
Y1through6, and four outer corner feet atY0. It has no blocks below the core.
The four base corner proxies at local(±1,0,±1) each expose two outward faces:
eight fluid/inventory connections, not eight separate port blocks. Ordinary
casing is not a port. Proxies extract only the product slot; they cannot insert
an identifier. No Coker face accepts or exports Forge/native electrical energy.

Place a real Heat Exchanger under the core. The current thermal API also permits
other real `IHeatSource` implementations; FE cables and steam are not substitutes.
The source ports accept ordinary Forge fluid automation, including compatible
external tanks/pipes using the same fluid identity. Native positive pressure is
never stripped into ordinary pressure0 Forge fluid.

## Operation

Select a feed with the GUI or an HBM fluid identifier. An installed identifier
must agree with a GUI choice; remove/change a conflicting identifier first.
The feed holds16000mB, the liquid output8000mB, and the heat bank100000TU.
Each completed recipe requires20000paid thermal work. Each distinct world tick
uses floor(storedHeat/100)TU of work when both product destinations fit. The
source's final-tick overshoot remains paid credit for the same recipe.

The Coker pulls25%of the positive heat difference from the source below, bounded
by room and actual extraction. It also retains the original passive-loss rules.
The Heat Exchanger independently loses0.1%of its own heat per tick: do not expect
its whole initial heat bank to become Coker work. Neither loss creates FE.

The nine fixed/wood material conversions and24petroleum-fuel rules retain their
original quantities. Dynamic quantities use the larger of the actual flammable
and combustible TU/bucket, source integer rounding and no invented penalty.
Invalid/zero/over-capacity definitions are unavailable with a reported reason.
Recipe heat changes invalidate stale paid credit without erasing retained fluids
or refunding electricity the machine never consumed.

The source two-slot GUI has one identifier and one take-only product slot.
Both solid and liquid outputs backpressure together. Recovery pauses work and
allows retained feed extraction; a filled tank cannot be retagged. Breaking the
machine drops its inventory once and carries finite fluids/heat/paid work in an
exclusive portable state. Stateful Cokers are excluded from ProjectE transmutation.
Unknown saved schema cannot accept new work. Production machines never force chunks.

## Petroleum coke and upstream recipes

Petroleum Coke is its own source item/sprite, not ordinary coal or coal coke.
It burns3200ticks in a Forge furnace and has the original Rotary fuel profile
(2000ticks, heat multiplier1). It belongs to general Coke/petroleum-coke recipe
tags, not the coal-coke reductant tag. No new radiation or passive dust disease
is invented for it.

The original steel/graphite recipes use ANY_COKE, which includes petroleum coke.
The restored Rotary and Blast Furnace coke recipes and flat-stamp graphite
recipe accept the shared Coke ingredient, including existing ordinary coal-coke
compatibility tags. Petroleum/lignite coke remain outside the coal-coke identity
tag. The old negative petroleum-steel regression was incorrect and is replaced
with positive acceptance plus separate item-identity checks.

## Coal/lignite coke and creosote

The Combination Oven now uses its original eighteen-cell multiblock body.
Put a real Heat Exchanger below its controller and supply finite hot coolant,
or use the electrically powered [Electric Heater](ELECTRIC_HEATER.md).
An FE cable attached directly to the oven cannot replace that thermal source.
Each reaction requires20000paid thermal work;
completion time depends on retained heat, not a fixed free200tick timer.

- Coal or coal powder1 produces Coal Coke1 plus100mB Coal Creosote.
- Lignite or lignite powder1 produces Lignite Coke1 plus50mB Coal Creosote.

Charcoal is not a substitute for coal in these source recipes. Item and fluid
outputs backpressure together; recover both before changing to an incompatible
recipe. Duplicate/backward/negative process epochs cannot spend heat or advance
work; the process fence survives reload alongside the paid-work fingerprint.
Old saves migrate from their recorded paid-smoke epoch. Unknown epoch schemas
stay quarantined rather than resetting into new material production.

All three coke identities burn3200ticks in a Forge furnace and have the source
Rotary2000tick/heat1 profile. Ordinary lignite and its powder retain the original
1200Forge ticks (600Rotary). No passive dust disease or new radiation is assigned.
ANY_COKE yields source steel1 from iron, steel3 from iron ore, and graphite1
with a reusable flat stamp. The Rotary iron-fragment variants retain their
three/four-ingot outputs, source steam bills and flux requirements.

Coal Creosote can feed the tall thermal Coker: with default fluid traits,
3200mB yields Petroleum Coke1 plus320mB Coker Naphtha. Thirty-two ordinary coal
reactions earn that feed without seeding a finished fluid. Trait tuning changes
the Coker amount, so JEI is authoritative for the loaded definition.

Both active ProjectE policies price owned, directly mined lignite at64EMC.
Its existing1:1powder route and actual paired coke/creosote recipes derive
the new product values. Finished coke, creosote, heat and power receive no
positive fixed anchors. Each pair shares one raw-material invoice, preventing
both duplicate value and an unpriced negative-creosote mapping cycle.

The restored Mixer routes each cost50ticks at50HE/t:

- Egg1+500mB radiosolvent→1000mB egg fluid.
- One raw cod/salmon/tropical fish/pufferfish→100mB fish oil. Cooked fish is not a substitute.
- Sunflower1→100mB sunflower oil.

Ten passive fractionation cycles split that1000egg fluid into500cholesterol and
return500radiosolvent. The Reformer can process the earned cholesterol with its
reusable converter and genuine20000HEper100mB reaction. Fish/sunflower oil are
separate Coker feeds, not prerequisites for the egg/cholesterol route.

JEI shows all33Coker behaviors and all twelve current Mixer recipes. The egg/fish/
sunflower rows have real counted solids and no phantom empty-fluid ingredients.
ProjectE maps actual material invoices, shares simultaneous product value, reserves
fixed vanilla solids/sulfur/permissive limestone, and does not reprice the returned
egg-processing solvent as newly manufactured material. Energy is not an EMC seed.

## Restored pressure-oil upstream facilities

Use the Assembler's `vacuum_distill` and `hydrotreater` recipes. Both cost
200 ticks at 100 HE/t and preserve original source metal mass after modern
plate/shell/pipe yield normalization. Vacuum needs 24 cast steel plates,
16 copper plates, 4 resistant-alloy ingots, a steel sphere, 36 steel pipes,
3 Desh motors and 4 Bismoid chips. Hydro needs 12 welded steel plates,
6 cast copper plates, 8 niobium, 4 resistant alloy, 8 steel shells,
24 steel pipes, 2 Desh motors and a Bismoid circuit.

Vacuum is an 81-cell, 3x3x9 tower; Hydro is 63 cells, 3x3x7. Each has four
base corner proxies with eight outward fluid/power faces. Connect FE/native
power and fluids there, not ordinary casing or the core facade. Both have a
1M HE bank and never export electrical power. Item automation is core-DOWN.

- Vacuum takes native pressure-2 crude/desulfurized oil. Run two real generic
  Compressor stages to make P2 feed. Each 100 mB/10k HE reaction retains
  40 heavy vacuum oil, 25 reformate, 20 light vacuum oil and 15 sourgas;
  desulfurized feed produces reformgas instead of sourgas.
- Hydro takes ordinary feed plus native pressure-1 hydrogen from a Compressor,
  with the reusable Catalytic Converter installed. Each reaction pays 20k HE
  at most once per two world ticks. The basic 100 crude+5 H2 invoice yields
  90 desulfurized oil+15 sourgas. JEI lists all six source reactions.
- Forge tanks/pipes can supply ordinary Hydro feed and recover P0 products.
  They cannot synthesize or strip positive native pressure. The source's
  deprecated Vacuum feed/Hydro hydrogen canister slots reject new insertion;
  historical saved items can still be taken out.
- Pause allows safe native-pressure recovery without laundering it into P0
  Forge fluid. Retained products backpressure together; a conflicting fluid
  identifier must be removed or changed before selecting a different feed.

The restored Mixer blends 900 diesel/cracked diesel+100 reformate into
1000 corresponding reformed diesel (50 ticks at 50 HE/t). Wood ash1+100
vanilla water makes100 lye (100 ticks at50 HE/t), enabling the existing
bauxite-powder solution and red-mud fractionation chain. Typed bedrock
roasting now produces50 vitriol beside its roasted material for20k heat,
instead of incorrectly requiring vitriol. Refinery cracked/desulfurized
feeds retain their due crack/paraffin tar after ten paid batches; blocked
solid outputs pause that transaction rather than discarding the coproduct.

## Remaining boundaries

All33Coker behaviors are covered by finite-source server tests. The previous
verified Oil release's clean graph reached32of their feed routes. Fresh clean3
now reaches all33, including real coal/lignite coke coproduct acquisition, and
the full default client earns its creosote before feeding the actual Coker.
The2026-10-29staged server/restart/release/client gates pass; the exact verified
artifact is in`versions/1.20.1-forge/build/verified-releases/coal-coke-a7220367/`,
with its receipt, gate logs and16fresh reviewed captures. This does not complete
the original Combination facility or the overall mod port.
The audit recognizes an actual matching sapling drop from already-declared
natural oak leaves; it does not seed finished ash, lye, redmud or advanced oils.
Some unexported world/NBT routes may exist, but are not called verified sources.
Both formerly missing Reformer feed paths now have genuine tested production.

Original recipe-file tuning, full fresh-world survival, arbitrary modpacks,
native Windows and shader-specific visual acceptance remain separate work.
Legacy global pollution remains intentionally disabled. Source-style active
smoke is bounded and cosmetic; this slice does not invent a finite smoke-fluid
yield or enable removed black-lung mechanics.

The next Combination Oven slice must restore its original3x3x2body and four
machine slots (including fluid-container input/output), while preserving the
paid-work/epoch fences and existing compact saves. Its current38source rows
leave15of53defaults absent: three briquette, six mineral/sodium, four tar,
sugar-cane and clay conversions. Item-only and fluid-only reactions need an
explicit thermal-mode contract independent of coproduct presence; fake AIR,
fabricated fluids and free fixed-duration substitutes are not valid ports.
Sawdust's genuine log/plank shredding and reusable-stamp briquette production
must accompany that slice, rather than registering three unobtainable items.
