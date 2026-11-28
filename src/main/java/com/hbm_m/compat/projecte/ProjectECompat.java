//? if forge {
package com.hbm_m.compat.projecte;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import java.util.function.Supplier;
import moze_intel.projecte.api.imc.CustomEMCRegistration;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;

/**
 * ProjectE's recipe graph deliberately gives ores and raw materials no value.
 * HBM consequently needs a small set of source anchors for materials whose
 * acquisition is worldgen, reactor operation, or powered fluid processing
 * rather than a representable crafting recipe.
 *
 * <p>Common mined materials are owned sources in either active policy; the
 * advanced anchors remain PERMISSIVE-only. Finished components and weapons
 * remain recipe-derived, while preloaded bomb kits stay excluded.</p>
 */
public final class ProjectECompat {
    private static final String PROJECTE = "projecte";
    private static final String REGISTER_CUSTOM_EMC = "register_custom_emc";

    private ProjectECompat() {}

    public static void enqueueIMC(InterModEnqueueEvent event) {
        if (!ModList.get().isLoaded(PROJECTE)
                || ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.OFF) {
            return;
        }

        // A directly mined resource, not a finished-component price override.
        // Polymer consumes it, so leaving it unpriced broke ordinary machine
        // construction as well as the new PWR fuel assembly recipes.
        registerItem(() -> NSSItem.createItem(ModItems.FLUORITE.get()), 64L);
        // Ordinary directly mined lignite is a raw source, not finished coke
        // or a fluid price override. Its existing 1:1 powder route and the
        // coupled pyrolysis invoices derive every subsequent product value.
        // Keep this owned-only: compatibility tags must not reprice other mods.
        registerItem(() -> NSSItem.createItem(ModItems.LIGNITE.get()), 64L);
        // Price the mined lump at 4, not the processed powder. Both the
        // hand-crush and shredder routes turn exactly one lump into one powder.
        registerItem(() -> NSSItem.createItem(ModItems.LIMESTONE.get()), 4L);
        // Keep the existing sulfur value available to Balanced, too. Both oil
        // and coking mappers already reserve the solid sulfur coproduct.
        registerItem(() -> NSSItem.createItem(ModItems.SULFUR.get()), 64L);
        // Explicit ZERO opt-outs are needed in addition to HBM's mapper tag:
        // ProjectE's independent vanilla crafting mapper can otherwise price
        // the plain fresh pellet recipe and reset its yield via transmutation.
        // Nonradioactive absorbers are stateful fuel too. No positive finished
        // machine/fuel price is introduced, and OFF remains entirely untouched.
        for (var pellet : ModItems.WATZ_PELLETS.values())
            registerItem(() -> NSSItem.createItem(pellet.get()), 0L);
        // Composition-bearing mined samples must never collapse to a plain
        // item value or let transmutation duplicate their opaque density NBT.
        registerItem(() -> NSSItem.createItem(ModItems.BEDROCK_ORE_BASE.get()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.ORE_SLOPPER.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.COMPRESSOR.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.TORUS.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.STRUCT_TORUS_CORE.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.KLYSTRON.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.BOILER_FUSION.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.MHDT.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.BREEDER_FUSION.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.PLASMA_FORGE.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.SOLDERING_STATION.get().asItem()), 0L);
        for(var block:java.util.List.of(com.hbm_m.block.ModBlocks.ICF,com.hbm_m.block.ModBlocks.STRUCT_ICF_CORE,
                com.hbm_m.block.ModBlocks.ICF_CONTROLLER,com.hbm_m.block.ModBlocks.MACHINE_ICF_PRESS,
                com.hbm_m.block.ModBlocks.MIXER,com.hbm_m.block.ModBlocks.PYROOVEN,
                com.hbm_m.block.ModBlocks.CHIMNEY_INDUSTRIAL,com.hbm_m.block.ModBlocks.ASHPIT,com.hbm_m.block.ModBlocks.COMBINATION_OVEN,com.hbm_m.block.ModBlocks.SOLIDIFIER,com.hbm_m.block.ModBlocks.CRACKING_TOWER,com.hbm_m.block.ModBlocks.CATALYTIC_REFORMER,com.hbm_m.block.ModBlocks.COKER,com.hbm_m.block.ModBlocks.ELECTRIC_HEATER,
                com.hbm_m.block.ModBlocks.VACUUM_DISTILL,com.hbm_m.block.ModBlocks.HYDROTREATER,
                com.hbm_m.block.ModBlocks.FIREBOX,com.hbm_m.block.ModBlocks.HEATING_OVEN))
            registerItem(()->NSSItem.createItem(block.get().asItem()),0L);
        for(var item:java.util.List.of(ModItems.ICF_PELLET,ModItems.ICF_PELLET_DEPLETED,ModItems.BOLTGUN))
            registerItem(()->NSSItem.createItem(item.get()),0L);
        for (var isotope : java.util.List.of(ModItems.I131_POWDER,ModItems.XE135_POWDER,ModItems.CS137_POWDER,
                ModItems.I131_POWDER_TINY,ModItems.XE135_POWDER_TINY,ModItems.CS137_POWDER_TINY))
            registerItem(() -> NSSItem.createItem(isotope.get()), 0L);
        registerItem(() -> NSSItem.createItem(ModItems.BLOWTORCH.get()), 0L);
        registerItem(() -> NSSItem.createItem(ModItems.ACETYLENE_TORCH.get()), 0L);
        registerItem(() -> NSSItem.createItem(com.hbm_m.block.ModBlocks.STRUCT_WATZ_CORE.get().asItem()), 0L);
        registerItem(() -> NSSItem.createItem(ModItems.WATZ_POWERPLANT.get()), 0L);
        registerItem(() -> NSSItem.createItem(ModItems.WATZ_MUD_BUCKET.get()), 0L);
        if (ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.PERMISSIVE) return;

        // Ordinary HBM-only metals. Forge tags intentionally let an installed
        // compatibility mod remain interchangeable without inheriting hazards.
        registerItemTag("ingots/beryllium", 2_115L);
        registerItemTag("ingots/cobalt", 18L);
        registerItemTag("ingots/titanium", 18L);
        registerItemTag("ingots/tungsten", 2_043L);
        // First processed sources for the research-reactor construction chain.
        // Finished machines/fuel stay recipe-derived; OFF/BALANCED are unchanged.
        registerItem(() -> NSSItem.createItem(ModItems.getPowder(com.hbm_m.item.tags_and_tiers.ModIngots.BORON).get()), 64L);
        // First recovered quartz-ore byproduct; ore blocks remain unpriced.
        // Nine tiny portions pack into one full powder. Reserve the complete
        // existing Cyclotron output: 9*213 + Li particle256 >= Be2115 + AM50.
        // A value of1 would make that simultaneous transmutation EMC-positive.
        registerItem(() -> NSSItem.createItem(ModItems.LITHIUM_POWDER_TINY.get()), 213L);
        // Carbon particle + lead dust -> Ra-226 + 10 mB antimatter costs 528.
        // Keep the radium anchor below that route's total input value.
        registerItem(() -> NSSItem.createItem(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.RA226).get()), 512L);

