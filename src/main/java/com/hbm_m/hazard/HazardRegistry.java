package com.hbm_m.hazard;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.hazard.type.HazardTypeBase;
import com.hbm_m.hazard.type.HazardTypeBlinding;
import com.hbm_m.hazard.type.HazardTypeDigamma;
import com.hbm_m.hazard.type.HazardTypeExplosive;
import com.hbm_m.hazard.type.HazardTypeHot;
import com.hbm_m.hazard.type.HazardTypeHydroactive;
import com.hbm_m.hazard.type.HazardTypeRadiation;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;

/**
 * Регистрация опасностей предметов и блоков. Порт {@link com.hbm.hazard.HazardRegistry} (1.7.10).
 */
public class HazardRegistry {

    /** GIT {@link com.hbm.inventory.OreDictManager} blinding(50F) для шрабидиевых материалов. */
    private static final float BLINDING_SCHRAB = 50.0F;

    public static final HazardTypeBase RADIATION = new HazardTypeRadiation();
    public static final HazardTypeBase HOT = new HazardTypeHot();
    public static final HazardTypeBase DIGAMMA = new HazardTypeDigamma();
    public static final HazardTypeBase BLINDING = new HazardTypeBlinding();
    public static final HazardTypeBase HYDROACTIVE = new HazardTypeHydroactive();
    public static final HazardTypeBase EXPLOSIVE = new HazardTypeExplosive();

