# Ballistic missiles and custom assembly

This slice covers the 1.7.10 ballistic-missile ecosystem: fixed missiles,
custom missile parts and assembly, launch pads, target designators, persistent
flight, radar tracking, anti-ballistic interception, survival recipes, and
client rendering. Soyuz/satellite launch vehicles are documented in
[Soyuz, satellites, and orbital payloads](SOYUZ_AND_SATELLITES.md); handheld and
artillery rockets remain separate roadmap slices.

## Fixed missile catalog

Launch pads accept 30 registered missile item IDs: the 29 legacy ballistic
items plus the published modernized `hbm_m:missile_abm` compatibility alias.
`hbm_m:missile_abm` and canonical `hbm_m:missile_anti_ballistic` create the
same interceptor entity.

| Family | Item IDs | Legacy behavior retained |
| --- | --- | --- |
| Test and interceptor | `missile_test`, `missile_anti_ballistic`, `missile_abm` | Test payload and radar-visible ABM interception |
| Tier 0 | `missile_micro`, `missile_schrabidium`, `missile_bhole`, `missile_taint`, `missile_emp` | Micro explosive, exotic blast, black hole, taint spread, and EMP |
| Tier 1 | `missile_generic`, `missile_incendiary`, `missile_cluster`, `missile_buster`, `missile_decoy`, `missile_stealth` | Conventional, fire, cluster, penetrator, decoy, and radar-stealth roles |
| Tier 2 | `missile_strong`, `missile_incendiary_strong`, `missile_cluster_strong`, `missile_buster_strong`, `missile_emp_strong` | Larger conventional, fire, cluster, penetrator, and EMP profiles |
| Tier 3 | `missile_burst`, `missile_inferno`, `missile_rain`, `missile_drill`, `missile_shuttle` | Large blast, fire, submunition rain, deep penetrator, and shuttle payload |
| Tier 4 | `missile_nuclear`, `missile_nuclear_cluster`, `missile_volcano`, `missile_doomsday`, `missile_doomsday_rusted` | Nuclear, nuclear cluster, volcano, and doomsday profiles; rusted remains a deliberately non-launchable display variant |
| Custom | `missile_custom` | Versioned five-part payload assembled from the 122-part catalog |

Every fixed item has a survival machine recipe, an entity mapping, an inventory
model, a launch-pad model, and a world entity renderer. Common copper and iron
plates use Forge recipe tags with HBM ingredients as the built-in fallback.
Those tags provide interchangeability only and never transfer HBM hazards.

## Custom missile data

The built-in format-version-1 catalog in
`data/hbm_m/hbm_missile_parts/*.json` contains exactly 122 legacy parts:

- five guidance chips;
- warheads with conventional, incendiary, buster, cloud/cluster, taint,
  nuclear, N-squared, Balefire, Boxcar, and turbine payload identities;
- diameter-10/15/20 fuselages and adapters with solid, kerosene, hydrogen,
  xenon, or Balefire fuel;
- stability sections and fins;
- matching thrusters with consumption, lift, and health values.

Definitions declare connector sizes, fuel, capacity/consumption, lift, weight,
strength, accuracy, health, rarity, and render identity. Resource reload rejects
unknown versions and invalid shapes rather than keeping a partially valid
catalog. The five chips use flat inventory art; the remaining 117 parts use the
restored legacy multipart geometry and textures.

The missile assembly machine has chip, warhead, fuselage, optional fins,
thruster, and output slots. The server validates part types, connector sizes,
warhead lift, fuel compatibility, and the resulting flight statistics. A build
takes 200 ticks and 5,000 FE/HE. Inputs are consumed together only after the
build completes, and the validated format-version-1 component IDs are written
to the output stack. Progress, energy, inventory, and the pending build survive
NBT save/reload. Item automation cannot insert a wrong part type or extract an
unfinished input.

The assembler status text names the first missing or incompatible part and
distinguishes waiting for energy from an occupied output. Fins are optional.
For example, L5 guidance, size-15 N², a size-15 solid fuselage and a size-15
solid thruster are a valid combination with the fins slot empty. The screen
shows the full 50,000 FE buffer without signed-short wraparound.

All 122 parts have HBM-only assembler fallback recipes in the
`missile_parts` blueprint pool, so no optional technology mod is required for
survival production.

## Launch and flight contract

The standard launch pad exposes sided Forge Energy, Forge fluid, and item
automation capabilities. A launch requires 75,000 FE/HE, one valid missile,
the correct fuel/oxidizer pair, a ready pad, and a server-owned target. Fixed
solid missiles are pre-fueled; custom solid fuselages consume loaded HBM rocket
fuel. Liquid combinations include ethanol/peroxide, kerosene/peroxide,
kerosene/oxygen, and reformed kerosene/oxygen according to missile type. Both
fluid tanks hold 24,000 mB.

