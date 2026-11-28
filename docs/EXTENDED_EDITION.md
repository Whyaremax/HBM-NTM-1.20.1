# Extended Edition reference port

The sibling checkout `HBM-Extended-1.12.2` is a reference, not a build project or
runtime dependency. The reference is [Alcatergit/Hbm-s-Nuclear-Tech-GIT at
`a9afe49`](https://github.com/Alcatergit/Hbm-s-Nuclear-Tech-GIT/tree/a9afe4900bdae1a522b55f6168b38320329ed7c7).
See [Attribution](../ATTRIBUTION.md) for authorship and per-feature provenance.

## First imports

- **Leviathan Steam Turbine:** uses the published `hbm_m:machine_chungus` item.
  The Extended Edition assembler recipe requires six Generator Bodies and all
  nine other original material lines. Generator Bodies consume the full
  source rotor material bill directly. Tungsten blades and rotor, and the
  beryllium flywheel, also have survival recipes. The existing conservative
  steam processing, existing footprint and save compatibility stay in place.
  The original lever and rotor now move, and the lever plays its original sound.
  Right-click the lever with an empty main hand to cycle steam, hot, superhot
  and ultrahot steam; sneak-right-click to restore automatic selection. The
  new setting applies to incoming steam, not what's already in the tanks:
  let the old feed finish and pipe out the exhaust. If you have a partial
  batch left in the intake, return to automatic and top it up with the same
  grade. The rest of the casing still toggles the turbine on or off. Aim at
  the machine to see the selected grade, tank levels and stored power.
- **Silo hatch:** the existing two hatch sizes use Extended Edition's separate
  opening and closing recordings and its five-second redstone cycle. The
  aperture opens on tick 70 and reseals 50 ticks into closing; the surrounding
  frame stays solid. A launch pad with a hatch in its vertical path within
  64 blocks will only launch through a fully open aperture. Let the hatch
  finish opening, then pulse the pad. A blocked attempt spends nothing and
  isn't queued. Underground silo world generation is not part of this port.
- **Uncle Kim:** a named, preassembled Creative preset under the missile tab.
  It uses the existing five modular item definitions. No new targeting,
  payload behavior, or survival shortcut is introduced.

To rerun the silo's dedicated-server and graphical-client checks on Java 17:

```sh
./gradlew :1.20.1-forge:verifyExtendedSiloClient \
  -Phbm.extendedSiloOnly=true -Phbm.gameTestNamespaces=hbm_m_extended,hbm_m_audit \
  -Phbm.gameTestLabel=extended-silo-launch
```

The client check requires a display (a virtual X display works) and saves its
screenshots in `run-client-smoke-extended-silo/screenshots`.

## RBMK console

Modernized retains the 15×15 grid, control groups, AZ-5 and steam-grade button
for selected boilers. The console is slotless and has six assignable readouts:
click the left tile of a readout to cycle its metric, select columns on the
grid, then click the right tile to assign them. Hover for the full value and
units. The history icon between the rod and boiler buttons cycles the graph
metric with left click and assigns the selected columns with right click.
Right-click it with no selection to monitor all loaded columns.

The graph retains the latest 40 one-second samples and migrates the previous
20-sample total flux history. It supports total or average neutron flux,
column and fuel skin temperature, fuel burnup, xenon poisoning, and control
rod withdrawal. Missing columns or inapplicable metrics are not counted as
zeroes. Settings persist across saves; linking a different reactor clears old
column assignments. This is a console port; the simulation and fluid ports
are unchanged.

## RBMK fuel-handling crane

Craft the RBMK Crane Console, RBMK Console Linking Device, and RBMK Storage
in survival. Use the Linking Device on the center reactor column, then on
the crane console in the same dimension, within 48 blocks and 8 blocks up or down. Open the
console with an empty hand. Click a grid cell or use the arrow keys to
move across the 15×15 coverage area. Click **Hoist** or press **Space**:
an empty crane picks up one rod, and a loaded crane deposits it.

Open the target's lid and leave the space above it clear. The crane honors
Modernized's 200°C handling limit and rechecks the target at the bottom of
the stroke. Rod heat and burnup are retained. The console persists the
carriage, stroke phase, and actual carried rod; an open storage GUI uses the
same inventory as the crane. Breaking the console returns its cargo.
The operator menu replaces the source's proximity key listeners;
OpenComputers and the Extended control-panel bus are not ported.
