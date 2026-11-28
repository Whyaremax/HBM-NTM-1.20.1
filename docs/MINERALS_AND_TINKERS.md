# Mineable minerals and Tinkers' Construct

Forge 1.20.1. “Hematite” is the iron-bearing resource; no item named “Hermite”
is registered. Both published stratum variants (`resource_*` and
`stone_resource_*`) keep their IDs and processing recipes.

## What to do with mined resources

| Resource | Useful route |
| --- | --- |
| Limestone lump | Craft into one limestone powder; powder + three clay balls makes four cement |
| Limestone stratum | Shred into four limestone powder |
| Cement | One cement + two sand + two gravel + one water bucket crafts four HBM concrete; the empty bucket is returned |
| Slag block | Shred into four cement, restoring the legacy yield |
| Hematite | Furnace/blast furnace → one iron ingot; shredder → two iron powder |
| Malachite | Furnace/blast furnace → one copper ingot; shredder → two copper powder |
| Bauxite | Furnace/blast furnace → one aluminum ingot; shredder → two aluminum powder |
| Asbestos stratum | Shred into four asbestos powder; furnace → one asbestos ingot, for existing cloth/building/armor recipes |
| Asbestos stalactite or stalagmite | Shred into one asbestos powder |
| Sulfur stratum | Shred into six sulfur; furnace → one sulfur |
| Sulfur stalactite or stalagmite | Shred into one sulfur |
| Deep borax/cinnabar blocks | Shred into five borax/cinnabar respectively; useful for Silk Touch blocks |
| Borax | Chemical plant: three borax + 1,500 mB sulfuric acid → one boron powder, 300 working ticks at 100 HE/t |
| Lignite | Existing fuel and shredder/centrifuge routes; dust is also furnace fuel |
| Fluorite/cinnabar | Existing ore processing and hydrofluoric-acid/mercury production routes |

With ProjectE active, a mined **Limestone Lump** is 4 EMC. Its powder derives
the same 4 EMC from the 1:1 crushing recipe; cement and concrete remain
recipe-derived. Sulfur uses the existing 64 EMC in either active policy.
Off mode adds neither price, and the recipes do not give a fixed value to
limestone deposit blocks or to any third-party items.

Boron powder smelts into the existing boron ingot, used by reactor-control and
other engineering recipes. The chemical-plant borax route is a modern fallback
for legacy crystallizer refining: three borax produced nine tiny boron dusts,
equivalent to one full powder. It does not claim the unfinished tiny-dust
crystallizer path is now implemented.

The existing powered concrete recipe remains more cement-efficient: one cement,
eight sand, eight gravel and 2,000 mB water produce sixteen concrete. These
recipes accept vanilla water. Shredders need power and two working blades.
No new carrying/mining disease, foreign-item hazards or blanket EMC values are
introduced. The existing ProjectE policy and recipe mapping remain in charge.

JEI now includes usage information for limestone/slag and the three metallic
strata. Recipe discovery no longer fails when a shredder ingredient is an array
of alternatives (such as the two cave-formation variants).

## Optional Tinkers integration

The fixture uses the installed `TConstruct-1.20.1-3.11.2.166.jar` and
`Mantle-1.20.1-1.11.104.jar`. Neither dependency is bundled or required by HBM.
New recipes are gated by `forge:mod_loaded` and live under
`hbm_m:compat/tconstruct/melting/`; no Tinkers recipes are replaced.

| HBM input | Molten output | Minimum temperature |
| --- | --- | --- |
| Either Hematite stratum | Iron, 180 mB base with Tinkers metal-ore scaling | 800 |
| Either Malachite stratum | Copper, 180 mB base with Tinkers metal-ore scaling | 500 |
| Either Bauxite stratum | Aluminum, 180 mB base with Tinkers metal-ore scaling | 425 |
| Malachite chunk | Copper, exactly 90 mB (one ingot) | 500 |
| Cobalt billet | Cobalt, exactly 60 mB (six nuggets) | 950 |

The three ore recipes use Tinkers' configured ore yield; melter, smeltery and
foundry settings may differ. Chunks and billets deliberately do not receive an
ore multiplier. Standard ingot/dust/ore/plate melting and casting use Tinkers'
existing Forge-tag recipes wherever the corresponding material/form exists.
The test explicitly checks vanilla iron/copper/gold and HBM aluminum, cobalt,
lead, steel, tungsten and bulk uranium ingots. Nickel is not an HBM ingot in this
port. Other metal temperatures may require fuel hotter than lava.

Pour metal into the normal casting table with an ingot cast. Tinkers selects
the output from its standard ingot tags; an equivalent ingot from another mod
remains usable in HBM tag-based recipes. This is not a new set of Tinkers tool
materials, nor a bridge between HBM's internal crucible units and Forge fluid
tanks. No isotope/enriched-fuel conversions or fictitious molten asbestos are
added. Non-metal minerals retain their HBM processing routes.

Recipe formats were checked against the installed JAR and
[SlimeKnights' implementation](https://github.com/SlimeKnights/TinkersConstruct/tree/1.20.1/src/main/java/slimeknights/tconstruct/library/recipe).

## Verification commands

Run one Gradle invocation at a time. `hbm.tinkersTestMods` loads only the two
filename patterns above, not the rest of a modpack directory.

```sh
./gradlew :1.20.1-forge:runData :1.20.1-forge:verifyGameTestServer :1.20.1-forge:test
./gradlew -Phbm.tinkersTestMods=/path/to/mods :1.20.1-forge:verifyGameTestServer
./gradlew -Phbm.tinkersTestMods=/path/to/mods -Phbm.jeiRuntime=true :1.20.1-forge:verifyClientSmoke
./gradlew :1.20.1-forge:verifyReleaseJarRuntime
```

New GameTests craft limestone → cement → concrete and verify the bucket return,
run borax through a powered chemical plant, check optional recipe loading and
metal tags, and run three actual lava-fueled Tinkers melters with casting tables
to produce iron, copper and aluminum ingots. The latter checks use real block
ticks and fluid/item capabilities, not simulated recipe outputs alone.

### Results (2026-09-06)

- Datagen/generated-resource validation passed; all 13 unit tests passed.
- All 102 GameTests passed both HBM-only and with the Tinkers/Mantle fixture.
- The real JEI + Tinkers client joined a world and passed the existing GUI,
  interaction and recipe-sync smoke checks, with both JEI plugins registering
  successfully and no recipe-parsing errors. Mesa llvmpipe software rendering
  was used; hardware rendering/shader compatibility was not tested in this run.
- The reobfuscated release JAR passed the HBM-only Forge 47.4.20 production-server
  boot, persistence-setup and late-bound linkage checks and shut down cleanly.
  Tinkers machine interaction tests used the development GameTest server.
- Release SHA-256: `457c23bb83ff767d03ff2bc81e94514d3d2994e95d5006b2395dbfb9acc38038`.

No live modpack/server files or existing player worlds were changed. This tests
the selected dependencies, not every mod in the live server's modpack.
