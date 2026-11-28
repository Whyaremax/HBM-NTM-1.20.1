# Fusion Torus facility

The component-built **Torus** uses the original fusion facilities. The **ITER**
uses its own standalone block and has a separate operating loop. The MHD generator
and Fusion Breeder are implemented extensions; their current verification is
recorded in `RECIPE_AUDIT.md`. Plasma Forge now has an operating implementation
with a deliberately scoped source recipe catalog; see its section below.
Registered advanced reaction fluids do not prove their survival production.

## ITER

Make the **ITER Fusion Reactor** in the Assembler using a Torus structure
core, an MHD generator, eight reactor blankets, eight reactor piping blocks
and four quantum circuits. Connect power and charge it to **15 trillion FE**.
This is three quarters of one full-output Torus tick. Right-click with an
empty hand to spend the charge and start.

ITER produces **50 billion FE/t** while running and buffers one full tick of
output. The same cable connection handles charging and output. Use an HBM
network with enough combined demand for the full rate. Standard Forge Energy
can charge or extract in smaller transactions. Right-click again to stop and
draw any remaining output before charging for another start. Existing reactors
keep any electricity already buffered at the old rating and export it at the
new rate.

## Construction and metallurgy

The structural core is the bottom-center block of the original15×15×5 layout.
Its client preview shows the actual925 occupied cells:484 welded BSCCO coils,
160 blankets,280 motor/piping components and1 core. Complete the layout and
right-click the core to assemble; missing, unwelded, foreign-owned or unloaded
components cannot form a reactor. Breaking it releases its components rather
than manufacturing a whole reactor item. The core retains paid process state.

BSCCO uses the source crucible reaction:2 bismuth,2 strontium,2 calcium and3 copper
**nuggets** produce1 ingot. Feed those actual nugget quantities so an earlier
bronze reaction does not consume a full-ingot copper/bismuth pool first. Crucible
melting and alloying retain exact ninth-mB fractions across saves. JEI presents
the smallest whole-mB display batch, explicitly labeled with its reaction count;
the actual reaction still produces one BSCCO ingot. Cast dense BSCCO wire in a
real basin. Nugget molds cast9 nuggets per1,000mB, avoiding111mB rounding profit.

Calcium powder is produced by genuine heat-driven Combination Oven pyrolysis:
one limestone dust yields one calcium powder plus50mB carbon dioxide; one
chlorocalcite dust yields one calcium powder plus250mB chlorine. Each requires
20,000TU of actual heat work, not a20,000-tick wait or an implicit FE payment.
Place a Heat Exchanger below and supply it with a real supported hot fluid.
Extract the gas coproduct; incompatible/full output applies backpressure.
Smelt the calcium powder to its existing ingot, then unpack nuggets. The oven
shows separate work and stored-heat bars. Its old published fluid-input recipes
remain explicitly labeled compatibility behavior, not source-faithful pyrolysis.

Construction recipes conserve the source mass despite modern cast plates,
welded plates, shells and pipes having different per-item masses. Both resistant
alloys are accepted where the original allows them. The source core, raw coils,
blankets, motor components, Klystron, Boiler, Collector and Coupler have actual
assembler recipes; a recipe for an unfinished extension is not operating parity.

Weld raw coils **in the world** with a fueled Blowtorch or Acetylene Torch.
Crafted torches start empty. Fill them through their Forge fluid-item capability
(the source transfer limit is50mB per call):

| Tool | Capacity | Cost per successful weld |
|---|---|---|
| Blowtorch |4,000mB gas |250mB gas |
| Acetylene Torch |8,000mB unsaturated hydrocarbons +16,000mB oxygen |20mB +10mB |

Each weld costs3 source steel ingots. Since a modern cast plate contains2 ingots,
the first weld consumes3 cast plates and stores one paid3-ingot weld credit;
the second uses that credit. Each weld still pays its own fuel. The credit and
fuel survive item saves. Wrong targets, insufficient materials, remote clicks
and denied placement do not spend inputs. Torches and portable fluid/energy-
bearing machine cores are explicitly excluded from EMC, including fueled states.

## Startup and useful power

