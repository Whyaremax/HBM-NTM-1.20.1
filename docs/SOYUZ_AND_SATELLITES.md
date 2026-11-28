# Soyuz, satellites, and orbital payloads

The Soyuz slice is a server-authoritative launch and orbital system rather than
a collection of decorative registry entries. It includes the launch table,
rocket, lander, Satellite ID Manager, control items, thirteen satellite roles,
cargo flights, mining deliveries, persistent orbital weapons, and landed return
capsules.

## Preparing a launch

The **Soyuz Rail Launch Pad** (`hbm_m:launchpad_soyuz`) is the newer
upstream platform. Craft it in the Assembler and place it with room for
the rails, carriage, and service tower. Its twelve side ports accept
power and propellants. The pad uses **100,000 mB of reformed kerosene
and 100,000 mB of oxygen** per flight. Load the existing Soyuz vehicle
and give the pad a continuous **10,000 FE/t** supply while the carriage,
rotor, and struts position the rocket and the pad fuels it. Press Launch
once its GUI shows Ready. Cargo mode requires a loaded cargo stack and
a ready designator.

The original **Soyuz Launch Platform** (`hbm_m:soyuz_launcher`) keeps
its existing fuel bill and launch sequence. Both pads use the same
satellites and persistent flight and landing system. Upstream
Redstone-over-Radio commands require the legacy radio subsystem and
are outside this pad port.

The Missiles creative tab exposes the functional `hbm_m:soyuz_launcher`, the
`hbm_m:deco_soyuz_rocket` item under the clearer name “Soyuz Launch Vehicle,”
the lander, return capsule, satellite dock, all thirteen finished satellite
payload items, and their frequency/control tools. Blueprints therefore no
longer lead to registered-but-undiscoverable launch content during testing.

Every payload and infrastructure item has a resolved HBM machine recipe. Five
legacy payloads use the arc welder; later payloads and the launch infrastructure
use the assembler. Forge material tags permit intended substitutes while the
bundled recipes always resolve with HBM or vanilla materials.

Use the Satellite ID Manager before launch:

- slot 2 assigns one unused frequency from `0` through `99999` to a newly
  inserted frequency-bearing item;
- slots 0 and 1 copy the source frequency to a designator, status interface,
  mining-dock chip, or another satellite control;
- sneak-right-click increments a frequency as a manual fallback.

Satellite mode requires a Soyuz rocket, one valid payload, 750,000 FE/HE,
128,000 mB of kerosene, and 128,000 mB of oxygen. New satellites use a free
frequency. 0G Assembler modules and kits use an existing Science Probe frequency.
The lunar miner and Horizons/Gerald additionally require a Soyuz lander. Launch
resources are consumed together only after the fully configured entity is
accepted by the server.

The rocket accelerates to deployment altitude with synchronized exhaust,
lighting, audio, and a moving chunk ticket. Orbit admission uses a deployment
UUID, so reloading or reconstructing one flight cannot deploy its payload twice.
If another launch claims the frequency during ascent, the rejected payload is
returned to the launch site in a normal cargo capsule instead of being deleted.

## Satellite catalog

Orbital saves use stable versioned resource IDs rather than Java class-list
indices. The published payload item IDs remain intact.

| Orbital role | Payload item | Coordinate/status behavior |
| --- | --- | --- |
| Mapper | `hbm_m:sat_mapper` | Reports surface height, biome, and sky-visible players within 250 blocks |
| Depth scanner | `hbm_m:sat_depth_scanner` | Performs a bounded nine-column `forge:ores` survey |
| Radar | `hbm_m:sat_radar` | Finds up to 256 HBM radar-detectable entities in a 1,000-block area |
| Death Ray | `hbm_m:sat_laser` | Persistent warning beam, then a large no-fallout orbital strike |
| Resonator | `hbm_m:sat_resonator` | Teleports the user to a world-border-checked safe target |
| Relay | `hbm_m:sat_relay` | Broadcasts the sender, dimension, and target coordinates |
| Asteroid miner | `hbm_m:sat_miner` | Supplies asteroid cargo to a matching satellite dock every ten minutes |
| Lunar miner | `hbm_m:sat_lunar_miner` | Lander-required lunar cargo with its own persistent cooldown |
| Horizons/Gerald | `hbm_m:sat_gerald` | Lander-required, one-use falling meteor with a tektite/lava crater |
| Precision laser | `hbm_m:sat_precision_laser` | Five-second-recharge small-area strike |
| Detector | `hbm_m:sat_detector` | Reports HBM chunk radiation at the target |
| Ray scanner | `hbm_m:sat_ray_scan` | Reports target block identity and light emission |
| Science package | `hbm_m:sat_science` | Surveys terrain and hosts 0G Assembler modules and kits |

The coordinate designator raycasts up to 300 blocks and invokes only the
satellite on its matching frequency. The handheld status interface reports the
connected stable type plus weapon cooldown, miner delivery timer, Gerald use
state, or the last utility target.

