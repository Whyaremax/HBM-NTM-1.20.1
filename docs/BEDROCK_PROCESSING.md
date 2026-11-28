# Bedrock processing

This slice restores the original density-driven resource path. It does not make
every registered machine or the entire modernization roadmap complete.

## Finding and extracting resources

The Ore Density Scanner and world generation use the same six original resource
families and four-octave density algorithm: light, heavy, rare, actinide,
nonmetal and crystal. RAD is a processing grade, not a seventh resource family.
The Mining Drill now reaches the dimension's actual bedrock layer, including
negative Y. Deposits remain in place; each extraction still requires power, a
sufficient drill bit, output space and the deposit's indicated drilling fluid.

Tier one requires no drilling fluid. Higher densities require water, sulfuric
acid or solvent as indicated by the scanner. Samples retain all six densities
as validated, versioned NBT. Plain creative samples with no composition are not
processed into invented resources. Raw samples have no EMC value.
Existing saved deposits retain their stored tier/fluid metadata; this update
does not silently rewrite admin-customized deposits. Correct scanner/generator
agreement is guaranteed for newly generated deposits, not a blanket migration
of older value-noise-era deposit metadata.

## Ore Slopper

Place the controller with room for the original 3 × 7 × 4 footprint (83 owned
parts plus controller). Connect power, water and item automation to the eight
outward-facing base ports. The normal machine takes 600 ticks and 120,000 HE
per sample, converting 1,000 mB vanilla-compatible water into 1,000 mB SLOP.
Both tanks hold 16,000 mB. Drain SLOP and keep all six output slots available.
Allow about six blocks of visual clearance for the original raised gantry;
its model extends above the four-block ownership grid.
Speed/effect upgrades retain the original level-three caps and added costs.

Fractional ore credits stay separate by resource family and persist across
saves. Low-density samples may need repeated cycles before producing a whole
item. Changing a paid sample cannot reuse its processing progress. Backpressure
or missing power pauses work without silently consuming a new input.

Recovery mode stops processing and allows retained water to be drained. Normal
fluid extraction exposes waste only. Breaking a safe machine drops its item
inventory once and preserves fluid/fractional buffers in one stateful machine
item, excluded from EMC; it does not clone paid progress or power.

The original moving blades are dangerous only while processing. Their visible
open mouth has the original collision shape. `enableSlopperBladeDamage` is a
separate server toggle; this is not a passive asbestos or inventory hazard.

## Typed fragments and exact melting

The 43 original fragment identities replace whole-material yields accidentally
used by the old centrifuge tables. Existing generic fragment IDs are retained,
not guessed into a specific material. Every restored grade produces its actual
typed fragments and crumbs.

One ordinary fragment is 1/9 ingot: 1,000/9 modern mB. The Crucible preserves
ninth-mB remainders per element, including across saves and at tank-capacity
boundaries. JEI and recipe audit show exact integral batches, such as nine iron
fragments to 1,000 mB. ProjectE casting mappings use that same rational mass;
there is no positive finished-product EMC anchor or fictional reverse recipe.
Coal, lignite, emerald and diamond retain their original melting material and
integer-quantum yields rather than being silently converted to full gems.

Eleven non-smeltable mineral fragments lacked an original terminal recovery
operation. The documented modernization repair is a paid Chemical Plant wash:
nine same-kind fragments plus 250 mB water yield one corresponding mineral unit
and 250 mB SLOP in 100 ticks at 100 HE/t. This is explicitly a modern recovery
route, not a claim of an original 1.7.10 recipe. Smeltable fragments do not use it.

Only explicitly owned radium, polonium and technetium fragments emit radiation,
scaled to 1/9 of their full material. Small natural uranium/thorium portions
remain safe. Forge compatibility tags never transfer hazards to external items.

## Borax depth deposits

New Overworld chunks can generate the original radius-five borax deposit and
depth-stone shell near the dimension floor, at 1/16 rarity. The bottom layer
stays sealed; generation does not overwrite air, structures or other ores.
Actual ore loot supplies borax for its existing sulfuric-acid refining recipe.
`enableDepthDeposits` disables new deposit generation, not the processing
recipes. Existing chunks are not retro-generated.

## Verification boundary

The associated `RECIPE_AUDIT.md` entry records completed checks and artifacts.
Dependency reachability is not a full manual survival run. Exact released-JAR,
dedicated-server, real Linux client, ProjectE/Mekanism, and restart results must
remain distinct from native Windows, arbitrary modpacks and shader acceptance.
