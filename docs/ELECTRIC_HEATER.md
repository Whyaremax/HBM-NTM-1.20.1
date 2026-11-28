# Electric Heater

The restored machine keeps the published `hbm_m:electric_heater` block/item ID.
Its original 1.7.10 identity was `heater_electric`; this is an explicit parity
mapping, not a second interchangeable item. Its source-default behavior is now
**behavior-complete**, with accepted release `electric-heater-7ee65ae5`. Dedicated
server, real client, native/Mekanism power, ProjectE safety and two-JVM recovery
checks pass. This is one machinery slice, not completion of the whole mod.

## Construction and placement

Construct one heater on a tier-three Desh Anvil (`OIL` tier) or a higher-tier
anvil, using its construction recipe. Keep the counted materials in your player
inventory; this is not a two-slot repair or an Assembler shortcut.

| Requirement | Count |
| --- | ---: |
| Plastic ingots (`forge:ingots/plastic`) | 4 |
| Copper ingots (`forge:ingots/copper`) | 8 |
| Steel plates (`forge:plates/steel`) | 8 |
| Ordinary Tungsten Coils | 8 |
| Integrated Circuit, the modern BASIC-circuit identity | 1 |

Plastic may be combined across valid tag members, such as two Polymer and two
Bakelite ingots. PVC, magnetized tungsten coils and Analog Circuits are not
substitutes for these source identities. Recipe ID:
`hbm_m:anvil/oil/electric_heater`. Compatible recipe tags do not assign HBM
hazards to another mod's materials.

The formed heater occupies twelve cells: a 3-by-4 footprint, one block high.
The clicked facade is two blocks in front of the controller. The only electrical
connection is the outward face of that facade proxy; connect the cable one block
farther out. Neither the controller nor ordinary casing is an electrical port.
The whole footprint must be loaded, clear and permitted before placement.

For a Combination Oven or Coker, put that machine's controller directly above
the heater's controller, not above its facade. Their original full bodies are
required independently; the Electric Heater does not replace their processing
or material inputs.

## Controls and power

Right-click the core or an owned part with an HBM screwdriver to cycle settings
0 through 10, then back to 0. There is no invented inventory GUI. The look-HUD
shows retained thermal units, selected input/output rates and the setting.

For setting `s`, the original operating curve is:

- Electrical consumption: `floor(s^1.4 * 200)` HE per paid server tick.
- Heat generation: `100 * s` TU per paid server tick.
- Nominal electrical capacity: twenty ticks of the selected consumption.

Setting 1 therefore consumes 200 HE/t and generates 100 TU/t, with a 4,000 HE
nominal buffer. Setting 10 consumes 5,023 HE/t and generates 1,000 TU/t, with a
100,460 HE nominal buffer. A source tick runs only when its full electrical bill
can be paid; the hum is active only for paid operation.

The facade accepts native HBM power and Forge Energy through the existing
1 FE = 1 HE bridge. Forge intake obeys `enableExternalEnergy` and
`externalEnergyTransferLimit`. External cables that expose compatible Forge
Energy can use that interface; this is not a claim that every Mekanism/Joules
adapter or modpack configuration has been runtime-tested.

Lowering the setting, including switching off, preserves electricity already in
the buffer. Intake stops while retained electricity exceeds the new nominal
capacity. Setting 0 accepts no fresh electricity. The observable FE capacity
still includes retained energy, rather than reporting stored energy above its
capacity or silently deleting it. No electrical extraction is exposed.

## Thermal behavior

Every distinct natural server tick retains `floor(heat * 999 / 1000)` TU. This
thermal loss continues while electrical heating is off. The heater can also
take actual thermal units from a valid source immediately below its controller;
it retains 85% of the amount that source really committed, rounding down. The
remaining transfer loss is not refunded or converted into electricity.

Thermal consumers pull actual available TU through the transactional heat
interface. Simulation does not change balances, and integer overflow never
permits a paid electrical tick to discard generated heat. A cable is not direct
power for the heat-only Combination Oven or Coker: the heater performs the real
electrical-to-thermal conversion first, followed by the consumer's own thermal
work and loss rules. An arbitrary fluid, steam tank or compatibility tag cannot
stand in for an actual thermal source.

The source machine's static model, skin and electrical hum are retained. There
is no new global pollution, radiation or item-tag hazard attached to this heater.
Production heaters and their consumers do not force-load their chunks.

## Old blocks, saved state and recovery

An old plain decorative heater cannot silently grow through a base when a world
loads. It remains paused with a compact one-cell warning preview. Sneak-use it
with an empty hand to request rebuilding. All twelve cells must be loaded and
permitted, and surrounding cells must be air or parts already owned by that
controller. A blocked request leaves neighbors and retained balances unchanged.
Clear or move an obstruction yourself before retrying.

Current state saves electricity, heat, settings, cumulative diagnostics and the
last processed world epoch. Duplicate callbacks cannot repeat heat decay,
donor extraction or electrical conversion. Breaking the machine carries its
retained resources in the single controller item; no second loose resource copy
is dropped. The portable heater is excluded from ProjectE transmutation to
prevent duplicating paid electrical/thermal state.

Unknown versions, malformed fields and non-boolean control bytes are quarantined
without rewriting the original raw saved record. They cannot accept fresh
energy, export heat or be healed by the ordinary rebuild action. Keep a backup
and use a supported migration when one becomes available; do not treat a rebuild
as a generic reset of unknown saved data.

## Acceptance coverage

The following fixtures pass in the accepted release; detailed commands, hashes,
logs and limits are recorded in `docs/RECIPE_AUDIT.md` and the release receipt:

- `ElectricHeaterGameTests`: physical geometry, all settings, finite power and
  an actual above-core Combination reaction.
- `ElectricHeaterLifecycleGameTests`: native battery/wire routing, actual HeatEx
  transfer, stale proxy views, legacy rebuilding, quarantine and portable state.
- `ElectricHeaterProgressionGameTests` and `AnvilInventoryRequirementGameTests`:
  counted tag requirements, atomic construction, recipe networking and genuine
  chemistry/pressing/circuit inputs.
- `ElectricHeaterRestartFixture`: two-JVM finite native supplies, real Combination
  and Coker partial work, exact saved state, recovery and no replay.
- `ElectricHeaterClientSmoke`: actual placement, screwdriver controls, rendering,
  HUD, hum, legacy recovery and selected source Anvil JEI interaction.
- `ElectricHeaterMekanismGameTests` and `ElectricHeaterEmcGameTests`: real finite
  Energy Cube/Universal Cable transport and plain/charged portable EMC rejection.

The staged release passes691 dedicated GameTests,123 JVM tests and79 Python
contracts, exact production Forge47.4.20 boot, two-JVM restart recovery and the
complete unfocused Linux software-rendered client suite. Five fresh heater
captures and the Chemical Plant icon/GUI captures were independently reviewed.
Manual full survival, multiplayer soak, native Windows, shaders/resource packs,
other optional source integrations and full mod-wide parity remain unverified.
