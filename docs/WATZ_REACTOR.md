# WATZ and Rotary Furnace restoration

This is a working reactor/machine slice, **not complete legacy parity or a
completed survival progression claim**. See the current verification appendix
below for the acceptance layers actually run.

## WATZ construction and operation

The published `hbm_m:watz_powerplant` ID remains the formed controller, not a
cheap standalone generator. Construct the original rounded **7 × 7 × 3** segment:
36 fuel-column blocks, 26 coolers, 48 casing/end blocks and one structure core.
The structure preview shows the exact arrangement. Each end takes four actual
DURA bolts. Empty/unbolted shells cannot operate. Creative pre-bolted parts do
not manufacture paid bolts when dismantled.

Stack segments directly on one another. Place the two-high WATZ pump three
blocks above the highest core and power its top with redstone (core + five).
There is no invented GUI power switch. Removing the pump's signal stops fission;
cooling and residual heat loss continue. Heat alone does not invent a meltdown
that the original did not have.

Each segment holds 24 individual pellets. Its 64,000 mB cold coolant, hot coolant
and mud buffers pool with contiguous loaded segments. The source heat, neutron
feedback, burnup curves and depleted-pellet gravity are retained. Cooling uses
the actual coolant's first heating step and 20 percent of available heat,
followed by the original one-percent heat loss. Incompatible retained fluids
remain recoverable; a full/wrong hot tank stops cooling, not the reaction.

WATZ makes **hot coolant, not FE**. Use the real Heat Exchanger, an Industrial
Boiler with vanilla water and a steam turbine for electrical output. Electrical
export uses ordinary Forge Energy; no direct Mekanism/Joules dependency is
required. Do not connect electrical cable to WATZ expecting an electrical
generator capability.

The inventory lock records the pellet kinds actually installed, not an
unvalidated client assertion. Automation inserts fresh pellets and extracts
spent ones. Safely cool and switch off before manually recovering fresh fuel
or dismantling. A detached core preserves retained fluid state in its dropped
core item; with either active HBM ProjectE integration policy, transmutation
of stateful cores/controllers and fuel is disabled. OFF publishes no HBM mappings.
Installed fuel does not radiate from an imaginary player inventory.

## Failure and cleanup

Pump off and waste extraction are safety controls. If positive waste production
overflows actual compatible capacity, the **highest segment and pump** eject;
lower segments and their fuel remain. Unsafe dismantling claims the clicked
segment. It does not refund fuel/components from an already claimed failure.

The reaction first enters versioned saved data. A shared per-server work budget
commits its captured wreck and actual flowing mud only when all required chunks
are loaded. It does not force neighboring terrain. Effects and product cursors
are persisted separately; completed/cancelled UUIDs cannot replay. The shared
explosion service handles damage, and the original RBMK explosion sound is
played once. This is not a weapon flash/nuclear-winter event.

Use permission-level-two `/hbm radiation jobs list` and
`/hbm radiation jobs cancel <uuid>` for pending WATZ incidents, as for PWR and
weapon jobs. Cancellation stops remaining work; it does not rewind products
already committed. The normal area/chunk radiation cleanup commands clear
contamination. Mud is a real nonrenewable viscous fluid, removable with a
bucket, rather than an unbreakable aftermath placeholder.

Visible mud can damage unprotected entities and corrode adjacent vanilla
construction. Full hazmat prevents its contact damage. Ordinary HBM materials
and third-party tag members do not inherit this spill hazard. No global
pollution/coal-dust/lead-poisoning system is reintroduced. Server controls:

- `watzIncidentWorkBudget`: default 64, bounded 1–4096 checks/writes per tick.
- `watzMudCorrosion`: local spill corrosion on/off.
- Existing toxic-gas/spill and radiation category toggles remain independent.

## Fuel and progression boundaries

Twelve source pellet families have distinct fresh/spent identities and bounded
500-million-unit yield: SCHRABIDIUM, HES, MES, LES, HEN, MEU, MEP, LEAD, BORON,
DU, NQD and NQR. Lead/boron are nonradioactive absorbers, not passive fission
sources; they still deplete when absorbing flux. Quantity and emissions apply only to
explicit HBM-owned emitting items, never Forge recipe tags. NQD/NQR require
optional external Naquadah/Naquadria material tags in survival; empty tags do
not create barrier-icon recipes. Their admin items remain usable for tests.

