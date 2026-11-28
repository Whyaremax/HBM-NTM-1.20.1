# RBMK reactor: restored core

Forge 1.20.1. The working parts are in **Fuel and Machine Components**; the
**Steam Turbine**, **Steam Condenser**, and **RBMK Console** are in the machines
tab. Search JEI for `RBMK`, `Steam Turbine`, or `Steam Condenser`.

## Available construction and fuel

- Four-block-tall fuel channels, including internally moderated channels.
- Manual control rods, including moderated control rods; inserted on placement.
- Graphite moderators, neutron absorbers, reflectors, blank columns, boilers,
  and irradiation channels.
- Concrete/glass covers, empty zirconium rod casings, LEU-235, HEU-235, LEP,
  HEP-239, and MOX pellets/rods.
- A console with selected-column control and AZ-5 shutdown, a small steam
  turbine exporting Forge Energy, and the existing steam condenser.
- The original manual and automatic rod faceplates, and a craftable,
  one-block wall display with the live 7×7 reactor map.

The existing assembler RBMK blueprint makes the blank column. JEI now also
shows crafting-table construction/upgrade recipes and fuel assembly recipes.
The crafting-table blank-column recipe is an HBM/vanilla-only fallback.
U-235, U-238 and Pu-239 come from the existing uranium/plutonium centrifuge
chains; zirconium comes from rare-earth processing. Material ingredients pass
through the shared Forge-tag compatibility layer. No hazard is assigned to
external materials because of those tags.

Fuel requires a pellet **and** an empty rod casing. Renaming a fresh rod does
not destroy its fuel. A rod retains its depletion, xenon poisoning, core heat,
and hull heat. Recycling a rod deliberately discards its remaining fuel and
returns nuclear waste plus its empty casing, not fresh fissile material.

## Starter arrangement

Top view, all column bases at the same height:

```text
    B
  F C F
  I
```

`F`: internally moderated fuel channel, loaded with LEU-235.
`C`: manual control rod. `B`: RBMK boiler. `I`: optional irradiation channel,
directly beside the left fuel channel. Neutrons travel in straight horizontal
lines; ordinary fuel channels need a moderator in the neutron path.

1. Leave four vertical blocks clear for each column. Upper sections are real
   collision/interaction blocks; clicking or piping into them accesses the base.
2. Connect a **continuous Minecraft-water supply** to the boiler using fluid
   pipes. It accepts Forge fluid handlers and HBM's water alias. A bucket can
   fill it by right-click, but a single tank is not a sustained coolant supply.
3. Select the boiler's steam grade **while its steam tank is empty**. The tested
   starter uses Ultra-Hot Steam. Connect an output pipe configured for that
   grade to the Steam Turbine; drain Spent Steam from the turbine to a condenser
   or another suitable tank. Export turbine energy through HBM or FE cables.
4. Load LEU rods and fit covers. Covers suppress operational area emissions;
   carried hot/spent rods are still hazardous. Fresh columns do not supply free
   removable covers. Use a screwdriver to remove a fitted cover.
5. Withdraw the control rod gradually. The console can set an exact percentage;
   the local control GUI provides 0%, 25%, 50%, 75% and 100%. Start conservatively. The
   automated cold-start fixture uses **10% withdrawal**, not a fully open rod.
6. Watch temperature, coolant and steam backpressure. The small turbine performs
   at most **eight whole conversion operations per tick**; each steam grade has
   its own input/output ratio. It is not a sink for an arbitrarily large reactor. Steam
   storage buys time but does not replace sufficient continuous extraction.
7. Insert controls / press AZ-5 before stopping cooling. Applying redstone to
   the control's base or top immediately inserts it. Shutdown stops the chain
   reaction, not instantaneously the stored heat or the small startup source.

Sneak-right-click the lowest-X/lowest-Z column with a screwdriver, then use that
screwdriver on the console to link its 15×15 monitored grid. The origin must be
within 128 blocks of the console. A normal screwdriver click removes a cover;
sneaking selects a grid origin without removing the cover.
If that corner is empty in an irregular layout, put a blank column there as
the linking reference so the grid includes every row and column.
Menus and console packets validate the interacting player on the server.

The five colored controls on a manual rod assign it to a console group. The
**×** below the faceplate clears that assignment. In an automatic rod, the
four fields are hot/cold withdrawal and high/low temperatures, in that
order. Hover the fields for their units, choose one of the three curve
buttons, and click the green apply button below the fields. A saved curve
does not cancel a SCRAM; use **Resume auto** when ready.

The original cap moves above each manual or automatic column in the world.
Manual caps use the assigned group color. The cap follows the rod position
received from the server rather than jumping to the requested setting.