1. Supply the assembled torus through its marked source automation faces. It
   has a10M HE buffer and six4,000mB tanks: cold/warm coolant, three fuels and one
   fluid coproduct. Select a phase in its authenticated GUI.
2. Make cold perfluoromethyl through the actual pressure-aware Standard
   Compressor. Cool from293K to123K. Passive heat is2.5K/t; cooling removes0.5K
   per mB up to7.5K/t. Drain warm coolant; blocked output stops cooling.
3. Place a Klystron with its rear ignition node adjacent to one of the torus's
   four side nodes, all at core+2Y. For the north-facing example, the Klystron
   core is12 blocks north of the torus core. Supply genuine HE and AIR. Its
   target is0..1M ignition units/t; full-speed source consumption is2,500AIR/t,
   even at a lower selected target. Use buffered/continuous atmospheric supply.
4. Deuterium–oxygen starts at250k ignition/t; deuterium–deuterium needs750k.
   The Torus spends **2,000,000 FE** from its solenoid input on the first
   successful reaction tick after a stop. Continuous operation then uses the
   normal solenoid rate. The Klystron still supplies ignition during operation.
   Fuel and solenoid HE are consumed **every tick**, not once per100-tick cycle.
   The100-tick progress bar governs coproducts. Full solenoid cost is25k HE/t.
   Low energy/fuel-buffer levels throttle operation; empty fuels never run free.
5. Connect a Fusion Boiler to another physical side node. It accepts vanilla
   water and emits1mB superhot steam per1mB water for200TU. Both tanks hold32k.
   Use the existing turbine/steam stages/condenser chain for actual exported FE.
   The torus and boiler do not directly mint FE from an ignition/plasma alias.

Physical connections require adjacent reciprocal faces. They do not raycast,
scan distant blocks or force unloaded chunks. Boiler fluid ports are the four
outward-facing base ports. Empty-hand sneak-use toggles its fluid-recovery mode;
normal operation accepts water and extracts steam, recovery also extracts input.

### Survival starter: deuterium + oxygen

- Build the **Fusion Torus Structure Core** and its previewed structure.
  Budget one core, 484 welded BSCCO coils, 160 blankets,
  280 motor components, one Klystron, and one Fusion Boiler. For 484 successful
  Acetylene Torch welds, the steel bill is 726 cast plates; the fuel bill is
  9,680 mB unsaturated hydrocarbons and 4,840 mB oxygen, so refill the torch.
- Craft native **Fluid Ducts** (four steel plates and two aluminum plates
  make eight) and a **Fluid Identifier** (dye, vacuum tube, and iron plate).
  Sneak-use the Identifier in air to select the fluid, then sneak-use it on
  the ducts to assign that type. Connect the two compressors with a native
  perfluoromethyl duct; it carries the pressure-one intermediate that ordinary
  Forge pipes cannot see. Torus fluid ports include the bottom-center face.
  Keep cold supply and warm return in separate duct networks.
- Prepare deuterium by running **Water → Heavy Water → Deuterium** in
  Chemical Plants; make oxygen from air. At full output the Torus uses
  10 mB/t of each. For continuous production at default recipe speeds, budget
  eight Heavy Water plants and two Deuterium plants, or stockpile the gas and
  run shorter batches. This consumes 2,000 mB/t of ordinary water. Put a
  crafted **Infinite Water Barrel mk2** in the fill slot of a water-configured
  Steel Barrel to feed the heavy-water plants without hauling buckets.
  One Oxygen plant covers the reactor. Three powered
  Air Intakes can supply the Klystron's 2,500 mB/t and leave capacity for that
  Oxygen plant. Buffer the air; below 75,000 mB the Klystron's output falls.
- Feed **superhot steam → hot steam → steam → spent steam → water** through
  one Large Turbine on each of the first two stages, two parallel Large
  Turbines on the regular steam stage, then a Steam Condenser. Return the
  condensed water to the Fusion Boiler. Don't merge the individual steam
  stages. A single Small Steam Turbine can demonstrate that it runs, but
  cannot power the starter's ignition loop by itself.
