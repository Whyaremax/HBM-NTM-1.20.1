package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolidifierBlockEntity;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.recipe.SolidificationRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidifierProgressionGameTests {
    private static final BlockPos POS=new BlockPos(4,1,5);
    private static MachineSolidifierBlockEntity place(GameTestHelper h){
        h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.SOLIDIFIER.get());
        return (MachineSolidifierBlockEntity)h.getBlockEntity(POS);
    }
    private static ItemStack process(GameTestHelper h,MachineSolidifierBlockEntity machine,SolidificationRecipes.Entry recipe){
        h.assertTrue(machine.setSelectedFluid(recipe.input()),"Real Solidifier rejected source fluid selection: "+recipe.id());
        var fluids=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(recipe.input(),recipe.inputAmount()),FluidAction.EXECUTE)==recipe.inputAmount(),"Actual finite source fluid rejected: "+recipe.id());
        var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<SolidificationRecipes.BASE_DURATION;tick++){
            h.assertTrue(power.receiveEnergy(SolidificationRecipes.BASE_POWER,false)==SolidificationRecipes.BASE_POWER,"Real Solidifier rejected paid source HE: "+recipe.id());
            MachineSolidifierBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);
            if(tick<SolidificationRecipes.BASE_DURATION-1)h.assertTrue(machine.getInventory().getStackInSlot(0).isEmpty(),"Static solidification skipped source paid ticks");
        }
        var extracted=machine.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(0,64,false);
        h.assertTrue(ItemStack.matches(extracted,recipe.output())&&machine.getTank().isEmpty()&&machine.getEnergyStored()==0,"Actual solidification lost source material/25kHE invoice: "+recipe.id());
        return extracted;
    }
    @GameTest(template="pwr_vessel",batch="solidifier_progression")
    public static void everyBoundStaticSourceRecipeActuallyConsumesItsExactFluidAndTwentyFiveThousandHe(GameTestHelper h){
        h.assertTrue(SolidificationRecipes.all().size()==47&&SolidificationRecipes.unsupportedSourceRows().isEmpty(),"Final source20static+27fuel catalog lost a default row: "+SolidificationRecipes.unsupportedSourceRows());
        for(var recipe:SolidificationRecipes.all()){
            int count=recipe.output().getCount();var preview=recipe.output();preview.shrink(1);
            h.assertTrue(!recipe.output().isEmpty()&&recipe.output().getCount()==count,"Recipe preview mutated authoritative output");
            h.assertTrue(SolidificationRecipes.resolve(recipe.input())==recipe,"Unchanged source trait did not preserve immutable recipe identity");
            process(h,place(h),recipe);
        }
        h.succeed();
    }
    @GameTest(template="solar_facility",batch="solidifier_progression")
    public static void sourceConstructionPaysSixteenModernShellsAndAllOtherOriginalComponents(GameTestHelper h){
        var recipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m","solidifier")).orElseThrow();
        h.assertTrue(recipe.getDuration()==200&&recipe.getPowerConsumption()==100,"Source solidifier construction work/power changed");
        var built=WatzProgressionGameTests.assemble(h,"solidifier",List.of(new ItemStack(ModItems.SHELL_STEEL.get(),16),new ItemStack(ModItems.PLATE_ALUMINUM.get(),12),
            new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get(),4),new ItemStack(ModItems.CAPACITOR.get(),12),new ItemStack(ModItems.COIL_COPPER.get(),4)));
        h.assertTrue(built.is(ModBlocks.SOLIDIFIER.get().asItem())&&built.getCount()==1,"Real assembler did not preserve original16steel/12Al/plastic/capacitor/coil construction bill");h.succeed();
    }
    @GameTest(template="solar_facility",batch="solidifier_progression",timeoutTicks=400)
    public static void finiteWatzFixtureReallySolidifiesThenMeltsAlloysAndCastsAuthenticCmbWithoutDurasteel(GameTestHelper h){
        // Finite WATZ is a test input, NOT evidence that this test operates a
        // whole WATZ reactor. The independent reactor/PUREX tests own that gate.
        var recipe=SolidificationRecipes.resolve(ModFluids.WATZ.getSource());h.assertTrue(recipe!=null,"Genuine WATZ source row absent");
        var mud=process(h,place(h),recipe);
        h.assertTrue(mud.is(ModItems.getIngot(ModIngots.MUD).get())&&mud.getCount()==1
            &&HazardSystem.getHazardLevelFromStack(mud,HazardRegistry.RADIATION)==1F,"Actual concentrated WATZ-mud identity/source-tier hazard changed");
        var melting=CrucibleSmeltingRecipes.resolve(mud);
        h.assertTrue(melting!=null&&melting.output()==MaterialType.MUD&&melting.amountNinths()==9000,"One earned full mud ingot did not melt to exactly1000mB");
        long delay=Math.floorMod(-h.getLevel().getGameTime(),3);if(delay==0)delay=3;
        h.runAfterDelay(delay,()->{
            var pos=new BlockPos(13,1,5);h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.CRUCIBLE.get());
            var crucible=(MachineCrucibleBlockEntity)h.getBlockEntity(pos);var inventory=crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(inventory.insertItem(0,new ItemStack(ModItems.getIngot(ModIngots.MAGNETIZED_TUNGSTEN).get(),2),false).isEmpty()
                &&inventory.insertItem(1,mud,false).isEmpty(),"Real crucible refused genuine MAGTUNG2+earnedMUD1 source batch");
            var heat=crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for(int tick=0;tick<3*MachineCrucibleBlockEntity.PROCESS_TIME+3;tick++){
                h.assertTrue(heat.receiveEnergy(3,false)==3,"Real crucible heating rejected finite paid feed");
                MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
            }
            h.assertTrue(inventory.getStackInSlot(0).isEmpty()&&inventory.getStackInSlot(1).isEmpty(),"CMB alloy duplicated an ingot source");
            for(var type:MaterialType.values())h.assertTrue(crucible.getMaterialNinths(type)==(type==MaterialType.CMB?27000:0),"Genuine6MAGTUNG+3MUD nugget alloy changed material: "+type+"="+crucible.getMaterialNinths(type));
            var basinPos=pos.west(2);h.setBlock(basinPos,Blocks.AIR);h.setBlock(basinPos,ModBlocks.FOUNDRY_BASIN.get());
            var basin=(MachineFoundryBasinBlockEntity)h.getBlockEntity(basinPos);
            h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_PLATE_CAST.get())),"CMB source cast mold could not install");
            // Real portion is333mB: six pours=1998, seventh pays the final2.
            for(int tick=0;tick<6;tick++)MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
            h.assertTrue(basin.amount==1998&&basin.getOutputSlot().isEmpty(),"CMB cast completed before its full2000mB mold bill");
            MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
            for(int tick=0;tick<MachineFoundryBasinBlockEntity.COOLOFF_TIME;tick++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
            var cast=basin.takeOutput();h.assertTrue(cast.is(ModItems.PLATE_CAST_CMB.get())&&cast.getCount()==1&&basin.amount==0
                &&crucible.getMaterialNinths(MaterialType.CMB)==9000,"Actual source CMB casting did not consume2000mB while preserving the final1000mB");
            var castMelting=CrucibleSmeltingRecipes.resolve(cast);
            h.assertTrue(castMelting!=null&&castMelting.output()==MaterialType.CMB&&castMelting.amountNinths()==18000,"Modern two-ingot CMB cast lost exact remelt mass");
            var ordinary=CrucibleSmeltingRecipes.resolve(new ItemStack(ModItems.getIngot(ModIngots.COMBINE_STEEL).get()));
            h.assertTrue(ordinary!=null&&ordinary.output()==MaterialType.CMB&&ordinary.amountNinths()==9000,"Published Combine Steel ingot lost its genuine same-material CMB remelt alias");h.succeed();
        });
    }
}
