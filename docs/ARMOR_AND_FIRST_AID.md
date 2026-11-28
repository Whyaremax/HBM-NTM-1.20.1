# Armor and First Aid (Forge 1.20.1)

## Using the armor

**T-51** and **AJR (Steel Ranger)** both start with matching Titanium armor;
AJR does not consume T-51. A tier-two HBM anvil (Steel or better) takes
two Titanium Plates, one Steel Ingot and four Steel Bolts per Titanium Armor
Plate. Tier three (Desh or better) takes six Iron Plates, a Niobium Ingot
and one Titanium Armor Plate to make two AJR Armor Plates.

Each suit takes 17 of its own plating. The helmet needs an M65-Z Gas Mask,
a basic circuit, and rubber for T-51 or polymer or Bakelite for AJR. The
chest and legs use Motors for T-51 or Desh Motors for AJR, and the chest needs
two Empty Gas Tanks. **AJRO** is AJR repainted with red and black dyes; the
repaint keeps the piece's charge, name and installed modifications. No Red
Energy Cells are consumed by these recipes. JEI shows all twelve armor
recipes and both anvil construction recipes.

T-51 stores 1,000,000 HE per piece; AJR and AJRO store 2,500,000. Newly
assembled pieces are empty. The powered suits grant Strength I, VATS,
Geiger feedback and fall protection; AJR/AJRO add Jump Boost I. Their
helmets filter air without power, but only AJR/AJRO also block glare.
None is a chemical hazmat seal. Mixed AJR/AJRO paint still lets the suit
power up, but the extra damage resistance requires matching paint.

The clean dedicated-server suite with First Aid verified both anvil tiers,
all twelve recipes, state-preserving recolor and its recipe network sync,
idle and damage power costs, helmet filtration and fall protection. The
runtime-backed recipe audit found HBM-only survival paths for all fourteen
recipes. The Forge client checked the recipes in JEI, rendered all three
sets and used the regular VATS key; losing charge switched VATS off.

**Bismuth Armor** is unpowered. Its original four crafting recipes do not
consume a T-51 suit or batteries. Make composite armor plate from two Bismuth
Nuggets, two U-238 Billets and one Niobium Powder in an Assembler or tier-four
HBM anvil. Cast Bismuth Plate is a different item and can't replace the
composite. Starmetal Rings take four Starmetal Ingots each. The chestpiece
also uses Rare Crystals, pressed Gold Wire, cloth, and the Bismuth Laser
Crystal. JEI shows both composite-plate recipes and each armor pattern.

The full set provides Speed VII, Jump Boost VII, Regeneration II, Night
Vision and fall protection. It reduces ordinary damage and fire but isn't a
hazmat seal or a source of radiation shielding. Press **V** by default to
dash in the direction you're moving, or forward if no movement key is held.
The HUD shows three charges that refill one at a time (30 ticks per charge).
The Mask Man drops **Cloud in a Bottle**, a chest-slot modification
installed at an Armor Modification Table. It grants +12.5% movement speed
and three more dash charges. It works without the Bismuth set; wearing both
gives six charges. Removing the gear reduces or removes the dash capacity.

The Forge 47.4.20 dedicated tests consumed the exact composite bill in both
machines and exercised the passive damage profile, Mask Man drop, Armor
Table install and three directional dashes. The client used the real dash
key, moved on the server's impulse, and rendered both the three- and
six-charge HUD with JEI and First Aid loaded.

The **HEV Mark IV** is a separate upgrade from titanium armor. Make its plating
at a tier-four or higher HBM anvil with four dura-steel plates, one titanium
armor plate and eight tungsten wires per HEV plate. The full suit takes 15
plates. Add the basic circuit and gas-mask cartridge for the helmet, and
Desh motors for the chestplate and leggings. The suit pieces start empty and
can be charged in an HBM battery block or a compatible Forge Energy charger.

With all four pieces charged, HEV grants Speed II, Jump Boost I, Geiger
clicks and a seal against HBM airborne hazards. The radiation shielding
from the armor itself remains when unpowered. The orange readout shows
health, suit charge, accumulated dose and ambient radiation alongside the
normal health display.

The **M1TTY Environment Suit** is the lighter electric diving suit. Craft
its four pieces from titanium plates and rubber, with a microchip and glass
pane for the helmet and cast titanium plates for the chest and legs. Each
piece holds 100,000 HE. Charge them in an HBM battery block, on a compatible
Forge Energy charger, or with a Portable Suit Battery.

With all four pieces charged, M1TTY seals against HBM airborne hazards and
grants Speed II, Jump Boost I and sprint assistance. Underwater it supplies
air and improves swim speed and visibility. The visual assistance is not a
potion effect: it goes away on surfacing or loss of power without clearing
other sources of night vision. Its passive radiation shielding remains when
the batteries are empty.

The **Steam Suit** upgrades each matching steel armor piece with Desh and
copper plates. The helmet also uses a gas-mask filter and the chestplate uses
a steel tank. It starts empty. Feed regular **HBM Steam** into a steel barrel
or HBM fluid tank, then place an armor piece in the right-hand fill input.
It fills there at 500 mB per tick; take it out of the same slot. A steel barrel
holds 32,000 mB; each armor piece holds up to 64,000 mB. You can wear it before
the cell is full. It does not use FE, hotter steam grades, or portable electric
suit batteries.

With steam in all four pieces, the suit grants Haste V, fall protection and
hard landings, and seals against airborne HBM hazards. A full set consumes
1 mB per piece every ten ticks and spends additional steam on impacts.
The four blue HUD bars track the four cells. If any cell runs dry, the seal
and set bonuses stop; the shell still gives armor and passive radiation
shielding. Each piece reduces base movement speed by 2.5%.

The **Diesel Suit** uses the four legacy red-wool and steel recipes. Search
`Diesel-Powered` in JEI. The chest piece consumes a Diesel Generator item
from the assembler; the generator's own power generation is a separate port.
Refuel each piece in a steel barrel or HBM fluid tank using ordinary or
cracked **HBM Diesel**. The input stays in the fill slot. The four amber
bars show fuel, and each piece holds up to 64,000 mB. This is a fuel cell,
not an electric battery or a container you can drain back into a machine.

The full fueled set gives Speed III, Jump Boost III, thermal vision (**X**),
and the VATS health overlay (**C**). A dry or mismatched piece disables
optics immediately and stops refreshing the mobility effects. It uses 1 mB
per piece every ten ticks and more when taking a hit. The original suit
does not form a radiation or airborne-hazard seal; use proper PPE for that.
The equipped and inventory art reuses the legacy `bnuuy` mesh and textures.

The **Lunar Cybernetic Suit** has its original eyepatch and three armor
pieces. Make Lunar Armor Plating in a tier-four or higher HBM anvil with
Gunsteel Plates, Starmetal, and Magnetized Tungsten Wire. The chest, legs
and boots upgrade their matching Starmetal pieces. Each Lunar piece has a
10,000,000 HE cell and accepts up to 10,000 FE per receive operation.

A fueled set grants Speed II, Jump Boost I, saturation, thermal vision,
VATS, Geiger clicks, and hard-landings. The material gives passive radiation
shielding, and a fully powered set adds a small further reduction, as the
legacy built-in Rad-X did. It is not a hazmat seal.

**Power-loss warning:** after a full suit has run, a flat cell disables its
powered abilities. Remove the eyepatch or recharge within five seconds.
If the warning expires with the matched suit still worn, the eyepatch is
ejected and the wearer takes the legacy severe shutdown hit. A set that
has never been powered is safe to try on. Server owners can turn off this
penalty via `enableLunarShutdownPenalty`.

**Lunar Cybernetic Plating (Winged)** swaps into the same four-piece set.
Upgrade the standard chest with two Lunar Armor Plating, titanium quad fins,
two size-10 Xenon Thrusters, a Phosphorus Crystal, and two filled Xenon Tanks.
Fill each steel tank with 1,000 mB of xenon in the Chemical Plant. The
crafting table returns both empty steel tanks. For the crystal, mine Nether
Phosphorus Ore with Silk Touch and run it through the Ore Acidizer with
500 mB of peroxide.

With charge in all four matching pieces, hold **Jump** to climb and crouch while
falling to glide forwards. Use **J** to disable or re-enable thrust while
wearing the set. Flight uses the suit's normal electrical drain, not xenon.
Removing a piece, running out of charge, or losing the held input stops
thrust. The winged chest is a legacy prerequisite for the DNT suit; it does
not by itself complete that suit's progression.

**DNT Nano Suit.** Construct each DNT Armor Plate in a tier-seven
**DNT Anvil**: four Dineutronium Plates, one Sparkticle Capsule, and six FAU
Armor Plates per output. The old crafting-table plating shortcut is gone.
The helmet uses the Lunar eyepatch, a Quantum Circuit, a Chainsteel Ingot, and
six DNT Armor Plates. The boots use the Lunar boots, a Closed Demon Core, a
Chainsteel Ingot, and six DNT Armor Plates. Neither of these grids requires a
Red Energy Cell; the resulting armor still needs to be charged.

Each DNT piece holds 1,000,000,000 HE and takes up to 1,000,000 HE per charge
operation. All four matching cells must have charge for the air seal, powered
optics, Strength X, Haste VIII, Jump Boost III, hard landings, and sprint boost.
The shield blocks ordinary hits and lets through 0.1% of blast damage before
normal armor or First Aid processes it. Void, administrative and advanced
digamma damage are exceptions. The four physical pieces together provide 5.0
radiation resistance even without power; ordinary digamma shielding is passive.

Hold **Jump** for the DNT rocket boots, release it to hover, and steer with
forward and back. Crouch in the air for a faster descent. **J** toggles boost
and hover (the key is now labeled **Toggle Suit Flight**, without changing
your binding). Rocket boots use the normal 115 HE/tick drain per charged piece;
no flight or sprint boost remains when a piece is missing or discharged.

For **Chainsteel**, dust Steel Ingots with coal dust, heat the Dusted Steel
in an ordinary furnace, then combine two hot ingots of the same fold grade
in a Desh Anvil or better. Cold stock and stock under half heat cannot be
forged. Reheat any cold intermediate without losing its fold grade. Ten
two-into-one folds cost 1,024 Dusted Steel per final ingot before fuel; carry
the last output until it cools into Chainsteel. JEI lists both the paid
folding steps and the inventory-cooling step. Hot stages are intentionally
excluded from ProjectE duplication.

The chestplate uses the original winged Lunar chestplate, a Singularity
Spark, a Chainsteel Ingot, and six DNT Armor Plates. The leggings use Lunar
leggings, a Worm Coin, a Chainsteel Ingot, and six DNT Armor Plates in the
same grid shape. Like the other pieces they are crafted uncharged.

For the Worm Coin route, craft or place an **Ore Acidizer**. In an Overworld
survival game above Peaceful,
stay at least three blocks underground with at least 50 RAD of accumulated
dose for 20 minutes. The Mask Man warns you a minute before the encounter
and looks for a safe, loaded surface spawn nearby. Defeating him drops the
Mask Man Coin and an M65 mask with a Combination Filter. Craft the
Mechanical Key using that coin, an ordinary Steel Key, and seven
Forged Meteorite Ingots. The Mask Man encounter can be tuned or disabled
server-side.

Use the **Mechanical Key** at a Mechanist's Circle, if you have one, or
make the **Balls-O-Tron Prime** summoner in an Assembler. The original bill
is a key, 32 Welded Titanium Plates, 64 Rubber Ingots, 64 Motors, 64 Dense
Gold Wires, and 10 U-238 blocks. It takes 1,200 ticks at 100 HE/t. Use the
summoner on a block with clear space above it, on a difficulty above
Peaceful. The head and 74 body segments share one hull, so you can hit the
tail. Defeating it gives a Worm Coin to each nearby survival player. The
summoner works without a Mechanist's Circle or its old dungeon generation.