- Before enabling ignition, fill the Torus with fuel, cool it to 123 K,
  and stock the Klystron with air. Bring the Torus to at least 7 M FE
  to cover startup and leave 5 M FE for full-speed running. Keep at
  least 12.5 M in the Klystron when set to 250,000. Allow extra battery
  room for coolant preparation and turbine ramp-up. At full rate the
  solenoid and ignition draw 275,000 energy/t together.

The Forge steam-loop fixture cold-starts from a 40 M energy reserve, 4,000 mB
of **warm** coolant, 32,000 mB of water and finite fuel stock. Native ducts
carry air, all steam stages, condensate and all three coolant forms (including
pressure one). It sustains 240 active ticks and stops without spending fuel
after shutdown. Over the last 160 ticks it exports about **448,000 FE/t gross**
and leaves **171,000 FE/t** after the solenoid, Klystron, compressors and
intakes. The separate paid fuel test earns 500 mB each of deuterium and oxygen
for 908,800 FE, equivalent to about **18,200 FE/t** at full reactor usage.
This is a measured operating budget plus a fuel-cost estimate, not a claim
that a fresh-world construction playthrough or every advanced phase passed.

## Collectors, coupling and safety

Each connected Collector adds0.5 coproduct yield bonus without taking a share
of plasma power. A Coupler consumes a plasma share and forwards ignition to the
next torus **next tick**, preventing iteration-order feedback or duplicate work.
Usable transient pulses are not restored as free energy after a restart.
Per-consumer plasma factors for1/2/3/4 receivers are1/.625/.5/.4375, preserving
the original deliberate multi-receiver bonus.

Cooling, ignition, output space, structure and optionally foundation support are
required. There is no invented explosive Torus meltdown. The source-default
foundation check is disabled; `enableFusionFoundationCheck` enables its35-of-36
stone-strength support rule. Unloaded structures pause instead of loading chunks.
Future save schemas are quarantined rather than silently reinterpreted.

Ten source phases are defined, but helium3, DHC, balefire and stellar-flux supply
have independent unported source routes. This guide is not a claim that all ten
phases, all Plasma Forge recipes, or a complete manual survival playthrough pass.
Verification evidence belongs in `RECIPE_AUDIT.md` and must distinguish JVM,
dedicated-server, restart, graphical client, compatibility and exact-JAR runs.

## Direct MHD electricity

Previously placed inert MHD/Breeder placeholders retain their published IDs,
but do not grow a new multiblock into surrounding builds. Re-place them in a
clear footprint to form their newly implemented physical bodies.

`hbm_m:mhdt` preserves the original compound275-cell body, including three
outward-facing electricity/coolant ports. Its rear plasma node is six blocks
behind its core and two blocks up. It must face a reciprocal Torus output node;
it is not a generic fluid-plasma generator. It has no invented inventory GUI:
look at the generator for its operating overlay.

Supply cold perfluoromethyl and drain warm perfluoromethyl. Both tanks hold
4,000 mB. Each accepted plasma pulse converts 50 mB of cold coolant to 50 mB
of warm coolant. One MHD generator connected directly to a full-speed Torus can
produce **20 trillion FE/t**, equivalent to **400 TW** at 20 ticks/s and 1 J/FE.
Throttling reduces the rating. Plasma-using attachments share it, and each
Plasma Forge relay passes on 75% of its share.

Native HBM cables and standard Forge Energy extraction share a persistent
40 trillion FE buffer. Use native HBM cables and enough combined demand to
sustain 20 trillion FE/t. Standard Forge Energy operations transfer
at most 2,147,483,647 FE per call, subject to the external transfer setting.

Full electricity storage or full/wrong coolant output stops conversion without
consuming coolant. Unlike the source's overwriting output field, paid electricity
is retained until extracted and survives restart. Transient plasma is not saved
as reusable fuel. Empty-hand sneak-use pauses for safe fluid recovery; drain
incompatible contents, then unpause. Unknown save schemas remain quarantined.

