# Machine processing repairs

These repairs target Forge 1.20.1. Existing registry IDs and recipe IDs are retained.

## Power and batch limits

- Heavy-water extraction now processes 20,000 mB vanilla water into 400 mB heavy water in 80 ticks at 2,000 HE/t. The former 100,000 mB batch could never fit a 24,000 mB tank. Yield and total energy/time per output are unchanged. Five batches supply the existing deuterium recipe.
- Crucibles accept Forge Energy directly on their controller, including FE-compatible external cables, at up to 500 FE per transfer. They can also pull FE from sources below the crucible, retaining their existing HBM-heater support. One FE supplies one heat unit; no power can be extracted. The external-energy enable/transfer-limit settings apply. Heat is saved across reloads.
- Arc furnaces now have a 200,000 HE buffer, accept up to 10,000 HE/FE per transfer, and consume 2,000 HE per processing tick. Use cables; the input slot is not a battery slot. Power loss pauses processing, and blocked outputs consume neither ingredients nor energy. Already-placed furnaces upgrade their former zero-capacity save data. The GUI shows stored HE.

## Ore Acidizer and Centrifuge

- Feed the Acidizer valid ore or concentrate ingredients before or after the acid arrives. Processing still waits for the correct fluid, full ingredient count and power. For barrels, select the acid with a fluid identifier (or establish it through a base port) and keep the empty-container return slot clear. A partially drained barrel keeps its exact remaining fluid; the last transfer waits if the returned barrel cannot fit.
- The Centrifuge keeps paid work during power interruptions and when any output slot is blocked. It resumes the same batch after saving and reloading. Swapping to a different feed or changing the recipe's outputs invalidates the paid work. The batch still costs 3,625 FE.
- A Phosphorus Crystal now centrifuges into two stacks of three red phosphorus powder, two white phosphorus ingots, and two blaze powder. The same recipe is available to JEI and the ProjectE Centrifuge mapper.
- ProjectE `PERMISSIVE` derives plutonium concentrate EMC from four accepted plutonium ingots and 500 mB sulfuric acid. It doesn't add a fixed item value or price the Acidizer's chance-based routes. `BALANCED` leaves plutonium concentrate unpriced; `OFF` publishes no Acidizer conversions.

## Restored chemical-plant routes

The working chemical plant hosts these legacy-inspired processing bridges while the original dedicated equipment is unfinished. They are normal machine recipes visible to JEI and the existing ProjectE mapper; ProjectE remains BALANCED by default, not guaranteed EMC for every advanced product.

Select the intended recipe in the plant GUI before filling its tanks. Automatic matching is ambiguous when several petroleum recipes can use subsets of the same inputs.

- Crude-oil fractionation now also collects the legacy 25% naphtha fraction in its third output tank. Empty all output tanks to keep production moving.
- Naphtha plus aromatics makes solvent. Light bedrock ore can undergo solvent treatment in the crystallizer, centrifuging, water washing, and centrifuging again to produce chlorocalcite powder. This upstream route does **not** require chlorine.
- Chlorocalcite powder, water and nitric acid make chlorocalcite solution. Flux and sulfuric acid make the mix; fractionation produces cleaned solution and colloid. The existing chloride-separation recipe produces calcium/potassium chloride. Calcium chloride electrolysis now supplies chlorine and calcium solution.
- Unsaturated hydrocarbons plus chlorine make phosgene; reforming gas plus chlorine makes radiosolvent.
- Naphtha reforming produces reformate, petroleum and hydrogen. Reformate fractionation supplies aromatics and xylene. Together these restore missing inputs used by laminate/Kevlar and deeper bedrock processing.

The ratios are adapted from the original game's mixer, reformer, fractionator and electrolysis recipes. These are game recipes, not real-world chemical instructions.

## Remaining limits

Current fusion prerequisite update: the Combination Oven now also implements
the source heat-driven limestone/chlorocalcite calcium routes, exact gas
coproducts, paid heat-work persistence and explicit thermal GUI feedback. Its
old published fluid-input recipes remain compatibility behavior. See the
[Fusion Torus guide](FUSION_REACTOR.md) and current `RECIPE_AUDIT.md`; the
validation dates and unported-system list below describe this older repair
slice, not the latest status of every named machine.

This is not a full port of SILEX, FEL, the liquefactor, deuterium tower, Watz,
vacuum distillation, hydrotreating or catalytic reformer. Their placeholder
implementations still need dedicated processing, automation and runtime
verification. Recipe bridges above do not make those blocks functional.
The [four-lane Chemical Factory](CHEMICAL_FACTORY.md) and the
[PWR heat-exchanger/boiler facility](PWR_REACTOR.md) now have their own working
implementations and scoped acceptance evidence.

Regression coverage includes all chemical-plant fluid batch sizes, actual processing of eleven restored/connected chemical steps, heavy-water extraction, FE crucible heating/smelting and capability lifetime, and arc-furnace no-power, blocked-output, exact energy consumption and old-save upgrade behavior.

Validation on 2026-09-07: 108 dedicated-server GameTests passed in both HBM-only and Mekanism/ProjectE configurations; 13 unit tests passed. The real Minecraft/JEI client smoke passed using Mesa software rendering. Generated-resource validation passed for 8,911 JSON files. These are automated processing/interaction checks, not a manual survival playthrough of every machine or a native NVIDIA rendering certification.
