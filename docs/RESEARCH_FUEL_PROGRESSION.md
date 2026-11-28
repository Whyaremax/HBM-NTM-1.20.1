# Research fuel progression

The seven existing Research Reactor plate IDs are retained. This slice closes
the formerly missing U-233 and Pu-238/beryllium source paths using the working
Research Reactor/RBMK irradiation recipes and the powered Centrifuge. These are
explicit modernization fallbacks, not a claim that the complete legacy breeder,
gas centrifuge and SILEX facilities have been ported.

## Uranium-233

1. Irradiate a thorium ingot into a thorium-fuel ingot (the existing shared
   neutron recipe, 10,000 neutron equivalents).
2. Centrifuge that thorium-fuel ingot into eight thorium-fuel nuggets and one
   U-233 nugget. The machine consumes 25 HE/t for 145 ticks. All nine nugget-sized
   material units are accounted for.
3. Pack nine U-233 nuggets into one U-233 ingot. The eight-nugget thorium-fuel
   remainder can also be collected and repacked nine at a time; no arbitrary
   fresh-material seed or circular ingot/powder loop is required.
4. Use the existing assembly template: one U-233 ingot and two aluminum plates
   make one U-233 fuel plate at 500 HE/t for 120 ticks.

The original mod obtains U-233 by processing neutron-exposed thorium material;
the modern nine-unit centrifuge split deliberately differs from SILEX's legacy
probabilistic pellet/waste recovery ratios.

## Plutonium-238/beryllium

1. Irradiate one U-235 ingot into one neptunium ingot at 30,000 neutron
   equivalents.
2. Irradiate that neptunium into one Pu-238 ingot at another 20,000 neutron
   equivalents. Both steps are necessary; ordinary crafting does not perform
   either transmutation. This follows the original breeder's two-stage
   U-235 -> neptunium -> Pu-238 gameplay chain.
3. Assemble the Pu-238 ingot with one beryllium ingot and two aluminum plates
   into a Pu-238/beryllium source plate (500 HE/t, 120 ticks).

Existing plutonium -> Pu-239/Pu-240 bomb-material separation is unchanged.
The new input recipes use Forge material tags, without assigning HBM hazards to
third-party tag members. These are only interchangeable recipe inputs; outputs
remain explicit HBM-owned isotopes with their existing hazard assignments.

## Practical notes and verification scope

Research plates now retain all seven isotope identities on depletion, including
newly restored U-233/U-235/Pu-239 waste IDs. Depletion produces a hot plate;
cooling and the separate PUREX facility recover actual coproducts. Existing
generic waste is not assigned a guessed isotope. See the
[PUREX recovery chain](PWR_REACTOR.md#purex-recovery) for cooling costs and the
remaining original spent-fuel-pool gap.

Start the reactor with the already supported Ra-226/beryllium source plate and
U-235 fuel beside it; keep the pool fully cooled. Neutron production, not
electrical energy, powers irradiation. The centrifuge and assembler accept
ordinary Forge Energy. Empty the irradiation output between the two Pu-238
steps. Fuel recipes and shared irradiation recipes appear in JEI.

Three new nine-nugget packing/unpacking pairs preserve U-233, Pu-238 and
thorium-fuel material identity and counts. No new item IDs or fictitious
irradiation recipes are added. In ProjectE PERMISSIVE mode, actual deterministic
item-output irradiation recipes now participate in the recipe mapper; fluid
irradiation EMC and time-dependent fuel depletion policy are unchanged.

The obsolete fixed tag-wide neptunium/plutonium anchors are removed. Owned
neptunium and plutonium source values instead follow the real breeding and
Cyclotron recipes. For the two relevant Cyclotron nuclear outputs, the mapper
subtracts the simultaneously produced antimatter's existing EMC using the
public collector's signed input counts, as ProjectE does for crafting
remainders. It does not map the same input EMC to both coproducts or force a
third-party isotope price. Natural HBM thorium's processed ingot is the new
owned-only worldgen source anchor (2,043 EMC); fuel/isotope outputs remain
recipe-derived. Other legacy Cyclotron transmutations are not newly repriced.
OFF/BALANCED behavior is unchanged. Server-defined/custom mappings can still
override this policy and should be checked with the conservation tests.

GameTests exercise a real water-cooled reactor, all nine thorium separation
cycles, exact Forge Energy consumption, material conservation, both actual
fuel assemblies, packing through the recipe manager, recipe network round trips
and optional priced-output EMC conservation. The reachability audit is still a
static dependency graph, not a full survival playthrough or full reactor parity.