Install the custom missile first so the pad can validate its declared fuel pair.
The item tooltip then names the required pad inputs. `hbm_m:rocket_fuel` is shown
as “Missile Solid Propellant” and is the finished item accepted through the
HBM-owned `hbm_m:missile_solid_fuels` input tag; `hbm_m:solid_fuel` is the
discoverable industrial precursor, not interchangeable finished propellant.
Both appear in the Missiles creative tab.

Liquid input slots accept normal Forge fluid-item capabilities, including
Mekanism Fluid Tanks containing the missile's correct liquid. When a one-item
portable tank contains more than the pad's remaining 24,000 mB capacity, the
pad drains only the amount it can accept and leaves the partially filled tank
in the input slot. It neither moves that tank to the empty-container slot nor
deletes or duplicates the excess fluid.

Liquid amounts and types persist in the pad and sync to its client gauges.
Native HBM ducts and Forge pipes request the installed missile's remaining
fuel demand rather than filling tanks independently of the missile. The
standard pad also shows its loaded versus required solid propellant.
If you swap to a missile that takes different fuel, remove the new missile,
pump the old liquid out with a compatible Forge fluid pipe, then reinstall it.
With any missile installed the fluid output is locked. Changing missile types
does not discard fuel or let one fluid stand in for another.
Update the server and client together for the extra assembler menu fields.

Targets may come from a basic block designator, a 300-block raycast designator,
a manual X/Z designator, a linked radar command, redstone, or the server-side
coordinate launch API. The client can request actions, but it cannot manufacture
fuel, energy, a target, or a valid custom configuration.

Each launch receives a UUID in versioned, dimension-independent saved data.
The missile holds a small moving region ticket and releases it on removal, so
flight continues without nearby clients and does not leak forced chunks. Pose,
target, launch item, custom NBT, and impact state are snapshotted. On restart,
normal entity loading gets first chance; a missing active entity is rebuilt once
from its saved snapshot. Impact is claimed before payload delivery, making a
duplicate entity or recovery race unable to detonate the same missile twice.

All terrain-changing warheads submit work to the same persistent,
tick-budgeted explosion service used by placeable bombs. Nuclear and exotic
effects retain their secondary particles/entities while crater work remains
bounded by `maxWeaponRadius`, `explosionWorkBudget`, and
`explosionTickTimeMs`.

Radar tracking is broadcast from server-owned active flights rather than being
dependent on vanilla client chunk tracking. The ABM ignores stealth missiles
and other ABMs and selects an eligible radar-visible ballistic target.

### Anti-ballistic defense

Load an **Anti-Ballistic Missile** into a standard Launch Pad and supply
75,000 FE/HE. It is pre-fueled and needs no coordinate designator. For a
specific intercept, power a radar at Y=55 or above, use a **Radar Linker** on
the pad, insert it in one of the radar's eight command slots, hover a missile contact and press
the corresponding **1–8** key. The interceptor retains that target across
save/reload; it won't switch to a nearer missile if the selected flight
disappears. An ordinary pad or redstone launch without a selected contact
instead searches for a nearby radar-visible missile. That search has no
friend-or-foe filter.

The Assembler can now make Magnetrons for both radar models from copper
plates and tungsten wire. Craft a Radar Linker from a CRT Display, basic
circuit, and steel plate. A successful intercept cancels the target's flight
before it can deliver its payload; the intercepted missile's normal debris
and the interceptor's conventional blast still occur. Stealth missiles,
orbital strikes, and placeable bombs are not targets for this system.

## Power and ProjectE

FE is the public electrical boundary, so FE/RF cables and converters work
directly. Mekanism Universal Cables use Mekanism's configured Joule-to-FE
conversion and are exercised in a real dedicated-server transfer test.

ProjectE remains optional. `BALANCED` excludes weapons. `PERMISSIVE` maps the
29 deterministic fixed missile outputs and all 122 deterministic part outputs
explicitly listed in `hbm_m:projecte_permissive_emc`. `missile_custom` is always
excluded because its identity and value depend on component NBT; ProjectE's
generic item conversion must never erase that data or create one EMC value for
every configuration.

## Acceptance evidence

The dedicated-server suite verifies the 122 definitions and assembler recipes,
atomic powered custom assembly and NBT resume, all 30 launch mappings, all fixed
survival recipes, real FE/fluid fuel consumption, a custom entity launch,
persistent designator X/Z targeting, persistent flight registration, exactly-once
impact, shared explosion-service delivery, ABM filtering, and the ProjectE
fixed/custom boundary.

The two-process restart test normally saves an in-flight missile, removes its
live entity, starts a second dedicated-server JVM on the same world, and requires
exactly one reconstructed missile with the same UUID and no duplicate payload
job.

The headed-client smoke test bakes all 30 fixed missile models and all 117
physical part models, stages a configured custom missile on a powered and fueled
pad, launches it 500 blocks, observes its synchronized entity and radar track,
and requires the multipart custom renderer to draw it in the world. Its gallery
is written to `run-client-smoke/screenshots/hbm-client-smoke-gallery.png`.
