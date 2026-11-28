# Dud salvage and common resource processing

For the later limestone/concrete fallbacks, cave deposits, borax refining and
optional Tinkers melting/casting, see [Minerals and Tinkers](MINERALS_AND_TINKERS.md).

Forge 1.20.1. All items and blocks below use their existing `hbm_m` IDs. Recipes
are visible in JEI; the defuser, duds, plutonium billet, TNT ball and Custom Nuke
also have JEI information pages explaining the non-crafting salvage step.

## Recovering fuel from a dud

Craft a **Defuser** (JEI: `hbm_m:crafting/defuser`), then right-click a placed dud.
The block disappears and its materials drop beside it. No mining or explosion
is needed. The operation runs on the server, requires permission to interact and
build, and cannot pay twice if both hands or two players try the same dud.
Existing world-generation duds work; no new world or new scrap item is needed.

| Dud | Recovered materials |
| --- | --- |
| Nuclear | 4 plutonium billets + 8 TNT balls |
| Salted nuclear | 2 plutonium billets + 8 TNT balls + 8 raw cobalt |
| Conventional | 8 steel plates + 16 TNT balls |

These are the existing salvage yields, now connected to usable nuclear paths:

1. **Direct loading:** put the nuclear dud's 8 TNT balls and 4 plutonium billets
   into the Custom Nuke inventory. This gives 16 explosive points and 60 nuclear
   points: a nuclear profile with radiation and fallout. Its configured radius
   cap still applies. The normal arming, fuse, disarming and persistence rules
   apply to this loadout too.
2. **Refinement:** put one billet in a powered centrifuge. After 145 working
   ticks it produces **5 Pu-239 nuggets + 1 Pu-240 nugget**, consuming 3,625 HE.
   Both output slots need room. Nine Pu-239 nuggets craft into a Pu-239 ingot.
3. **Fuel module:** craft a Pu-239 ingot surrounded by four copper plates at the
   corners and four lead plates on the edges into the existing Custom Nuke
   nuclear module. The U-235 version of this recipe remains available.

TNT balls contribute 2 explosive points each; nuclear fuel needs at least 16
explosive points to activate. Other accepted explosives can satisfy the same
gate. A billet contributes 15 nuclear points, a bulk plutonium ingot 22.5, and a
Pu-239 ingot, U-235 ingot or nuclear module 30. These values are explicit data in
`data/hbm_m/hbm_bombs/custom_nuke.json`, not tag-based hazard assignments.
Enriched ingots can also load directly without crafting a module.

Refining preserves material quantity: a billet contains six nuggets. The direct
billet route sacrifices some Pu-239 yield for convenience compared with first
recombining billets/nuggets into bulk ingots and using the existing 8:1 ingot
separation recipe. The recovered Pu-240 is a real coproduct, not discarded.
Uranium has its own existing centrifuge route (8 U-238 nuggets + 1 U-235 nugget
per bulk uranium ingot). Plutonium is **not** magically converted into uranium,
and natural uranium ingots are not accepted as ready-to-use Custom Nuke fuel.

Recovered plutonium is radioactive. Use the existing protection and shielded
storage; defusing does not make concentrated nuclear material safe to carry.

## Common ores and resource strata

Normal mining drops remain unchanged. Recipes below also give Silk Touch blocks
and the two published stratum IDs (`resource_*` and `stone_resource_*`) a usable
processing path. A shredder needs power and two working blades, such as **Steel
Blades** (`blade_steel`); centrifuges need power and free output slots.