Its construction uses actual dense **Schrabidate**, not similarly named
Schrabidium wire. Melt registered Schrabidate ingots/dust and cast the new wire
through the real foundry. The mass-normalized assembler bill includes96 modern
copper welded plates as separate64+32 input stacks; no impossible96-item stack
is required. See JEI for the complete construction bill.
The explicit HBM wire retains the source hazards of its one-ingot material;
interchangeable third-party wire tags never receive HBM hazards.
The original normal-mode Assembler routes now produce quantum chips (200ticks,
15,000HE/t:2 hard-plastic ingots,1 dense BSCCO wire,1 charged pellet,8 gold fine
wires) and atomic clocks (300ticks,1,000HE/t:2 plastic ingots,3 microchips,
1 strontium dust). These are the original default recipes, not replacements for
the separate unported optional528 Precision Assembler mode. Their existing
Quantum Circuit soldering step still requires400 paid100,000HE ticks and1,000mB
helium4 per circuit. Feed sustained power or a genuinely charged battery; no
finished-circuit EMC anchor or free-power shortcut is supplied.

The fresh HBM-only machine-required audit now finds construction dependency paths
for both MHD and Breeder, using PC where PVC production remains unavailable.
Graph reachability is not a complete manual survival playthrough; see the
separate paid machine and live reactor checks in the verification record.

## Neutron breeding

`hbm_m:breeder_fusion` has the original3×5×4 body, three inventory slots and two
16,000mB fluid tanks. Its rear neutron node is two blocks behind the core and
two blocks up. It observes full source neutron flux without taking a share of
thermal plasma. An isotope recipe and real running Torus are both required;
ordinary electricity and registered plasma fluids cannot substitute for neutrons.

Use the real component GUI: identifier slot, solid input, solid output and
separate input/output tanks. A compatible fluid identifier selects gas, light oil
or cracked light oil. Work completes only when progress is **strictly greater
than10,000**, at most once per received epoch, resetting overshoot as the source
does. Solid processing takes priority. Recipe retargeting cannot transfer paid
work to a different input; saves retain its fingerprint and progress, not a
reusable neutron pulse. The recovery button pauses work and exposes input fluid
for extraction. The Breeder consumes no HE and advertises no passive FE input.

The available source table includes lithium ingot/dust→1,000mB tritium, tiny
lithium dust→100mB, gold forms→Au198 forms, thorium forms→thorium fuel, mushrooms
and stew→their published irradiated identities, plus1,000mB gas→syngas and light
oil/cracked light oil→reformate gas. A lithium block row is enabled only when a
real `forge:storage_blocks/lithium` member exists. HBM's lithium item is
`hbm_m:lithium`; the unrelated published `les` item is never reinterpreted as it.

Coal-tar/wax-tar/C4 conversions and the two special meteorite-sword identities
remain unported, and are explicitly listed as unsupported rather than replaced
with lookalikes. The registered irradiated mushroom/stew identities do not imply
their full original downstream food behavior. Stateful portable MHD/Breeder
items are excluded from ProjectE EMC to prevent cloning stored resources.

## Plasma Forge

`hbm_m:plasma_forge` retains its published ID and now forms the original333-cell
compound body. Re-place old inert placeholders in a clear footprint. Its ten
front/back base ports share item, native energy, Forge Energy and fluid stores;
the two side nozzles at+2Y require adjacent reciprocal plasma connections.
Connect the input to a working Torus and optionally connect the output to another
Forge, Boiler or MHD. Ordinary FE or registered plasma fluids cannot provide
ignition. The downstream pulse is exactly `ceil(received plasma * .75)`, with
unchanged neutron flux/color. Forwarding still works while local work is paused
or blocked, without banking/replaying transient pulses after saves. Cycles and
multiple faces cannot deliver a second processing epoch in the same world tick.

The original16 machine slots are battery, blueprint, isotope booster, twelve
positional inputs and output. Select a validated recipe in the GUI; unrelated
items do not count toward a different input position. Thirty-two source rows are
bound, including twelve ICF and five Dark Fusion Core construction recipes. Three
source rows remain unsupported: the legacy whole Torus vessel, Schrabidium Hammer
and FEnSU facility.