    public static void registerItems() {
        HazardSystem.register(com.hbm_m.block.ModBlocks.ANCIENT_SCRAP.get().asItem(),
                new HazardData(new HazardEntry(RADIATION, 150F)));
        HazardSystem.register(ModItems.DEMON_CORE_OPEN.get(), new HazardData(new HazardEntry(RADIATION, 5F)));
        // An explicitly hot HBM component, not the legacy near-instant dose. It remains usable with existing shielding.
        HazardSystem.register(ModItems.DEMON_CORE_CLOSED.get(), new HazardData(new HazardEntry(RADIATION, 750F)));
        // Original HazardRegistry assigns this concentrated, exotic fuel1000rad.
        // This is an explicit owned item, never a compatibility fuel/material tag.
        HazardSystem.register(ModItems.SOLID_FUEL_BF.get(), new HazardData(
                new HazardEntry(RADIATION, 1000F)));
        HazardSystem.register(ModItems.DEBRIS_FUEL.get(), new HazardData(
                new HazardEntry(RADIATION, 500F), new HazardEntry(HOT, 5F)));
        HazardSystem.register(ModItems.NUGGET_AU198.get(), new HazardData(
                new HazardEntry(RADIATION, 500F / 9F), new HazardEntry(HOT, 3F / 9F)));
        HazardSystem.register(ModItems.BILLET_AU198.get(), new HazardData(
                new HazardEntry(RADIATION, 500F * 4F / 9F), new HazardEntry(HOT, 3F * 4F / 9F)));
        for (ModIngots ingot : ModIngots.values()) {
            switch (ingot) {
                case PU_MIX -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 6.25f)));
                case AM_MIX -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 9f)));
                case MUD -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1f)));
                case AMERICIUM_FUEL -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 4.75f)));
                case NEPTUNIUM_FUEL -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.5f)));
                case PLUTONIUM_FUEL -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 4.25f)));
                case THORIUM_FUEL -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.75f)));
                case URANIUM_FUEL -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 0.5f)));
                case SCHRABIDIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 15.0f),
                        new HazardEntry(BLINDING, BLINDING_SCHRAB)));
                case SCHRABIDIUM_FUEL -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 5.85f),
                        new HazardEntry(BLINDING, 5.0f)));
                case MOX_FUEL -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 2.5f)));
                case SR90 -> HazardSystem.register(ModItems.getIngot(ingot).get(), sr90Hazards());
                case CO60 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 30f),
                        new HazardEntry(HOT, 2.0f)));
                case RA226 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 7.5f)));
                case PB209 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 10000f),
                        new HazardEntry(HOT, 5.0f)));
                case AU198 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 500f),
                        new HazardEntry(HOT, 3.0f)));
                case SCHRARANIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 15f),
                        new HazardEntry(BLINDING, BLINDING_SCHRAB)));
                case SCHRABIDATE -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.5f),
                        new HazardEntry(BLINDING, BLINDING_SCHRAB)));
                case TECHNETIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 2.75f)));
                case POLONIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 75f),
                        new HazardEntry(HOT, 3.0f)));
                case NEPTUNIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 2.5f)));
                case AM242 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 9.5f)));
                case AM241 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 8.5f)));
                case LITHIUM_INGOT -> HazardSystem.register(ModItems.getIngot(ingot).get(), hydroactive(1.0f));
                case CAESIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), caesiumHazards());
                case STRONTIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), strontiumHazards());
                case CERIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(HOT, 3.0f)));
                case SOLINIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 17.5f),
                        new HazardEntry(BLINDING, BLINDING_SCHRAB)));
                case PHOSPHORUS -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(HOT, 1.0f)));
                case DIGAMMA -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(DIGAMMA, 1.0f)));
                case URANIUM233 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 5.0f)));
                case URANIUM235 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.0f)));
                case URANIUM238 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 0.25f)));
                case THORIUM232 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.0f)));
                case PLUTONIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 7.5f)));
                case PLUTONIUM238 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 10.0f),
                        new HazardEntry(HOT, 2.0f)));
                case PLUTONIUM239 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 5.0f)));
                case PLUTONIUM240 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 7.5f)));
                case PLUTONIUM241 -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 25.0f)));
                case ACTINIUM -> HazardSystem.register(ModItems.getIngot(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 30.0f)));
                default -> {
                }
            }
        }

        registerIngotStorageBlocks();

        // Explicit HBM fragments are one ninth of a full material unit. Never
        // infer hazards from interchangeable Forge material/recipe tags.
        for (var kind : com.hbm_m.item.industrial.BedrockOreFragments.Kind.values()) {
            float radiation = switch (kind) {
                case RADIUM -> 7.5F / 9F;
                case POLONIUM -> 75F / 9F;
                case TECHNETIUM -> 2.75F / 9F;
                default -> 0F; // Small natural uranium/thorium portions stay safe.
            };
            if (radiation > 0F) HazardSystem.register(
                    com.hbm_m.item.industrial.BedrockOreFragments.stack(kind, 1).getItem(),
                    new HazardData(new HazardEntry(RADIATION, radiation)));
        }

        // Explicit owned concentrated assemblies only; installed fuel is controller state.
        for (var definition : com.hbm_m.item.industrial.PWRFuelDefinition.values()) {
            float fresh = switch (definition) {
                case MEU, HEU235 -> 1F; case HEU233, HEP239 -> 5F;
                case MEN -> 1.5F; case HEN237, MOX -> 2.5F; case MEP -> 6.25F;
                case HEP241 -> 25F; case MEA -> 9F; case HEA242 -> 9.5F;
                case HES326 -> 15F; case HES327 -> 17.5F; case BFB_AM_MIX -> 4.5F; case BFB_PU241 -> 12.5F;
            };
            for (var state : com.hbm_m.item.industrial.PWRFuelItem.State.values()) {
                var item = com.hbm_m.item.industrial.PWRFuels.stack(definition, state, 1).getItem();
                float emission = state == com.hbm_m.item.industrial.PWRFuelItem.State.FRESH ? fresh : fresh * 10;
                HazardSystem.register(item, state == com.hbm_m.item.industrial.PWRFuelItem.State.HOT
                        ? new HazardData(new HazardEntry(RADIATION, emission), new HazardEntry(HOT, 5F))
                        : new HazardData(new HazardEntry(RADIATION, emission)));
            }
        }
        HazardSystem.register(ModBlocks.CORIUM_BLOCK.get(), new HazardData(new HazardEntry(RADIATION, 50F), new HazardEntry(HOT, 5F)));

        HazardSystem.register(ModBlocks.NUCLEAR_FALLOUT.get(), new HazardData(
                new HazardEntry(RADIATION, 60f)));
        HazardSystem.register(ModBlocks.BLOCK_FALLOUT.get(), new HazardData(
                new HazardEntry(RADIATION, 10.5f)));
        HazardSystem.register(ModItems.FALLOUT.get(), new HazardData(
                new HazardEntry(RADIATION, 30f)));
        HazardSystem.register(ModBlocks.POLONIUM210_BLOCK.get(), new HazardData(
                new HazardEntry(RADIATION, 750f),
                new HazardEntry(HOT, 3f)));

        HazardSystem.register(ModBlocks.ORE_SELLAFIELD_RADGEM.get(), new HazardData(
                new HazardEntry(RADIATION, 25f)));
        HazardSystem.register(ModBlocks.WASTE_TRINITITE.get(), new HazardData(
                new HazardEntry(RADIATION, 0.5f)));
        HazardSystem.register(ModBlocks.WASTE_TRINITITE_RED.get(), new HazardData(
                new HazardEntry(RADIATION, 0.5f)));
        HazardSystem.register(ModBlocks.WASTE_MYCELIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 0.25f)));

        HazardSystem.register(ModBlocks.BARREL_YELLOW.get(), new HazardData(
                new HazardEntry(RADIATION, 150f)));
        HazardSystem.register(ModBlocks.BARREL_VITRIFIED.get(), new HazardData(
                new HazardEntry(RADIATION, 15f)));
        HazardSystem.register(ModBlocks.BARREL_TAINT.get(), new HazardData(
                new HazardEntry(RADIATION, 67f)));

        HazardSystem.register(ModBlocks.SCHRABIDIUM_ORE.get(), new HazardData(
                new HazardEntry(RADIATION, 0.5f)));
        HazardSystem.register(ModBlocks.SCHRABIDIUM_ORE_NETHER.get(), new HazardData(
                new HazardEntry(RADIATION, 0.5f)));
        HazardSystem.register(ModBlocks.SCHRABIDIUM_ORE_GNEISS.get(), new HazardData(
                new HazardEntry(RADIATION, 0.5f)));
        HazardSystem.register(ModBlocks.BLOCK_SCHRABIDIUM_CLUSTER.get(), new HazardData(
                new HazardEntry(RADIATION, 15.0f * 10.0f),
                new HazardEntry(BLINDING, BLINDING_SCHRAB)));

        HazardSystem.register(ModItems.WIRE_SCHRABIDIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 0.5f)));
        // Original SBD material carries radiation/blinding; dense wire is one
        // ingot of that material. Assign only the explicit HBM-owned item,
        // never the interoperability wire tag or another mod's equivalent.
        HazardSystem.register(ModItems.WIRE_DENSE_SCHRABIDATE.get(), new HazardData(
                new HazardEntry(RADIATION, 1.5f),
                new HazardEntry(BLINDING, BLINDING_SCHRAB)));
        HazardSystem.register(ModItems.FAT_MAN_CORE.get(), new HazardData(
                new HazardEntry(RADIATION, 5f)));
        HazardSystem.register(ModItems.BILLET_PLUTONIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 3.75f)));

        // Explicit typed waste retains original short/long and full/tiny tiers.
        for (var supplier : ModItems.TYPED_NUCLEAR_WASTE.values()) {
            var waste = (com.hbm_m.item.industrial.TypedNuclearWaste.WasteItem) supplier.get();
            boolean shortLived = waste.definition.family() == com.hbm_m.item.industrial.TypedNuclearWaste.Family.SHORT;
            float radiation = (shortLived ? 30F : 5F) * (waste.definition.depleted() ? .1F : 1F) * (waste.definition.tiny() ? .1F : 1F);
            HazardSystem.register(waste, shortLived && !waste.definition.depleted()
                    ? new HazardData(new HazardEntry(RADIATION, radiation), new HazardEntry(HOT, 5F))
                    : new HazardData(new HazardEntry(RADIATION, radiation)));
        }
        for (var supplier : ModItems.SPENT_RBMK_PELLETS.values()) {
            var pellet = (com.hbm_m.item.rbmk.RBMKFuelCycle.SpentPellet) supplier.get();
            if (pellet.kind == com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.DRX
                    || pellet.kind == com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.BALEFIRE) {
                var rad = new HazardEntry(RADIATION, 150_000F + (15_000_000F - 150_000F) * (pellet.stage / 4F));
                HazardSystem.register(pellet, pellet.kind == com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.DRX
                        ? new HazardData(rad, new HazardEntry(DIGAMMA, 1F / 24F)) : new HazardData(rad));
                continue;
            }
            float base = switch (pellet.kind) { case MEU -> .25F; case HEU235 -> .5F; case LEP -> 2.125F; case HEP239 -> 2.5F; case MOX -> 1.25F; case HEP241 -> 12.5F; case MEP -> 3.125F; default -> throw new IllegalStateException(); };
            float target = 7.5F * switch (pellet.kind) { case MEU -> 21.5F; case HEU235, MEP -> 30F; case LEP -> 25F; case HEP239 -> 32.5F; case MOX -> 25.5F; case HEP241 -> 35F; default -> throw new IllegalStateException(); };
            float radiation = base + (target - base) * (pellet.stage / 4F) + (pellet.xenon ? 125F : 0F);
            HazardSystem.register(pellet, new HazardData(new HazardEntry(RADIATION, radiation)));
        }
        // Published generic portions remain generic; no isotope is inferred.
        HazardSystem.register(ModItems.NUCLEAR_WASTE_LONG_TINY.get(), new HazardData(
                new HazardEntry(RADIATION, 0.5f)));
        HazardSystem.register(ModItems.NUCLEAR_WASTE_SHORT_TINY.get(), new HazardData(
                new HazardEntry(RADIATION, 3f),
                new HazardEntry(HOT, 5f)));
        HazardSystem.register(ModItems.NUCLEAR_WASTE_LONG_DEPLETED_TINY.get(), new HazardData(
                new HazardEntry(RADIATION, 0.05f)));
        HazardSystem.register(ModItems.NUCLEAR_WASTE_SHORT_DEPLETED_TINY.get(), new HazardData(
                new HazardEntry(RADIATION, 0.3f)));
        HazardSystem.register(ModItems.NUCLEAR_WASTE_VITRIFIED_TINY.get(), new HazardData(
                new HazardEntry(RADIATION, 0.75f)));
        HazardSystem.register(ModItems.NUCLEAR_WASTE_TINY.get(), new HazardData(
                new HazardEntry(RADIATION, 1.5f)));

        // plate fuel — base radiation only (GIT registerOtherFuel, no FuelRadiation modifier yet)
        HazardSystem.register(ModItems.PLATE_FUEL_U233.get(), new HazardData(
                new HazardEntry(RADIATION, 5f)));
        for (var wastePlate : java.util.List.of(ModItems.WASTE_PLATE_U233, ModItems.WASTE_PLATE_U235, ModItems.WASTE_PLATE_PU239,
                ModItems.WASTE_PLATE_MOX, ModItems.WASTE_PLATE_PU238BE,
                ModItems.WASTE_PLATE_RA226BE, ModItems.WASTE_PLATE_SA326))
            HazardSystem.register(wastePlate.get(), new HazardData(new HazardEntry(RADIATION, 5f)));
        for (var hotPlate : ModItems.HOT_RESEARCH_PLATES.values())
            HazardSystem.register(hotPlate.get(), new HazardData(new HazardEntry(RADIATION, 5f), new HazardEntry(HOT, 2f)));
        HazardSystem.register(ModItems.PLATE_FUEL_U235.get(), new HazardData(
                new HazardEntry(RADIATION, 1f)));
        HazardSystem.register(ModItems.PLATE_FUEL_MOX.get(), new HazardData(
                new HazardEntry(RADIATION, 2.5f)));
        HazardSystem.register(ModItems.PLATE_FUEL_PU239.get(), new HazardData(
                new HazardEntry(RADIATION, 5f)));
        HazardSystem.register(ModItems.PLATE_FUEL_SA326.get(), new HazardData(
                new HazardEntry(RADIATION, 15f)));
        HazardSystem.register(ModItems.PLATE_FUEL_RA226BE.get(), new HazardData(
                new HazardEntry(RADIATION, 11.25f)));
        HazardSystem.register(ModItems.PLATE_FUEL_PU238BE.get(), new HazardData(
                new HazardEntry(RADIATION, 15f)));

        // crystals (GIT HazardRegistry)
        HazardSystem.register(ModItems.CRYSTAL_URANIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 15f))); // two concentrated radium ingots
        HazardSystem.register(ModItems.CRYSTAL_THORIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 7.5f))); // one radium ingot
        HazardSystem.register(ModItems.CRYSTAL_PLUTONIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 30f))); // four plutonium powders
        HazardSystem.register(ModItems.CRYSTAL_SCHRARANIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 15f),
                new HazardEntry(BLINDING, BLINDING_SCHRAB)));
        HazardSystem.register(ModItems.CRYSTAL_SCHRABIDIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 67.5f), // four schrabidium powders plus plutonium
                new HazardEntry(BLINDING, BLINDING_SCHRAB)));
        HazardSystem.register(ModItems.CRYSTAL_TRIXITE.get(), new HazardData(
                new HazardEntry(RADIATION, 250f)));
        HazardSystem.register(ModItems.PLATE_SCHRABIDIUM.get(), new HazardData(
                new HazardEntry(RADIATION, 15.0f),
                new HazardEntry(BLINDING, BLINDING_SCHRAB)));

        HazardSystem.register(ModItems.RBMK_FUEL_DRX.get(), new HazardData(
                new HazardEntry(RADIATION, 1_200_000F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKRadiation(120_000_000F, true)),
                new HazardEntry(HOT, 1F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKHot()),
                new HazardEntry(DIGAMMA, 1F / 3F)));
        HazardSystem.register(ModItems.RBMK_FUEL_BALEFIRE.get(), new HazardData(
                new HazardEntry(RADIATION, 1_200_000F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKRadiation(120_000_000F, true)),
                new HazardEntry(HOT, 1F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKHot())));

        // Original Pu241 owned source amounts, using the port's shared rod
        // depletion/heat modifiers. Installed rods remain shielded machine state.
        HazardSystem.register(ModItems.RBMK_FUEL_HEP241.get(), new HazardData(
                new HazardEntry(RADIATION, 100F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKRadiation(2100F, false)),
                new HazardEntry(HOT, 1F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKHot())));
        HazardSystem.register(ModItems.RBMK_FUEL_MEP.get(), new HazardData(
                new HazardEntry(RADIATION, 25F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKRadiation(1800F, false)),
                new HazardEntry(HOT, 1F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKHot())));

        for (var item : java.util.List.of(ModItems.RBMK_FUEL_LEU235, ModItems.RBMK_FUEL_HEU235,
                ModItems.RBMK_FUEL_LEP, ModItems.RBMK_FUEL_HEP, ModItems.RBMK_FUEL_MOX)) {
            HazardSystem.register(item.get(), new HazardData(
                    new HazardEntry(RADIATION, 5F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKRadiation(100F, false)),
                    new HazardEntry(HOT, 1F).addMod(new com.hbm_m.hazard.modifier.HazardModifierRBMKHot())));
        }
        for (var item : java.util.List.of(ModItems.RBMK_PELLET_LEU235, ModItems.RBMK_PELLET_HEU235,
                ModItems.RBMK_PELLET_LEP, ModItems.RBMK_PELLET_HEP, ModItems.RBMK_PELLET_MOX))
            HazardSystem.register(item.get(), new HazardData(new HazardEntry(RADIATION, 5F)));

        registerExplicitAlkaliForms();
        registerMaterialRadiationForms();
        registerExplicitIcfDenseWires();
    }

    /** One-ingot owned forms inherit only an actually assigned owned ingot rule, never a Forge tag. */
    private static void registerExplicitIcfDenseWires(){
        var sources=java.util.Map.of(ModItems.WIRE_DENSE_NEODYMIUM.get(),ModIngots.NEODYMIUM,
                ModItems.WIRE_DENSE_DINEUTRONIUM.get(),ModIngots.DINEUTRONIUM,
                ModItems.WIRE_DENSE_MAGNETIZED_TUNGSTEN.get(),ModIngots.MAGNETIZED_TUNGSTEN);
        sources.forEach((wire,material)->{
            var actual=HazardSystem.getHazardsFromStack(new net.minecraft.world.item.ItemStack(ModItems.getIngot(material).get()));
            if(actual.isEmpty())return; // Original Nd/MAGTUNG/DNT have no assigned hazard; do not invent one.
            var copies=new java.util.ArrayList<HazardEntry>();
            for(var entry:actual){var copy=new HazardEntry(entry.type,entry.baseLevel);copy.mods.addAll(entry.mods);copies.add(copy);}
            HazardSystem.register(wire,new HazardData(copies.toArray(HazardEntry[]::new)));
        });
    }

    /** Preserve radiation through lossless processing of explicit HBM materials. */
    private static void registerMaterialRadiationForms() {
        for (ModIngots material : ModIngots.values()) {
            float radiation = HazardSystem.getHazardLevelFromStack(
                    new net.minecraft.world.item.ItemStack(ModItems.getIngot(material).get()), RADIATION);
            if (radiation <= 0) continue; // natural uranium/thorium remain safe in small forms
            var powder = ModItems.getPowder(material);
            if (powder != null) setRadiation(powder.get(), radiation);
            ModItems.getTinyPowder(material).ifPresent(item -> setRadiation(item.get(), radiation / 9f));
            setRegisteredFormRadiation("nugget_" + material.getName(), radiation / 9f);
            setRegisteredFormRadiation("billet_" + material.getName(), radiation * 6f / 9f);
            if (ModBlocks.hasIngotBlock(material)) {
                setRadiation(ModBlocks.getIngotBlock(material).get().asItem(), radiation * 9f);
            }
        }
    }

    private static void setRegisteredFormRadiation(String path, float radiation) {
        var registry = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("hbm_m", path);
        if (registry.containsKey(id)) setRadiation(registry.get(id), radiation);
    }

    private static void setRadiation(net.minecraft.world.item.Item item, float radiation) {
        var entries = new java.util.ArrayList<>(HazardSystem.getHazardsFromStack(
                new net.minecraft.world.item.ItemStack(item)));
        entries.removeIf(entry -> entry.type == RADIATION);
        entries.add(new HazardEntry(RADIATION, radiation));
        HazardSystem.register(item, new HazardData(entries.toArray(HazardEntry[]::new)));
    }

    /** GIT {@link com.hbm.hazard.HazardRegistry#block} (=10) × базовая rad слитка ({@link com.hbm.inventory.OreDictManager} DictFrame). */
    private static void registerIngotStorageBlocks() {
        final float block = 10.0f;

        for (ModIngots ingot : ModIngots.values()) {
            if (!ModBlocks.hasIngotBlock(ingot)) {
                continue;
            }

            switch (ingot) {
                case URANIUM -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 0.35f * block)));
                case URANIUM233 -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 5.0f * block)));
                case URANIUM235 -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.0f * block)));
                case URANIUM238 -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 0.25f * block)));
                case THORIUM -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 0.1f * block)));
                case PLUTONIUM -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 7.5f * block)));
                case PLUTONIUM238 -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 10.0f * block),
                        new HazardEntry(HOT, 3.0f)));
                case PLUTONIUM239 -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 5.0f * block)));
                case PLUTONIUM240 -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 7.5f * block)));
                case PLUTONIUM241 -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 25.0f * block)));
                case NEPTUNIUM -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 2.5f * block)));
                case RA226 -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 7.5f * block)));
                case ACTINIUM -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 30.0f * block)));
                case MOX_FUEL -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 2.5f * block)));
                case URANIUM_FUEL -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 0.5f * block)));
                case THORIUM_FUEL -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.75f * block)));
                case PLUTONIUM_FUEL -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 4.25f * block)));
                case SCHRABIDIUM -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 15.0f * block),
                        new HazardEntry(BLINDING, BLINDING_SCHRAB)));
                case SCHRARANIUM -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.5f * block),
                        new HazardEntry(BLINDING, BLINDING_SCHRAB)));
                case SCHRABIDATE -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 1.5f * block),
                        new HazardEntry(BLINDING, BLINDING_SCHRAB)));
                case SOLINIUM -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 17.5f * block),
                        new HazardEntry(BLINDING, BLINDING_SCHRAB)));
                case SCHRABIDIUM_FUEL -> HazardSystem.register(ModBlocks.getIngotBlock(ingot).get(), new HazardData(
                        new HazardEntry(RADIATION, 5.85f * block),
                        new HazardEntry(BLINDING, 5.0f * block)));
                default -> {
                }
            }
        }
    }

    private static void registerExplicitAlkaliForms() {
        HazardSystem.register(ModItems.POWDER_SODIUM.get(), hydroactive(1.0f));
        HazardSystem.register(ModItems.LITHIUM_POWDER.get(), hydroactive(1.0f));
        HazardSystem.register(ModItems.LITHIUM_POWDER_TINY.get(), hydroactive(1.0f));
        HazardSystem.register(ModItems.CRYSTAL_LITHIUM.get(), hydroactive(1.0f));

        HazardSystem.register(ModItems.getPowder(ModIngots.CAESIUM).get(), caesiumHazards());
        HazardSystem.register(ModItems.getPowder(ModIngots.STRONTIUM).get(), strontiumHazards());
        HazardSystem.register(ModItems.getPowder(ModIngots.SR90).get(), sr90Hazards());
        ModItems.getTinyPowder(ModIngots.SR90)
                .ifPresent(item -> HazardSystem.register(item.get(), sr90Hazards()));
        HazardSystem.register(ModItems.BILLET_SR90.get(), sr90Hazards());
        HazardSystem.register(ModItems.NUGGET_SR90.get(), sr90Hazards());

        // Caesium-137 is deliberately hot, radioactive, and violently hydroactive.
        HazardSystem.register(ModItems.CS137_POWDER_TINY.get(), new HazardData(
                new HazardEntry(RADIATION, 20.0f),
                new HazardEntry(HOT, 3.0f),
                new HazardEntry(HYDROACTIVE, 3.0f)));
        // Source isotope identities only. Full forms contain9tiny units; packing must not
        // reduce dose. Preserve the published tiny-Cs137 balance rather than rebalance it.
        HazardSystem.register(ModItems.CS137_POWDER.get(),new HazardData(
                new HazardEntry(RADIATION,180f),new HazardEntry(HOT,3f),new HazardEntry(HYDROACTIVE,3f)));
        HazardSystem.register(ModItems.I131_POWDER.get(),new HazardData(
                new HazardEntry(RADIATION,450f),new HazardEntry(HOT,1f)));
        HazardSystem.register(ModItems.I131_POWDER_TINY.get(),new HazardData(
                new HazardEntry(RADIATION,50f),new HazardEntry(HOT,1f)));
        HazardSystem.register(ModItems.XE135_POWDER.get(),new HazardData(
                new HazardEntry(RADIATION,3750f),new HazardEntry(HOT,10f)));
        HazardSystem.register(ModItems.XE135_POWDER_TINY.get(),new HazardData(
                new HazardEntry(RADIATION,3750f/9f),new HazardEntry(HOT,10f)));
        HazardSystem.register(ModItems.PLATE_CAST_SCHRABIDATE.get(),new HazardData(
                new HazardEntry(RADIATION,3f),new HazardEntry(BLINDING,BLINDING_SCHRAB)));
    }

    private static HazardData hydroactive(float level) {
        return new HazardData(new HazardEntry(HYDROACTIVE, level));
    }

    private static HazardData caesiumHazards() {
        return new HazardData(
                new HazardEntry(HOT, 3.0f),
                new HazardEntry(HYDROACTIVE, 3.0f));
    }

    private static HazardData strontiumHazards() {
        return new HazardData(
                new HazardEntry(HOT, 1.0f),
                new HazardEntry(HYDROACTIVE, 1.0f));
    }

    private static HazardData sr90Hazards() {
        return new HazardData(
                new HazardEntry(RADIATION, 15.0f),
                new HazardEntry(HOT, 1.0f),
                new HazardEntry(HYDROACTIVE, 1.0f));
    }
}