| Input (one block/item) | Shredder output | Vanilla furnace / blast furnace output |
| --- | --- | --- |
| Limestone stratum, either ID | 4 limestone dust | — |
| Limestone lump | 1 limestone dust (existing) | — |
| Asbestos stratum, either ID | 4 asbestos dust | 1 asbestos ingot |
| Asbestos ore | 2 asbestos dust | 1 asbestos ingot |
| Lignite ore | 4 lignite dust | 1 lignite |
| Lignite lump | 1 lignite dust | — |
| Bauxite stratum, either ID | 2 aluminium dust | 1 aluminium ingot |
| Hematite stratum, either ID | 2 iron dust | 1 iron ingot |
| Malachite stratum, either ID | 2 copper dust | 1 copper ingot |
| Malachite chunk | 1 copper dust | 1 copper ingot |
| Sulfur stratum, either ID | 6 sulfur | 1 sulfur |
| Sulfur ore | 4 sulfur | 1 sulfur |
| Fluorite ore | 3 fluorite | 1 fluorite |
| Cinnabar ore | 2 cinnabar | 1 cinnabar |

Metal/asbestos dusts use their existing smelting routes. Lignite dust now burns
for 1,000 furnace ticks, like a lignite lump, and can be cooked back into a lump
(no XP). The higher-yield centrifuge route now returns six lignite dust and one
gravel per lignite ore, matching the legacy recipe. The existing asbestos
centrifuge route yields three dust and gravel.

Limestone dust already has a use: one dust and three clay balls craft four
cement dust (`crafting/limestone_cement`). The existing asbestos recipes remain
available; this change adds no disease or hazard from carrying, mining or
processing ordinary asbestos, and no coal/black-lung mechanic.

The existing **Airborne Asbestos Particles** block can cause **Asbestos-Related
Cancer** after 30 seconds of total unprotected exposure. Leaving the cloud
stops new exposure; the effect reduces movement speed and attack damage for
five minutes by default. An equipped asbestos, hazmat, or PaA battle-hazmat
chestplate blocks new exposure on its own. Ordinary armor does not. The
`enableAirborneAsbestos` server setting disables new exposure. This does not
add clouds to mining or machine processing.

The limestone-stratum and lignite-centrifuge yields restore legacy processing.
The other newly added simple stratum/ore routes are **modern HBM fallback
recipes**, not a claim that the entire legacy Bayer process or crucible
facility has been ported. Powered grinding yields more than direct cooking.

## Compatibility and checks

Ore and material inputs use existing `forge:ores/*`, `forge:dusts/*` and plate
tags where appropriate. Both HBM stratum IDs share HBM-owned recipe-only tags.
Third-party recipe and tag definitions are not overwritten, and shared tags do
not transfer HBM hazards to another mod's materials.

The new JSON recipes use the existing JEI categories and deterministic ProjectE
recipe mapper. They do not add blanket EMC values to ores or bypass the
configured ProjectE policy; worldgen-only materials still need a source value
before ProjectE can derive their products.

Permanent `SalvageResourceGameTests` exercise the real defuser interaction,
exact-once drops, permission/tool refusal, the armed salvage loadout's NBT,
powered centrifuge progress/reload and blocked outputs, powered ore shredding,
both stratum IDs, cooking ingredients, fuel value and Pu-239 module crafting.

### Verification (2026-09-06)

- Datagen and generated-resource validation passed.
- All 92 dedicated-server GameTests passed HBM-only and with Mekanism + ProjectE.
  Both BALANCED and PERMISSIVE test configurations were exercised. In PERMISSIVE
  mode, the new regression verifies positive EMC for the billet, both separated
  isotopes and nuclear module, and that the coproducts' total EMC does not exceed
  the billet's value. The isolated test configuration was restored afterward.
- All 13 unit tests (six suites) passed.
- The exact reobfuscated release JAR passed the Forge 47.4.20 production-server
  boot, persistence-setup and late-bound class-linkage smoke test.
- The real JEI client joined an integrated world and passed its GUI, recipe-sync
  and interaction smoke test using Mesa llvmpipe software rendering. The first
  NVIDIA-backed attempt crashed in native OpenGL during Forge's early loading
  screen; hardware-accelerated client validation did not pass in this environment.
  No host graphics settings or live game/server installations were changed.