Permission-level-2 administrators can inspect or recover the orbital map with
`/hbm satellite list`, `/hbm satellite remove <frequency>`, and `/hbm satellite
orbit` while holding a payload. The legacy `/ntmsatellites
list|descend|orbit` spelling remains an alias for existing scripts.

## 0G assembly

1. Launch an **Orbital Science Probe** in Soyuz Satellite mode. Keep a chip on
   its frequency so you can copy it in the Satellite ID Manager.
2. Make a **Space Laboratory – 0G Assembler** and an **Orbital Assembly: Crystal
   Circuit Kit** in the Assembler. Copy the probe frequency onto both and
   launch each in the satellite slot. The probe can queue kits before an
   assembler arrives.
3. Put a chip on the same frequency in a **Cargo Landing Pad**. Each kit yields
   one Crystal Circuit after three minutes of server tick time with one
   module. Two modules cut assembly time to 90 seconds. The next kit starts
   after the pad accepts the previous circuit. A full pad leaves it in orbit.

A matching **Satellite Control Interface** shows the installed modules, queue
and time remaining. The pad puts deliveries directly into its output slots for
manual collection or automation. The ground soldering recipe for Crystal
Circuits is also available.

## Orbital weapons

Death Ray and precision-laser actions are controlled by the server. Their
warning state is stored in overworld saved data with dimension, target, radius,
remaining charge time, and a deterministic strike UUID. The warning owns a
temporary region ticket, emits server particles, and releases the ticket on
completion or cancellation. On completion it submits that same UUID to the
shared resumable explosion service, preventing duplicate craters after restart.

Default Death Ray values are a 40-block radius, five-minute cooldown, and a
60-tick visible warning. The precision laser defaults to radius 5 and a
five-second cooldown. Neither silently adds fallout, radiation, or EMP. Both
obey `enableOrbitalWeapons`, `maxWeaponRadius`, `explosionWorkBudget`, and
`explosionTickTimeMs`; their individual radii, cooldowns, and warning duration
are live server settings.

Horizons retains its one-use falling meteor and mushroom-cloud presentation.
Its old accelerating blast entity is now only a save-migration shell. New and
recovered impacts submit a clamped `hbm_m:orbital_horizons` job to the shared
service. A two-dimensional persisted surface cursor builds the characteristic
raised tektite ring and lava bowl without scanning a radius-600 cube or freezing
one server tick.

## Cargo and mining returns

Cargo mode accepts a ready coordinate designator and up to eighteen item stacks.
It uses 750,000 FE/HE and equal amounts of kerosene and oxygen according to
`min(5000 + horizontal distance, 128000)` mB. At altitude, the Soyuz creates a
chunk-safe return capsule over the target.

On touchdown the entity atomically becomes `hbm_m:soyuz_capsule`, preserving the
eighteen cargo slots and returning one `hbm_m:deco_soyuz_rocket` in slot 19. The
capsule inventory survives save/reload, opens the legacy-layout GUI, exposes the
Forge item-handler capability for hoppers and mod logistics, and drops all
contents when broken. If placement is impossible, cargo and rocket fall back to
normal item entities rather than being lost.

Asteroid and lunar mining satellites instead deliver to `hbm_m:sat_dock` when
its frequency chip matches. The dock has fifteen output-only slots, exposes
normal item automation, verifies the complete delivery fits before claiming the
ten-minute cooldown, and never partially consumes a delivery.

## Power, fluids, ProjectE, and reload safety

The launcher receives power through the same sided Forge Energy capability as
other HBM machines. FE/RF cables, Joule/FE converters, and Mekanism Universal
Cables can power it; a dedicated-server compatibility profile verifies a real
Mekanism cable delivering converted Joules to the launcher. Kerosene and oxygen
use the Forge fluid-handler capability.

Frequency-bearing payloads and controls are always tagged out of ProjectE EMC
mapping because an EMC conversion would erase orbital identity stored in NBT.
ProjectE still maps eligible deterministic machine steps used to build Soyuz
infrastructure according to the configured compatibility policy. Recipe reloads
retain the normal HBM resource-ID/fingerprint contract, so a changed machine
recipe cancels safely before inputs are consumed.

## Acceptance evidence

The required Forge GameTests cover all thirteen stable satellite types and old
Gerald-save migration, every payload/control/infrastructure machine recipe,
Death Ray warning and bounded delivery, Horizons migration to the surface job,
atomic FE/kerosene/oxygen launch consumption, mining-dock cooldown and
automation, cargo touchdown/inventory/rocket recovery, and the ProjectE NBT
boundary. The optional-mod profile additionally powers a real Soyuz launcher
through a Mekanism Universal Cable.

The two-process dedicated-server restart test persists and reconstructs a
Soyuz ascent alongside its orbital satellite and an active Death Ray warning,
then verifies exactly one entity/strike/job continues. The headed-client smoke
test renders all thirteen payload items, the synchronized launch table, and a
real launched Soyuz entity, then opens both the launcher and landed cargo-capsule
GUIs through normal player interaction.
