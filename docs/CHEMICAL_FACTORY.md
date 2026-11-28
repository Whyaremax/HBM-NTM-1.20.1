# Chemical Factory

The Forge 1.20.1 Chemical Factory (`hbm_m:chemical_factory`) now operates four
independent Chemical Plant recipe lanes. This is a playable processing slice,
not a claim of complete legacy factory parity.

## Building and operating

Place the controller in a clear 5 x 5 x 3 volume. It creates 74 proxy parts;
obstructions and unloaded portions of that footprint reject placement. Breaking
a part dismantles the machine and drops its contents without deleting neighbors.

The Assembler construction recipe takes 400 ticks at 1,000 HE/t:

- Four Chemical Plants.
- Sixteen steel plates, eight advanced-alloy plates and sixteen rubber.
- Eight copper pipes, four motors and four advanced circuits.

This is an explicit modern fallback while the original desh/shell/component
production chain remains incomplete. The machine-required recipe audit finds
a dependency path to this recipe; that is not a full survival playthrough.

ProjectE now sees actual crucible-melting plus pipe-mold casting conversions.
This restores copper-pipe values in BALANCED and PERMISSIVE without fixed pipe
prices, molten-fluid anchors or arbitrary reverse recipes. The full factory's
component-derived value is checked in PERMISSIVE; BALANCED still deliberately
omits the broader material anchors that some advanced components need. OFF
does not publish this adapter.

Each lane has a blueprint-folder slot, three positional item inputs, three item
outputs, three input fluid tanks and three output fluid tanks (24,000 mB each).
Click that lane's recipe selector and choose an available recipe. Blueprint
folders restrict their own lane's pool. Empty machines do not automatically
choose recipes. A shared battery slot and three upgrade slots complete the
32 machine slots; the menu has 68 slots including the player inventory.

Without upgrades, each lane runs at twice Chemical Plant speed and twice its
power draw. Every active lane tick also consumes 100 mB ordinary Minecraft water
and creates 100 mB spent steam. Four active lanes need 400 mB/t supplied and
drained continuously: both shared coolant tanks hold only 4,000 mB. Insufficient
power, cooling, ingredients or output room pauses a lane without duplicating
inputs or erasing paid progress for its still-valid selected recipe. Recipe or
blueprint changes invalidate old work.

Forge Energy cables, native HBM power and batteries are supported. Capacity is
at least 1,000,000 HE and scales with the selected recipes; acceptance and actual
work costs are tested independently. The legacy upgrade formulas are:

```
speed multiplier = 2 * (1 + speedLevel / 3 + overdriveLevel)
power multiplier = 2 * (1 - 0.25 * powerLevel + speedLevel
                         + 10 / 3 * overdriveLevel)
```

Each supported upgrade type is capped at level three. JEI displays the underlying
Chemical Plant recipe; its factory tooltip explains the speed/power multiplier
and additional cooling requirement. Factory recipe selection uses the actual
lane selectors, not an unimplemented JEI transfer handler.

## Pipes, tanks and recovery

Offsets below are relative to the controller facing NORTH; rotate them with the
machine. All listed ports are at controller height.

| Ports | Route |
| --- | --- |
| `(±1, 0, ±2)` | Cooling water in; spent steam out only |
| `(2, 0, -1)` | Lane one inputs; shared process outputs |
| `(2, 0, 1)` | Lane two inputs; shared process outputs |
| `(-2, 0, -1)` | Lane three inputs; shared process outputs |
| `(-2, 0, 1)` | Lane four inputs; shared process outputs |
| Other connector parts/controller | Shared process access, not coolant |

Ordinary non-connector parts do not expose automation. Coolant connectors also
provide shared process item automation; their fluid access remains isolated.

Forge fluid handlers and native HBM pipes use the same routing and fluid/pressure
validation. Process inputs require the selected lane's expected fluid; coolant
ports cannot spill failed bucket transfers into process tanks. Process outputs
are drainable. Active input tanks are protected from accidental extraction.

To change to an incompatible fluid recipe: clear the lane's selection, drain its
leftover input fluids through a process port, then choose the new recipe. Clearing
does not void fluid. Same-ID datapack recipe reloads also preserve old fluid and
reject incompatible refills; use the same clear, drain and reselect procedure
to recover from changed fluid requirements. Matching internal process
outputs can feed inputs at a bounded 50 mB per pair per tick.

## Persistence, visuals and limits

Each lane saves its own recipe, progress and recipe fingerprint alongside the
inventory, process fluids, coolant, energy and orientation. Existing ten-slot
placeholder inventories are retained and expanded. An actual two-JVM restart
fixture checks four distinct active lanes and resumes their processing.

The original Base, optional Frame and two animated fans render once, with the
machine loop sound while processing. The item model is fitted inside its slot.
The original artwork/geometry retains the project's legacy asset attribution;
see the repository license and attribution notices. Liquefactor, Solidifier and
Radgen OBJ repairs in this batch fix missing UV indices, not their unfinished
machine behavior.

Menu energy and progress values are encoded as 16-bit words to match Minecraft's
actual container packets; the Chemical Plant receives the same overflow repair.
Controls are server validated and do not load absent controller chunks. Client
smoke checks cover the lane selector, exact energy synchronization, animated
parts, sound, model bounds and fresh screenshots. Full legacy computer-control
integration and every historical factory extension remain outside this slice.
