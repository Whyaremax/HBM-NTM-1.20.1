package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrystallizerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CentrifugeRecipes;
import com.hbm_m.recipe.CrystallizerRecipes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The registered Silk Touch deepslate variant must enter the same real ore chain. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class UraniumOreTagGameTests {
    private static final ResourceLocation ORE_TAG = ResourceLocation.fromNamespaceAndPath("forge", "ores/uranium");
    private static Block[] ores() { return new Block[]{ModBlocks.URANIUM_ORE.get(), ModBlocks.URANIUM_ORE_DEEPSLATE.get()}; }

    @GameTest(template="empty", batch="uranium_ore_variants")
    public static void bothRegisteredVariantsBelongToBlockAndItemTagsAndRealProcessingIngredients(GameTestHelper h) {
        var blockTag = TagKey.create(Registries.BLOCK, ORE_TAG);
        var itemTag = TagKey.create(Registries.ITEM, ORE_TAG);
        Map<Item,Integer> first = null;
        for (var ore : ores()) {
            var stack = new ItemStack(ore);
            h.assertTrue(ore.defaultBlockState().is(blockTag) && stack.is(itemTag), "Registered uranium ore missing block or item interchange tag: " + ore);
            var row = CrystallizerRecipes.findRecipe(stack, dev.architectury.fluid.FluidStack.create(ModFluids.SULFURIC_ACID.getSource(),500));
            h.assertTrue(row != null && row.matchesInput(stack) && row.getInputCount()==1 && row.getDuration()==600
                    && row.getAcidAmount()==500 && row.getOutput().is(ModItems.CRYSTAL_URANIUM.get()), "Actual acidizer rejects or changes the source uranium ore bill: " + ore);
            var output = CentrifugeRecipes.getOutput(h.getLevel(),stack);
            h.assertTrue(output != null && output.length>0, "Actual centrifuge lookup rejects registered uranium ore: " + ore);
            var bill = count(output);
            if (first==null) first=bill; else h.assertTrue(first.equals(bill), "Ore strata changed material recovery output");
        }
        MainRegistry.LOGGER.info("HBM_URANIUM_ORE_TAG_PASS ordinaryAndDeepslate=true actualBlockAndItemTags=true actualAcidizerAndCentrifugeLookups=true unchangedSourceBills=true");
        h.succeed();
    }

    private static Map<Item,Integer> count(ItemStack[] stacks) {
        var result = new HashMap<Item,Integer>();
        for (var stack : stacks) if (!stack.isEmpty()) result.merge(stack.getItem(),stack.getCount(),Integer::sum);
        return result;
    }
    private static void charge(GameTestHelper h, IEnergyStorage receiver, int invoice) {
        int paid=0;
        for (int tries=0;paid<invoice && tries<1000;tries++) {
            int accepted=receiver.receiveEnergy(invoice-paid,false);
            h.assertTrue(accepted>0 && accepted<=invoice-paid,"Physical ore-processing FE port rejected finite invoice");
            paid+=accepted;
        }
        h.assertTrue(paid==invoice,"Ore fixture did not pay its exact finite electrical bill");
    }

    @GameTest(template="fusion_facility", batch="uranium_ore_natural", timeoutTicks=700)
    public static void bothOreStrataNaturallyPayTheirActualAcidizerAndCentrifugeBills(GameTestHelper h) {
        var acidizers = new ArrayList<MachineCrystallizerBlockEntity>();
        var centrifuges = new ArrayList<MachineCentrifugeBlockEntity>();
        var expected = new ArrayList<Map<Item,Integer>>();
        var variants=ores();
        for (int i=0;i<variants.length;i++) {
            var acidAt=new BlockPos(8+i*16,2,8);
            h.setBlock(acidAt,ModBlocks.CRYSTALLIZER.get());
            var machine=(MachineCrystallizerBlockEntity)h.getBlockEntity(acidAt);
            var port=h.getBlockEntity(acidAt.north());
            h.assertTrue(port!=null,"Actual acidizer base provision cell missing");
            var power=port.getCapability(ForgeCapabilities.ENERGY,Direction.NORTH).orElseThrow(AssertionError::new);
            var fluids=port.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);
            charge(h,power,600000);
            h.assertTrue(fluids.fill(new FluidStack(ModFluids.SULFURIC_ACID.getSource(),500),IFluidHandler.FluidAction.EXECUTE)==500,"Physical acidizer provision rejected sulfuric acid");
            machine.getInventory().setStackInSlot(0,new ItemStack(variants[i]));
            acidizers.add(machine);

            var centrifugeAt=new BlockPos(8+i*16,2,24);
            h.setBlock(centrifugeAt,ModBlocks.CENTRIFUGE.get());
            var centrifuge=(MachineCentrifugeBlockEntity)h.getBlockEntity(centrifugeAt);
            charge(h,centrifuge.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new),3625);
            var input=new ItemStack(variants[i]);
            var output=CentrifugeRecipes.getOutput(h.getLevel(),input);
            h.assertTrue(output!=null,"Natural centrifuge has no valid source recipe");
            expected.add(count(output));
            centrifuge.getInventory().setStackInSlot(1,input);
            centrifuges.add(centrifuge);
        }
        CombinationThermalTestDriver.when(h,()->acidizers.stream().allMatch(be->!be.getInventory().getStackInSlot(2).isEmpty())
                &&centrifuges.stream().allMatch(be->be.getInventory().getStackInSlot(1).isEmpty()),()->{
            for(int i=0;i<variants.length;i++) {
                var acid=acidizers.get(i);
                h.assertTrue(acid.getInventory().getStackInSlot(0).isEmpty() && acid.getInventory().getStackInSlot(2).is(ModItems.CRYSTAL_URANIUM.get())
                        && acid.getInventory().getStackInSlot(2).getCount()==1 && acid.getEnergyStored()==0 && acid.getTank().getFluidAmountMb()==0,
                        "Actual natural ore acidizer did not spend one ore/500acid/600000FE for one crystal: " + variants[i]);
                var centrifuge=centrifuges.get(i);var actual=new ItemStack[4];
                for(int slot=0;slot<4;slot++)actual[slot]=centrifuge.getInventory().getStackInSlot(slot+2).copy();
                h.assertTrue(centrifuge.getEnergyStored()==0 && expected.get(i).equals(count(actual)),"Natural direct-ore centrifuge lost its source output bill or3625FE: "+variants[i]);
            }
            MainRegistry.LOGGER.info("HBM_URANIUM_ORE_NATURAL_PASS ordinaryAndDeepslate=true twoActualAcidizers=true twoActualCentrifuges=true eachAcidizer600000FEAnd500Acid=true eachCentrifuge3625FE=true sourceOutputs=true noClockHeatOrProgressInjection=true");
            h.succeed();
        });
    }
}
