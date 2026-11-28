# Attribution and licensing

## HBM Extended Edition (Minecraft 1.12.2)

Credit to **Alcater and the HBM Extended Edition contributors**, and to
**HBMTheBobcat, Drillgon200, TheOriginalGolem and the upstream contributors**.
The 1.12.2 reference is
[Alcatergit/Hbm-s-Nuclear-Tech-GIT at `a9afe49`](https://github.com/Alcatergit/Hbm-s-Nuclear-Tech-GIT/tree/a9afe4900bdae1a522b55f6168b38320329ed7c7).
The Extended Edition repository carries the [GPL-3.0 license](LICENSE) and
the [LGPL-3.0 supplement](LICENSE.LESSER). Both texts and this notice are
bundled under `META-INF/` in the release JAR. Reused assets retain their
original authorship and applicable license.

- The two silo hatch recordings (`siloopen.ogg`, `siloclose.ogg`) are byte-for-byte
  copies of Extended Edition's `assets/hbm/sounds/block/doors/` recordings.
  The 100-tick stroke and its collision milestones follow Extended Edition's
  `TileEntitySiloHatch`; Modernized retains its own hatch meshes and adapts
  the timing to their existing pivots. The launch interlock is a Modernized
  addition. The source does not establish any real-world recording provenance.
- The *Uncle Kim* Creative preset adapts the name and virtual parts list from
  the shared original/Extended Edition `MissileTab` to the Modernized modular
  missile registry; it is not exclusive to the 1.12.2 fork.
- The Leviathan's Generator Body design and construction bill follow Extended
  Edition's `AssemblerRecipes` and `CraftingManager`. Its pre-existing casing
  model and turbine audio are inherited from the original 1.7.10 HBM project;
  they were not newly imported from the fork. The steel rotor bill is folded
  into the Generator Body recipe without reducing its materials.
- The working Leviathan's pressure lever and turbine animation adapt Extended
  Edition's `MachineChungus` and `RenderChungus`, preserving the Lever and
  Blades pivots in the existing OBJ. The lever click is a byte-for-byte copy of
  Extended Edition's `assets/hbm/sounds/block/chunguslever.ogg`. The new
  selector does not rewrite or discard fluid already inside the turbine.
- The assigned RBMK readouts and configurable history adapt Extended Edition's
  `TileEntityRBMKConsole` and `GUIRBMKConsole`. The telemetry icons are sampled
  from its unchanged `assets/hbm/textures/gui/reactors/gui_rbmk_console.png`
  (shipped separately as `gui_rbmk_console_extended.png`). Modernized retains
  its existing console background and writes/validates its own telemetry data.
- The RBMK crane adapts Extended Edition's `ItemRBMKTool`,
  `TileEntityRBMKCraneConsole`, and `RenderRBMKCraneConsole`. Its console and
  gantry geometry, painted skins, lamp and decorative prop textures, and
  RBMK casing texture retain the Extended Edition artists' credit. Modernized
  adds Forge material bindings to the existing `crane.obj` and
  `crane_console.obj` without changing their geometry. The console, linker,
  and casing bills follow Extended Edition's `CraftingManager`; the storage
  bill uses the materials from its original anvil construction recipe.

## Original HBM assets and features

Restored RBMK fuel inventory icons reuse the original HBM rod sprites.
The manual and automatic RBMK control faceplates reuse the original
`gui_rbmk_control.png` and `gui_rbmk_control_auto.png` artwork and the
`GUIRBMKControl` / `GUIRBMKControlAuto` layout and widget positions from
HBM 1.7.10 revision `3bb5ab759632c0d60e66102747707b8b06baacf6`. Modernized
retains slotless menus and its server-validated automatic SCRAM latch.
The moving control caps reuse the unmodified `models/rbmk/rbmk_rods.obj`
Lid geometry and the legacy manual, group-colored, and automatic textures.
Cap travel and the four surrounding pipe pads follow `RenderRBMKControlRod`
and `RenderRBMKControl`; the received-position interpolation is Forge-specific.
The RBMK wall map and its casing use the original `rbmk_display.png` artwork
and the geometry, link interaction, map rotation and construction bills from
`RBMKMiniPanelBase`, `TileEntityRBMKDisplay`, `ItemRBMKTool` and
`CraftingManager`. The Forge data packets and bounded live readings are
Modernized adaptations.
The RBMK radio gauge reuses `models/rbmk/gauge.obj`, the gauge texture and
`gui_rbmk_gauge.png`, and follows `TileEntityRBMKGauge` and
`RenderRBMKGauge` for its four dials and pivot. Reader and receiver
faceplates, torch artwork and recipe bills follow the same original release.
The baked torch model uses the original `models/blocks/rtty.obj` mesh,
with its origin and material binding adjusted for Forge's baked model loader.
The bounded one-tick, dimension-local radio exchange adapts the numeric
combining rules of `RTTYSystem` and the RBMK telemetry names used by
`TileEntityRadioTorchReader`. Forge menus and network validation are new.
The RTTY sender and RBMK lever/keypad restore the original sender sprites,
lever/button OBJ meshes, textures and faceplates, and follow the original
`TileEntityRadioTorchSender`, `TileEntityRBMKLever` and `TileEntityRBMKKeyPad`
behaviors and construction bills. The original lever start, stop and six spark
recordings are unchanged; new Forge particle and persistence bindings adapt
the original effects.

The RBMK Indicator, Numitron and Graph reuse the original
`gui_rbmk_indicator.png`, `gui_rbmk_numitron.png` and `gui_rbmk_graph.png`
faceplates, `models/rbmk/indicator.obj` and `models/rbmk/numitron.obj`,
the legacy network model textures (including `numitron_lights.png`), and
`textures/items/circuit.numitron.png`. Their design, calibration rules and
survival bills come from the original 1.7.10 HBM project and contributors
credited above. Forge menu paging, digit toggles, persistence and rendering
bindings are part of this port.

The restored Fabulous Hat reuses the legacy `models/armor/hat.obj` geometry
and `textures/armor/hat.png` and `textures/items/hat.png` art. Scrap
Dineutronium armor uses the original `textures/armor/dnt_1.png`,
`dnt_2.png` and four inventory sprites. Limp and Murky Wings reuse
`models/armor/murk.obj` and `textures/armor/wings_murk.png`. The modular
jetpack reuses the legacy `models/armor/jetpack.obj`, the original jetpack
group textures, and the eight original modular part sprites. OBJ group and
material bindings were adapted for Forge; the original authors retain credit
for the meshes and art.

Rad-X and the two RadAway upgrades reuse the original HBM inventory art.
The Iodine and Rad-X effect icons adapt the original item sprites for the
modern effect HUD. The restoration uses fictional HBM status and recovery
mechanics; no interpretation as real medicine is intended.

The Soyuz rail launch pad reuses the upstream HBM launchpad model and texture
from revision `3bb5ab759632c0d60e66102747707b8b06baacf6`. The OBJ has Forge
material bindings. The artwork retains its original authorship and license.

The ITER exterior reuses the original HBM ITER mesh and seven textures from
revision `90e345937ab14e4ab3df4940ac1c70c49fbd33a2`. Forge material bindings
were added to the OBJ. The original geometry, UVs, and textures retain
their original authorship and license.

FAU reuses the original `models/armor/fau.obj` geometry and five
`textures/armor/fau_*.png` textures, including the translucent chest cassette.
The Forge mesh changes only object names and material binding; original
authorship and the asset license below remain applicable.

The Steam Suit reuses the legacy `models/armor/steamsuit.obj` and four
`textures/armor/steamsuit_*.png` textures. The OBJ changes only group names
and material binding for Forge's loader; the original geometry and textures
retain their original authorship.

The Diesel Suit reuses the legacy `models/armor/bnuuy.obj` and four
`textures/armor/bnuuy_*.png` textures. The port maps the legacy geometry and
materials to Forge's wearable and item-rendering groups without repainting
the originals. The original HBM authors retain credit for the assets and
fuel, mobility, optics, exhaust and crafting behavior.

The Lunar set reuses the original `models/armor/BJ.obj` geometry and
the `bj_eyepatch`, `bj_chest`, `bj_arm`, `bj_leg` and `bj_jetpack` armor
textures. Its flight effect reuses `sounds/weapon/immolatorShoot.ogg`; the
Nether ore reuses `textures/blocks/ore_nether_fire.png`. The Forge model
adapts group names and material bindings; the original authors retain credit
for the assets, crafting bills, powers and depletion event.

Chainsteel and DNT plating follow the original Dusted Steel fold sequence
and anvil bills. Fold grades use the existing cold and hot `ingot_steel_dusted`
and `ingot_chainsteel` sprites from the legacy art.

Accelerator core rules, the Xen and capsule feedstock bills, and the
`powder_energy_alt.png` Energy Powder sprite are based on the original HBM
particle-accelerator sources and art. The shared paid casting and capsule
filling machinery is an adaptation for Forge 1.20.1.
The six Albion modules reuse the legacy `models/particleaccelerator`
meshes, matching machine textures, and the four `pa_coil` sprites.
Their original construction and coolant bills were adapted to the current
Assembler, foundry, and fluid capabilities.
The Singularity Spark branch reuses the original `singularity_alt.png`,
`singularity_5.png`, and `singularity_spark_alt.png` artwork and the
1.7.10 crafting and fixed-volume container definitions.
The Mask Man reuses the original `maskman.obj`, `maskman.png`, `iou.png`,
and source attack audio from HBM's `sounds/weapon` directory. The original
authors retain credit for the encounter, boss mesh, art, and key bills.
Balls-O-Tron Prime uses the original `bot_prime_head.obj`, `bot_prime_body.obj`,
`mark_zero_head.png`, `mark_zero_body.png`, and `sounds/weapon/ballsLaser.ogg`.
Its summoner and DNT leggings follow the source recipes; the multipart
entity, motion, and renderer are adapted for Forge 1.20.1.
The DNT Nano Suit's rocket boots reuse `sounds/weapon/immolatorShoot.ogg` and
adapt the original `ArmorDNT` motion and protection rules to Forge 1.20.1.

The NCR Ranger controller follows legacy `ArmorNCRPARanged`,
`XFactoryRocket` and the rocket entries in `AmmoPressRecipes`. It reuses the
original controller and cartridge sprites, the Rocket group of
`models/weapons/panzerschreck.obj` and its texture, and `rpgShoot.ogg` and
`dryFireClick.ogg`. Only the OBJ indices and material binding are adapted for
the Forge model loader. The original HBM authors retain credit.

Bismuth Armor and Cloud in a Bottle follow the original armor,
crafting and stamina rules. The dash bar uses the original sprites from
`textures/misc/overlay_misc.png`; dashing uses `sounds/weapon/rocketFlame.ogg`.
These assets retain their original authorship.

The restored FFI-Brand Cigarette reuses the original `sounds/player/cough1.ogg`
through `cough4.ogg` recordings. The original HBM authors retain credit.

The RBMK active cooler follows the original `TileEntityRBMKCooler` coolant,
cooling-area and default pipe-port behavior. Its existing cooler/column artwork
retains original authorship. Restored ordinary steel grates reuse the original
`textures/blocks/grate_top.png` and `grate_side.png`; the steel-beam sprite was
already present. Construction follows `CraftingManager`'s 3-steel-to-8-beam,
4-beam-to-4-grate and polymer/grate/blank-column cooler recipes. Modern fluid
capability fences, save validation and the read-only cooler screen are new
adaptations. The source license and attribution below remain applicable.

The ICF client slice preserves the original `models/reactors/icf.obj`, its texture,
`gui_icf.png` / `gui_icf_press.png`, laser primitive and connected-proxy textures,
two-layer pellet artwork, `hadron.png`, source soot/fullerene ash sprites and fine-wire
greyscale template. Lead/zirconium wire colours use their exact original Mats palette
endpoints. Rendering follows `RenderICF`, `RenderICFMultiblock`, `RenderICFController`,
`BeamPronter` and `ParticleHadron`: a real408-cell construction guide, static authored
vessel, ten-shell paid laser beam and short-lived hadron flashes, with no invented loop.
The electric Pyro Oven retains the original Oven/Slider/Fan geometry and pivots,
`gui_pyrooven.png`, texture and unchanged `pyroOperate.ogg` (modern resource path
`block/pyro_operate`). The Mixer keeps the pre-existing modernized `gui_mixer.png`
unchanged, with slot/gauge coordinates measured from that retained artwork rather
than copied from the differently positioned legacy PNG. Coal tar uses the original
`oil_tar.coal.png`. Dense neodymium,
dineutronium and magnetized-tungsten wires reuse the original dense-wire template
with exact original Mats111/152/150 two-endpoint palettes.

The Plasma Forge client port reuses the original `models/fusion/plasma_forge.obj`,
`textures/models/fusion/plasma_forge.png`, `gui_fusion_plasmaforge.png`, isotope
powder, heavy-duty-element and upgrade-template sprites, and the source cast-plate greyscale template.
Its articulated ring/striker/jet state machines and plasma effects follow
`RenderFusionPlasmaForge` and `TileEntityFusionPlasmaForge`; the GUI keeps the
original pixels, omitting only six blank inventory-spacing pixels when drawing.
The existing original boltgun sound is reused for source striker impacts; no
continuous loop has been invented. Original HBM authorship and licensing below apply.

HBM Modernized is licensed under the GNU General Public License, version 3. The
complete license text is in [LICENSE](LICENSE).

This modernization is based on the behavior, content, and selected assets of
[HBM's Nuclear Tech Mod](https://github.com/HbmMods/Hbm-s-Nuclear-Tech-GIT),
created by The Bobcat and its contributors. The legacy project states that it is
licensed under the GNU Lesser General Public License, version 3; its repository
contains both `LICENSE` and `LICENSE.LESSER`. The parity ledger was generated
against legacy commit `e4061e25305acc6817e7bcf9d5394cd5e20ee4b4`.

Legacy-derived source or assets retain their original authorship and applicable
LGPL-3.0 notices. New HBM Modernized code and modifications are distributed under
GPL-3.0. Attribution does not imply endorsement by the original authors.

The restored laser/fuel-cycle slice uses the original FEL, SILEX and Air Intake
models, textures and GUI artwork, the FEL/motor loop recordings, and RBMK pellet
sprites with burnup/xenon overlays. Their original authorship is unchanged;
the Forge processing, persistence, automation and rendering adaptations are
part of this modernization.

The restored Storage Drum uses the legacy plain `drum.obj`, grey drum texture
and `gui_drum.png` artwork with unchanged original authorship. Its decay and
construction definitions, and HEP-241 fuel/recovery definitions, follow the
legacy source; deterministic clocks and safe conserved processing are modern
adaptations, not new authorship claims over those assets or content.

Steam-facility restoration reuses the original Industrial Turbine and Powered
Condenser meshes/textures, turbine-loop audio and turbine GUI artwork. Their
authors retain credit. Trait-driven processing, safe buffering, capability
lifetimes, client synchronization and the separate lubricant-finishing stage
are modernization adaptations of the original thermal and construction bills.

Large Turbine body/blades, blade texture, loop sound and GUI artwork, and Solar
Boiler/Mirror meshes and textures, are likewise reused from the original source.
The aimed-reflector heat/range rules and solar/tool crafting bills follow it;
the conservative scaffold substitution and explicitly modern Large Turbine
upgrade, conserved storage, safe targeting and bounded networking are porting
adaptations. Their original authors retain credit.

WATZ restoration reuses the original reactor/pump meshes and textures, physical
component textures, GUI artwork, untouched greyscale pellet/bolt sprites, mud
sprites with their original animation metadata, and `block/rbmk_explosion.ogg`.
Runtime fuel and durasteel colors follow the original two-endpoint component
remap and depleted-pellet desaturation algorithms; source images are not
repainted. The original authors retain credit for these assets, palettes and
behavior. Stack simulation, authenticated controls, lossless telemetry and safe
capability/recovery contracts are modernization adaptations.

The Rotary Furnace uses the original `rotary_furnace.obj` Furnace/Piston mesh,
its original machine and GUI textures, and the original vertical piston motion
from RenderRotaryFurnace. Source fuel, steam, molten-metal and basin-casting
behavior is attributed to the original HBM authors. Modern client telemetry,
safe fluid recovery and truthful molten-material JEI indexing are adaptations.

The Ore Slopper retains the original seven-group `ore_slopper.obj`, machine and
GUI textures, carriage/bucket/hydraulics/cutter/fan motion and inert dumping dust.
Bedrock fragments retain the original `bedrock_ore_fragment.png` template,
authored Bismuth override and `ItemAutogen` two-endpoint palette algorithm.
The original `ingot_raw.png` and `powder_iron.png` shapes are reused unchanged;
runtime palettes supply the recovered borax/redstone ingots and modern bauxite
dust form. Exact ninth-mB accounting, authenticated recovery controls and the
live density-example/exact-batch JEI presentations are modernization adaptations.

The standard Compressor retains the original Compressor/Pump/Fan mesh, machine
texture, unchanged `gui_compressor.png`, piston/fan motion and `tool/boltgun.ogg`
stroke recording. Pressure-aware contents, original compression/cooling rows and
upgrade behavior derive from the legacy authors. Lossless telemetry, safe
recovery, capability lifetimes and pressure-distinct JEI indexing are modern
adaptations; no new fusion-reactor geometry is claimed by this foundation slice.

The Fusion Torus, Klystron, Collector, Coupler and Fusion Boiler reuse the
original HBM meshes, machine textures and unchanged GUI source images. Animated
magnet/rotor/plasma/connection groups, the925-cell layout, fusion phases,
cryogenic/ignition/plasma contracts, coil welding and source assembly costs
derive from the original authors. The original fusion spin recording and three
boiler groans are reused. Fraction-exact metallurgy, mass-normalized modern
forms, no-replay world-tick coordination, strict saved-state validation,
capability lifetimes, minimum-viewport GUI adaptation, telemetry, recovery and
truthful JEI/ProjectE integration are modernization adaptations.

The restored Fusion MHD Turbine and Fusion Breeder retain the original
`mhdt.obj` Turbine/Coils and fusion `breeder.obj` Breeder geometry, machine
textures, unchanged breeder GUI, source coil rotation and reused large-turbine
loop. The unrelated conventional breeder mesh/texture is preserved separately;
the unused BreederAlt source group is not presented as the working machine.
Dense Schrabidate wire reuses the unchanged original dense-wire template and
its distinct Schrabidate endpoint palette. Neutron conversion definitions,
strict work threshold and low-plasma efficiency rule derive from the original
authors; conserved power storage, epoch guards, authenticated recovery and
lossless modern menus/JEI are modernization adaptations.

The Solidifier reuses its unchanged original Main/Fluid/Glass OBJ groups, skin
and176×204GUI. Fluid height pivot, cyan translucent glass, five machine slots
and bound static fluid-solid conversions derive from the original authors.
Lossless menus, authenticated recovery, backpressure and conserved saved work
are modern adaptations. The completed source catalog preserves the original
trait-derived fuel targets, penalty and rounding; bounded validation and semantic
paid-work snapshots are modern safety adaptations. Distinct CRUDE/CRACK/WOOD/
PARAFFIN tar sprites and the falling oil-sand alternate texture reuse unchanged
original assets. Mercury full/tiny packing, ANY_TAR membership, oil-sand chemistry
and the finite normal/Balefire fuel contracts derive from the original authors.

The industrial chimney and ashpit reuse the original chimney mesh, heating-oven
mesh with its authored ashpit skin, original ashpit GUI, fly-ash/pneumatic-piston
sprites, and unchanged ParticleCoolingTower sprite. Their source geometry,
sliding drawer, five take-only slots, vent motion and paired ash/soot thresholds
derive from the original authors. Modern finite paid-work smoke accounting,
atomic coproduct backpressure, bounded cosmetic particles, lossless menus and
JEI displays are adaptations; legacy global pollution and unported ash sources
are not enabled by this asset reuse. The dedicated ashpit OBJ/MTL alias changes
only the material-library filename and texture binding; all geometry, UVs and
faces remain unchanged and the ordinary heating-oven assets stay independent.
No chimney or ashpit sound loop is invented.

The restored Catalytic Cracker reuses the original `catalytic_cracker.obj` and
authored skin, rather than the unrelated older cracking-tower artwork. Only
the OBJ material-library binding is adapted; original vertices, UVs and normals
are unchanged and runtime hashes verify provenance. Its368-cell compound body,
eight fluid proxies, five tank sizes, twelve cracking rows, steam density and
five-tick/two-batch rule derive from the original authors. Actual outward port
faces correct two legacy connection-direction signs. The five-gauge inventory
screen and authenticated selector/recovery are modern usability adaptations:
the source had a look-overlay, not an inventory GUI or machine audio. Saved
epoch guards, bounded topology caching and capability lifetime checks are
modern safety adaptations. Restored wood-oil pyrolysis, Balefire chemistry,
canonical scaffolds and source-mass construction bills retain source material
quantities; explicit one-to-one decorative scaffold conversion preserves the
two previously published modern block identities.

The Catalytic Reformer restores the original authors' unchanged176×238GUI,
`catalytic_reformer.obj` geometry and authored skin, with only modern material
bindings. Original85-cell body, six fluid/power proxies,11slot positions,
1MHE/four tank quantities, nine three-output reactions, reusable converter and
construction material mass derive from the original source. Silhouette slots
and52px energy-frame bounds follow the actual artwork. Guarded capabilities,
epoch persistence, safe recovery/selection, core-underside automation and the
optional look-HUD are modern adaptations. No ordinary animation/audio loop is
invented; the legacy polaroid11 joke overlay is not included by this slice.

The Coker reuses the original authors' `coker.obj`, authored skin, unchanged
176×204GUI and Petroleum Coke sprite. Its307-cell compound, four dual-face
inventory/fluid proxies, two slot positions, heat/diffusion/work/overshoot rules,
33fixed/trait-valued recipes and source material mass derive from the original.
The original active tower-smoke sprite and200–249tick lifetime are reused with
bounded modern particle budgets. Global pollution and audio not present in the
normal source machine are not invented. Safe selection/recovery, cached topology,
transactional heat extraction, guarded capabilities, exclusive portable state,
epoch/fingerprint journals and a screen-isolated HUD are modern adaptations.
Restored egg/radiosolvent, four raw-fish variants and sunflower Mixer recipes
follow the original counted solids/fluid quantities rather than new shortcuts.

Vacuum Distillation and the Hydrotreater reuse the original authors' static
OBJ geometry, authored skins and unchanged176×238GUI images. Only modern
material-library bindings are adapted. Their81/63-cell bodies, four dual-face
power/fluid proxies,48/47-slot layouts, deprecated pressure-canister slots,
P2oil/P1hydrogen requirements, exact eight source reactions, reusable converter
and material-normalized construction derive from the original source. The
Vacuum boiler OGG is reused unchanged with its original volume/range/grace;
no Hydrotreater loop is invented. Guarded capabilities, versioned epoch/cadence
state, exclusive portable inventories, recovery/selection and the optional
screen-isolated HUD are modern adaptations. Restored diesel blends, wood-ash
lye, Refinery tar coproducts and typed roasting vitriol invoices also derive
from the original source, not new source-free progression substitutes.

Coal and Lignite Coke reuse the original authors' unchanged16px
`coke.coal.png` and `coke.lignite.png` sprites and EN/RU names. Their distinct
identities,3200tick fuel values, four coal/lignite gem/dust pyrolysis invoices,
creosote coproducts, ANY_COKE steel/graphite use and ordinary lignite1200tick
fuel behavior derive from the original source. Persisted process epochs,
quarantine guards, capability safety, coupled EMC accounting and modern
recipe-tag interchangeability are port adaptations, not legacy guarantees.
The Combination Oven now derives its eighteen-cell body, facade offset,
four-slot container layout, thirty-three lateral/top provision faces,
below-core heat transfer, twenty-tick export cadence and fifty-three default
processing definitions from the original furnace and CombinationRecipes.
Coal, lignite and sawdust briquettes reuse the original unchanged sprites,
names and fuel values; their flat-stamp press recipes and log/plank sawdust
routes likewise derive from the original source. The unchanged short furnace
audio and RBMK fire atlas are reused for its active effects. Explicit thermal
recipe modes, optional outputs, safe compact-save recovery, guarded proxy
capabilities, portable inventory ownership and bounded client effects are
modern adaptations. Source-authentic quantities are not a guarantee that
every original conversion conserves third-party fixed EMC prices.

The Electric Heater reuses the original authors' `electric_heater.obj` Plane
geometry, UVs and normals, unchanged authored skin and byte-identical
`electricHum.ogg` recording. The modern OBJ adds only material-library/binding
directives; audio uses the valid lowercase resource path `block/electric_hum`.
Its twelve-cell body, facade offset, screwdriver settings, electrical/thermal
curves, thermal loss, below-core transfer, HUD and tier-three Anvil construction
bill derive from `HeaterElectric`, `TileEntityHeaterElectric`,
`RenderElectricHeater` and `AnvilRecipes`. Source authorship is unchanged.
Counted recipe-tag substitution, long-safe transactional heat, retained paid
electrical storage, epoch fences, guarded capabilities, exclusive portable state,
safe explicit legacy rebuilding and the compact recovery warning preview are
modern adaptations. This attribution is not a runtime or release acceptance
claim.

The solid-fuel Firebox and Heating Oven retain the original HBM authors'
`firebox.obj` and `heating_oven.obj` geometry, authored skins and unchanged
`gui_firebox.png` / `gui_heating_oven.png` artwork. Their Main, Door and mutually
exclusive empty/burning-inner groups, Firebox hinge, Oven slide, source fuel
families, two-stage duration rounding, ignition epoch, full-cap hold, idle loss,
half-efficiency Oven donor transfer and tier-two Anvil material bills derive
from the legacy heater classes, `TileEntityFireboxBase`, `ModuleBurnTime`,
`FuelHandler`, renderers and `AnvilRecipes`. The Coal/Mixed ash sprites restore
the actual `EnumAshType.COAL` and `MISC` metadata identities; they are not
charcoal or newly authored material substitutes. Source vanilla fire ambience
uses Minecraft's sound event rather than a newly attributed HBM recording.
Conserved fuel/TU/clipping/ash/smoke journals, transactional containers and heat,
safe legacy rebuilding, capability lifetimes, short-safe menu telemetry,
shared JEI ash-remainder quotes and compact recovery previews are modernization
adaptations. Legacy global pollution and coal-disease behavior are not enabled.
These credits do not claim final runtime acceptance or all legacy ash chemistry.

The native Firebox/Heating Oven profile settings and accepted source-shaped
JSON aliases derive from `TileEntityHeaterFirebox`, `TileEntityHeaterOven`,
`ModuleBurnTime` and their `IConfigurableMachine` configuration contracts.
One native server-config authority, immutable ignition/display snapshots,
live synchronized JEI refresh and over-cap retained-heat accounting are modern
adaptations; the original machine defaults and authorship are unchanged.

Forge, Minecraft, Mojang, Architectury, ProjectE, Mekanism, and other referenced
projects and trademarks belong to their respective owners. Optional compatibility
test dependencies are not relicensed as part of HBM Modernized.