For the **Singularity Spark** branch, blend glowstone, Diamond Powder,
and Magnetized Tungsten Powder for three
Energy Powder. Eight Energy Powder around one Euphemium Ingot make a Xen
Crystal. Use the Foundry Basin's cast-plate mold with 2,000 mB of molten lead
per Cast Lead Plate. Four Cast Lead Plates, two Gold Coils and two glass
panes make two empty particle capsules. Load copper or lead powder and a
Charged Pellet at the crafting table, or fill a capsule with 1,000 mB of
hydrogen or antimatter in the Chemical Plant.

The placeable **Albion Particle Accelerator** now produces an Antischrabidium
capsule on a straight line. Assemble a Particle Source, Beamline, four pairs
of Radiofrequency Cavities and Quadrupole Magnets, and a Particle Detector.
Give each Quadrupole a Gold Accelerator Coil. Build with clearance above and
below the beam, and point all the modules along the beam's direction. From
the Source's center, the tested center positions along the beam are: Beamline
6, Cavity/Magnet pairs 12/18, 24/30, 36/42, and 48/54, and Detector 60.

Feed **cold perfluoromethyl (PFM)** into the active modules' outward ports
and pull out warm PFM. Wait for the temperature to drop to 123 K. Charge the
Source, each Gold Quadrupole and the Detector with at least 100,000 HE each,
and each Cavity with at least 250,000 HE. Insert two Antimatter Capsules in
the Source and one empty Particle Capsule in the Detector. A successful
shot returns the two input shells and produces one Antischrabidium Capsule.
Disable the Source from its menu while setting up. A missing output shell
pauses the finished beam; unloaded sections pause travel instead of force-loading
terrain. The older placeholder IDs are unchanged; if an old placement is
obstructed, pick it up and re-place it with clearance.

Transfer each Antischrabidium Capsule's 1,000 mB into a steel cell. Set an
HBM Fluid Tank to Antischrabidium with the Fluid Identifier, put the filled
particle capsules in its drain slot and Empty Cells in its filling slot,
then collect the filled cells and the reusable particle shells.

One Spark needs **20 Antischrabidium Capsules** through the tank. Four
filled cells, four Euphemium Nuggets and a Schrabidium Block make each
Singularity and return the empty cells. Make five Singularities: two are
converted with Combine Steel Plates and Magnetized Tungsten into
Counter-Resonant Singularities, two with Saturnite Plates and Energy Powder
into Superheated Singularities, and the last with eight Xen Crystals into a
Miniature Black Hole. Craft the five results with four Dineutronium Plates
to make the Spark, then use it in the DNT chestplate. JEI lists both Spark
orientations and the chestplate recipe. The dedicated test ran the full
20-capsule transfer and verified every recipe, returned container and
rechargeable chestplate. The machine-required audit finds a path from
ordinary survival sources; it is not a fresh-world playthrough.

### Sparkticle accelerator route

**Sparkticle** for DNT plating comes from the Albion Particle Accelerator;
the old assembler shortcut is removed. The Injector takes the first two
columns below. Put an empty capsule in the Detector for each capsule output.
JEI lists the minimum momentum, both inputs, the shell and any byproduct.

| Collision | Injector inputs | Minimum momentum |
|---|---|---:|
| Antimatter | Hydrogen + Copper | 300 |
| Antischrabidium | Antimatter + Antimatter | 400 |
| Muon | Hydrogen + Antimatter | 2,500 |
| Dark Matter | Antischrabidium + Antischrabidium | 10,000 |
| Strange | Muon + Dark Matter | 12,500 |
| Sparkticle + Dust | Strange + Magic Powder | 12,500 |

The verified build is a clockwise square with **39 blocks between corner
centers**. Each side has Radiofrequency Cavities at offsets 6, 18, and 30
and Quadrupoles at 12, 24, and 36, all facing the next corner. Fit BSCCO
coils to the 12 Quadrupoles and four corner Dipoles. Use the northwest
Dipole as the junction: the east-facing Injector is six blocks to its west,
and the north-facing Detector is six blocks to its north. Set the junction's
below-threshold route to East and both extraction routes to North. Each of
the other three Dipoles turns the beam clockwise with both extraction routes
set to the next side; leave their thresholds at zero.

Supply all 30 modules with power and cold Perfluoromethyl (PFM), and return
the warm coolant to a Compressor for reuse. The loop gains 1,200 momentum
per lap, so the 12,500 threshold first extracts at 13,200. Below its rated
speed, BSCCO needs 1,000,000 HE at each focus or bend; let the buffers charge
before the first shot. The shorter gold-coil line remains useful for the
first two reactions. If Sparkticle is waiting for output, clear **both**
Detector slots; dust needs space even when the capsule slot is empty.
Existing Sparkticle items still work in the anvil.

### Exposure Chamber

Build the Exposure Chamber in the Assembler and leave its 5×5 base and long
rear enclosure clear. The enclosure extends toward the direction you face
when placing the controller. The five rear connectors take HBM power or
Forge Energy; the same connectors accept ingots and capsules and extract
products and empty shells. The GUI also accepts a battery and up to two
machine upgrades.

One capsule returns one empty shell and stores eight exposures. Each
exposure processes one ingot in 200 ticks at 10,000 energy per tick before
upgrades. The 1,000,000-energy buffer cannot finish even one ingot without
additional power. A power interruption resets partial progress but does not
consume a dose or a feed ingot. An unchanged, working batch preserves its
progress through save/reload.

| Particle capsule | Input ingot | Output ingot |
|---|---|---|
| Higgs | Uranium | Schraranium |
| Higgs | Uranium-238 | Schrabidium |
| Dark Matter | Plutonium | Euphemium |
| Sparkticle | Schrabidate | Dineutronium |

JEI shows an eight-exposure batch; it is also fine to supply feed one ingot
at a time. The older Chemical Plant recipes remain available for now. The
legacy expensive-mode Degenerate Matter variant is not implemented.

### Euphemium armor

Craft all four pieces from 24 Euphemium plates. The chestplate's top center
uses a Broken Pocket Watch instead of a plate. Craft the watch from two
Euphemium ingots, two Yharonite billets, four blue dye, and a clock. Use
the Exposure Chamber for the ingots. The Assembler's three-ingot, two-plate
recipe remains available.

The original Plasma Forge bill makes four plates from four Euphemium ingots,
three Astatine powder, one Bismuth powder, one Volcanic Gem and one Osmiridium
ingot. Mine Gem-Rich Basalt with an iron pickaxe in newly generated Basalt
Deltas (Y 27 to 105). Mine Osmiridium-Infused Tektite deposits in newly
generated Overworld rock (Y −52 to 32). These deposits provide independent
geological sources in 1.20.1; they do not require a Horizons crater or a
player-made volcano first.

Shred and centrifuge nine Osmiridium-Infused Tektite blocks to get enough
tiny Paleogenite powders for one full pile. In the Chemical Plant, select
the Death fluid recipe and supply its **5 PU peroxide through native HBM fluid pipes** from
a Compressor. Ordinary buckets and Forge fluid pipes cannot transfer that
pressure. Process the output in SILEX with a Gamma FEL beam, then use
Schrabidic Acid in the Ore Acidizer and smelt the resulting crystal. JEI
lists the paid stages, including the peroxide pressure on the fluid input.

The helmet seals against HBM airborne hazards and glare without a filter.
Every piece provides passive radiation shielding without a battery. Only the
complete suit blocks ordinary damage, restores health and food, grants fire
resistance, and slows falls. Administrative kills, the void and Digamma are
not blocked. Normal use does not wear the armor down.

### FAU and other armor

The **FAU suit** uses four 10,000,000 HE cells. When all four have charge,
it seals against airborne hazards, gives Jump Boost II and hard landings,
and enables Geiger clicks and thermal vision (default **X**). The thermal
mode switches off if a cell goes flat or a piece is removed. Passive
radiation and ordinary digamma shielding do not consume power; ordinary
digamma shielding still requires the matching set.

FAU has its four original crafting grids and a counted tier-six anvil
recipe (four Forged Meteorite, one Desh, one Yharonite per plate).
The HBM-only recipe audit now finds survival routes for all four pieces.

**Closed Demon Core.** Look up **Suspended Demon Core** for the tier-three
HBM anvil recipe (Desh or better). Drop the suspended item onto a solid
block; after it lands, it becomes a Closed Demon Core and returns the
screwdriver. JEI calls this step **Closing the Core**. The closed item is
much more radioactive than the suspended item: bring a shielded suit and
have the other chestplate ingredients ready before picking it up.

**Ancient Scrap.** Find an Ancient Tomb in new desert terrain: look for the
stepped white pyramid surrounded by steel markers. The entrance leads down
a winding staircase to the buried, obsidian-lined vault. Mine the scrap
with a diamond-tier pickaxe or better. The visible green gas is radioactive;
ordinary radiation protection reduces the dose. Mining releases gas only
into the mined cell. Tombs respect the server's `enableAncientTombs` worldgen
setting, and do not retrofit already-generated terrain. Operators can find
candidates with `/locate structure hbm_m:ancient_tomb`. JEI lists the source
as information about the item, not as a crafting recipe.

**Yharonite.** Put Polonium Billets in a Tungsten Crate and aim a powered
Free Electron Laser fitted with a DNT Laser Crystal into it. The beam runs
one block above the FEL controller. The gamma beam takes 99 powered ticks
(10,023,750 energy at the default gamma rate) to convert the loaded billets
one-for-one; other items stay untouched. Forge Energy goes into the FEL,
not the crate. The crate screen shows the paid exposure and JEI lists the
result under **FEL Beam Treatment**. Progress survives a chunk reload with
the same feed but is cleared by changing which billets are loaded or taking
the crate down. This is the modern survival route; the legacy Dark Fusion
beam source is not yet ported.

**Meteorite and Starmetal.** Mix one each of iron, copper, lithium, and
quartz powders to get four Meteorite Powder. Standard Forge dust tags
accept equivalent materials from other mods. In the HBM Blast Furnace,
alloy one Meteorite Powder with one cobalt ingot. Alloy the resulting
Meteorite Ingot with one Saturnite to get two Starmetal ingots for the
base armor. Ordinary furnace cooking does not alloy the raw powder.

For Forged Meteorite, reheat two Meteorite Ingots in a vanilla furnace,
then combine them in a Desh or higher HBM anvil while each is at least 50%
hot. Heat decays while carried, so take the hot ingots straight to the
anvil. One hot forged ingot comes out at their mean heat; it cools into
the FAU plating ingredient in your inventory. If unworked stock cools
too far, let it cool completely and reheat it.

The **Portable Suit Battery** puts up to 150,000 HE into each piece of a
matching worn powered set, including a completely discharged HEV suit. Use it
from your hand or convert it one-for-one to a placeable **Suit Battery** and
right-click the pickup. A successful charge spends the battery. Mixed and
fully charged suits leave it intact; the placed form can still be mined and
recovered unused. It is not an FE source for cables or machines.

One gold wire, four insulators (the modern equivalent of polymer plates),
redstone dust and cobalt dust produce four portable cells. The two original
redstone/cobalt arrangements are supported.

The **PaA Battle Hazmat Suit** has a recipe for each of its four pieces. Make
PaA plate by running a gold ingot and a mixed plate through the HBM Blast
Furnace. The helmet also needs panes and an iron plate; use only PaA plate in
the normal armor shapes for the other three pieces. The full suit takes 23
PaA plates. Search **PaA Battle Hazmat Suit** to find the helmet, chestplate,
leggings, and boots together. All four use the original Battle Hazmat artwork
and keep their existing item IDs.
The localized names likewise share one suit name; locales without translations
use the complete English names. In JEI, press **R** on any piece for its
crafting recipe, and on PaA plate for the HBM Blast Furnace recipe. The vanilla
blast furnace cannot make PaA plate. In JEI's Information tab, any Battle
Hazmat piece opens a guide listing the full set, the material bill, and how
to make the plates. Each of the four pieces now says that
chemical protection requires the matching suit. Its tooltip lists which pieces
are missing from the armor you're wearing, or reports that the seal is active
when all four match. PaA Mining pieces don't count. The plate itself names
its two ingredients and the HBM furnace.