Every work epoch pays the recipe's HE/t and requires fresh sufficient plasma.
The energy capacity scales to100 recipe ticks (retaining already paid energy);
the fluid tank holds at least16k or twice the selected batch, retaining existing
contents on recipe changes. Full/wrong output or fluid, insufficient energy,
pause and unloaded geometry stop work safely. Paid fingerprints, work, contents,
isotope credit and energy persist; future save schemas are quarantined.
Recovery pauses processing and lets you extract retained input fluid.

Isotope boosters provide4× work for the same HE/t and consume one credit only
on a successful processing epoch. Nineteen of twenty source booster definitions
have real matching forms; unavailable At209 is not substituted with astatine.
Nine tiny isotope powders pack into one full powder and can unpack again.
Source booster credit differences between full/tiny forms are deliberate.
The new HBM I131/Xe135/Cs137 powders have explicit isotope hazards, not hazards
inferred from compatibility tags; radioactive boosters and resource-bearing
portable machines are excluded from ProjectE EMC.

Legacy cast/welded plates contain3/6 ingots, but the published modern forms
contain2/4. Therefore welding performs two exact source operations as6 modern
casts→3 modern welded plates, with twice the source duration/fluid and unchanged
HE/t and ignition threshold. Iron needs100 epochs at100HE/t and500k plasma.
Tungsten needs1,200 epochs at250kHE/t plus2,000mB oxygen; a booster reduces this
to300 paid epochs. No material is created by rounding per-item masses.

The actual normal-mode Quantum Computer recipe is restored in the solderer:
600 ticks at250kHE/t,6,000mB cold perfluoromethyl,16 quantum chips,48 bismoid
chips,8 atomic clocks,2 advanced controllers,1 SpeedIII upgrade and32 lead fine
wires. Its buffer now follows the source20-tick energy capacity (5M for this
recipe), not the impossible old100k fixed buffer. Sustained native/Forge input
or genuinely charged batteries must pay all150MHE. Recipe-specific fluid intake,
output backpressure and paid work survive saves and portable recovery.
An installed fluid identifier also permits pre-filling a supported soldering
fluid before ingredients arrive; changing it never relabels retained fluid.
Without an identifier, a matched recipe selects its own required substance.
The two separate upgrade-effect slots are reserved/unported and reject new insertion;
old contents remain recoverable. A SpeedIII item in the recipe input is still a
real consumed construction ingredient, not an installed upgrade effect.

The original plastic/basic-circuit Upgrade Template recipe is restored: four
fine copper wires, two plastic ingots, two polymer plates and one Integrated
Circuit in the source `WIW/PCP/WIW` pattern. It feeds SpeedI soldering (200ticks,
1,000HE/t): one template, four **red-copper** powders, four vacuum tubes and one
capacitor. Source `MINGRADE` means red copper, not Advanced Alloy. SpeedII uses
eight processed microchips, four capacitors, SpeedI and four plastic ingots for
300ticks at10kHE/t. SpeedIII uses sixteen microchips, sixteen capacitors, SpeedII,
four rubber ingots and500mB solvent for400ticks at25kHE/t. Raw silicon circuits
are not processed microchips. These restore manufacturing prerequisites without
claiming installed-upgrade effects in every machine or adding EMC anchors.

The new Schrabidate cast is genuinely cast/remelted at2,000mB per item. Heavy Duty
Element conserves the two-operation source mass. Gerald uses these Schrabidate
casts, not similarly named Schrabidium. Its discovery-blueprint pool remains
required in all modes. Genuine HDE/Gerald survival progression is still gated
by vessel-material production and discovery acquisition; operating ICF now
produces real stellar flux. The previously
published satellite fallback remains an explicitly separate compatibility route;
neither a creative machine demonstration nor graph reachability proves the full
original endgame supply chain.

## Dark Fusion Core

Forge the **Dark Fusion Core**, **DFC Emitter**, **DFC Receiver**, **DFC Fuel Injector** and
**DFC Stabilizer** in the Plasma Forge. The five recipes require full-strength Stellar Flux
Torus plasma and consume 28,000 mB of stellar flux in total. Connect that Torus directly
to the Forge, since a forwarding machine reduces the plasma pulse.

