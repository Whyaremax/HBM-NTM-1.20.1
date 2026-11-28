# Standard Compressor

`hbm_m:compressor` now represents the operating original Standard Compressor,
not a decorative registry entry. Its source compound body occupies60 cells
(59 parts plus controller), rises nine blocks and has three outward base ports:
left, right and rear. The original fan, piston and piston-return sound are
retained. The separate original Compact Compressor is not included in this slice.
Previously placed inert placeholder compressors may need breaking and replacing
to form the new body. Existing structures are not overwritten during chunk load.

## Construction and operation

Use the existing published assembler recipe/template `compressor`. It consumes
12 modern cast-steel plates,8 steel shells,4 copper plates,3 motors and1 analog
circuit in200 ticks at100HE/t. This restores the original32-ingot steel bill:
eight original cast plates represented24 ingots, and two original shells eight
ingots. Modern cast plates represent two ingots and shells one, so the previous
8+2 counts had underpriced the machine.

The machine holds100,000HE and has two16,000mB tanks. Feed external Forge Energy
or native HBM energy through the physical ports. The four machine slots are
fluid identifier, battery and two upgrade slots; the source also permits a
compatible upgrade in the battery position. Choose input pressure0 through4
with the GUI controls. Pressure5 may be produced, not selected as a further
compression input.

Normal work costs2,500HE/t. Exactly that amount is sufficient for a tick; the
source's strict-greater-than check is not reproduced. Missing power, output
backpressure and recovery pause retain paid progress. Changing the actual
input/recipe or installed upgrade levels restarts the cycle without consuming
fluid or refunding spent energy, preventing one upgrade set from benefiting
multiple machines simultaneously.

## Original operations

| Input | Output | Ticks | Base HE |
|---|---|---:|---:|
|2,000mB petroleum P0|2,000mB petroleum P1|20|50,000|
|2,000mB petroleum P1|1,000mB LPG P0|20|50,000|
|1,000mB blood P3|250mB heavy oil P0|200|500,000|
|1,000mB perfluoromethyl P0|1,000mB perfluoromethyl P1|50|125,000|
|1,000mB perfluoromethyl P1|1,000mB cold perfluoromethyl P0|50|125,000|

Other registered, nonempty source fluids use generic1,000mB-to-1,000mB
compression to the next pressure in100ticks. Custom rows override that default.
Generic SPEED levels0/1/2/3 take100/60/20/10ticks. Custom recipe duration is
divided by `(speed+1)`. POWER divides the base per-tick cost by `(level+1)`;
OVERDRIVE further divides duration by `(level+1)` and multiplies cost by
`(2×level+1)`. Duration is at least one tick; source caps are SPEED3, POWER3,
OVERDRIVE9. Counts, pressure, duration and upgrade snapshots are validated.

JEI includes all valid fluid/pressure operations, not only the five special
examples. Pressure is part of native ingredient identity. Ordinary Forge fluid
focus is an alias only for P0, never a way to substitute P0 for P1.

## Actual cryogenic coolant loop

Use two compressors. Select normal perfluoromethyl in each, configure the first
for input P0 and the second for input P1, then connect their physical ports with
native HBM ducts colored for perfluoromethyl. Those ducts already carry separate
pressure channels; they do not need an invented pressure-selector setting.
Feed normal perfluoromethyl from the existing Chemical Plant recipe. The two
passes consume250,000HE and produce1,000mB cold fluid at P0.

Cold coolant and normal fluid can enter/leave standard Forge tanks and compatible
external pipes. Intermediate P1 cannot: Forge `FluidStack` has no pressure
coordinate. The port and raw tank view must not advertise compressed contents
as P0, and both typed/untyped Forge extraction reject them. Native handoff
preserves actual pressure and volume. This is an explicit safety boundary, not
a missing EMC value or a reason to add a fake cold-fluid crafting recipe.

The native receiver path now has a pressure-aware insertion method rather than
using Forge's P0-only fill. Invalid endpoint pressure ranges cannot index past
the network, and transfer/subscription helpers do not force unloaded neighboring
chunks into memory.

## Recovery and saves

Recovery pause permits recovering the input as well as the output, at each
tank's real pressure. Drain the old contents before changing a setting that
would relabel retained fluid. A full wrong output stops work instead of being
silently conformed or voided.

Breaking the machine returns one portable machine containing fluid/pressure
buffers and drops item inventory once. Stored power and transferable paid work
are not copied into that item. Portable compressors have explicit zero-EMC
protection under active HBM ProjectE policies; no positive finished-machine or
compressed-fluid price anchor is added.

Versioned saves validate the latched recipe, upgrade snapshot, duration and
cost. Unsupported future versions stop processing and retain recoverable
contents. Oversized saved fluid buffers remain recoverable without expanding
the machine's source capacity or creating free work. Valid paid49/50 progress
and actual P1 buffers must survive a real two-JVM restart.

## Fusion boundary

This restores a mandatory cooling foundation, **not the fusion reactor itself**.
The actual torus, physical BSCCO construction, ignition/plasma network, fusion
boiler and further devices remain governed by the
[source-backed fusion port audit](FUSION_PORT_AUDIT.md). A cold-fluid registry
entry or dependency path is not evidence of a functioning torus.

Completed validation and the release artifact are recorded in `RECIPE_AUDIT.md`.
Graph reachability, dedicated-server checks, real client behavior and full
manual survival remain separate evidence.