To set up the wall display, craft an **RBMK Instrument Panel Base** from
boron and asbestos concrete, then put a CRT Display above one base. Use the
**RBMK Console Linking Device** on the center column of the area to monitor,
then on the wall display within 64 blocks in the same dimension. Use a
screwdriver on the display to rotate its view. The squares show column
heat or rod group; their center lights show fuel remaining or rod withdrawal.
The wall display is read-only.

### Redstone-over-Radio

Place a **Redstone-over-Radio Reader** against the RBMK column you want to
measure. Right-click it, enter a channel name and a value name in the same
row, and click the red save button. For example, use channel
`rod-withdrawal` and value `extraction` on a control rod. Use `columnheat`
on any RBMK column, or `rodheat`, `depletion`, `xenon`, `flux`,
`fastflux` or `slowflux` on a fuel column. Boilers also expose `feed`
and `steam`. Hover the left reader icon to see these names in-game.

On the **RBMK Gauge**, put that channel name in a dial's **ID** field,
choose a range and enable the dial with its switch, then save. A
**Redstone-over-Radio Receiver** can listen to the same channel and
convert the number to a redstone signal from 0–15, or use a custom mapping.
Channels are case-sensitive and dimension-local. Equal numeric channel
names combine transmissions made in the same tick, so use distinct names
for independent readings. By default devices hold their last value and
readers send changes. Enable polling on both ends for a live reading
that returns to zero while the source is silent.