If **PaA Battle Hazmat Suit** finds only the helmet, check the JAR on both the
client and the server. Older builds with the same filename called the other
Battle Hazmat pieces *PaA Chest Protection Plate*, *PaA Leg Reinforcements*,
and *PaA good ol' shoes*, and builds predating the recipe port have no PaA
crafts at all. Compare the JARs by SHA-256, not by filename, and restart both
sides after replacing the older JAR.
With advanced tooltips enabled (**F3+H**), the four Battle Hazmat IDs are
`hbm_m:paa_helmet`, `hbm_m:paa_chestplate`, `hbm_m:paa_leggings`, and
`hbm_m:paa_boots`. The `hbm_m:paa_mining_*` pieces belong to the unsealed
mining set. If JEI shows a recipe but the crafting table gives no output,
check the server JAR and any server-side recipe overrides too.

**PaA Mining** is the separate legacy set. Its chestplate, leggings, and boots
use PaA plate and neutron reflectors. Wear all three for Haste I; the head slot
is free. Its three pieces give passive radiation shielding, but do not count
as a complete hazmat suit. The tooltip on all three mining pieces explains
the difference. Both sets use the original PaA armor and durability values
and repair with PaA plate.

The PaA guide regression passed on a Forge client with JEI and First Aid:
exactly four Battle Hazmat search results, each with its crafting recipe
and the shared guide. The dedicated test paid for all 23 plates in the HBM
Blast Furnace, crafted and equipped the four pieces, and checked that
removing any piece breaks the seal. The focused `verifyPpeCraftingClient`
task (`-Phbm.ppeCraftingOnly=true -Phbm.jeiRuntime=true -Phbm.gameTestNamespaces=hbm_m_ppe`)
runs these checks without depending on unrelated wearable systems. Its client
starts with the exact materials, places each recipe through the vanilla recipe
book, takes the outputs from a crafting table, and equips all four pieces
through inventory clicks before capturing the JEI results.

Release `23e1f8e3` repeated the four survival crafts, equipped all four pieces,
and found all four recipes in the real JEI client with First Aid. The exact
release JAR also loaded and equipped all four on a stock Forge 47.4.20 server.
Release `4df1535a` repeated both checks. Its machine-required recipe audit
also found the PaA plate recipe and all four Battle Hazmat recipes reachable.

Basic Hazmat uses yellow Hazmat cloth. Red cloth uses yellow cloth and
redstone; grey cloth uses red cloth, iron and lead plates, and rubber. Red and
grey Hazmat are wearable four-piece sets, not crafting-only items. The
**Liquidator Suit** upgrades the matching grey pieces with lead cladding and
rubber, plus empty gas tanks for the chestplate. The cladding and empty tank
are both craftable. Each worn piece reduces base movement speed by 10%; wear
all four and you move at 60% of base speed. The heavy suit resists normal
knockback and retains its high durability and radiation protection.

### Cobalt, Starmetal and Schrabidium armor

Craft the four Cobalt pieces in the ordinary armor shapes. Upgrade each piece
with Starmetal ingots, then upgrade the matching Starmetal piece with
Schrabidium ingots and one Charged Pellet. JEI shows the exact grids. The
full chain uses 24 Cobalt, 24 Starmetal and 23 Schrabidium ingots and four
pellets. The Fusion Torus and inertial-confinement recycling provide Charged
Pellets. Each tier repairs with its own ingot and takes no battery.

Each worn piece provides some radiation shielding. A complete Schrabidium
suit blocks 99.9% of ordinary incoming radiation dose and grants Speed III,
Strength III, Haste III and Jump Boost II. Mixing pieces loses the set
bonuses but retains their individual shielding. The helmet alone blocks
supported HBM airborne exposures and glare without a replaceable filter;
the complete suit also protects against visible asbestos clouds. It is not
Digamma protection, and does not undo an existing dose.

All three matching sets also reduce combat damage before vanilla armor and
First Aid. Cobalt subtracts 2 points from physical hits and reduces the
rest by 10%; Starmetal subtracts 3 and reduces the rest by 25%. Schrabidium
subtracts 10 and reduces the rest by 65%. Starmetal and Schrabidium also
reduce other ordinary damage. The void, administrative kills, Digamma and
established asbestos effects bypass these bonuses.

### Fire Proximity armor

Make four Fire Proximity Cloth at a time in the Assembler, using one
Asbestos Sheet and eight string. Craft the suit from 24 cloth: five with a
gold plate for the helmet, eight for the chestplate, seven for the leggings
and four for the boots. Repair each piece with cloth.

Wearing all four pieces blocks the first 10 points of each fire hit and
90% of whatever remains, including damage from ordinary burning and lava.
A mixed set gets no fire bonus. The helmet blocks HBM glare on its own,
and the chestplate alone blocks new airborne asbestos exposure. The suit
is not a chemical seal and does not add a hazard to ordinary asbestos items.

### Mining Helmet and Mask of Infamy

Find the **Mining Helmet** in abandoned mineshaft chests or the optional
world-start bonus chest. It is indestructible and absorbs the first half
point of blockable damage. Wear it and press **N** (rebindable as **Toggle
Mining Lamp**). Its lamp lights the surface you aim at, up to 50 blocks
away, and loses intensity at longer range. The scene light is local to
the wearer's client; other players see the lit helmet. No light blocks are
placed in the world. Lamp state is saved on the helmet and taking it off
clears the light. It does not reintroduce coal dust or black-lung mechanics.

Craft the **Mask of Infamy** from seven iron plates in the original
three-three-one faceplate pattern. It uses ordinary iron helmet durability
and protection; it is not a gas mask and does not take cartridges.

### Masks and cartridges

Craft and equip the Gas Mask, M65, Old Gas Mask, or Monoxide Mask, then
right-click with a cartridge in your hand. The five Hazmat/PaA/Liquidator
hoods also accept cartridges. A swap returns the old cartridge with its wear
intact. To remove it without a new one, take the helmet off, hold it, and
sneak-right-click. The tooltip shows the installed cartridge and remaining uses.
Successful installation or replacement plays the original cartridge click;
there is no constant breathing loop.

The standard Gas Mask, M65 and goggles restore their original six visor wear
stages. Yellow Hazmat, PaA, Liquidator and the asbestos helmet use their own
legacy visor artwork. These overlays appear in first person while playing,
not in menus or third person. To reduce or disable them, open HBM's client
settings and adjust **Respirator visor opacity** under **Overlays**. This
setting never changes the protection or durability of the equipment.

- Standard, combination and advanced makeshift cartridges can block existing
  HBM lung-gas exposure when worn in a compatible mask. The standalone Trench
  Mask can also do this, using its own durability.
- A Monoxide Mask does not block lung gas, even with the combination cartridge.
  The plain rag mask and basic makeshift cartridge are not lung-gas protection.
- The gas cloud from the Phosgene Creeper spends one use per blocked pulse.
  A matching filter can block sour gas's poison, not its contact corrosion.
  Legacy filter ratings for additional hazard types do not enable new hazards.
- Goggles block glare from HBM items. This is separate from asbestos chestplate
  protection, stored radiation dose, blast flash, and third-party effects.

For the early route, the Old Gas Mask uses leather, glass panes and an iron
ingot. Its standard cartridge uses an iron plate and the assembler's Coal
Filter. For the cloth route, craft a rag, dampen it with a water bucket, and
craft the treated variant with yellow dye. The bucket is returned.

### Armor table upgrades and Hazmat kits

- Put a regular helmet in the Armor Modification Table and fit either
  respirator in the helmet upgrade slot. Put the helmet back on and install a
  cartridge the same way as for a standalone mask. The cartridge stays with
  the attachment when you remove it; sneak-right-click the detached item to
  eject the cartridge. A helmet with its own filter port cannot take an extra
  mount.
- Paint, Rubber, Lead, Desh and Ghiorsium Cladding work in the cladding slot.
  They add 0.025, 0.005, 0.1, 0.2 and 0.5 resistance per piece, respectively.
  This applies to new HBM radiation dose, not accumulated dose or sources
  that deliberately bypass protection. Ghiorsium uses six billets (36 nuggets)
  rather than four ingots; the SILEX can recover those nuggets from depleted
  Schrabidium Watz pellets using its infrared wavelength.
- A Hazmat kit equips the entire matching yellow, red or grey suit in one use.
  It returns your old pieces to inventory, dropping them by you if there's no
  room, and won't remove Curse of Binding gear. Pack four unmodified, undamaged
  pieces with paper. The basic kit also remains available from existing loot.

**Armor magnets** fit in the Special slot of any armor piece. The HBM
Lodestone, Horseshoe Magnet, and Industrial Magnet pull dropped items within
5, 8, and 12 blocks, respectively. Nearby items can be pulled by several
worn magnets at once. Normal pickup rules still apply; the magnet doesn't
move items on pickup delay or pick them up from a distance. Press **Z** to
switch the fitted magnets off or back on. The key is rebindable and the
setting is saved per player. The server works in short pulses and processes
at most 64 drops per wearer per pulse, only in loaded terrain.

Manually taking a smelted iron ingot from a furnace has a **1 in 64** chance
to give the HBM Lodestone. Hoppers don't roll for it, and it's not the
vanilla Lodestone block. Three Lodestones and four iron ingots make a
Horseshoe Magnet. Two Horseshoe Magnets, four steel ingots, and one Dense Red
Copper Wire make the Industrial Magnet. Melt a Red Copper ingot in an HBM
Crucible and cast it in a Foundry Basin with a Cast Dense Wire Mold. JEI
shows both upgrades, the cast wire route, and the Lodestone source. A spare
Lodestone can be smelted into an Iron Crystal.

**VT-40** fits in the Special slot and adds two hearts of maximum health
while the piece is worn. When that armor would take durability damage, it
has an 80% chance to save one point of wear. It cannot repair existing wear
or cancel the hit. Vanilla and First Aid use the same wear hook; First Aid
still determines where the player takes damage. Worn VT-40 also gives the
legacy-style blue hit particles.

VT-40 isn't craftable. A player kill of an ordinary Cyber Crab has the
original **1-in-500** chance of dropping it, when mob loot is enabled. Look
for the breakable chiseled-meteor partition in newly generated **Meteor
Vaults**. The enclosed assembler behind it needs open space above it, a
nearby player, and non-Peaceful difficulty. It won't spawn more than five
nearby crabs. Previously generated vaults remain unchanged. The original
ordinary crab's texture, 20-piece model layout, radio hurt sounds, and shot
sound are from the LGPL-3.0 legacy HBM source; the separate Tesla and Taint
crab variants aren't part of this port slice.

The original **heart upgrades** fit only in a chestplate's Special slot:

| Upgrade | Extra hearts while worn | Source |
| --- | ---: | --- |
| Heart Piece | 2½ | Rare dungeon, desert pyramid, or jungle temple chest loot; 1-in-1,000 from a player kill of a hostile mob |
| Heart Container | 10 | 4 Heart Pieces, 3 aluminum ingots, and a Nuclear Creeper Coin |
| Heart Booster | 20 | 2 Heart Containers, 4 gold ingots, 2 Morning Glories, and a Mask Man Coin |
| Heart of Darkness | 30 | 2 Heart Boosters, 4 Polonium-210 Billets, 2 ordinary coke, and a Balls-O-Tron Prime Coin |
| Black Diamond | 20 | 4 Gold-198 Nuggets, 4 Ink, and a Volcanic Gem |

JEI lists all four crafting recipes and the Heart Piece and Nuclear Creeper
Coin sources. Nuclear Creepers have a **1-in-3** coin drop when mob loot is
enabled. An ordinary creeper exposed to enough existing HBM radiation can
mutate into a Nuclear Creeper; a placed Polonium-210 Block is one reusable
source. That route requires radiation to be enabled and a difficulty that
permits hostile mobs. The chest and hostile-drop routes to Heart Pieces
don't depend on the mutation. The five upgrades change maximum health, not
the damage dealt by a hit. Older upgrades left in other armor slots can be
removed at the Armor Modification Table without losing the item.

