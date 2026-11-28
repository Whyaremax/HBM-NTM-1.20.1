# Optional modpack repairs (Forge 1.20.1)

These datapacks are **not embedded in the HBM JAR**. Install only the repair
needed by your pack. They do not change HBM reactor balance, radiation, ProjectE
values, or another mod's recipe outputs.

## Ad Astra + Mekanism: Venus sandstone

The reported September 5 log repeats this error:

```text
Incomplete recipe detected: mekanism:crushing/venus_sandstone_to_venus_sand
Empty item ingredient: {"tag":"forge:sandstone/venus_sandstone"}
```

Ad Astra **1.15.20** ships the recipe in its own JAR under the Mekanism
namespace, but does not populate that ingredient tag. With Mekanism
**10.4.16.80**, this triggers its broken-tags login warning and prevents the
crusher from accepting Venus sandstone. HBM does not supply that recipe.

`ad_astra_mekanism_tag_fix` adds only `ad_astra:venus_sandstone` to the missing
**item** tag, with `replace: false`. The entry is optional (`required: false`),
so removing Ad Astra does not introduce a missing registry reference. Existing
tag entries are preserved; slabs, stairs, and unrelated sandstones are not
substituted. The original recipe still consumes one sandstone and produces
two Venus sand.

### Install

1. Build the ZIP with `./gradlew :1.20.1-forge:packageAdAstraMekanismTagFix`.
2. Copy `build/compat/ad_astra_mekanism_tag_fix-1.20.1.zip` into the affected
   world's `datapacks/` folder. Leave it zipped; do not put it in `mods/`.
3. Restart the server/world, or run `/reload` with operator permission and
   rejoin. Use `/datapack list enabled` to confirm the pack is enabled.
4. Test one Venus sandstone in a powered Mekanism Crusher: expect two Venus
   sand. Check newly generated log lines for the specific recipe error above;
   old lines in the current log will not be erased by a reload.

On a dedicated server this is server-side data; players do not need to install
the ZIP separately. Remove the ZIP and restart/reload to undo the repair. It
does not modify world blocks or items.

### Regression checks

The compatibility GameTests validate **all loaded Mekanism recipe objects**
using Mekanism's own `isIncomplete()` implementation, covering gas, slurry,
infusion, and fluid ingredients as well as items. The Ad Astra fixture also
runs a real powered Crusher to verify consumption and output.

For an optional local test fixture, point `hbm.adAstraTestMods` to a directory
containing exactly one Forge JAR each for Ad Astra, Botarium, Resourceful Lib,
and Resourceful Config. Only those four files are loaded from that directory;
the rest of a user's modpack is not loaded or modified.

```sh
./gradlew -Phbm.mekanismRuntime=true -Phbm.projecteRuntime=true \
  -Phbm.adAstraTestMods=/absolute/path/to/fixture-mods \
  :1.20.1-forge:verifyGameTestServer
```

The repaired fixture loads the exact packaged ZIP. Adding
`-Phbm.venusTagFix=false` uses a separate **unpatched** disposable world to
reproduce the failure; the recipe audit and crusher test are expected to fail
with Ad Astra 1.15.20. Normal HBM-only and HBM/Mekanism tests do not require Ad
Astra, and no external JARs are redistributed with this project.

Verified on Forge 47.4.20 (2026-09-05): the unpatched HBM/Mekanism/Ad Astra
fixture reproduces the exact missing-tag warning and fails both new checks.
With the packaged ZIP and ProjectE also installed, all **83 GameTests pass**,
including real Crusher processing; all **1,186 Mekanism recipes** have complete
ingredients. The test uses Ad Astra 1.15.20, Mekanism 10.4.16.80, Botarium 2.3.4,
Resourceful Lib 2.1.29, and Resourceful Config 2.1.3. This is not a full test of
every mod in the uploaded log.

## Other errors in the uploaded log

There are separate invalid recipes involving Create/Biomes O' Plenty,
Thermal/Tinkers' Construct, Thermal Processing rose gold, Farmer's
Respite/Miner's Delight, and a MEGA Cells recipe referencing missing
`mekanismgenerators:reactor_glass`. These are not repaired by the Venus tag
datapack. Their recipes and mod-version requirements need separate checks;
do not make unrelated ingredients interchangeable just to clear a warning.