1. Put the emitter and receiver on opposite sides of the core along one straight axis.
   Point both apertures toward the core and leave the beam path clear. The full optical
   path can be up to 50 blocks. Point the injector and stabilizer at the core along
   free directions within 15 blocks. Vertical paths work too.
2. Insert two finished reaction catalysts and a core insert in the center block. Install
   a stabilizer lens with the stabilizer set to 100%. Use Deuterium and Tritium in the
   injector for full output with a Vibrant Singularity. Supply **Cryogel** to the emitter
   and receiver. The Industrial Mixer makes Cryogel from coolant and powdered ice.
3. Charge the emitter to **300 trillion FE** and the stabilizer to **100 trillion FE**.
   Use native HBM cables for this scale. Keep an output path from the receiver, and use
   **Arm** on the core's screen to ignite. The first pulse spends the full **400 trillion FE**.
4. The receiver can deliver **1 quadrillion FE/t gross**. Sustained operation draws
   **75 trillion FE/t** at the emitter and **25 trillion FE/t** at the stabilizer. A common
   HBM power network can feed these loads from the receiver, leaving **900 trillion FE/t**
   net at peak. Keep both fuel feeds and both Cryogel feeds supplied.

The screen reports missing parts, materials, coolant or charge. Fully loaded optics
are hazardous during operation. Stop the core before servicing the lens, changing
fuel or approaching the beam path. Running optics can melt if they run dry.
A powered beam with a failing containment field can trigger a meltdown.

## ICF: separate optical reactor, not another Torus attachment

Use `hbm_m:struct_icf_core` and its construction preview. The original vessel
requires50scaffolds,117welded vessel cells and
240bolted structural cells in addition to that core. Placing the `hbm_m:icf`
facade alone does not supply the components. The North-facing layout is17blocks
long east/west and6blocks high; the preview rotates with the core.

Make raw components in the Plasma Forge. Right-click raw vessel components with
a fueled Blowtorch and real Bismoid/Arsenic Bronze casts; use a Boltgun, steel
casts and four Dura bolts per structural conversion. Three modern two-ingot
casts pay two conversions exactly. The retained half-batch credit is typed and
saved; old steel-welding credit cannot substitute for bronze.

Build a sealed laser bank behind its front-facing controller, then right-click
the controller to assemble. The tested bank has one Cell, one adjacent Emitter,
four Capacitors and four Turbochargers, enclosed by Casing/PORT components; it
holds15MHE with default settings. Power enters only actual PORT cells. Shift-
right-click with an empty hand pauses/resumes the bank. Keep the beam clear:
it spends electricity even when obstructed and can damage weak blocks/entities
unless the separate server toggles disable those effects.

For the tested setup, aim two banks toward the vessel from13blocks north/south
of its core, at core+3Y. Supply a real empty capsule and1000mB each of deuterium
and tritium to the passive Pellet Press. It needs no FE. Load its earned pellet
into a fresh vessel slot, supply cold sodium through a real vessel port, and
power the lasers. A cooled reaction with at least 50 million TU/t of fusion
heating generates **1 trillion FE/t**. Two 15-million-FE laser pulses on a
fresh D–T pellet reach that rating. Connect native HBM cable below the formed
core and supply enough demand to sustain full output. The port is output-only
and buffers up to 2 trillion FE. The heat gauge tooltip shows generation and
stored FE.

The reaction also heats the coolant and produces stellar flux. Route hot
sodium through a Heat Exchanger, Boiler, Turbine and Condenser to recover
coolant and secondary electricity.