A **Redstone-over-Radio Sender** transmits redstone input (or the attached
block's comparator value) and has the same optional signal mapping. It
never emits local redstone itself. The **RBMK Lever** and **RBMK Key Pad**
are programmable senders; right-click them with a screwdriver, set a
channel and payload, enable the control, and save. Then right-click the
corresponding part of the front with an empty hand. The lever sends its
on/off payloads when the half-second mechanical throw reaches the end.
Keys send one pulse by default; polling keys latch and keep transmitting
until clicked again. Pair a latching key with a polling receiver for a
wireless output that drops to zero on release.

Right-click an **RBMK Indicator**, **RBMK Numitron** or **RBMK Graph** to
configure it. Enter a channel, enable the row and click the red save button.

- **Indicator:** Six lamps with labels, RGB colors and inclusive numeric
  limits. Reversing the limits makes a lamp light outside them. Use the
  arrows to switch between lamps 1–3 and 4–6; save each page separately.
- **Numitron:** Two seven-digit tube displays. Shorten large numbers with
  metric suffixes, toggle leading zeroes or turn individual digits off.
- **Graph:** Two 30-sample plots, updated at up to two samples per second.
  Leave either scale limit blank for automatic scaling. Enable polling
  for a continuous timeline that records zero when a channel is silent.

All three are survival-craftable. Their configuration, held values and graph
history survive saving. Use the same channels as a gauge: for example,
set every readout to your rod reader's `rod-withdrawal` channel.

The radio panels send literal channel payloads, not Minecraft commands.
The terminal, direct reactor command endpoints and computer integration
remain unported.

## Irradiation

The channel uses real neutron-driven recipes, displayed in JEI:

- Lithium dust → 1,000 mB tritium.
- Tiny lithium dust → 100 mB tritium.
- Gold ingot → gold-198 ingot.
- Thorium ingot → thorium-fuel ingot.

Each operation requires 10,000 slow-neutron equivalents; fast neutrons count
at 20% efficiency. Insert material into the left slot and extract the right
slot or gas output. Item and fluid automation are supported. Full outputs stop
processing without consuming more input. Progress and fluids survive saves.
Datapacks can replace `hbm_m:rbmk_irradiation` recipes.

## Safety, persistence and performance

### RBMK heat exchanger / heater column

`hbm_m:rbmk_heater` is a thermal fluid exchanger, not an electric heater. It
uses heat conducted from neighboring columns and the selected fluid's first
heat-exchanger transformation. Insert a reusable Fluid Identifier to select
the input; both 16,000 mB tanks must be empty before changing fluid. Native
input is below the base and output is above the four-block column. Compatible
Forge fluid pipes can also access the base or its upper parts.

For an ordinary water/steam starter, place this column at `B` in the starter
arrangement above, identify Minecraft water, feed water below, and route
**normal Steam** from the top into a Steam Turbine. Drain Spent Steam and export
FE from that turbine. This path uses the fluid heat-exchanger rule; it is
distinct from the optional REASIM boiler path. Fresh LEU rods, 10% control
withdrawal and ordinary world ticks are the cold-start acceptance fixture—not
an injected hot column. Keep cooling and output extraction available.

The screen uses the original 176×186 artwork with one identifier slot and two
fluid gauges. Recovery pauses conversion and input filling while allowing
both the remaining input and product to be drained. Resume only after arranging
the desired fluid and output routing; recovery is not an instant reactor SCRAM.
Repeated callbacks in one world tick cannot pay the same thermal operation
twice. Invalid/future-version state is preserved but isolated from fluid and
thermal processing, rather than silently replacing its contents.

Construct it at a **steel-tier (or better) anvil** using one blank RBMK column,
12 copper pipes, eight steel shells and two plastic ingots. Modern pipes and
shells represent less metal than their legacy namesakes; these counted amounts
preserve the legacy material bill without an impossible crafting-table stack.

See [reactor power paths](REACTOR_POWER.md) for the current family-by-family
acceptance scope; a registered reactor block is not proof of working power.

### Active RBMK Cooler

The restored `hbm_m:rbmk_cooler` uses the original four-block column, existing
cooler artwork, and a live read-only screen. It consumes **50 mB cold
perfluoromethyl per server tick** and retains **50 mB normal perfluoromethyl**.
Each paid operation removes up to 200 heat from every loaded RBMK column in
the same-height 5×5 square, including itself, with a minimum of 20. It is not
a generator and neither requires nor exports FE directly.

Both tanks hold 4,000 mB. Less than 50 mB input, or less than 50 mB output
space, stops the whole operation without spending coolant. Cooling already-cold
columns still spends coolant, matching the source: do not leave it running
unnecessarily. Cold coolant cannot be extracted through the ordinary output;
warm coolant cannot be inserted into the cold tank.

The normal native HBM connection layout is **cold input beneath the base** and
**warm output above the complete column** (four blocks above the base). Upper
column parts also forward Forge fluid handlers, allowing compatible external
tanks/pipes to fill cold PFC and recover warm PFC. This does not claim that the
separate legacy loader/crane system is ported. Click the base or upper column
to view coolant and heat; there are no imaginary machine inventory slots.

The original construction is now available at a crafting table:

- Three steel ingots vertically → eight steel beams.
- Four beams in a 2×2 square → four steel grates.
- `PGP / GCG / PGP`, with four polymer plates (`P`), four grates (`G`) and one
  blank RBMK column (`C`) → one cooler.

Steel inputs accept the Forge steel-ingot tag without assigning hazards to
other mods' materials. Grates preserve the original 3/8-ingot material cost and
ordinary eight placement heights. The wide grate, protruding/sneaking states
and a placeable steel beam remain outside this slice.

Normal PFC comes from the existing Chemical Plant petroleum/unsaturateds/
fluorite recipe. Two real Compressor stages convert it to cold PFC:
pressure-zero normal PFC → pressure-one normal PFC → pressure-zero cold PFC.
Each 1,000 mB stage costs 125,000 HE; no free cold-fluid recipe is added. Route
recovered warm coolant back through both stages to close the material loop.

Coolant, heat and a per-world-tick operation fence persist. Repeated callbacks
cannot multiply cooling; cached target columns are checked for loaded chunks
and actual identity before use. Unknown or malformed cooler saves are retained
unchanged but disabled, rather than turning arbitrary fluids into PFC. Old
empty untyped cooler tanks migrate safely. Removed/reloaded capability views
cannot access the replacement controller's fluids.

The cooler's native outlet and Forge adapters for upper column parts identify
one shared backing store. Multiple faces therefore cannot advertise the same
warm coolant twice to a pipe network. The actual two-duct regression requires
exactly 600 mB warm output from a finite 600 mB cold input, starting from empty
barrels and tanks.

Verified on 2026-11-16: all 725 required dedicated-server tests passed, including
nine cooler cases. The exact production JAR booted on Forge 47.4.20. Separate
JVMs preserved a full warm tank earned over 80 world epochs, retained queued
cold coolant, and resumed exactly two fresh paid epochs after restart. The
complete actual-client run passed its interactions, including upper-part use,
the cooler's screen, full-output hold and warm-fluid barrel recovery. Fresh
captures were physically reviewed. A verifier-only correction accounted for
both default and live-profile heater EN/RU text checks; read-only revalidation
passed using the original run timestamp and unchanged JAR. See
`build/reports/porting/rbmk-cooler-*` and the release verification receipt for
the complete evidence and remaining scope, rather than treating this as full
legacy reactor parity.

### Shared facility behavior

Heat exchange runs centrally over cached loaded columns once per server tick.
Neutron travel is range-limited and never forces unloaded chunks. Client
telemetry is limited to one update per column every five ticks. Reactors pause
when unloaded; they do not automatically force-load the surrounding facility.

Fuel, pending flux, heat, coolant, compression grade, cover state and control
targets persist. A meltdown destroys the affected column, removes its fuel,
leaves radioactive debris and adds area radiation; it does not overwrite
unrelated blocks above the column. Remove debris and use the existing
decontamination/radiation-area cleanup tools. Server settings `rbmkMeltdowns`,
`rbmkFuelDepletion`, and `rbmkXenonPoisoning` allow separate adjustment.

## Scope and verification

This restores a playable **core RBMK facility**, not every legacy extension.
ReaSim-specific controls, cranes/autoloaders, advanced panels, exotic rod
families, industrial turbine variants and the full legacy corium/debris-event
simulation are still outside this verified slice. Their mere registry entries
are not treated as completed features.

### Automatic control rods

The automatic and moderated automatic control columns are now in the Fuel and
Machine Components tab and retain their survival recipes. Their control screen
configures cold/hot temperature bounds, cold/hot **withdrawal** percentages, and
the original linear, quadratic-up and quadratic-down response curves. Zero
percent means fully inserted. Start conservatively; new columns default to
zero withdrawal at both endpoints, not a fully open reactor.

Redstone beside any of the four column levels or the GUI's SCRAM inserts the
rods immediately and latches automatic operation off. Removing the signal does
not restart the reactor: clear the emergency condition, then press Resume Auto.
Console AZ-5/manual targets suspend automatic adjustment so the curve cannot
undo a shutdown on the next tick. Settings and run/shutdown mode survive saves;
old pre-port columns require explicit Resume after reload, and invalid or
non-finite settings fail closed. Automatic operation uses the same cached
centralized heat exchange as the other columns and does not force-load chunks.
ReaSim-specific algorithms and legacy copy/paste/remote configuration remain
outside this slice.

Regression coverage includes column collision/ports and dismantling; cold
startup with continuous coolant; steam-to-FE output; shutdown; all four boiler
grades and backpressure; irradiation and automation; live GUI inventory;
fuel/flux/coolant serialization; local failure; and recipe network serialization.
The headed client smoke exercises the real control/boiler buttons and fuel
inventory. The two-JVM restart smoke reloads operating fuel, controls and
fluids from disk and verifies that fuel consumption resumes.

Behavior and existing assets are based on the original LGPL-3.0 HBM source;
this modernization remains GPL-3.0. Existing `hbm_m` IDs are preserved.

## Research reactor: first additional reactor slice

`hbm_m:reactor_small` is now a functioning pool-cooled research reactor, rather
than its former inert block. The original research-reactor response curves,
twelve-slot neighbor layout, fuel lifetimes and existing base/rod assets are
the reference. It produces neutrons and irradiation products, **not FE/HE**.
ZIRNOX and the RBMK steam facilities remain the implemented reactor power routes;
PWR now has a separate working facility described in [PWR_REACTOR.md](PWR_REACTOR.md).
WATZ's restoration and remaining progression boundaries are described in
[WATZ_REACTOR.md](WATZ_REACTOR.md). Pile and fusion systems remain unfinished.

The working Research Reactor is in the normal Machines creative tab; its seven
fuel plates are in the Fuel tab. The separate `machine_reactor_small` placeholder
remains development-only and is labeled "Mini Nuclear Reactor (Unported)" so it
cannot be mistaken for this implementation.

Place the reactor with two clear blocks above it. Its three-block column has
one live inventory; upper parts forward interaction, the middle part supports
item automation, and the upper part exposes an extract-only gas port. Surround
the column's four sides with vanilla water across all three levels; water below
the base and above the top adds two more cooling cells (14 maximum). Source
water around the middle section shields operational radiation. Vanilla water
and the old HBM water representation both work. Coolant detection is cached for
20 ticks and never deliberately loads an absent neighboring chunk.

Start with one **Ra-226/beryllium source plate** in slot 0 and **U-235 fuel** in
slot 1, with a full water pool. Non-source fuel requires neighboring neutrons.
The source, common fuel and reactor assembler recipes use Forge ingredient tags;
their hazard assignments remain restricted to explicit HBM items. MOX uses
Pu-239 and U-238 directly so it does not depend on the inert MOX-ingot placeholder.
The formerly missing U-233 and Pu-238/beryllium source chains now have working
neutron-irradiation and centrifuge routes. Thorium becomes thorium fuel, whose
separation yields eight thorium-fuel nuggets and one U-233 nugget; U-235 breeds
through neptunium into Pu-238 in two irradiation steps. All three isotope
ingot/nugget conversions conserve nine material units. See the exact costs,
source setup and modernization-versus-legacy scope in
[Research fuel progression](RESEARCH_FUEL_PROGRESSION.md). This is not a claim
that all exotic reactor systems or fuel families have been ported.

ProjectE PERMISSIVE mode derives the reactor and common plate-fuel EMC through
their recipes. The newly bridged source anchors are boron powder (64), limestone
powder (8), and Ra-226 ingot (512). The radium value stays below the existing
carbon-particle/lead Cyclotron input value even including its antimatter output.
OFF/BALANCED policies are unchanged; time-dependent depletion is not registered
as a ProjectE crafting conversion. Compatibility tests check the common fuel
values and prohibit waste-profit and Cyclotron-profit loops.

The subsequent fuel-chain slice also maps real item-output irradiation in
PERMISSIVE mode and seeds the owned, naturally obtainable thorium ingot at
2,043 EMC. Neptunium/plutonium now derive from their actual production routes
instead of conflicting fixed tag-wide anchors. The relevant Cyclotron mappings
reserve the simultaneously produced antimatter's value rather than assigning
the same input EMC to both outputs. Fluid irradiation and OFF/BALANCED policy
are unchanged; details and custom-mapping caveats are in the fuel guide.

The right-hand input/output slots run the same JEI-visible neutron irradiation
recipes as the RBMK irradiation column: gold transmutation, thorium processing,
and lithium -> tritium. Output congestion pauses irradiation without consuming
the input or storing unlimited idle neutron credit. Extract gas through Forge
fluid handlers or compatible containers. The reactor does not accept power and
does not require an external cable. The fuel burnup transitions are exported to
the reachability auditor as gameplay edges, not fictitious crafting recipes.

Use SCRAM, 50%, or Start in the GUI. Redstone at any level of the column causes
an immediate emergency shutdown and overrides the requested rod position.
Fuel loading/removal is locked while rods are out or heat is at least 1000;
irradiation inputs and outputs remain automatable. Old oversized placeholder
fuel stacks are preserved, but operation stops until they are split into single
plates. Fuel burnup, diffusion state, heat, rod position, irradiation progress
and gas are versioned saved block-entity state.

Cooling loss can melt the reactor into cleanup-compatible radioactive RBMK
wreckage. This is a bounded local failure, not the legacy radius-18 explosion;
live fuel is destroyed rather than dropped or duplicated. U-233/U-235/Pu-239
deplete to the existing generic nuclear waste, while the four other fuels use
their existing waste-plate IDs (shreddable to waste). Isotope-specific missing
waste plates, full legacy meltdown visuals, computer peripherals and remote
control integration remain future work. The parity ledger records this as
**partial**, not full legacy parity.

Dedicated GameTests cover recipes, cold start, pool cooling, controls, fuel
depletion, oversized save compatibility, irradiation backpressure, automation,
capability invalidation, GUI slots and serialization. A two-JVM fixture verifies
running state from disk; the real-client smoke harness renders original models,
opens the GUI, and observes server-authoritative SCRAM/restart synchronization.

Verification on 2026-10-04: all 130 dedicated-server GameTests passed in the
clean profile and with ProjectE/Mekanism PERMISSIVE compatibility enabled;
13 JVM unit tests and 21 Python recipe-audit tests passed. The two-JVM restart
check retained heat, rods, burnup, irradiation and gas, then resumed operation.
A real Minecraft client on an isolated virtual display verified both meshes,
all 50 menu slots, SCRAM/start synchronization and the compact GUI at minimum
scaled window height. Datagen validation covered 8,924 generated JSON resources.
The final reobfuscated release JAR also booted and saved successfully on an
isolated Forge 47.4.20 dedicated server; no existing user worlds were modified.
The survival audit remains a static dependency check, not a complete playthrough;
the partial-parity limitations above still apply. The two previously unresolved
source chains were subsequently restored as described above.

Verification update (2026-10-23): the automatic-control and fuel-chain batch
passed all 142 dedicated-server GameTests, including ProjectE/Mekanism under
BALANCED and PERMISSIVE policies, plus 15 JVM and 22 Python contract tests.
Real-client tests exercised automatic-rod setting/curve buttons, SCRAM/Resume
and synchronized state. A two-process server restart retained both running
automation and a separate latched shutdown. The exact reobfuscated release
JAR booted/saved on Forge 47.4.20. This remains partial legacy parity, with
the ReaSim, pile/fusion and visual limitations documented above. The separate
PWR and WATZ guides supersede this historical batch's earlier reactor status.
