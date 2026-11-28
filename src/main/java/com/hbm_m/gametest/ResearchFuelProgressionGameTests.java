package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.ResearchReactorBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.CentrifugeRecipe;
import com.hbm_m.recipe.RBMKIrradiationRecipe;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real neutron/FE processing, not merely the presence of recipe JSON. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ResearchFuelProgressionGameTests {
    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "research/" + name); }
    private static Item ingot(ModIngots material) { return ModItems.getIngot(material).get(); }
    private static TransientCraftingContainer grid() {
        return new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
    }

    @GameTest(template = "empty", batch = "research_fuel")
    public static void isotopePackingIsLosslessAndRecipesSurviveNetworkRoundTrip(GameTestHelper h) {
        for (var name : java.util.List.of("u233", "pu238", "thorium_fuel")) {
            var pack = h.getLevel().getRecipeManager().byKey(id("pack_" + name)).orElseThrow();
            var unpack = h.getLevel().getRecipeManager().byKey(id("unpack_" + name)).orElseThrow();
            var crafting = grid();
            h.assertTrue(pack.getIngredients().size() == 9, "Packing is not nine nugget units: " + name);
            for (int i = 0; i < 9; i++) crafting.setItem(i, pack.getIngredients().get(i).getItems()[0].copy());
            var selected = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, h.getLevel()).orElseThrow();
            h.assertTrue(ItemStack.matches(selected.assemble(crafting, h.getLevel().registryAccess()), pack.getResultItem(h.getLevel().registryAccess())), "Another recipe shadows isotope packing: " + name);
            crafting.clearContent(); crafting.setItem(0, pack.getResultItem(h.getLevel().registryAccess()));
            var reverse = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, h.getLevel()).orElseThrow();
            h.assertTrue(ItemStack.matches(reverse.assemble(crafting, h.getLevel().registryAccess()), unpack.getResultItem(h.getLevel().registryAccess()))
                    && unpack.getResultItem(h.getLevel().registryAccess()).getCount() == 9, "Isotope pack/unpack loses or duplicates material: " + name);
        }
        for (var name : java.util.List.of("breed_neptunium", "breed_pu238")) {
            var recipe = (RBMKIrradiationRecipe) h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
            h.assertTrue(!recipe.input().isEmpty() && recipe.input().getItems().length > 0 && recipe.output().getCount() == 1
                    && recipe.neutronCost() >= 20000, "Breeding bypasses an input or neutron cost: " + name);
            var buf = new FriendlyByteBuf(Unpooled.buffer());
            try {
                RBMKIrradiationRecipe.Serializer.INSTANCE.toNetwork(buf, recipe);
                var restored = RBMKIrradiationRecipe.Serializer.INSTANCE.fromNetwork(recipe.id(), buf);
                h.assertTrue(ItemStack.matches(restored.output(), recipe.output()) && restored.neutronCost() == recipe.neutronCost()
                        && restored.input().test(recipe.input().getItems()[0]), "Breeding changed over recipe synchronization");
            } finally { buf.release(); }
        }
        var separate = (CentrifugeRecipe) h.getLevel().getRecipeManager().byKey(id("separate_thorium_fuel")).orElseThrow();
        h.assertTrue(java.util.Arrays.stream(separate.getOutputs()).mapToInt(ItemStack::getCount).sum() == 9, "Thorium separation creates nugget-sized mass");
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            CentrifugeRecipe.Serializer.INSTANCE.toNetwork(buf, separate);
            var restored = CentrifugeRecipe.Serializer.INSTANCE.fromNetwork(separate.getId(), buf);
            for (int i = 0; i < 4; i++) h.assertTrue(ItemStack.matches(separate.getOutputs()[i], restored.getOutputs()[i]), "Separation output changed over network");
        } finally { buf.release(); }
        h.succeed();
    }

    private static ResearchReactorBlockEntity research(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2); h.setBlock(pos, ModBlocks.REACTOR_SMALL.get());
        for (Direction side : Direction.Plane.HORIZONTAL) for (int y = 0; y < 3; y++) h.setBlock(pos.relative(side).above(y), Blocks.WATER);
        h.setBlock(pos.below(), Blocks.WATER); h.setBlock(pos.above(3), Blocks.WATER);
        var be = (ResearchReactorBlockEntity) h.getBlockEntity(pos);
        be.inventory.setItem(0, new ItemStack(ModItems.PLATE_FUEL_RA226BE.get()));
        be.inventory.setItem(1, new ItemStack(ModItems.PLATE_FUEL_U235.get()));
        be.setTarget(1);
        return be;
    }
    private static ItemStack irradiate(GameTestHelper h, ResearchReactorBlockEntity be, ItemStack input, Item output) {
        be.inventory.setItem(ResearchReactorBlockEntity.INPUT, input.copy());
        be.inventory.setItem(ResearchReactorBlockEntity.OUTPUT, ItemStack.EMPTY);
        for (int tick = 0; tick < 10000 && !be.inventory.getItem(ResearchReactorBlockEntity.INPUT).isEmpty() && !be.isRemoved(); tick++)
            ResearchReactorBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be);
        var result = be.inventory.getItem(ResearchReactorBlockEntity.OUTPUT).copy();
        h.assertTrue(!be.isRemoved() && be.inventory.getItem(ResearchReactorBlockEntity.INPUT).isEmpty()
                && result.is(output) && result.getCount() == input.getCount(), "Neutron route did not process exact material: " + input);
        return result;
    }
    private static ItemStack assembleFuel(GameTestHelper h, ItemStack isotope, Item output, boolean beryllium) {
        // Keep all 4x2x4 multiblock cells inside the compact fixture. The old
        // x=9 placement escaped GameTest's cleared area, so rerunning the suite
        // could reuse a previous assembler BE, including its output/energy.
        var pos = new BlockPos(4, 1, 4);
        h.setBlock(pos, Blocks.AIR);
        h.setBlock(pos, ModBlocks.MACHINE_ASSEMBLER.get());
        var assembler = (MachineAssemblerBlockEntity) h.getBlockEntity(pos);
        h.assertTrue(assembler.getEnergyStored() == 0, "Fresh assembler inherited energy from a previous fixture");
        for (int slot = 0; slot < assembler.getInventory().getSlots(); slot++)
            h.assertTrue(assembler.getInventory().getStackInSlot(slot).isEmpty(), "Fresh assembler inherited inventory from a previous fixture: slot=" + slot);
        var template = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get());
        ItemAssemblyTemplate.writeRecipeOutput(template, new ItemStack(output));
        assembler.getInventory().setStackInSlot(4, template);
        assembler.getInventory().setStackInSlot(6, new ItemStack(ModItems.PLATE_ALUMINUM.get(), 2));
        assembler.getInventory().setStackInSlot(7, isotope.copyWithCount(1));
        if (beryllium) assembler.getInventory().setStackInSlot(8, new ItemStack(ingot(ModIngots.BERYLLIUM)));
        var fe = assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Assembler lacks FE"));
        for (int tick = 0; tick < 120; tick++) {
            h.assertTrue(fe.receiveEnergy(500, false) == 500, "Assembler rejected fuel recipe power");
            MachineAssemblerBlockEntity.tick(h.getLevel(), assembler.getBlockPos(), assembler.getBlockState(), assembler);
        }
        var result = assembler.getInventory().getStackInSlot(5).copy();
        h.assertTrue(result.is(output) && result.getCount() == 1 && assembler.getEnergyStored() == 0,
                "Actual fuel assembly failed or used wrong power: expected=" + output + " result=" + result
                        + " energy=" + assembler.getEnergyStored() + " template=" + ItemAssemblyTemplate.getRecipeOutput(assembler.getInventory().getStackInSlot(4))
                        + " aluminum=" + assembler.getInventory().getStackInSlot(6) + " isotope=" + assembler.getInventory().getStackInSlot(7)
                        + " beryllium=" + assembler.getInventory().getStackInSlot(8));
        for (int slot = 6; slot < 18; slot++) h.assertTrue(assembler.getInventory().getStackInSlot(slot).isEmpty(), "Fuel assembly did not consume exact components");
        return result;
    }

    @GameTest(template = "empty", batch = "research_fuel", timeoutTicks = 200)
    public static void thoriumReachesU233ThroughRealIrradiationSeparationAndAssembly(GameTestHelper h) {
        var reactor = research(h);
        var bred = irradiate(h, reactor, new ItemStack(ingot(ModIngots.THORIUM), 9), ingot(ModIngots.THORIUM_FUEL));
        var pos = new BlockPos(5, 1, 1); h.setBlock(pos, Blocks.AIR); h.setBlock(pos, ModBlocks.CENTRIFUGE.get());
        var centrifuge = (MachineCentrifugeBlockEntity) h.getBlockEntity(pos);
        var fe = centrifuge.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Centrifuge lacks FE"));
        centrifuge.getInventory().setStackInSlot(1, bred);
        int recoveredU233 = 0, recoveredThorium = 0;
        for (int cycle = 0; cycle < 9; cycle++) {
            for (int tick = 0; tick < 145; tick++) {
                h.assertTrue(fe.receiveEnergy(25, false) == 25, "Centrifuge rejected separation power");
                MachineCentrifugeBlockEntity.tick(h.getLevel(), centrifuge.getBlockPos(), centrifuge.getBlockState(), centrifuge);
            }
            var returned = centrifuge.getInventory().getStackInSlot(2);
            var fissile = centrifuge.getInventory().getStackInSlot(3);
            h.assertTrue(returned.is(ModItems.NUGGET_THORIUM_FUEL.get()) && returned.getCount() == 8
                    && fissile.is(ModItems.NUGGET_U233.get()) && fissile.getCount() == 1, "Centrifuge changed isotope fractions");
            recoveredThorium += returned.getCount(); recoveredU233 += fissile.getCount();
            centrifuge.getInventory().setStackInSlot(2, ItemStack.EMPTY); centrifuge.getInventory().setStackInSlot(3, ItemStack.EMPTY);
        }
        h.assertTrue(centrifuge.getInventory().getStackInSlot(1).isEmpty() && recoveredU233 == 9 && recoveredThorium == 72
                && centrifuge.getEnergyStored() == 0, "Nine thorium-fuel ingots did not conserve 81 total nuggets and exact power");
        var crafting = grid(); for (int i = 0; i < 9; i++) crafting.setItem(i, new ItemStack(ModItems.NUGGET_U233.get()));
        var packed = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, h.getLevel()).orElseThrow().assemble(crafting, h.getLevel().registryAccess());
        h.assertTrue(packed.is(ingot(ModIngots.URANIUM233)) && packed.getCount() == 1, "Recovered U233 cannot become an ingot");
        assembleFuel(h, packed, ModItems.PLATE_FUEL_U233.get(), false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_fuel", timeoutTicks = 200)
    public static void twoStageBreedingReachesPu238SourceFuelWithoutReplacingBombSeparation(GameTestHelper h) {
        var reactor = research(h);
        var neptunium = irradiate(h, reactor, new ItemStack(ingot(ModIngots.URANIUM235)), ingot(ModIngots.NEPTUNIUM));
        var plutonium = irradiate(h, reactor, neptunium, ingot(ModIngots.PLUTONIUM238));
        assembleFuel(h, plutonium, ModItems.PLATE_FUEL_PU238BE.get(), true);
        var old = (CentrifugeRecipe) h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "centrifuge/bomb_plutonium_isotopes")).orElseThrow();
        h.assertTrue(old.getOutputs()[0].is(ModItems.NUGGET_PU239.get()) && old.getOutputs()[0].getCount() == 8, "New breeding changed existing bomb isotope yields");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_fuel", timeoutTicks = 400)
    public static void pricedBreedingAndSeparationOutputsDoNotMultiplyProjectEValue(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE") || com.hbm_m.config.ModClothConfig.get().projectEPolicy
                != com.hbm_m.config.ModClothConfig.ProjectEPolicy.PERMISSIVE) { h.succeed(); return; }
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        var value = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class);
        h.succeedWhen(() -> {
            try {
                java.util.Map<String, Long> observed = new java.util.TreeMap<>();
                for (var material : java.util.List.of(ModIngots.NEPTUNIUM, ModIngots.URANIUM233, ModIngots.PLUTONIUM238, ModIngots.THORIUM_FUEL))
                    observed.put(material.getName(), ((Number) value.invoke(proxy, new ItemStack(ingot(material)))).longValue());
                for (var fuel : java.util.List.of(ModItems.PLATE_FUEL_U233.get(), ModItems.PLATE_FUEL_U235.get(), ModItems.PLATE_FUEL_PU239.get(),
                        ModItems.PLATE_FUEL_MOX.get(), ModItems.PLATE_FUEL_SA326.get(), ModItems.PLATE_FUEL_RA226BE.get(), ModItems.PLATE_FUEL_PU238BE.get())) {
                    long fresh = ((Number) value.invoke(proxy, new ItemStack(fuel))).longValue();
                    observed.put(fuel.toString(), fresh);
                    long spent = ((Number) value.invoke(proxy, ((com.hbm_m.item.industrial.ResearchFuelPlateItem) fuel).depleted())).longValue();
                    h.assertTrue(fresh > 0 && fresh >= spent, "Research fuel is unpriced or gains EMC on depletion: " + fuel + " " + fresh + " -> " + spent + "; " + observed);
                }
                h.assertTrue(observed.values().stream().allMatch(price -> price > 0), "Actual isotope routes did not produce usable positive EMC mappings: " + observed);
                for (var route : java.util.List.of("breed_neptunium", "breed_pu238")) {
                    var recipe = (RBMKIrradiationRecipe) h.getLevel().getRecipeManager().byKey(id(route)).orElseThrow();
                    long output = ((Number) value.invoke(proxy, recipe.output())).longValue();
                    for (var input : recipe.input().getItems()) {
                        long price = ((Number) value.invoke(proxy, input)).longValue();
                        // Third-party alternatives with deliberately no EMC are
                        // not forcibly repriced by an owned-output recipe mapper.
                        if (price > 0 && output > 0) h.assertTrue(price >= output, "Breeding multiplies EMC: " + route + " " + price + " -> " + output);
                    }
                }
                var recipe = (CentrifugeRecipe) h.getLevel().getRecipeManager().byKey(id("separate_thorium_fuel")).orElseThrow();
                long output = 0;
                for (var stack : recipe.getOutputs()) if (!stack.isEmpty())
                    output += ((Number) value.invoke(proxy, stack.copyWithCount(1))).longValue() * stack.getCount();
                for (var stack : recipe.getInput().getItems()) {
                    long price = ((Number) value.invoke(proxy, stack)).longValue();
                    if (price > 0) h.assertTrue(price >= output, "Thorium separation multiplies EMC: " + price + " -> " + output);
                }
            } catch (ReflectiveOperationException error) { throw new AssertionError("Cannot inspect optional ProjectE isotope values", error); }
        });
    }
}