PUREX recovery follows the source pellet table. Optional output tags resolve
against Forge's pending bindings to one deterministic concrete output before
network transmission. Malformed/empty required outputs fail closed. Installed
or partially consumed pellets cannot become free fresh fuel through ProjectE.

Bolts use the published `crafting/bolt_highspeed_steel` recipe ID, now producing
canonical DURA bolts. Old item IDs/stock remain usable through lossless 1:1
compatibility conversions; two identical material patterns no longer compete
for different bolt outputs.

The follow-up [bedrock-processing slice](BEDROCK_PROCESSING.md) restores the
density-driven Slopper, reachable negative-Y drilling, typed fragments and
terminal recovery needed by the chlorine/PVC chain. The earlier description
"JSON-only Slopper" was inaccurate: it already contained partial NBT handling;
drill reach, density scaling, fragment yields and missing terminal routes were
also real blockers. Borax now has actual configured Overworld generation.
Neither chlorine nor a finished pump is added as a free audit source. A complete
manual HBM-only WATZ survival playthrough remains a separate acceptance gate.

## Rotary Furnace

`hbm_m:rotary_furnace` now forms its 75-cell **5 × 3 × 5** body and processes the
twelve original source rows using solid fuel and low-pressure steam, **not FE**.
Build it through the tier-two anvil using eight stone bricks, sixteen firebricks,
four iron ingots and eight copper plates. The source Saturnite route supplies
the real molten metal required for WATZ construction, without a substitute
finished-ingot chemical recipe.

It retains a 16,000 mB auxiliary-fluid tank, 12,000 mB steam tank, 120 mB spent
steam tank and 144,000-unit molten buffer. Drain spent steam; backpressure and
wrong solvent pause work without voiding material or spending hidden fuel.
Recovery mode permits emptying retained wrong fluids before changing selection.
Steam compression retains its exact 100:1 remainder across saves; work is
integer half-tick units, avoiding an extra charge from floating-point rounding.

Place a compatible Foundry Basin below the actual side spout and cast the real
molten output. There is no instant-ingot output bridge. Source coke/typed iron
fragment routes are conditional on actual available tag members, not aliases
that pretend generic bedrock fragments are iron. Source silicon **solid-mode**
Arc Furnace recipes are restored separately; their original liquid mode was
an alternative, not an omitted simultaneous coproduct.

Copper ingots from `forge:ingots/copper` now have the original one-ingot to
one-HBM-dust shredding route. Vanilla copper was absent from the generated metal
enum loop, leaving its ingot-to-dust step missing even though raw-ore processing
existed. This is a real powered recipe, not a positive finished-item EMC anchor.

## ProjectE policy and persisted mapper switches

PERMISSIVE composes the actual Rotary solid/solvent bill with real reusable-mold
casting using exact integer material batches. Utility heat/steam do not invent
extra product value; actual coal used as a recipe reagent remains in the bill.
Stateful fuel, cores and mud buckets have explicit zero-EMC opt-outs as well as
the HBM mapper exclusion tag. BALANCED does not acquire the Rotary alloy bridge.

ProjectE independently persists mapper enable flags in
`config/ProjectE/mapping.toml`. HBM policy changes never override an explicit
ProjectE disable. If an older build first ran under OFF/BALANCED and wrote
`HBMModernizedRotaryCasting = false`, enable that mapper there before testing
PERMISSIVE. The same distinction applies to the other HBM mapper switches.
New mapper defaults now indicate dependency availability; conversion callbacks
independently enforce the selected HBM policy, including OFF for ordinary
machine recipes. No player configuration is automatically rewritten.

Formed WATZ components pass real skylight through their hidden assembly cells,
matching the original non-opaque structure. Unassembled materials regain normal
opacity; collision remains solid, and neither state emits fake light. The
renderer still uses actual world light and the unchanged original texture.

## Verification

Source, server, client, ProjectE/Mekanism, save/restart and release-artifact
verification are recorded in the accompanying `RECIPE_AUDIT.md` update after
the relevant gates finish. A green compiler is not manual survival, shader,
native Windows or arbitrary-modpack acceptance. The parity ledger deliberately
keeps WATZ and Rotary marked partial while these boundaries remain.
