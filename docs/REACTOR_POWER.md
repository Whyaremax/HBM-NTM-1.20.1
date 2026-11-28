# Reactor power paths and verification scope

Forge 1.20.1 only. This describes the current implementation, not a claim that
every legacy reactor, recipe chain, or survival playthrough is complete.
The full headless and graphical reactor-power gates passed on 2026-11-17.
A test class or a `*_PASS` log statement in source is not by itself a passing
test receipt; actual run records are listed below.

## Which machine actually produces electricity?

| Family | Implemented heat/material path | Electrical endpoint | Important boundary |
|---|---|---|---|
| RBMK | Fuel/neutrons → rod/core/hull/column heat → RBMK Boiler, or RBMK Heater using the selected fluid's first heating step | Steam Turbine; the columns themselves export no FE | Covers, controlled neutron geometry, coolant and steam backpressure matter. ReaSim is not the default path. |
| PWR | Fuel assemblies → core/hull heat → cold/hot primary coolant → external Heat Exchanger → Industrial Boiler + water → steam | Steam Turbine | Controller and access ports are one primary-fluid store, not separate generators. See [PWR facility guide](PWR_REACTOR.md). |
| ZIRNOX | Rods + water + CO₂ → superhot steam | Turbine configured for superhot steam; retain its hot-steam coproduct, then use further stages if desired | Requires its formed vessel/owned ports. CO₂ affects pressure and efficiency; neither a bare controller nor an orphaned port is an operating reactor. |
| WATZ | Pellets + active pump → heat → hot primary coolant, with waste mud | External Heat Exchanger → Industrial Boiler → turbine | No direct FE capability. Stopping the pump stops fission, not all residual cooling. See [WATZ guide](WATZ_REACTOR.md). |
| Fusion Torus | Paid ignition/solenoid energy + fuels → transient plasma → Fusion Boiler + water → superhot steam | Turbine, or the separate cooled MHD generator | The MHD generator can produce up to 20 trillion FE/t. Ignition and plasma pulses expire after use. [Fusion guide](FUSION_REACTOR.md) |
| ITER | Charges from the power grid before manual startup | Direct electricity through the same connection | Startup spends 15 trillion FE. Running output is 50 billion FE/t. [ITER controls](FUSION_REACTOR.md#iter) |
| ICF | Paid physical laser output + pellet → vessel heat → hot selected coolant (sodium by default) | Up to 1 trillion FE/t from the bottom core port, plus optional steam turbine output | The core port is output-only. Generation requires a fresh pellet reaction and coolant conversion in the same tick. |
| Dark Fusion Core | Paid emitter beam + two fuels → stabilized reaction → aligned receiver | Up to 1 quadrillion FE/t gross | Ignition spends 400 trillion FE, then the emitter and stabilizer together draw 100 trillion FE/t. [DFC controls](FUSION_REACTOR.md#dark-fusion-core) |
| Research | Fuel plates + neutron diffusion → irradiation products/gas; pool water removes heat | None | Intentionally an irradiation/progression reactor, not a steam or electrical generator. See [research fuel progression](RESEARCH_FUEL_PROGRESSION.md). |

Compatible FE cables can extract from the electrical endpoint, not from any
block with “reactor” in its name. `enableExternalEnergy` controls the standard
FE bridge; `externalEnergyTransferLimit` bounds each external transfer call.
Native HBM energy remains a separate interface to the same machine balance.
Mekanism integration through FE does not require a second invented Joules
store; support for every third-party cable or energy API is not implied.

## RBMK starter and the restored Heater

For a conservative test facility, use two internally moderated LEU-235 fuel
columns with a manual control column between them. Put the Boiler or Heater
beside that control column so heat has a physical route to it. Leave four
vertical blocks clear per column, load real fuel and fit covers. Start with
controls inserted, supply coolant, connect the full output chain, then withdraw
gradually. The natural-power fixture requests only 10% withdrawal.

The two conversion columns are different:

- The RBMK Boiler holds 10,000 mB water and 1,000,000 mB steam. Select its
  compression grade only while the steam tank is empty. For 100 mB water,
  normal/hot/superhot/ultrahot output is respectively 10,000/1,000/100/10 mB.
- The RBMK Heater is the source-style heat-exchanger column, not a direct
  electrical generator. Both tanks hold 16,000 mB; default selection is cold
  coolant → hot coolant. A reusable Fluid Identifier selects a valid first
  `FT_Heatable` step. Vanilla water is supported and its first step is
  1 mB water → 100 mB normal steam, not a selectable compressed-steam shortcut.
  Each whole operation debits `heatReq / 2000` column degrees. Source
  exchanger efficiency limits throughput, not that final debit; custom
  above-unit efficiencies cannot overdraw the actual available heat.

Native Heater plumbing is cold input below the base and hot output four blocks
above it. Upper column parts also forward the base's Forge fluid capability.
Configure pipes for the actual output fluid. For normal steam, configure the
turbine normally and drain Spent Steam; for higher grades, drain each actual
lower-grade coproduct or connect a suitable cascade. A small turbine handles
eight **whole conversion operations** per tick, not universally eight mB/t.
Storage alone is not continuous cooling or sufficient steam extraction.

To change Heater fluids, pause recovery, recover both retained cold and hot
fluids, then select the new fluid with both tanks empty and resume. Pausing
rejects new feed and conversion; it does not delete retained contents. Insert
controls/AZ-5 before interrupting cooling. Redstone at the manual control's
base or top inserts it; automatic controls latch their emergency stop. Removing
redstone is not permission to restart an automatic reactor. Stored heat and
the fuel's small startup source do not instantly disappear after SCRAM.

## ZIRNOX operating loop

Place the ZIRNOX with enough clear space for its complete 83-cell structure;
all cells must still belong to that controller. Load its rod slots with actual
ZIRNOX fuel rods, not RBMK rods. Water buckets and compatible fluid barrels can
be shift-clicked into the appropriate water/CO₂ inputs. Recover their empty
containers from the output slots. The retained modern capacities are 64,000 mB
water, 16,000 mB CO₂ and 32,000 mB superhot steam; existing worlds are not
silently resized to different legacy capacities.

Connect an actual fluid-connector part to a **Superhot Steam** pipe and a Steam
Turbine configured for that fluid. The first turbine stage returns **Hot Steam**,
not Spent Steam. Drain that hot steam into suitable storage or the next stage;
otherwise output backpressure stops that turbine. Export FE from the turbine,
not the reactor. Fresh natural-uranium rods with finite water and 15,000 mB CO₂
are the natural cold-start fixture. Use the reactor's control button to start
or stop rod operation; its vent deliberately releases up to 1,000 mB CO₂ per
click. Stopping rods does not instantly erase already-earned heat or steam.
The short 24-rod acceptance fixture proves startup and accounting, not that one
small turbine can continuously cool a fully loaded vessel. Size the extraction
and downstream stages for the actual production rate; storage only delays
backpressure. Do not copy a finite test arrangement as an unattended plant.

## Configuration is not ReaSim parity

The ordinary supported path uses centralized loaded-column heat exchange and
bounded straight neutron streams. `rbmkMeltdowns`, `rbmkFuelDepletion` and
`rbmkXenonPoisoning` are actual user-facing settings. Turning off depletion is
an intentional gameplay option, not evidence of a fuel-accounting bug.

`RBMKDials.REASIM_BOILERS` is currently a static developer dial, default `false`;
it is **not a separate user-facing configuration switch**. Its alternate
per-column water/steam simulation and the legacy ReaSim rod family must not be
presented as verified by ordinary RBMK tests. Most numerical RBMK dial fields
are similarly source-default code values, not exposed server configuration.

## Saves, ownership and safety scope

The new RBMK Boiler, Heater and irradiation-channel guards validate fixed
capacity, pressure, fluid identity and bounded/versioned state before working.
Recognized equivalent water aliases migrate without manufacturing another
substance. Invalid/future-schema records are preserved raw and disabled rather
than emptied, forcibly retyped, or silently promoted to a current schema.
The Heater migrates the old empty untyped 10,000-mB stub to 16,000-mB tanks.

Retained fluid views are generation-fenced across unload, invalidation, revive,
load and physical replacement, and require the actual loaded world owner.
A detached deserialization probe may inspect restored stock but cannot export
it as a second live tank. Quarantined cached heaters are removed from thermal
simulation too. Stopped/zero-flux rods retain their separate thermal ownership
so genuine residual column heat still conducts. Cached origins/targets reject
foreign, stale, unloaded and nonfinite heat/flux state before contributing.
These are scoped protections, not a claim that every reactor family's save
format or automation capability has undergone the same audit.

## Acceptance evidence

- `RBMKHeaterProcessTest`: whole operations, source efficiency/debit, bounded
  multiplication, invalid inputs and output-space limits.
- `RBMKHeaterGameTests`: actual conversion, recovery, native/Forge plumbing,
  lifecycle fencing, raw quarantine, cached thermal isolation, menus and
  construction. Deliberate heat probes are labeled; they do not prove fission.
- `RBMKNaturalPowerGameTests`: two fresh LEU rods starting at 20°C, 4,000 mB
  finite vanilla water, physical ducts, actual turbine FE extraction and SCRAM;
  no manual machine ticks or injected useful heat/work. It checks
  `coldWater*100 + steam + spentSteam*100 == 4000*100` and
  `exportedFE + storedFE == spentSteam*200` throughout the run.
- `RBMKPowerSafetyGameTests` and `RBMKSimulationSafetyGameTests`: all boiler
  grades, irradiation material accounting, retained views, malformed saves,
  residual heat, stale caches and nonfinite fuel/flux guards. Explicit neutron
  or thermal probes test components, not natural fuel production.
- `ZirnoxPowerGameTests`: formed cold-start vessel, actual finite rods/water/CO₂,
  remote ports/ducts/turbine, backpressure, lifecycle and malformed-state cases.
  `PWRPowerAliasGameTests` checks shared physical-port accounting; its fuel
  warmup uses explicit simulation calls, not a wholly natural cold-start claim.
- Existing WATZ, Fusion, ICF, Research, steam-loop and turbine suites remain
  regression coverage, not automatically fresh pass evidence. Heater/ZIRNOX
  restart fixtures and client interactions require their separate runs too.

The current accepted results follow below. The previous cooler
release's 725 dedicated-server tests, separate-JVM restart and actual-client
receipts are historical evidence documented in [RBMK_REACTOR.md](RBMK_REACTOR.md),
not verification of this modified tree. Compile/JVM, dedicated GameTests,
restart recovery, exact reobfuscated-JAR boot, graphical behavior and a full
HBM-only survival playthrough are distinct acceptance layers.

### Validation history, 2026-11-17

- `build/reports/porting/reactor-power-common1.log`: 755 dedicated GameTests
  completed, 754 passed. All new RBMK/PWR/ZIRNOX cases passed. The sole failure
  was the existing 33-row Coker fixture's fixed global-65-tick observation of
  xylene; its later saved state contained the exact paid outputs. This is not
  an all-green gate or an accepted release.
- The RBMK natural-power witness completed 132 actual world epochs, exported
  55,600 FE and then physically SCRAMmed, preserving its finite mass/energy
  ledgers without manual machine ticks or useful-heat injection.
- `build/reports/porting/reactor-power-client-focused1.log`: focused real client
  passed with seven screenshots. Heater recovery and ZIRNOX cold-start/1,000-FE
  export passed. At 854×480 with automatic GUI scaling, the original 203×256
  ZIRNOX panel fit locally at 0.90625; actual mouse pickup/putback and controls
  acknowledged. Isolated native/Forge fills reached the stopped client as
  7,999 then 8,000 mB, before CO₂ or reactor activity could mask synchronization.
- Before the final rerun, the Coker fixture was changed to count 65 distinct
  ready **machine** epochs per controller, retaining its original 160-world-tick
  timeout, finite heat and exact invoices. Initial GUI-inventory readiness and
  six stable client ticks before the cold screenshot were also added. These
  changes do not alter production recipes or create process resources.
- `reactor-power-common2.log`: **BUILD SUCCESSFUL in 23m 55s**, all 755 dedicated
  GameTests, 159 JVM tests (zero failed/skipped), 84 Python contracts, 9,605
  generated resources, exact release-JAR boot and two-process restart passed.
  The original-global65 Coker diagnostics recorded only 33 ready machine epochs
  on delayed controllers; all 33 rows then passed at their own 65th ready epoch.
- `reactor-power-production-restart.log`: the byte-identical packaged JAR also
  reopened its production-server checkpoint, passed both new reactor recovery
  markers and the full restart marker, saved all dimensions, and exited.
  Accepted SHA-256: `d8db93cc47b11ff7c5629372e702f95c6ce83893cdd77478787019bb7f644c66`.
  Archive size: 52,448,610 bytes. This adds actual packaged-JAR recovery to the
  separate development-server two-JVM proof.
- `reactor-power-client-full1.log`: **BUILD SUCCESSFUL in 16m 20s**. The complete
  ModDev graphical client gate passed with JEI, ProjectE and Mekanism, including
  all supported reactor helpers, the new scaled/idle-sync interaction checks
  and **321 fresh PNG captures**. The first cold ZIRNOX capture now waits for
  stable synchronized values, rather than capturing a preceding frame.
- Accepted artifact and receipts are preserved under
  `versions/1.20.1-forge/build/verified-releases/reactor-power-d8db93cc/`.
  The earlier cooler and solid-heater releases are untouched. This is not a
  production-client-JAR launch, shader/modpack soak, or full survival playthrough.

Behavioral reference: sibling `Hbm-s-Nuclear-Tech-GIT` 1.7.10 sources, especially
`TileEntityRBMKHeater`, `TileEntityRBMKBoiler`, `TileEntityRBMKRod`,
`NeutronNodeWorld`, `TileEntityPWRController`, `TileEntityReactorZirnox`,
`TileEntityWatz`, the Fusion machine family, `TileEntityICF` and
`TileEntityReactorResearch`. Original contracts guide the port; bounded
server work and recoverable state take precedence over copying unsafe code.
