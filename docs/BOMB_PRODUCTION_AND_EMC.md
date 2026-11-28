# Bomb production and EMC map

This is the survival-production contract for the eleven placeable bombs. JEI is
the recipe browser of record; this document explains the larger dependency graph
and the ProjectE rules that are difficult to see from one recipe page.

## Machine bootstrap

1. Build the Blast Furnace and Advanced Assembly Machine at the appropriate
   anvil tiers. The advanced assembler is the non-circular bootstrap machine.
2. Use the advanced assembler to build the legacy Assembly Machine, Press,
   Chemical Plant, Centrifuge, Cyclotron, and Zirnox as needed.
3. The basic Assembly Machine still uses templates. The Advanced Assembly
   Machine can perform the same deterministic recipes without making the player
   obtain a machine from its own recipe.
4. `controller_advanced` has a high-power fallback in the Advanced Assembly
   Machine using an ordinary controller, advanced circuits, Desh, magnetized
   tungsten wire, and diamonds. This keeps bomb and launch-system progression
   available until the legacy precision-assembler electronics family is ported.

All ordinary metal inputs use material-specific `forge:*` tags. Compatible
Mekanism, Thermal, IC2-style, and other Forge-tagged forms can replace an HBM
form. HBM-only items remain present in every tag, so no optional mod is required.

## Critical material paths