**Scrumpy**, **Wild Pegasus Dry Whiskey**, and **Shackles** fit in the
Special slot of leggings. They are fitted upgrades, not drinks you use from
your hotbar. A held vanilla Totem of Undying takes priority, so one lethal
hit does not spend both protections. None can protect against the void or
other damage that bypasses invulnerability.

- Scrumpy has one charge; Wild Pegasus has three. A successful revival
  restores health and gives three seconds of Resistance. The remaining
  charges are visible on the bottle and saved with the fitted armor. Scrumpy
  comes from dungeon or desert pyramid chests and Red Rooms. Wild Pegasus
  comes from Red Rooms. Neither bottle can be crafted or repaired.
- Shackles use four vanilla chains and three cooled Chainsteel ingots. They
  don't run out of charges, but each revival adds a larger personal dose:
  1, 4, 9, 16 RAD, and so on. Uses are saved on the item, so removing and
  refitting it doesn't reset the cost. Shackles grant no Resistance and
  won't revive on lethal radiation or while at or above the lower of the
  server's lethal-dose setting and 1,000 RAD. Turning radiation off disables
  the dose cost but not the saved use count.

First Aid uses the same rescue path as held totems when its default
`allowOtherHealingItems = true` is enabled. The armor revival restores its
actual limbs before confirming the save. It won't spend a fitted charge if
the supported limb adapter cannot restore health.

**Charm of Protection** and **Meteor Charm** fit in the helmet upgrade
slot of a helmet or chestplate. Both take four Meteorite Fragments; the
first takes a diamond, the second a Volcanic Gem. JEI shows both recipes.

- Charm of Protection diverts a natural meteor aimed at the wearer. That
  impact doesn't break blocks, although standing at the impact point can
  still hurt. Each fitted Charm of Protection halves Corrupted Broadcaster
  damage.
- Meteor Charm suppresses a natural strike directed at its wearer and
  negates Corrupted Broadcaster damage. It does not prevent the associated
  nausea. Wearing one does not suppress a neighbor's strike. Neither charm
  applies to orbital strikes or unrelated damage.

Natural meteors are an Overworld event, start only in loaded terrain, and
leave recoverable fragments on impact. The server can turn them, showers,
or terrain damage off independently; block damage also follows mob griefing.
Between showers the default average is five hours per active Overworld.
The **Corrupted Broadcaster** is a rare Red Room find, not the normal radio.
It emits nausea out to 25 blocks and damage within 15 blocks, with a
separate server toggle. Both use the original HBM artwork or sound assets
where available. Special legacy meteor varieties remain unported.

For area protection, craft a **Pedestal** with six stone bricks across the
top and bottom rows and a chiseled stone brick in the center. Right-click
with either charm to display it; right-click with an empty hand to recover
it. Breaking the pedestal also returns its displayed stack. A loaded
pedestal protects targets up to 100 blocks away along **each horizontal
axis**, regardless of height. Charm of Protection deflects; Meteor Charm
prevents the strike and wins in overlapping coverage. The displayed charm
persists in the block's save. Area protection never forces chunks to load
and does not stop broadcaster damage or orbital strikes. The pedestal
shows this usage in JEI. The legacy pedestal's unrelated redstone rituals
are not part of this restoration.

The dedicated test verified the edge and corner of the covered area,
different heights, overlapping charms, unload and reload, and exact item
recovery. The final production JAR reopened a stock Forge 47.4.20 save
with the Meteor Charm's custom name and count intact, and breaking the
pedestal returned that same item.

The dedicated suite with First Aid tested actual ordinary and diverted
impacts, terrain damage, persisted safety, one fragment drop per impact,
and the three protection levels under a live broadcaster. On stock Forge
47.4.20 the packaged JAR left a fitted Meteor Charm wearer at full health
while an unprotected wearer with the same armor took broadcast damage.
The JEI client fitted the charm in a chestplate through the armor table,
received a live broadcaster's nausea, and rendered the tracked safe meteor.

The **Golden Wire Cutter** fits the Special slot of any armor piece.
Craft it from four gold plates, four gunpowder, and a music disc. Wearing
it checks once a second for creepers within five blocks. Each newly
disarmed creeper takes one point of damage and drops one **Safety Fuse**.
Holding or carrying the golden cutter does not trigger this effect.
The regular handheld **Defuser** can also disarm one creeper by right-click.

A Golden Wire Cutter displayed on a **Pedestal** checks once every
three seconds within 25 blocks, without damage or a fuse drop. The
pedestal has to be loaded, and an empty one does not keep scanning. A
disarmed creeper keeps its ordinary movement, but cannot prime its fuse
again, even after a save/reload. The armor and pedestal modes are described
in JEI.

The stock Forge 47.4.20 test disarmed a nearby creeper at full health
without producing a fuse. After a full restart on release `8156e811`, it
removed the pedestal and deliberately tried to re-ignite that same creeper.
The creeper remained alive with ignition off. Legacy recipes that spend
the Safety Fuse are separate work.

The **Mark III Life Extender** fits a chestplate's **Insert** slot. Its
separate 25-point shield absorbs incoming damage before First Aid splits
the remainder across limbs. It cannot increase max health, prevent the
accumulation of radiation dose, or block the void. After three seconds
without a hit it starts recharging; the bar above the health HUD shows
the remaining shield. Unequipping the chestplate clears the shield, and
logging out does not refill it.

Make the insert with one Australium ingot, two Dense Gold Wires, three
Welded Steel Plates, and three plastic ingots. Mine the deposit in **newly
generated Overworld chunks** near X −400, Z −400; vein starts are at Y
15–29. An iron pickaxe can harvest the ore. Smelt nine ores into nuggets
and combine the nuggets for an ingot. Already explored chunks will not
retroactively grow ore. Existing Cyclotron and PUREX routes remain valid.

Dedicated tests checked the mining-tool requirements, ran nine ores
through a fueled blast furnace, and crafted the original recipe. On
stock Forge 47.4.20, the release JAR generated the ore in a disposable
sample of previously absent chunks at the deposit, with none in the
sampled control area near spawn. A real client with First Aid and JEI
installed the insert at the armor table, displayed 25.0 before the hit and
17.0 after eight damage, and removed the bar when the chestplate came off.

The **Neutrino Lens** fits a helmet's **Special** slot. Craft it with four
plastic ingots at the corners, four Starmetal ingots at the edges, and a
Bismoid Circuit in the center. Build an **Orbital Depth Scanner** by welding
a scanner head to a Satellite Base in the Arc Welder. Assign the scanner a
frequency and copy it to the loose lens with the **Satellite ID Manager**
before launching the satellite on a Soyuz. Fit the tuned lens after copying
the frequency; an ordinary mapping satellite will not work.

To make the Satellite Base, craft the Photovoltaic Panels from a glass pane,
two polymer plates, a silicon billet, and a Printed Circuit Board. The other
missing feed was fiberglass: process sand or red sand with 500 mB hydrogen
peroxide per item in the **Ore Acidizer**, then weld it with plastic and
aluminum plates into Low Density Elements. The Soyuz launcher uses cores
requiring Power III; start its Soldering Station chain at Power I with a blank
upgrade template, four gold dust, four vacuum tubes, and one capacitor.
Paid machine tests checked these steps, and the runtime recipe audit confirmed
HBM-only paths to both the Soyuz rocket and its launch platform.

While worn, the lens puts private colored markers in the world for nearby
landmarks and rare resources, including Alexandrite, Australium, bedrock ore,
and End Portal frames. Markers show through walls for up to 15 seconds. It
does not reveal ordinary vanilla ores or look at third-party tags. The search
includes negative elevations, surveys only loaded chunks within three chunks
of the wearer, and shares a capped amount of work across the server. It
resumes dense scans from the last inspected block and does not generate
terrain. Removing the helmet or losing the matching scanner clears markers.
Legacy targets whose blocks aren't ported yet won't appear.
The JEI and First Aid client fitted a tuned lens through the armor table,
received markers only after its scanner entered orbit, and confirmed visible
Alexandrite pixels at the correct location through a solid stone-brick wall.

The **Back-Mounted Tesla Coil** fits the **Chestplate** upgrade slot of powered
armor in the Armor Table. It takes four Duct Tape, four fine Gold Wires, and a
placeable Tesla Coil. Make that coil with three Copper Coils, two plastic
ingots, an iron ingot, two wooden planks, and a **Transformer**. The original
Transformer is a component, not the HE/FE Energy Converter block.

Wear a complete matching charged suit to arc to exposed targets within five
blocks. It spends one normal chestplate impact charge per pulse with a target;
carrying it, removing a piece, or letting a suit battery run flat stops it.
Each pulse is at least five ticks apart. It charges creepers without creating a
lightning entity or setting terrain on fire. Cats and ocelots are ignored.
Four Faraday-suitable pieces (such as iron, gold, or chainmail) can be mixed;
coverage on all four armor slots is required. Wearable shocks honor the
server's PvP and team damage restrictions, but the stationary coil isn't
owner-specific and can shock its operator.

The stationary coil checks targets within ten blocks and spends 5,000 HE/t
while powered from its 100,000 HE buffer. Connect an HBM cable or a Forge
Energy source, or place the coil directly above a **Meteor Battery**. Mine
polished meteor from a Meteor Vault with an iron pickaxe; six polished blocks,
two Starmetal blocks, and a fine Schrabidium Wire make that battery. It powers
the coil directly above it, not a cable network. Empty-hand right-click shows
the coil's buffer. Both coil forms use the original meshes and discharge sounds
from LGPL-3.0 legacy HBM. The special healing interactions for the old Tesla and
Taint crabs remain pending their mob ports. The JEI/First Aid client verified
actual Armor Table installation, paid charge synchronization, drawn arc pixels,
and removal of the backpack model when the chestplate came off.
The verified `fd50ea8f` JAR charged a real creeper on stock Forge 47.4.20.
After saving without the Meteor Battery and reopening, that creeper was still
charged and the coil still held the saved 3,000 HE.

The **Queen of Spades** is a rare reward in the locked Red Room. Spend a
**Cracked Key** from a Military Gear Cache to open the room, then check its
reward chest. The card is loot-only, with no crafting recipe or ProjectE EMC.
Fit it to a helmet or chestplate using the **Helmet** upgrade slot in the
Armor Table. Each fitted piece gives an independent one-in-three chance to
cancel a hit, so two cards give a five-in-nine chance. A blocked hit pings the
wearer without spending a Life Extender charge or totem, or damaging First Aid
limbs. The card doesn't block the void or the admin kill command. The legacy
auto-shotgun pedestal ritual is not included.
The 134-test First Aid server run verified the paid unlock, the one-time loot,
both mounts, and a blocked hit with First Aid, Life Extender and a held totem.
The JEI/First Aid client opened the lock and chest, fitted the card through the
Armor Table, and received the hit-block sound before verifying removal.

### Portable jetpacks

Right-click a portable pack to wear it by itself, or fit it in a chestplate's
**Chestplate** upgrade slot in the Armor Table. Hold **Jump** for thrust;
**Toggle Suit Flight** defaults to **J**. A fitted pack takes priority over
built-in Lunar or DNT flight so they cannot apply thrust at the same time.

The basic **Jetpack** lifts straight up. The **Builder's Jetpack** also brakes
falls automatically; sneak without holding Jump to descend, or sneak while
holding Jump to hover. The **Vectored Jetpack** adds thrust in the direction
you look. The **Boostpack** adds stronger thrust and burns fuel faster. The
first three run on Kerosene (12,000 / 12,000 / 16,000 mB); the Boostpack holds
32,000 mB of Balefire. New and upgraded packs start empty.

