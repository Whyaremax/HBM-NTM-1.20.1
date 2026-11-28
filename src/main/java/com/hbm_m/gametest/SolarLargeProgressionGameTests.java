package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tools.MirrorToolItem;
import com.hbm_m.recipe.AssemblerRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Original solar crafting and an explicitly modern, fully paid deprecated-turbine upgrade. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolarLargeProgressionGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static ItemStack steel(){return new ItemStack(ModItems.getIngot(ModIngots.STEEL).get());}
    private static ItemStack aluminum(){return new ItemStack(ModItems.getIngot(ModIngots.ALUMINUM).get());}
    private static TransientCraftingContainer grid(){return new TransientCraftingContainer(new AbstractContainerMenu(null,-1){
        @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
        @Override public boolean stillValid(Player player){return true;}
    },3,3);}
    private static ItemStack craft(GameTestHelper h,String path,List<ItemStack> bill,ItemStack expected){
        var grid=grid();for(int slot=0;slot<bill.size();slot++)grid.setItem(slot,bill.get(slot).copy());
        var recipe=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        var result=recipe.assemble(grid,h.getLevel().registryAccess());
        h.assertTrue(recipe.getId().equals(id(path))&&ItemStack.matches(result,expected),"Actual crafting manager did not select the restored source bill: "+path+" actual="+recipe.getId()+" result="+result);
        return result;
    }

    @GameTest(template="pwr_vessel",batch="solar_large_progression")
    public static void originalSolarBillsCraftWorkingPublishedIdsAndTheActualTargetingTool(GameTestHelper h){
        // Original beam3/8ingot is absent. The actual available scaffold is
        // seven steel/8, explicitly paying an extra1/2steel per three mirrors.
        var canonical=craft(h,"crafting/deco_steel_scaffold",List.of(steel(),steel(),steel(),ItemStack.EMPTY,steel(),ItemStack.EMPTY,steel(),steel(),steel()),new ItemStack(ModBlocks.STEEL_SCAFFOLD.get(),8));
        var scaffold=ItemStack.EMPTY;
        for(int count=0;count<8;count++){
            var converted=craft(h,"oil_acquisition/decorative_scaffold",List.of(canonical.copyWithCount(1)),new ItemStack(ModBlocks.DECO_STEEL_SCAFFOLD.get()));
            canonical.shrink(1);if(scaffold.isEmpty())scaffold=converted;else scaffold.grow(converted.getCount());
        }
        h.assertTrue(canonical.isEmpty()&&scaffold.getCount()==8,"Decorative scaffold conversion changed the source seven-steel mass invoice");
        var mirror=craft(h,"steam_facility/solar_mirrors",List.of(new ItemStack(ModItems.PLATE_ALUMINUM.get()),new ItemStack(ModItems.PLATE_ALUMINUM.get()),new ItemStack(ModItems.PLATE_ALUMINUM.get()),
                ItemStack.EMPTY,scaffold.copyWithCount(1),ItemStack.EMPTY,steel(),steel(),steel()),new ItemStack(ModItems.SOLAR_MIRRORS.get(),3));
        var shell=new ItemStack(ModItems.SHELL_STEEL.get());
        var boiler=craft(h,"steam_facility/solar_boiler",List.of(steel(),shell,steel(),new ItemStack(Items.BLACK_DYE),shell,new ItemStack(Items.BLACK_DYE),steel(),shell,steel()),new ItemStack(ModItems.SOLAR_BOILER.get()));
        var tool=craft(h,"steam_facility/mirror_tool",List.of(ItemStack.EMPTY,aluminum(),ItemStack.EMPTY,ItemStack.EMPTY,new ItemStack(Items.IRON_INGOT),aluminum(),new ItemStack(Items.IRON_INGOT),ItemStack.EMPTY,ItemStack.EMPTY),new ItemStack(ModItems.MIRROR_TOOL.get()));
        h.assertTrue(mirror.getItem() instanceof BlockItem&&((BlockItem)mirror.getItem()).getBlock()==ModBlocks.SOLAR_MIRRORS.get()
                &&boiler.getItem() instanceof BlockItem&&((BlockItem)boiler.getItem()).getBlock()==ModBlocks.SOLAR_BOILER.get()
                &&tool.getItem() instanceof MirrorToolItem,"Solar recipes returned registry-only duplicates instead of actual working published machines/tool");
        var missing=grid();for(int slot=0;slot<9;slot++)missing.setItem(slot,List.of(steel(),shell,steel(),new ItemStack(Items.BLACK_DYE),ItemStack.EMPTY,new ItemStack(Items.BLACK_DYE),steel(),shell,steel()).get(slot).copy());
        h.assertTrue(h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,missing,h.getLevel())
                .map(recipe->!recipe.assemble(missing,h.getLevel().registryAccess()).is(ModItems.SOLAR_BOILER.get())).orElse(true),"Solar boiler bypassed one of its three real steel shells");
        h.succeed();
    }

    private static List<ItemStack> largeBill(){return List.of(new ItemStack(ModItems.INDUSTRIAL_TURBINE.get()),new ItemStack(ModItems.PLATE_WELDED_STEEL.get(),8),
            new ItemStack(ModItems.PLATE_TITANIUM.get(),8),new ItemStack(ModItems.PIPE_STEEL.get(),32),new ItemStack(ModItems.WIRE_DENSE_GOLD.get(),16),
            new ItemStack(ModItems.INTEGRATED_CIRCUIT.get(),4),new ItemStack(ModItems.MOTOR.get(),4));}
    @GameTest(template="silex_beam",batch="solar_large_progression",timeoutTicks=400)
    public static void deprecatedLargeTurbineHasAnExplicitPaidIndustrialUpgradeNotAFreeLegacyClaim(GameTestHelper h){
        var recipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("steam_facility/large_turbine_upgrade")).orElseThrow();
        h.assertTrue(recipe.getDuration()==600&&recipe.getPowerConsumption()==500&&recipe.getInputDisplaySlots().size()==7,"Explicit modern large-turbine upgrade lost its paid construction contract");
        var pos=new BlockPos(4,1,5);h.setBlock(pos,ModBlocks.MACHINE_ASSEMBLER.get());var machine=(MachineAssemblerBlockEntity)h.getBlockEntity(pos);
        var expected=new ItemStack(ModBlocks.MACHINE_LARGE_TURBINE.get());var template=new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get());ItemAssemblyTemplate.writeRecipeOutput(template,expected);machine.getInventory().setStackInSlot(4,template);
        var bill=largeBill();for(int index=0;index<bill.size();index++){
            var ingredient=recipe.getInputDisplaySlots().get(index);var input=bill.get(index);
            h.assertTrue(ingredient.count()==input.getCount()&&ingredient.ingredient().test(input)&&input.getCount()<=input.getMaxStackSize(),"Large-turbine upgrade retained an impossible input, tag or lost its genuine industrial base: "+index);
            machine.getInventory().setStackInSlot(6+index,input.copy());
        }
        var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int time=0;time<600;time++){
            h.assertTrue(power.receiveEnergy(500,false)==500,"Large-turbine assembler rejected finite paid FE");MachineAssemblerBlockEntity.tick(h.getLevel(),pos,machine.getBlockState(),machine);
            if(time<599)h.assertTrue(machine.getInventory().getStackInSlot(5).isEmpty(),"Large turbine was granted without all300000FE of assembly work");
        }
        h.assertTrue(machine.getEnergyStored()==0&&ItemStack.matches(machine.getInventory().getStackInSlot(5),expected),"Paid original-ID large turbine did not assemble");
        for(int slot=6;slot<18;slot++)h.assertTrue(machine.getInventory().getStackInSlot(slot).isEmpty(),"Large-turbine upgrade duplicated a material or its source industrial turbine");
        var result=machine.getInventory().extractItem(5,1,false);h.assertTrue(result.getItem() instanceof BlockItem,"Crafted large turbine is not placeable");
        var built=new BlockPos(17,1,5);h.setBlock(built,((BlockItem)result.getItem()).getBlock());
        h.assertTrue(h.getBlockEntity(built) instanceof MachineLargeTurbineBlockEntity large
                &&large.getMaxEnergyStored()==100_000_000&&large.getTanks()[0].isEmpty()&&large.getTanks()[1].isEmpty()&&large.getEnergyStored()==0,
                "Genuinely crafted large turbine remained an inert registry-only block or spawned preloaded energy/fluid");
        h.succeed();
    }

    private static long value(ItemStack stack)throws Exception{
        var api=Class.forName("moze_intel.projecte.api.ProjectEAPI");var proxy=api.getMethod("getEMCProxy").invoke(null);
        return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();
    }
    @GameTest(template="pwr_vessel",batch="solar_large_progression")
    public static void finishedSolarAndLargeMachinePricesComeFromTheirCompleteBillsWithoutValueGain(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")||ModClothConfig.get().projectEPolicy!=ModClothConfig.ProjectEPolicy.PERMISSIVE){h.succeed();return;}
        long largeInput=0;for(var input:largeBill()){
            long unit=value(input.copyWithCount(1));h.assertTrue(unit>0,"Large-turbine bill has unpriced actual feedstock: "+input);largeInput+=unit*input.getCount();
        }
        long large=value(new ItemStack(ModBlocks.MACHINE_LARGE_TURBINE.get()));
        long mirror=value(new ItemStack(ModItems.SOLAR_MIRRORS.get())),boiler=value(new ItemStack(ModItems.SOLAR_BOILER.get())),tool=value(new ItemStack(ModItems.MIRROR_TOOL.get()));
        long mirrorInput=3*value(new ItemStack(ModItems.PLATE_ALUMINUM.get()))+value(new ItemStack(ModBlocks.DECO_STEEL_SCAFFOLD.get()))+3*value(steel());
        long boilerInput=4*value(steel())+3*value(new ItemStack(ModItems.SHELL_STEEL.get()))+2*value(new ItemStack(Items.BLACK_DYE));
        long toolInput=2*value(aluminum())+2*value(new ItemStack(Items.IRON_INGOT));
        h.assertTrue(large>0&&large<=largeInput&&mirror>0&&mirror*3<=mirrorInput&&boiler>0&&boiler<=boilerInput&&tool>0&&tool<=toolInput,
                "Solar/large machine construction gained value or lost recipe-derived EMC: large="+large+"/"+largeInput+", mirror3="+(mirror*3)+"/"+mirrorInput+", boiler="+boiler+"/"+boilerInput+", tool="+tool+"/"+toolInput);
        h.succeed();
    }
}