        // Reactor/Cyclotron sources. These values, together with antimatter at
        // one EMC per mB, keep every legacy Cyclotron transmutation below its
        // input value even before power cost. Uranium intentionally replaces
        // ProjectE's generic 4,096 value in PERMISSIVE mode: the legacy
        // copper-particle + gold route otherwise becomes EMC-positive.
        registerItemTag("ingots/uranium", 2_043L);
        // Neptunium and plutonium are now derived from real neutron/Cyclotron
        // conversions, not fixed tag-wide overrides. A 2,241 neptunium anchor
        // became an EMC gain once actual U-235 -> neptunium breeding existed.
        // Keep this source anchor owned-only: third-party thorium prices are
        // not overwritten when its Forge tag is accepted by the reactor.
        registerItem(() -> NSSItem.createItem(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.THORIUM).get()), 2_043L);
        registerItemTag("ingots/schrabidium", 131_067L);

        // Rareground ore is blacklisted by ProjectE, so anchor the first
        // processed material rather than making a fortune-sensitive ore
        // transmutable. Bred tritium originates in time/state based reactor
        // operations that recipe mappers cannot see.
        registerItem(() -> NSSItem.createItem(ModItems.POWDER_DESH_MIX.get()), 8_192L);
        // Waste is now packable from recycled RBMK rods. Keep this anchor below
        // fresh-fuel input value, including the reusable empty-rod remainder.
        // Divisibility by nine prevents rounding from making pack/unpack loops
        // EMC-positive (504 = 9 * 56).
        registerItem(() -> NSSItem.createItem(ModItems.NUCLEAR_WASTE.get()), 504L);
        registerItem(() -> NSSItem.createItem(ModItems.CRYSTAL_NITER.get()), 1_024L);
        // Hydrogen is deliberately not assigned EMC: its 500 mB batch is
        // cheaper than ProjectE's minimum positive integer fluid value. TATB
        // is the first bomb-relevant deterministic product downstream of that
        // sub-unit gas chain, so anchor it conservatively instead.
        registerItem(() -> NSSItem.createItem(ModItems.BALL_TATB.get()), 768L);

        registerFluid(() -> NSSFluid.createFluid(ModFluids.CRUDE_OIL.getSource()), 1L);
        // Powered atmospheric intake is a real world source, like pumped oil.
        // Price the owned source, not finished oxygen, batteries or lasers.
        registerFluid(() -> NSSFluid.createFluid(ModFluids.AIR.getSource()), 1L);
        registerFluid(() -> NSSFluid.createFluid(ModFluids.HEAVYWATER.getSource()), 1L);
        registerFluid(() -> NSSFluid.createFluid(ModFluids.TRITIUM.getSource()), 32L);
        registerFluid(() -> NSSFluid.createFluid(ModFluids.MERCURY.getSource()), 4L);
        registerFluid(() -> NSSFluid.createFluid(ModFluids.NITRIC_ACID.getSource()), 1L);
        registerFluid(() -> NSSFluid.createFluid(ModFluids.AMAT.getSource()), 1L);
    }

    private static void registerItemTag(String forgePath, long value) {
        ResourceLocation tag = ResourceLocation.fromNamespaceAndPath("forge", forgePath);
        registerItem(() -> NSSItem.createTag(tag), value);
    }

    private static void registerItem(Supplier<NormalizedSimpleStack> stack, long value) {
        send(stack, value);
    }

    private static void registerFluid(Supplier<NormalizedSimpleStack> stack, long value) {
        send(stack, value);
    }

    private static void send(Supplier<NormalizedSimpleStack> stack, long value) {
        InterModComms.sendTo(PROJECTE, REGISTER_CUSTOM_EMC,
                () -> new CustomEMCRegistration(stack.get(), value));
    }
}
//?}