Hold a pack in one hand and a compatible filled **Fluid Barrel** or Forge
fluid container in the other, then sneak-use the pack to transfer fuel. A
**Jetpack Reserve Fuel Tank** refills a worn Kerosene pack by up to 1,000 mB;
it works on fitted packs too. Use it near empty, because the single-use tank
is consumed even if only part of it fits. In the Chemical Plant it takes two
steel plates, two steel bolts, and 1,000 mB of Kerosene to make a reserve tank.
For a fitted Boostpack, remove it from the armor to refuel.

The Steel Tank is crafted from six steel and two titanium plates, two at a
time. The base pack needs two Small Thrusters made in the Arc Welder. The
Builder's, Vectored, and Boostpack recipes consume the previous pack in that
order. Use JEI to inspect the full bills. Both fuels and the four worn textures
are distinct; the legacy textures and sounds are attributed to the 1.7.10
HBM project. The old Bobmazon purchase route belongs to the separate shop port.

**Modular Jetpack.** Craft the frame and fit parts by using them while wearing
the pack, including a pack fitted to a chestplate. The three original tank
choices hold 1,000 mB Coal Gas, 2,000 mB Kerosene or 4,000 mB Reformed
Kerosene. An extension adds 6,000 mB. Choose a small or large thruster and
optionally fit a stabilizer or glider wings. With no controller, aim the pack's
thrust with your view; a stabilizer holds it vertical. The wing module glides
in the air. A frame with no tank or thruster can't fire. Replacing a main
tank drops or returns the old part and discards its fuel. The original
experimental frame did not have survival recipes or debit fuel; the Forge
version adds paid recipes and finite fuel use without changing the fixed packs.

**Limp Wings and Murky Wings.** Make Limp Wings on a Steel Anvil with 16 bone,
four leather and 24 feathers. Upgrade them with a Tachyon Capsule on a Murky
Anvil (eight Undefined around a Steel Anvil). Use the wings directly or fit
them in a chestplate's Chestplate slot. Both glide and protect against falls;
Murky Wings flap for upward thrust without using fuel. Use **Jump** for
lift and the same **J** flight toggle as the packs. Tachyon comes from a Muon
and a Higgs in the accelerator ring.

**Scrap Dineutronium armor** is the original unpowered curiosity, not the
DNT Nano Suit. All four pieces have a point of defense each and no powered
bonus. Search JEI for the four patterns (5, 8, 7 and 4 Dineutronium Ingots).
The existing DNT Nano item IDs and recipes are unchanged.

**Fabulous Hat** subtracts two points of blockable damage while worn.
Smaller hits are stopped before First Aid distributes damage. It doesn't seal
out gases or stop armor-bypassing damage. The modern survival route is a
rare player-kill drop from zombies and husks; it's not tied to a username
and doesn't vanish if dropped.

**Iodine and Rad-X** reduce ordinary new HBM radiation exposure for a limited
time. They're made from fluorite and iodine dust or coal dust respectively.
The stronger active medicine takes priority, and worn shielding still helps.
Neither cures accumulated dose, removes unrelated status effects or stops
exposure that deliberately bypasses protection.
Find Iodine Powder in radio-station chests and vault laboratory crates, or
produce it by running Bromine Powder with a Copper Particle in the Cyclotron.

**RadAway** and the Decontaminator still remove accumulated dose. RadAway
bags can now be made from filled IV bags, coal dust and pumpkin seeds.
Use the Chemical Plant to process raw meat into HBM Blood and fill an empty
bag with 100 mB. This Forge route avoids the legacy self-damage step.
Combine standard RadAway with Mush to make **Strong RadAway**, then add
iodine dust for **Elite RadAway** (`radaway_flush`). Craft Mush from a vanilla mushroom and an
HBM fallout pile; this replaces the old waste-soil growth route. All three
treatments use the server's existing configurable cleanup rate, last 120,
350 or 500 ticks respectively, and return the IV bag.

**SiOX** uses its original coal dust, asbestos dust and bismuth nugget bill.
It clears the game's accumulated airborne asbestos exposure. It does not
remove an active disease effect or affect radiation, and does not enable
exposure from carrying or processing ordinary materials.

Release `ca7421f3` passed all 136 focused dedicated-server tests with First Aid.
The jetpack tests paid for one reserve in a real Chemical Plant, used a Fluid
Barrel to fill a handheld pack, and checked the four different flight profiles
and their finite burn. The JEI/First Aid client fitted and refueled the Builder's
pack with normal clicks, then ascended, hovered and switched off using the
flight keys. The client showed the original blue pack and played both sounds.
All six recipes and both fuels were reachable in the machine-required audit;
the packaged JAR retained a 750 mB pack across a stock Forge restart.

**Upgrades consume the input equipment.** Ordinary shaped crafting does not
carry its charge, enchantments or installed modifications into the new piece.
Use fresh components if you want to keep valuable upgraded equipment.

New power armor starts empty. Charge **each piece**, using the HBM battery
block's item-charging slot (slot 1 internally), or an external charger that
accepts Forge Energy items. Armor accepts energy but does not export it to
machines. Existing valid saved charge is preserved. Reading a tooltip or
simulating a transfer no longer creates free energy.

The **Armor Battery**, **MK2**, and **MK3** upgrades increase a single
powered armor piece's capacity by 25%, 50%, and 100%, respectively.
Make the gold, niobium, and tantalum capacitor packs in the Assembler.
For each upgrade, place the corresponding pack in the center, two Dense
Red Copper Wires above and below it, and six shell materials at the sides:
steel plates for MK1, plastic ingots for MK2, or gold plates for MK3.
The small Tantalum Capacitor is a circuit component, not the Tantalum
Capacitor Pack, and retains its existing recipes. The packs are usable as
portable rechargeable items before being consumed in crafting.

Fit the upgrade in the armor table's **Battery** slot. Installing one
changes capacity, not charge. Removing or downgrading it discards charge
above the new limit; putting a larger upgrade back cannot recover that
energy. These upgrades are not required to build or charge the original
armor and are separate from the disposable **Suit Battery**.

The dedicated tests ran all three Assembler bills at their paid power
rates and built the three upgrades. They also tested exact charge limits,
save/reload, excess-charge loss, and a charger that already held the
item's Forge Energy capability. On stock Forge 47.4.20 the release JAR
charged an MK3 HEV chestplate from 1,000,000 to 1,015,000 HE using exactly
15,000 HE from the HBM battery; another battery transferred 5,000 HE to
the new Gold Capacitor Pack.

Wear a matching, charged four-piece set to enable powered protection and
set bonuses. AJR and AJRO cannot be mixed. Removing or emptying a piece disables
powered protection immediately. Physical armor attributes and passive radiation
shielding remain without charge; that is not immunity to accumulated radiation.
Powered hits and protected falls spend energy on the server. Armor does not
force unarmored players' step height back to a vanilla constant.

## First Aid compatibility