Output backpressure and recovery preserve fuel, fluids and paid work. Spent
pellets have an actual PUREX recovery recipe. These machines and filled pellets
are protected against ProjectE state resets; empty capsules remain ordinary
materials. The [source audit](FUSION_PORT_AUDIT.md#icf-implementation-boundary)
records remaining vessel-material, discovery and graded-bedrock requirements.

### Ordinary soot bootstrap and early lasers

Build an Ashpit (3×3×1) and place an Industrial Chimney (3×3×23) directly on its
center. Feed an explicit HBM smoke duct into a horizontal base port. A heat-fed
Combination Oven produces12mB smoke per20 active paid processing ticks, with a
50mB buffer; idle ticks and old fluid-input compatibility recipes produce none.
Keep the Heat Exchanger's3×3 footprint clear of the Ashpit: use at least one
duct between the chimney base and oven rather than overlapping their bases.

Every8000mB captured smoke yields one soot **and** four fly ash. All five ash
slots are output-only. Unload both products: a full drawer stops capture rather
than voiding one coproduct. Without an Ashpit the chimney only vents. Both
machines are passive and need no FE. Residues and the partial20-tick producer
clock persist. Global pollution and its former hazards remain absent.

Previously placed registry-only chimney or Solidifier stubs do not acquire
occupied structure cells automatically. Replace those blocks with the new
multiblock item in clear space; existing buildings are not overwritten on load.

This is slow at original balance: one CFT needs16soot; the first four CFT for
the electric Pyro Oven need512000mB smoke. One continuously working Combination
Oven takes about11.85hours for that amount, or use parallel ovens. The recipe
graph does not model throughput and does not make this a free source.

For a simpler optical start, each sealed bank can instead have one Cell, one
Emitter, four Capacitors and **no** Turbochargers. Two such banks hold10MHE
combined at default settings, enough to ignite a fresh hydrogen/deuterium pellet.
They do not need DNT-dependent turbo parts. This operating test is not proof
that every vessel material can already be obtained in survival.

### Solidifier and genuine vessel alloy

The restored Solidifier is3×3×4, with a top port, four middle-height side ports
and a bottom core port. Supply fluid and electricity through these actual ports;
it stores24000mB and100000HE. Its five machine slots are output, battery, two
upgrades and fluid identifier. Automation extracts output only. Speed and Power
upgrades work up to level3; baseline processing is100ticks×250HE.

One1000mB batch of actual WATZ fluid produces one WATZ-mud ingot. Feed that
earned ingot and two magnetized-tungsten ingots through the Crucible to obtain
three ingots' worth of CMB. The genuine CMB cast plate uses two ingots. Existing
`combine_steel_ingot` is CMB, not Durasteel. This repairs vessel construction
without replacing radioactive mud with ordinary dirt or a cheap chemical recipe.

JEI now shows twenty static recipes and27 source fuel rules. Fuel mB depends
on the fluid's actual thermal trait; read the current displayed quantity instead
of assuming a fixed Balefire recipe. Invalid configured quantities are disabled,
not replaced with cheap fuel. Normal/Balefire outputs burn3200/32000ticks in
vanilla furnaces; Balefire retains its explicit radiation warning.

The source125mB mercury output is the FULL Mercury Drop, not the Tiny Drop;
nine tiny drops pack into one full drop. SLOP250mB produces Oil Sand, which
falls like sand. Distinct tar variants keep their original identities. Mix one
CRUDE/CRACK/COAL/WOOD tar with no input fluid to obtain50mB bitumen for1000HE.
The Chemical Plant accepts16OilSand+1tar for16sand+1000bitumen, costing20000HE.
Paraffin is not ANY_TAR. Natural Oil Sand deposits and some upstream source-fluid
chains remain unported even though their machine rows work.

Recovery pauses work and allows safe fluid extraction; changing a fluid
identifier never erases a filled tank. Changing a dynamic fuel's heat definition
invalidates its old paid progress without refunding electricity. The current
graph reaches the vessel, stellar flux and Heavy Duty Element, but a full
fresh-world survival run and Gerald discovery remain separate.

### Oil acquisition and the Catalytic Cracker

Canonical Steel Scaffolds now craft eight from the original seven-steel pattern.
Previously published decorative scaffolds remain separate world blocks; the
recipe book/JEI exposes lossless one-to-one conversion in either direction.
The Cracker construction bill is16canonical scaffolds,24modern steel shells,
12Desh and4niobium,200Assembler ticks at100HE/t. The shell count preserves
the original six four-ingot shells instead of undercharging modern one-ingot
shells. Its existing `cracking_tower` block ID is unchanged.

Place its core with room for the displayed compound body:368occupied cells,
15high, within the rotated6×7footprint. Its eight outward base fluid ports are
functional; ordinary casing is not a port. The machine consumes steam, not FE.
Use an HBM fluid identifier or its selector to choose the feed. Empty tanks may
retarget; recovery pauses cracking and lets you drain retained inputs/outputs.
The upper source body remains interactable from its actual owned parts.

For example,1000mB crude oil plus2000mB HBM STEAM through actual fluid ports
yields800cracked oil,200petroleum and20spent steam. The rate is at most two
100mB-feed transactions per five world ticks, and any blocked coproduct halts
the whole batch. Feed200cracked oil plus25000HE to the Solidifier for one
CRACK tar. Four tar can feed the real Pyro soot recipe, providing an alternative
to the slower chimney-only soot bootstrap. Do not infer electrical output from
the Cracker or substitute an unrelated chemical-gas steam automatically.

The Combination Oven also restores wood-oil acquisition: one log plus20000
thermal work yields one charcoal and250mB WOODOIL; a sapling yields one Wood
Ash and50mB at the same thermal cost. Four paid logs supply1000mB for one WOOD
tar. This is thermal work through a real heat source, not a guessed FE recipe.

For Balefire fluid, the Chemical Plant consumes one genuine Balefire Shard
and6000kerosene over100ticks at10000HE/t, retaining both returned powder1
and8000Balefire. Supply electricity continuously; the existing capacity policy
can expand for the selected recipe. Both coproducts need output room. The
Solidifier's trait-derived fuel quantity is shown in JEI, not the obsolete
constant250mB recipe. Balefire fuel retains its explicit radiation warning.

Old placed counter-only Cracker stubs do not automatically rebuild over nearby
structures: replace them to form the restored body. The Coker,
wood-briquette form and some other raw-fluid acquisition remain separate work.

### Catalytic Reformer

Craft the reusable Catalytic Converter from six PC/PVC hard-plastic ingots,
two cobalt dust and one elemental bismuth/arsenic (`PCP / PBP / PCP`). Ordinary
polymer, rubber and bismoid bronze are not substitutes. Assemble the Reformer
from18steel casts,8copper plates,8niobium,4TC/CDA ingots,12shells,24pipes,
one motor and one Bismoid circuit,200ticks at100HE/t. The72steel-ingot total
preserves the original casts/shells/pipes despite different modern mold yields.

Place its seven-high85-cell body with room for the rotated5×3base. Feed fluids
and FE/native HE through the six marked horizontal base ports; cables on ordinary
casing do not work. Forge Energy is1FE=1HE at the boundary; Mekanism performs
its own Joule conversion. Inventory automation uses the core underside, not the
fluid/power proxies. Install the converter in the authored slot above the gauges.

Select the feed with an HBM fluid identifier or GUI selector. Every whole batch
uses100mB and20000HE, at most once per world tick. For example,1000naphtha
and200000HE yield500reformate,150petroleum and100hydrogen. All three outputs
must have room; the catalyst is retained. The bank holds1MHE, the feed64000mB,
and each output24000mB. It requires neither heat nor steam.

Use the original input-container pair to empty a full portable barrel; its empty
remainder can be moved to an output-container pair to recover a full16k product
barrel. Smaller amounts can be extracted through the physical ports. Recovery
pauses work and makes the retained feed drainable too. A filled tank cannot be
retagged to another feed; recover it first. Native compressed fluid must remain
at its real pressure and cannot be exported as ordinary Forge fluid.

Old placed Reformer stubs are not automatically rebuilt over adjacent buildings;
replace them to form the correct compound body. Their original six inventory
slots and legitimate stored energy are preserved on save migration. Some raw
feed acquisition, the Coker, recipe-file tuning and optional joke rendering remain
separate port work; nine working machine recipes do not prove full mod parity.

### Thermal Coker and the remaining Reformer feed routes

The restored heat-driven Coker and original egg/fish/sunflower Mixer recipes
now provide genuine coker-naphtha and cholesterol acquisition. See [Coker guide](COKER.md)
for construction, four dual-face ports, real heat sources,20000TU work, paired
products, petroleum-coke fuel and safe recovery. The Coker has no FE interface.
Ten other upstream Coker feed routes remain outside the current clean graph;
this does not imply every original oil-processing facility is complete.
