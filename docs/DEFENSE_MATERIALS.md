# Bunker construction and radiation shielding

Super Concrete has 1,000 blast resistance, up from 4. Its stairs and slabs
retain that blast rating. M0–M3 are progressively weaker damaged variants;
broken concrete is rubble (20). In a queued HBM crater blast, solid reinforced
blocks absorb pressure before it reaches blocks and occupants on the far side.
Protection stacks: the blast can break an outer obsidian layer and still be
too weak to break the Ducrete or Super Concrete behind it. Build continuous
walls, roof and floor; don't count on stairs, single slabs, panes or open
doors to seal the bunker. Ordinary stone-brick walls don't count as hardened
blast cover. Very strong close blasts can still breach thin armor.

This is direct blast protection. Fallout and EMP retain their separate rules,
and conventional vanilla explosions are unchanged.

- Craft **Rough Concrete** from plain HBM concrete, iron bars and a Rebar block.
  Four Rough Concrete, four steel plates and obsidian make four Super Concrete.
- Use the stonecutter to make slabs, stairs, and decorative degradation variants.
  Cutting only goes from intact to damaged. Ordinary crafting still makes
  reinforced stone and reinforced glass.
- **Lead Glass**, **Ducrete**, **Ducrete Bricks**, and **Reinforced Ducrete** have
  HBM-only crafting routes. Ducrete uses the depleted-uranium byproduct from
  enrichment. **Reinforced Laminate** retains its Chemical Plant recipe.
- **Bunker Doors** accept Forge-tagged lead and steel plates, and block radiation
  only when both halves are present and closed. The Lead Block is still made by
  compressing nine lead ingots. Normal steel and lead grades from other mods
  can substitute in recipes where tagged; their blocks do not automatically
  become HBM radiation shields.

Placed radioactive materials and normal emissions from uncovered RBMK fuel
columns and research reactors are now positional. Within 12 blocks, an
intervening shield reduces the dose on its far side, even outdoors or in the
same chunk as the source. Solid lead blocks, lead glass, Super Concrete and
Ducrete are examples; the item tooltip shows the rating. Ratings stack along
the ray. A pane or single slab can reduce local dose when the ray actually
hits it, but does not seal a whole cell for fallout shielding. The Geiger
counter separates nearby sources from ambient radiation. To keep server work
bounded, exceptionally dense source piles treat emissions beyond the tracing
budget as unshielded.

Old and new **diffuse fallout** remains a stored chunk field for save and
command compatibility, including certain spill and meltdown contamination.
It uses a separate bounded shelter check: enclose a small room in shielding
blocks (including the floor and ceiling) to reduce the ambient dose by the
rating of the weakest boundary. Open doors, a window made of panes, and
single slabs are leaks. A local source on the inside still exposes the room.
Shielding never removes accumulated personal dose, stops held-item exposure,
or changes the raw contamination reported by admin commands.