First Aid remains optional. The compatibility fixture uses the original
[First Aid 1.20.1-1.1 release](https://www.curseforge.com/minecraft/mc-mods/first-aid/files/5531834).
No First Aid classes are required by production armor code, and the mod is not
bundled into the HBM JAR.

HBM applies powered damage reduction to the current hit before First Aid's
limb distribution. First Aid then applies its own local armor rules and manages
limb health, healing and death. HBM does not write a replacement health value or
reuse cached damage from a previous hit. Damage tagged as bypassing armor,
including accumulated radiation damage, is not blocked by powered plating.
AJRO and DNT now also have explicit HBM radiation-shielding registrations.

First Aid's local armor configuration still affects balance. HBM's full-set
powered reduction supplements its normal physical armor, not First Aid's
bandages or limb treatment. First Aid forks and other mods that rewrite damage
events need their own pack test; compatibility is not a blanket claim for every
fork/configuration. Foreign materials do not gain HBM hazards through recipe tags.

## Reproducing checks

Run these from the project root, one Gradle invocation at a time:

```sh
./gradlew :1.20.1-forge:runData :1.20.1-forge:verifyGameTestServer :1.20.1-forge:test
./gradlew -Phbm.firstAidRuntime=true :1.20.1-forge:verifyGameTestServer
./gradlew -Phbm.jeiRuntime=true -Phbm.firstAidRuntime=true :1.20.1-forge:verifyClientSmoke
./gradlew :1.20.1-forge:verifyReleaseJarRuntime
```

For the recipe and equip checks alone:

```sh
./gradlew :1.20.1-forge:runGameTestServer -Phbm.gameTestNamespaces=hbm_m_ppe -Phbm.gameTestLabel=ppe
xvfb-run -a ./gradlew :1.20.1-forge:verifyRespiratorClient -Phbm.respiratorOnly=true -Phbm.gameTestNamespaces=hbm_m_ppe -Phbm.gameTestLabel=ppe
```

The server checks cover all 20 powered pieces' recipes, FE simulation and actual
transfer, capacity bounds, saved charge, HBM battery charging, matching sets,
energy debit, armor-bypassing hits, fall protection and shielding. With First Aid
installed, a real server player's limb model is checked for blocked and unarmored
hits, and the radiation/totem regression checks living vital limbs rather than
assuming vanilla's exact post-totem health value.

The client harness checks model parts/materials, synced equipment and captures
`run-client-smoke/screenshots/hbm-armor-<set>.png` for each set.

For the final wearable and recovery slice, run
`verifyPpeTransplantClient -Phbm.ppeTransplantOnly=true
-Phbm.firstAidRuntime=true -Phbm.jeiRuntime=true` on Forge 47.4.20.
It requires real dedicated-server crafting and protection tests, a live
client with both wing models and modular flight, and inventory views of
the Fabulous Hat and all four scrap Dineutronium pieces. The screenshots
are saved under `run-client-smoke-ppe-transplant/screenshots`.

Release `fd122e32` passed 14 focused dedicated-server tests and 135 existing
PPE regression tests on Forge 47.4.20 with First Aid. The JEI/First Aid client
equipped the four-piece set, drew the hat's original textured geometry,
and actually flew the wings and modular pack. The machine-required audit
found survival paths for all restored crafted equipment and medicines;
the hat is verified as rare entity loot.

### Legacy PPE still to check

The alternative Remnants acquisition at the original Precision Assembler
and the controllers' legacy kill cosmetics still depend on separate work.
NCR Ranger has its paid Red Room source. Alternate Bobmazon offers and
Silo structure loot are outside the wearable gameplay port.
The FAU ingredient graph
is connected but hasn't been played end to end from a fresh survival
inventory. Suit Batteries are craftable; their legacy placement in Silo
rooms depends on the separate structure port.

### Ash Goggles survival chain

1. Fill an empty RBMK casing with eight Balefire Egg Shards. Combine the
   fresh, cold Balefire rod with one Digamma Capsule to make a DRX rod.
   The upgrade reuses the casing; it does not refresh spent fuel.
2. Run the DRX rod in an RBMK fuel column with fuel depletion enabled. It
   produces its own starting flux. Wait until at least 1% has burned; you
   do **not** need to deplete it fully. The test measured 24,971 simulation
   ticks on self-flux alone, or about 21 minutes at 20 TPS under those
   conditions. The exposed rod and pellets are
   extremely radioactive. Wear radiation protection, carry a Tungsten
   Reacher, use a shielded/lidded column and move the fuel directly between
   inventories rather than keeping it on your hotbar.
3. Put the removed rod in a Spent Fuel Pool Drum beside vanilla water. It
   holds 12 rods, uses no power, and neither burns fuel nor consumes the
   water. When both temperatures are below 50 °C, craft the spent rod
   alone to get eight DRX pellets and the empty casing back.
4. Separate one DRX pellet in 600 mB peroxide with a Gamma laser to
   recover six Undefined. Craft a DRX crystal from four Undefined, four
   Quartz Glass and an Electronium ingot.
5. With Hot Hazards enabled, the powered DRX FEL leaves ash under an
   ordinary solid obstruction after 20 paid ticks. It cannot convert
   machines, liquids or unbreakable blocks. Smelt two ash drops in a
   vanilla furnace, then craft the goggles with two Ash Glass, two rubber
   ingots and one plastic ingot.

Ash Goggles use the original eyewear model style and block HBM glare.
Around Digamma Ash they cap visible haze at 25%, compared with 75% for
ordinary goggles and 95% without eye protection. This is local to the
wearer and does not add a disease, gas seal, or damage source.

**Electronium.** Look for meteor blocks on the surface next to a brick-lined
ladder. The new Overworld Meteor Vaults use the original safe's loot pool:
two or three rolls, each equally likely to be the Book of Boxcars or one
of the eight numbered printing stamps. A stamp and a sheet of paper in
the Press print the matching page without wearing the stamp out. Assemble
all eight pages and a Balefire Egg to make a replacement book. Right-click
the book and put one Charged Pellet in each upper slot and one Dineutronium
Ingot in each lower slot. Take one Electronium Ingot; the book is reusable.
JEI shows the book recipe, the page recipes and the Electronium layout.

Vaults appear only in newly generated chunks with `enableMeteorVaults`
enabled. They are standalone rooms with an ordinary loot chest for now;
the original full meteor dungeon and safe lock are not included.

The Digamma capsule has an independent verified source now: feed a
Sparkticle and a Higgs capsule into an Albion ring. The tested build has
63-block sides, 20 RF cavities, 20 quadrupoles, and four dipoles. Fit the
24 magnets with Chlorophyte coils and use an extraction threshold of
70,000 momentum. The run spent 414,100,000 FE and collected exactly one
capsule. The detector requires a spare empty shell and holds the shot
while the shell is missing.

### FAU verification

The 21-test Forge 47.4.20 suite crafted all four layouts with the original
inputs and verified the counted tier-six anvil, including no consumption at
tier five. It also exercised save/reload of charge, Jump Boost II, fall
protection, the charged seal, and the distinction between ordinary and
stronger digamma exposure. The real client rendered all four pieces and
the original cassette, used the normal thermal keybind, and stopped the
shader when a cell was drained.

The follow-up Ancient Tomb pass exercised the loaded desert structure set,
generation toggle, piece save/reload, chunk boundaries, the stair in both
directions, protected and unprotected exposure, and diamond pickaxe drops.
It used the mined Ancient Scrap in the real FAU chestplate recipe, with the
Closed Demon Core supplied as a test fixture for that particular test. The
follow-up core test paid the tier-three anvil recipe, verified actual item
landing and exact screwdriver recovery, and used the resulting Closed
Demon Core in the real chestplate grid. The machine-required recipe audit
finds both of these paths and all four FAU pieces.

### Meteorite metallurgy verification

The dedicated fixture runs the four-dust recipe, both Blast Furnace
batches, a vanilla furnace, and takes the real smithing output through the
anvil menu. It also checks the tier and heat boundaries, persisted heat,
cooling in the offhand, and that only paid inputs drop when breaking the
anvil. The machine-required audit confirms that Forged Meteorite and all
four Starmetal armor pieces now have survival paths.

### Steam Suit verification

The machine-required recipe audit found all four armor paths and an HBM
Steam production path through the solar boiler. All 19 focused Forge 47.4.20
GameTests passed, covering the four crafting grids, fuel persistence, finite
barrel transfer, impact and idle costs, a hard landing that hits a nearby mob,
and loss of the powered seal without losing passive radiation shielding.
The real client opened the barrel and verified the synced refill, worn mesh,
multipart item models, and steam HUD. The reobfuscated JAR passed the packaged
class, model, texture, and recipe checks.

The Diesel Suit pass checked all four live crafting grids, both diesel
grades, conservation in a finite barrel, cell serialization, idle and impact
costs, Speed III and Jump Boost III, and the absence of a hazmat seal. The
Forge client exercised both optics keybinds and confirmed that a flat cell
turns them off. The machine-required audit finds all four armor recipes and
both diesel grades. It is not a full oil-to-armor survival playthrough.

### Environment Suit verification

All fifteen focused Forge 47.4.20 GameTests passed. The M1TTY tests crafted
all four pieces, checked bounded FE input and saved charge, and verified
sealing, Sprint and Swim assist, air supply in a real flooded room, and
preservation of an independent night-vision potion after a cell goes flat.
The machine-required audit found all four survival routes. The real Forge
client rendered the original four-piece model and helmet lamps and captured
the same dark room before and after loss of power. The release JAR passed
validation of the new multipart item models, recipes, and their classes.

### HEV verification

All ten focused Forge 47.4.20 tests passed. The HEV test used actual anvil
construction (including a no-consumption rejection at the lower tier), all
four crafting grids, saved charge, Forge Energy simulation and committed
charging, and an actual HBM battery transfer that restored the powered seal.
The machine-required recipe audit found routes to the plate and all four
pieces. A separate graphical client rendered the worn meshes and multipart
item models, synchronized the powered bonuses and displayed a test dose from
the server. The exact release JAR passed validation of the HEV classes,
textures, recipes and multipart model bindings.

### Suit Battery verification

All twelve focused Forge 47.4.20 tests passed. The suite crafted both source
layouts and converted both ways without multiplying cells. It verified
exactly one use, no charge for mixed or full sets, persisted charge, no loot
on activation, and recovery of an unused placed pickup. The machine-required
audit reached both forms. The real client used each form, observed both
charging sounds and synchronized charge changes, and rendered the original
pickup with the selection box aligned. The reobfuscated JAR passed validation.

### Respirator verification

The visor follow-up passed all 13 focused server GameTests, including the
Liquidator's per-slot weight and bracing. A real Forge client exercised the
original cartridge sound after one actual filter installation, and twelve
visor fixtures checked the wear stages, hood art, first-person restriction and
live disable setting. The equipped Liquidator's speed was observed on the
client and its knockback resistance was read on the server. The rendered
frames use Mesa software rendering.

The five focused Forge 47.4.20 GameTests include installed-filter persistence,
swap/ejection, glare, and a real in-world mist pulse that stops hurting the
protected player until the filter runs out. The server recipe export and
machine-required audit cover all 16 new recipes. The graphical client smoke
test sent an actual right-click from the client and verified the synchronized
filter; all nine screenshots cover loaded and empty masks, the three alternate
mask styles, red/grey Hazmat and Liquidator hoods, and goggles. The client ran
on an isolated Mesa llvmpipe display, not with shaders or the JEI overlay.

### Armor table and kit verification

Nine focused Forge 47.4.20 GameTests passed, including the actual armor-table
slot and number-key swap paths, installed filter serialization and exhaustion,
the cladding dose and bypass checks, and all three kit recipes. A real powered
FEL/SILEX run recovered Ghiorsium from twelve spent Watz pellets. The
machine-required audit found survival paths for both attachments, all five
linings, the three kits, and Ghiorsium's material forms. The separate graphical
run rendered eleven fixtures, including both mounts over iron helmets.

### PPE crafting verification (2026-11-25)

On the Forge 47.4.20 development server, all three focused GameTests passed:
the runtime recipe export, the Red Energy Cell and 20 power armor crafts, and
the PaA blast-furnace and red/grey Hazmat, PaA, and Liquidator crafting and equip
checks. A recipe audit using that server's registry export and requiring
craftable machines found a survival route for all 36 tested armor pieces.
The reobfuscated JAR passed artifact validation and contains the new recipes
and the four restored worn texture layers.

The follow-up PaA split was checked with the nine-test PPE/recipe-audit
suite. The server crafted and equipped all seven PaA pieces, checked that
only the full Battle Hazmat set counts as hazmat, and rejected a mixed set
for the mining bonus. A machine-required audit found a route for all seven
pieces. The client smoke also checks Haste I appears without a helmet and
expires if the mining boots are swapped for Battle Hazmat boots.
Both worn sets were inspected in the Forge client (Mesa software rendering);
the Battle Hazmat helmet renders and the mining set leaves the head visible.
The Battle Hazmat capture also requires all four items to be visible in the
live JEI search, and checks each crafting recipe and the PaA plate furnace recipe.

The full-suit regression run produced all 23 PaA plates in the HBM Blast
Furnace, crafted the four pieces, and checked that taking off the boots lets
severe contamination through. All 77 dedicated tests passed with First Aid
loaded. The recipe audit found paths for both sets and both plates with
machines required. The real client verified all eight new or updated item
hints and the four results in JEI. The reobfuscated JAR also loaded and
equipped the four Battle Hazmat registries on a stock Forge 47.4.20 server.

The 2026-11-26 suite reran those PaA checks with 26 required GameTests. The
Yharonite tests used finite Forge Energy, rejected blocked and unpaid pulses,
restored an unchanged batch from saved data, and used a processed billet in
the real FAU plating recipe. The client opened the crate through an ordinary
right-click, showed its partial meter, received the converted inventory, and
rendered the recipe found by looking up Yharonite in JEI.

The 46-test Worm Coin suite paid for the original summoner in an Assembler,
checked the one-use circle and separate head/body volleys, and crafted and
charged the DNT leggings with the actual coin from a tail hit. The Forge
client summoned the boss, rendered the synchronized 74-part chain, and
found both recipes in JEI. The reobfuscated JAR also restored the same
injured boss and saved tail after a full Java 17 / Forge 47.4.20 server restart.

The separate 47-test First Aid 1.20.1-1.1 profile checked the real limb model:
DNT blocked ordinary hits, delivered only the reduced blast, and lost its
active protection when a boot cell ran out. The respirator and Steam Suit
regressions also check limb health with First Aid installed, rather than the
mod's rescaled vanilla health bar.
The clean 48-test suite also exercised a landing at the edge of a solid
platform. In the Forge client the normal controls lifted a survival player
over 23 blocks on the server, hovered on release, descended on crouch and
turned off via the flight toggle and when a boot cell ran out.

The 49-test Albion pass ran eleven paid collisions on physically installed
multiblocks in a dedicated world. The metered fixture started with hydrogen
and copper capsules, consumed exactly 593,300,000 FE for the whole sequence,
and collected Sparkticle at 13,200 after an output-blocked save/load round trip.
The genuine capsule paid for an armor plate at a tier-seven anvil. The
machine-required audit found paths to every DNT piece with the assembler
shortcut gone. Those checks do not replace a fresh-world playthrough.

The 52-test Exposure Chamber run verified all four standard recipes and
all four orientations, spent 16,000,000 energy on eight ingots from one
capsule, and preserved paid progress across a save/load round trip. A real
Albion ring supplied the Higgs capsule for both uranium reactions. The live
Forge client opened the rear port, received the power and dose meters, and
rendered the Dineutronium recipe found in JEI.

The Euphemium suit test made 38 ingots in the chamber, paid for 24 plates in
the Assembler, and used the original watch and armor bills. With First Aid
installed, the 54-test run confirmed that an independent helmet seals but
does not block combat damage. The full suit stopped that damage before it
reached the limb model. The Forge client rendered all four pieces and the
Pocket Watch in the chestplate's JEI page. The separate HBM-only dedicated
server run also passed all 54 tests.

The follow-up HBM-only suite passed all 56 tests. It checked that the new ore
features are attached to their intended biomes and used ordinary iron-pick
loot from both deposits. A paid processing line turned nine Tektite blocks
into one Osmiridium ingot and ran the unboosted Plasma Forge for 600 ticks,
consuming 6,000,000,000 FE to make four Euphemium plates. The fixture supplied
5 PU peroxide and plasma at the machine inputs, and exercised the vanilla
smelting recipe without waiting on furnace cook time. The Forge client
confirmed the Plasma Forge bill and the Chemical Plant, SILEX and Ore
Acidizer recipes in live JEI.

The Fire Proximity suite passed all 59 dedicated-server tests with First Aid
installed. It paid for 24 cloth, crafted and reloaded all four pieces,
and verified real burning damage on players and lava damage on mob wearers.
It also checked mixed sets and existing airborne asbestos protection. The
Forge client rendered the suit and visor and found the cloth and all four
armor recipes in live JEI. The machine-required audit found all five recipes
reachable.

The Cobalt-to-Schrabidium follow-up passed all 61 dedicated-server tests
with First Aid enabled. The tests assembled all 12 original grids, verified
saved wear and repairs, checked the exact reductions, and observed a real
heavy hit reach First Aid limbs after a small hit was absorbed. The client
wore all three sets, found all 12 crafting recipes in JEI, and confirmed all
four Schrabidium buffs expired after a boot swap. The machine-required audit
found a survival path to every piece.

The standalone-headgear suite passed all 63 dedicated-server tests with
First Aid loaded. It rolled real chest tables, crafted the mask, canceled
a half-point hit and saved the lamp setting on the actual equipped stack.
The Forge client found the mask recipe in JEI, rendered the original helmet
parts, and moved the lamp between two walls with the actual key control.
It measured the old cell clear on aim change, switch-off and removal, with
the integrated server's block state and lighting unchanged. The final
client rerun verified the flame texture on the atlas.

The 65-test dedicated-server suite with First Aid reran the full PaA check
and collected one Digamma Capsule at 70,000 momentum using a real
Chlorophyte ring and 414,100,000 FE. It also verified the paid Ash Goggles
chain from Gamma SILEX through the laser, furnace, and crafting grid. A real
Forge client found all four Battle Hazmat pieces in JEI again and measured
ash haze at 95% bare-faced, 75% with ordinary goggles, and 25% with Ash
Goggles. The machine-required audit found survival paths for both PaA sets
and the Digamma Capsule. That goggles fixture supplied DRX pellets and
Electronium. The subsequent Book of Boxcars pass restored Electronium.

The Book of Boxcars suite passed all 66 dedicated-server tests with First
Aid. It tested all eight Press outputs, the original book craft, ordered
input consumption, and no lost or duplicate items on close or shift-click.
The Forge client opened the book, crafted Electronium via real menu packets,
and rendered the recipe in JEI. The exact reobfuscated JAR generated a
locatable Meteor Vault in a normal Overworld and restored its chest loot
table and seed after a full dedicated-server restart. The machine-required
audit now finds Electronium reachable; DRX pellets remain unresolved.

The DRX follow-up passed all 66 dedicated tests with First Aid again. It
ran a crafted rod in an actual RBMK column, saved and reloaded it, then
used the drum to cool it without changing burnup. A controlled neutron
probe exercised the hot rejection; the earlier first-percent burnup used
only the rod's self-flux. The same test made Electronium in the book,
paid for all six Undefined and two ash drops, and crafted the goggles.
The client opened the drum through a normal block interaction, saw the
water/cooling state sync, and shift-clicked out one cooled rod. JEI found
the paid production stages. The exact packaged JAR also cooled a placed
test rod below 50 °C in a normal Forge server and recovered the same
temperature, yield, and xenon state across a full restart. The
machine-required audit finds all of the
goggles ingredients reachable from default HBM-only sources; a complete
fresh-world endgame playthrough was not performed.

### Combine Steel armor and Casual Robes

Combine Steel uses the usual armor shapes and 24 cast Combine Steel ingots
for a full set. Alloy Magtung and WATZ mud in the crucible and cast the
metal into ingots at a foundry basin. Each Combine piece contributes some
radiation shielding and damage resistance, but none seals against gas. All
four together give Speed III, Haste III, and Strength V. Repair the pieces
with Combine Steel.

Make the Casual Hoodie, Sweater, and Pants from rags. Field Boots also
need rubber. The pieces wear like chainmail and do not block radiation or
gas. Enteramine (the in-game 5-HTP item) clears ordinary Digamma buildup
and grants ten minutes of Stability. The original special robe shield needs
all four pieces, Stability, and less than three points of maximum health.
Any piece with an armor-table mod also needs Iron Cladding. The Trigamma
chest injector lowers the wearer's health capacity toward one heart; taking
it off restores the capacity without healing the player. The advanced
shield is implemented in the contamination system; the legacy boss
projectile that used it has not been ported.

The 69-test dedicated-server run with First Aid cast the 24 ingots using
the real crucible and basin, crafted both sets, checked damage and radiation
protection, and installed the robe mods through the real armor table. The
machine-required recipe audit found HBM-only paths for every piece and
upgrade. This is a recipe audit and a controlled server run, not a complete
survival playthrough from a new world.

The Forge client with First Aid and JEI found all eight armor recipes and
all five support recipes, showed both worn sets, and verified Combine's
buffs, real pill use, and the Trigamma health cap appearing and disappearing.
It also repeated the four-result PaA Battle Hazmat JEI search. The final
reobfuscated JAR booted on production Forge 47.4.20 without First Aid.

### Ballistic jackets, Zirconium Pants, and early metal armor

The two Damn Stylish Ballistic Jackets use steel plate, rubber, and leather.
They protect independently of the rest of your armor: the first subtracts
one physical damage point and reduces the remainder by 20%; Tokyo Drift
subtracts two and reduces the remainder by 25%. Both add 0.1 radiation
resistance and repair with steel ingots. They don't seal against gas or
provide special protection from magic or explosions. The old lockpicking
and weapon-combo achievements are not part of this restoration.

Zirconium Pants use seven zirconium ingots, repair with zirconium, and have
15,000 durability. They don't confer invulnerability: the old damage table
listed four pairs in four armor slots, which isn't a wearable set.

Steel, titanium, and alloy armor use the original armor points, durability,
and enchantability. With a matching set, steel and alloy subtract two
physical damage points, titanium subtracts three, and each then reduces the
remainder by 10%. Mixing in another material removes the set bonus. Use
Shift on the item tooltip to see the resistance. The common crafting inputs
use Forge material tags; those tags don't assign protection or hazards.

All 71 focused dedicated-server tests passed both with and without First Aid.
They crafted the fifteen pieces, checked slot, defense, repair and save data,
and verified ordinary health damage or actual limb damage as appropriate.
The machine-required recipe audit found HBM-only survival paths for all
fifteen. The exact reobfuscated JAR booted and saved on Forge 47.4.20.
The live Forge client with JEI and First Aid found all fifteen recipes,
right-click equipped both jackets and the pants, swapped jackets back to
the player's hand, and displayed the restored Steel armor and its tooltip
hint. All three captures were checked for the original worn artwork.

### Security armor and chest inserts

Security's helmet and boots use steel plate and rubber; the helmet needs
a glass pane. Its chestplate and leggings use Kevlar plates, plastic and
any wool. Make Kevlar in the Chemical Plant; all four pieces repair with
Kevlar. The matching set subtracts five physical damage points and halves
the remainder. It subtracts two from explosion damage and reduces the
remainder by 25%. Its radiation resistance is 0.825 in total, but it is not
a gas seal.

Put a chestplate in the Armor Modification Table and add an insert in the
dedicated Insert slot. Inserts wear one point per qualifying hit and break
in place when spent. Their movement penalty disappears when removed or
broken. Hover over the insert, or hold Shift over its host armor, for the
hit count and effects. The Kevlar, SAPI, ESAPI, and XSAPI tiers are joined by
Heavy Steel, DU, Ghiorsium, Polonium, ERA and Yharonite. Doxium is the original
damage-increasing joke insert and has no survival recipe.

The Polonium insert gives its in-game internal dose only while worn and
when server radiation is enabled. The ERA effect is a visual and audible
puff, not a second damaging explosion. ESAPI uses modern Gunsteel in place
of the unavailable legacy Weapon Steel. The ERA bill accepts Semtex or the
existing HBM-only C-4 fallback. Ghiorsium-336 and Polonium-210 compression
preserve all nine input pieces.

The 75-test dedicated run with First Aid bought three genuine Kevlar
batches and crafted the four Security pieces. It checked their damage
and shielding, all ten survival insert recipes, all eleven damage profiles,
chest-only table fitting, wear and its save round-trip, the radiation
toggle, and restoration of movement speed when the insert broke. The
machine-required recipe audit found HBM-only paths for all fourteen
survival armor/insert outputs. This did not play the full chain starting
from a fresh survival character.

The real Forge client found the Security and insert recipes in JEI,
installed a worn insert with regular table clicks, displayed one remaining
hit in both tooltips, and showed the full Security set. A server-side hit
broke the insert and the client's movement speed returned to baseline.
The exact release JAR also started and saved on production Forge 47.4.20.

### Padding, cladding and polish

Install the pads in the Armor Modification Table's boots slot. Rubber Pads
halve ordinary fall damage; Slime Pads cut it by 75%; Static Pads cut it by
25%. Static Pads also give every piece of a matching electric suit a small
charge while walking on the ground, even when the suit starts empty. The
charge is half that piece's normal idle drain, or one-fortieth of its hit
cost if half the drain rounds to zero. This does not keep a running suit
fully charged. It does not work while standing still or on a mixed outfit.

Make Rubber Pads with rubber, iron plates and duct tape. Two Rubber Pads
go into one set of Slime Pads; upgrade those with copper, rubber and tape
for Static Pads. JEI shows the exact recipes.

Obsidian Skin uses six obsidian blocks, two steel plates and duct tape.
Fit it in the cladding slot on any armor piece. The dropped armor resists
ordinary fire and blast damage even after saving and reloading. The wearer
doesn't gain fire resistance, and the item can still despawn or be lost to
the void.

ShiningArmor™ Armor Polish is found in village weaponsmith chests and in
normal Red Room rewards. Install it in the special slot. Each worn
polished piece has an independent 5% chance to negate a hit; the polish
doesn't block void damage. It has no crafting recipe.

The 93-test dedicated run with First Aid checked the four survival crafting
bills, all three fall profiles, grounded charge with capacity and mixed-set
checks, and the actual loot and drop behavior. The Forge client used normal
Armor Table clicks to install Static Pads and verified that a real walking
input synced suit charge. A stock release-JAR server also confirmed that
lava damage destroyed a plain dropped chestplate but not a clad one.

### Gas Sensor and Night Vision Goggles

Craft a **Gas Sensor** from a Gold Plate, a Vacuum Tube, and an Iron Plate
in one vertical column. Carry it in your inventory or fit it in any armor
piece's Special slot. It beeps and shows a personal warning once a second
when an enabled HBM hazard is present within six blocks horizontally and
two blocks vertically of eye height. It detects airborne asbestos, Tomb
Gas, and HBM phosgene or sour-gas mist. It doesn't scan unloaded chunks,
detect carried fluids, or warn about disabled hazards, inert placeholder
blocks, or the removed coal-dust hazard.

Craft **Night Vision Goggles** from plastic, glass and a basic circuit.
Install them in a helmet at the Armor Modification Table. A complete
charged electric suit powers them automatically; press **O** (rebindable)
to switch them off or on. That setting stays with the fitted goggles. The
helmet pays a small occasional power cost while they are on. The goggles
brighten the wearer's view without granting or clearing any potion effect,
and switch off immediately if any required armor piece loses power or is
replaced by an incompatible one.

The clean 95-test dedicated suite with First Aid checked both exact recipes
and their armor slots, persisted switch state, helmet-only energy use, and
actual HBM gas blocks and mist with disabled-hazard and unloaded-chunk
controls. A real Forge client found both recipes in JEI, lit the same dark
room on and off using the normal key, preserved an independent potion, and
received the Gas Sensor's sound from an armor-mounted detector.

### Servos and the Liquidator Medal

Fit servos to a chestplate or leggings at the Armor Modification Table.
Regular servos on the chest grant Haste I and 50% more attack damage;
on leggings they grant Jump Boost II and 25% movement speed. Desh servos
raise those to Haste III and 150% more attack damage on the chest, or
Jump Boost III and 50% movement speed on the legs. Armor-specific stats
end on removal, and the short potion effects expire on their own.

The Liquidator Medal fits the chestplate's chest-only upgrade slot. It
removes up to 10 RAD per second from the wearer's accumulated dose without
shielding new exposure or cleaning the area. Craft it with four Gold-198
nuggets, four Boron Ingots and one RBMK Fuel Chunk. Irradiate a Gold Ingot
in the RBMK Irradiation Channel, then split the result into nuggets. A fueled
RBMK channel leaves one hazardous Fuel Chunk on meltdown when meltdowns and
block drops are enabled; an empty channel leaves none.

The 97 dedicated tests with First Aid verified the servo recipes,
slot-specific modifiers, removal and reload. They also crafted the medal
from real machine outputs and checked that it removes personal dose,
leaving the ambient radiation unchanged. The focused graphical run used
the table's actual shift-click path, observed the attack modifier on the
server, and received the speed, potion and personal dose updates in the
client with JEI installed.

### Velvet Band-Aid and Serum

Fit either loot-only upgrade in the **Special** slot of any armor piece.
The **Velvet Band-Aid** gives each worn piece an independent 3% chance to
cancel an ordinary hit and fully heal the wearer; it does not stop the void
or other damage that bypasses invulnerability. With First Aid, the
successful roll heals the actual limbs. The Band-Aid is reusable.

Fitted **Serum** removes Poison and grants Strength V for five seconds.
It does not remove other debuffs or work when merely carried. Both upgrades
can appear in Red Rooms. Mineshaft chests and rare player-killed cave
spider drops also supply Serum. Animals killed by a player can rarely
drop a Velvet Band-Aid. JEI's Information tab lists these sources.

The 100-test dedicated run with First Aid verified full limb recovery from
a real hit, the effect's chance boundary, Serum on ordinary server ticks,
and the real loot pools. The focused graphical run installed both upgrades
using normal table clicks and verified JEI, tooltips, and synced Poison and
Strength effects. The same release JAR also ran the two effects on stock
Forge 47.4.20 without First Aid.

### Plutonic Quartz, Morning Glory, and Spider Milk

These are loot-only **Special** slot upgrades for any armor piece. Look
for Cracked Keys in Military Gear Caches and spend one to open a locked
Red Room. Each room offers one roll; it won't necessarily contain the
upgrade you want. JEI's Information tab lists the routes and effects.

- **Plutonic Quartz** removes 10 RAD of accumulated personal dose per
  worn piece when you take a hit. It cannot clean an area. Manually taking
  an HBM Uranium Ingot from a furnace or blast furnace also has a 1-in-64
  chance to award one Quartz. An empty slot or hopper transfer never pays.
- **Morning Glory** removes Wither and rolls 5% per worn piece to grant
  five seconds of Resistance V when hit. Damage that bypasses Resistance
  remains subject to the damage source's rules.
- **Spider Milk** removes harmful status effects, not beneficial effects
  or neutral ones like Glowing. It doesn't treat HBM asbestos cancer or
  berylliosis, and it doesn't clear radiation dose. A spider killed by a
  player has a 1-in-500 chance to drop it.

The 103-test dedicated run verified the live loot, both furnace click paths,
the quartz dose reduction, and Resistance V on the triggering hit under
First Aid. A graphical run fitted all three by normal table clicks,
checked JEI, and observed the dose and effect updates in the client.
The packaged JAR booted on Forge 47.4.20 without First Aid, linked the
furnace hook, and applied the dose and cleansing effects to real entities.

### Ink and Toxic Soapy Water

Fit these in any armor piece's **Special** slot. **Ink** gives each fitted
piece a 10% chance to cancel an ordinary hit and drop a flower. The proc
occasionally drops a dandelion as well. Craft Ink from four flowers, four
Armor Polish and black dye, or find it in a locked Red Room.

**Toxic Soapy Water** gives a susceptible living attacker Poison III for 10 seconds.
The **Horse Scented** upgrade applies Wither V instead. An indirect hit
affects the shooter, not the arrow. Falling and other damage with no
living attacker won't set it off. Find the base item in mineshafts or
village weaponsmith chests, then craft the upgrade with four Bottles of
Mercury and four Nuclear Waste items. It returns all four glass bottles.

A **Bottle of Mercury** holds 1,000 mB. Fill a plain glass bottle using the
right input of an HBM Fluid Tank configured for unpressurized mercury, or
craft one from eight full Mercury Drops and one glass bottle. Drain it back
into a mercury tank for the fluid and glass, or unpack it in a crafting grid
to recover eight drops and the glass. A partial fill or blocked output
doesn't consume anything.

The 106-test dedicated run with First Aid checked the legacy recipes,
Ink's real hit and flower drops, both attacker effects, and full-volume
transfer through the HBM tank. The graphical client used normal tank and
table clicks, checked JEI, and observed the attacker's effect particles.
On stock Forge 47.4.20, the packaged JAR made a bottle from 1,200 mB with
200 mB remaining and applied both retaliatory effects to live attackers.

### Taurun and Trenchmaster expedition gear

Find Taurun pieces and a Cracked Key in a Military Gear Cache. Use the
Cracked Key on the front of the keyhole inside a Red Room. A successful
opening spends one key and creates one seeded reward chest; another key
won't reroll it. If the chest's spot is blocked, nothing is replaced and
the key stays in your hand. A room has a 1-in-25 chance of awarding the
complete Trenchmaster set and a 1-in-100 chance of the complete NCR
Ranger Power Armor set. There are no crafting recipes for either reward.
New Overworld chunks can generate both sites. `enableExpeditionSites`
controls world generation without removing loot from existing sites.

Neither suit needs batteries or wears out. A complete Taurun set seals
against HBM gases, gives Strength I and raises the vanilla one-step
clearance to a block. Trenchmaster gives Strength III, Haste II, Jump
Boost II, Speed I and the enemy HUD, as well as a one-in-three chance to
dodge ordinary hits and protection from your own in-game explosions.
Their radiation resistance totals 0.125 and 1.0 respectively. Mixing
pieces removes the full-set bonuses and air seal.

This is a fixed, non-destructive Red Room and cache implementation, not
the legacy recursive room generator or No Man's Land mob and gear-pile
systems. Vanilla Cracked Key drops and Trenchmaster's larger legacy gun
magazines are not restored here.

The 77-test dedicated-server run with First Aid checked real cache loot,
blocked and repeated keyhole use, full-set rewards, armor effects, and
ordinary damage passing to First Aid. The Red Room loot table gave its
complete set in 20 out of 512 seeded rolls. The exact release JAR generated
both structures in a fresh normal Overworld. The cache kept its loot seed
and the Red Room kept its unopened lock across a production-server restart.

### Remnants and NCR Ranger power armor

Remnants keeps the published `rpa_*` IDs and uses original crafting shapes:
one Tier 2 Legendary Parts per piece, AJR armor plates and Kevlar, with a
combo filter for the helmet or Desh motors for chest and legs. Craft Tier 2
parts from one Chainsteel ingot, one Bismuth ingot and two Alexandrite gems.
Alexandrite is also pedestal loot; its deep ore generates rarely just above
the Overworld floor, and the modern ore needs a diamond-tier pickaxe. Silk
Touch keeps the block; Fortune is capped at two gems as in the original.

NCR is a loot-only matching set and cannot be mixed with Remnants for powered
benefits. Both have 2.5 million HE per piece, charge through Forge Energy or
HBM charging, and grant Strength IV, an airborne seal, Geiger feedback, VATS
and hard landing when the matching set has charge. Radiation shielding is
passive (2.0 Remnants, 1.7 Ranger), and Remnants has stronger energy damage
protection. NCR's chestplate assists sprinting; its powered VATS also enables
local night vision without consuming or replacing a night-vision potion.

Both use the original meshes and textures, including the rotating Remnants
chest fan and the Ranger's emissive eyes. New Survival pieces start without
charge. The old Bobmazon purchase route is not restored.

The 79-test First Aid server run passed all four Remnants recipes, the ore's
harvest and Fortune rules, energy debits, saved charge, the air seal, mixed-set
rejection, and a real hit on First Aid's limb model. The Red Room yielded 80
complete Trenchmaster sets and 21 complete Ranger sets in 2,048 seeded rolls.
The exact release JAR placed an Alexandrite vein and loaded all four NCR pieces
from its reward table on stock Forge 47.4.20.

The Forge client with JEI and First Aid equipped and rendered both sets,
looked up all four Remnants recipes and Tier 2 parts, enabled Ranger night
vision through the real VATS key, and lost it when a boot ran out of charge.
The inventory and item-frame transforms center all eight meshes without
changing the original worn geometry. The PPE client gate also ran the full
Combine/Robes and Taurun/Trenchmaster scenes.

### Power Armor Melee Controller

Craft the controller at a crafting table with an Integrated Circuit, two
motors, and one Dense Gold Wire. Hold it in the main hand and wear all four
matching Remnants or NCR Ranger pieces. The attack input runs the suit's
two-hit combo; the use input performs a backhand or blade sweep. Remnants
can repeat its punches while Attack is held. The two suits keep their own
windups, cooldowns, sounds and first-person arms.

As in the original, the controller does not spend suit charge; the seal,
charged protection, and other powered benefits still need energy. Switching
equipment or opening a container stops any pending hit. The server chooses
the target at the moment of contact, respects walls, PvP and damage events,
and rejects repeated requests during the recovery. The legacy melee kill
effects are not restored.

The 81-test dedicated First Aid suite verified the crafting bill, both combo
timings, heavy impact and knockback, wall blocking, and cancellation when a
player changes armor or puts the controller away. The live JEI client verified
that both normal inputs reach the server and rendered the original first-person
arms as the dummy took the expected damage. The recipe audit found a survival
path with the required machines included.
The follow-up client run verified two complete Remnants combos from one held
attack input and verified that the legacy armor IDs resolve to real textures
for the vanilla armor layer as well as the worn OBJ models.

### NCR Ranger Ranged Controller

Craft it in a crafting table with an Integrated Circuit, Dense Gold Wire
and a polymer ingot, in that order down one column. The full matching Ranger
suit must be worn; the controller does not spend suit charge. **Attack**
launches a guided rocket that follows your aim while nearby. **Use** launches
straight. The controller consumes the first compatible rocket in the hotbar
or inventory, has a short recovery after firing, and clicks when empty.

HE affects terrain and entities; Shaped Charge favors a direct hit;
Demolition affects terrain but limits entity damage to the impact center.
Incendiary and White Phosphorus leave short-lived and longer-lived burning
patches respectively, governed by HBM's hot-hazard toggle. Block fire also
checks the vanilla fire-tick rule. Projectiles never force-load terrain and
fizzle at an unloaded boundary. Guided flight and lingering fire save with
their current state.

Use JEI to find the two recipes for each rocket. Each produces two using a
steel shell and either one Rocket Fuel or three Solid Fuel. The four dry
recipes run in the Assembler; Incendiary takes fluid Diesel in the Chemical
Plant. This adapts the legacy Ammo Press bills to the existing modern
machines; it does not add a separate Ammo Press.
The legacy ammo bags are not part of this controller port.

Forge 47.4.20 GameTests with First Aid loaded ran all ten paid ammo recipes
through those machines, exercised both flight modes, and checked the five
impact profiles. The client exercised both normal key inputs, synced ammo
use and flight mode, rendered the original rocket, and found all ten
recipes in JEI. The exact reobfuscated JAR also retained an active
incendiary patch across a clean dedicated-server restart.

### Verified 2026-09-06

- All 98 dedicated-server GameTests passed both HBM-only and with First Aid.
- All 13 unit tests passed; datagen and generated-resource validation passed.
- The real client with JEI + First Aid passed its world/interaction smoke test,
  including all 20 equipped armor pieces. All five armor screenshots were
  visually inspected. This used Mesa llvmpipe software rendering; native NVIDIA
  rendering and other shader packs were not validated by this run.
- The exact reobfuscated JAR passed the Forge 47.4.20 production-server boot,
  persistence-setup and late-bound class-linkage checks. This production-JAR
  smoke used HBM-only; the First Aid interaction tests used the development server.

No live server installation, existing player world or host graphics settings
were modified. This is a core armor usability pass, not completion of all legacy
jetpacks, armor modifications, HUD features or every accessory.