| Required material | Survival path |
|---|---|
| Flux | Any Forge-tagged coal dust plus sand at the crafting table |
| Gunsteel | Steel, flux, and coal dust in the Chemical Plant; this substitutes for the not-yet-ported coker/rotary-furnace pair |
| Dura steel | Five steel, three tungsten, and one cobalt produce nine ingots in the Chemical Plant, preserving the legacy crucible ratio |
| Beryllium nuggets | Smelt naturally generated beryllium, then use the lossless ingot/nugget conversion; this feeds Fat Man, Mike, and F.L.E.I.J.A. cores |
| Petroleum, light oil, aromatics, and unsaturateds | Extract crude oil with a Derrick or Fracking Tower, fractionate it in the Chemical Plant, then use the two bomb reforming recipes; their outputs preserve the useful legacy reformer ratios |
| Mercury | Cinnabar produces sulfur and 100 mB mercury in `bomb_mercury_extraction`, matching the legacy combination-oven yield |
| Sour gas and TATB | Sulfur plus hydrogen produces sour gas; sour gas and nitric acid convert TNT balls into TATB in the Chemical Plant |
| U-235 and U-238 | Uranium ore to uranium ingot, then `bomb_uranium_isotopes` in the Centrifuge |
| Neptunium | Quartz to lithium powder in the Chemical Plant; make lithium particles; Cyclotron lithium particles plus uranium dust |
| Plutonium | Repeat the Cyclotron lithium-particle chain with neptunium dust, then smelt the plutonium powder |
| Pu-239 | Plutonium ingot through `bomb_plutonium_isotopes` in the Centrifuge |
| Sparkticle (ionized particles) | Albion collision: Strange Capsule and Magic Powder at a minimum of 12,500 momentum. See the [verified accelerator loop](ARMOR_AND_FIRST_AID.md#sparkticle-accelerator-route). The assembler shortcut is removed. |
| Schrabidium and antimatter | Plutonium particles plus an ionized particle in the Cyclotron; each operation produces a schrabidium nugget and 1,000 mB antimatter |
| Magnetized tungsten | Tungsten ingot plus a schrabidium nugget in the Blast Furnace; press the result with the wire stamp |
| Solinium | Schrabidium ingot through `bomb_schrabidium_solinium` in the Centrifuge |
| Euphemium | Pu-239 nuggets, ionized particles, and cyclotron antimatter in the Chemical Plant |
| Dineutronium | Euphemium ingots, ionized particles, and cyclotron antimatter in the Chemical Plant |
| Desh | Centrifuge naturally generated rareground ore into Desh mix and zirconium, then refine the mix with light oil and mercury in the Chemical Plant |
| Deuterium | Ordinary Minecraft water to heavy water, then heavy water to deuterium in the Chemical Plant |
| Tritium | Assemble a Zirnox lithium rod, breed it in an operating Zirnox, then extract the completed rod in the Chemical Plant |
| SAS3 | Schrabidium powder, sulfur, and peroxide in the Chemical Plant, then fill an empty cell |
| Nuclear waste | Deplete a natural-uranium rod in the Zirnox and reprocess it in the Chemical Plant |

The isotope centrifuge recipes and ingot/nugget conversions conserve nine
nugget-sized material units. Powder smelting and shredding remain recycling
steps; they are no longer mistaken for a material's original source.

### Ore Acidizer and centrifuge repair

Use `hbm_m:crystallizer`, the functioning Ore Acidizer multiblock. An old
`hbm_m:machine_crystallizer` placeholder can be converted to it at a crafting
table. The Acidizer accepts power and acid through every outside block of its
bottom layer, including the center of each side. A normal recipe consumes
1,000 FE/t for 600 ticks (600,000 FE) and 500 mB of the specified acid. Sulfuric
acid and peroxide are different inputs; JEI shows which each recipe needs.

Ordinary mined raw uranium, thorium, tungsten, titanium, and the other registered
raw metals now have `forge:raw_materials/*` tags and can be acidized alongside
their ore blocks. The plutonium-ore recipe is an optional integration: HBM does
not generate plutonium ore. Its HBM-only route is four manufactured plutonium
ingots plus 500 mB sulfuric acid into one plutonium crystal. Centrifuging that
crystal returns four powders, with no free-polonium byproduct or productivity
bonus on the ingot-to-crystal step.

The actual centrifuge now checks loaded JSON recipes before its legacy table.
This makes the uranium-isotope, plutonium-isotope, and solinium fallbacks above
executable and lets datapacks override legacy processing. JEI uses the same
precedence after joining a world. Crystal processing is published as generated
recipes, including previously missing rare-earth and cinnabar outputs; registry
references replace misspelled or absent legacy byproduct IDs. Niter crystals
continue directly into the Chemical Plant's existing niter chemistry.

Radioactive HBM ingots and powders have equal per-item radiation; nuggets and
tiny powders carry one ninth, billets six ninths, and storage blocks nine times
the ingot value. Plutonium is 7.5 per ingot/powder and 30 per four-unit crystal.
Uranium/thorium concentrates include their extracted radium's emissions while
small natural uranium/thorium forms remain safe. These rules never inspect
Forge tags to assign hazards to another mod's items.

`OreProcessingGameTests` exercises cable/FE input, acid consumption, a full
600-tick Acidizer cycle, all three isotope recipes through the real centrifuge,
raw-material acceptance, crystal downstream processing, every generated recipe's
item inputs, and radiation conversion ratios. The JEI client smoke also opens
and captures the four-ingot plutonium recipe and rejects empty-tag barriers.

## Bomb routes

| Bomb | Major gates beyond its empty shell |
|---|---|
| The Gadget | Pu-239/U-238 core, explosive lenses, gold wiring |
| Little Boy | U-235 target and bullet, shielding, cordite propellant, igniter |
| Fat Man | Plutonium/beryllium core, four TATB explosive lenses, firing unit |
| Ivy Mike | Fat Man lenses, Pu-239/beryllium primary, U-238 casing, ten deuterium cells, cooling unit |
| Tsar Bomba | Fat Man lenses and primary, deuterium assembly, four tritium cells, Pu-239 secondary |
| Prototype | Four SAS3 cells, four uranium rods, six lead rods, two neptunium rods |
| F.L.E.I.J.A. | Six U-235/neptunium cores, three schrabidium charges, two pulse igniters |
| Solinium/Blue Rinse | Solinium/euphemium core, four propellants, four igniters |
| N2 Mine | Twelve demolition-charge assemblies; its shell uses twelve magnetized-tungsten wires |
| Balefire Bomb | Balefire egg plus a spark battery made with dineutronium and magnetized tungsten |
| Custom Nuke | Data-scored TNT, nuclear, fusion, antimatter, dirty, fallout, and schrabidium modules |

Bomb kits are creative/admin testing tools. They intentionally have no survival
recipe and can never receive EMC.

## ProjectE behavior

HBM does not assign fixed values to completed bomb parts or shells. Those values
are derived from the active server recipes, so a modpack's copper, lead, uranium,
wire, and circuit definitions remain authoritative. In `PERMISSIVE` mode, HBM
does publish the following source anchors because ProjectE intentionally gives
ores no EMC and cannot see reactor time/state changes or account for machine
power as an ingredient.

| Source anchor | EMC |
|---|---:|
| Beryllium ingot | 2,115 |
| Cobalt ingot | 18 |
| Titanium ingot | 18 |
| Tungsten ingot | 2,043 |
| Uranium ingot | 2,043 |
| Schrabidium ingot | 131,067 |
| Processed Desh mix | 8,192 |
| Nuclear waste | 504 |
| Niter crystal | 1,024 |
| Sulfur | 64 |
| TATB ball | 768 |
| Crude oil, air, heavy water, antimatter | 1 per mB |
| Nitric acid | 1 per mB |
| Mercury | 4 per mB |
| Tritium | 32 per mB |

Metal anchors use material-specific Forge tags so equivalent third-party ingots
receive the same EMC interoperability. This is EMC metadata only; it does not
assign HBM hazards to third-party items. Hydrogen intentionally has no EMC: its
bulk recipe costs less than ProjectE's minimum positive value of 1 EMC per mB,
so pricing it would create a gas loop. The downstream TATB anchor preserves the
bomb-production graph without pricing that bulk gas.

| `projectEPolicy` | Bomb-production behavior |
|---|---|
| `OFF` | No HBM machine recipe mappings or HBM source anchors |
| `BALANCED` | Ordinary deterministic processing is mapped; weapons, bomb components, fuels, waste, and exotic materials remain excluded |
| `PERMISSIVE` | Deterministic bomb shells/components and conservative HBM source anchors are mapped in addition to ordinary processing |

The Cyclotron's runtime table produces an item and antimatter atomically. Its
PERMISSIVE neptunium/plutonium mappings reserve the simultaneous antimatter as a
signed remainder, rather than using fixed metal prices. The Acidizer's deterministic
plutonium concentrate conversion uses the actual four-ingot and 500 mB sulfuric
acid invoice; the downstream Centrifuge still returns four powders. The mapper
omits EFFECT-productivity rows. Press recipes charge only the consumed material,
never the reusable stamp. Deterministic multi-output machine recipes divide the
input value across all produced units. Chance outputs, NBT-bearing outputs,
frequency tools, templates, custom missiles, satellites, and preloaded bomb kits
are never treated as generic EMC outputs.
