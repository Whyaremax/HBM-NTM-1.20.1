package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineShredderBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolderingStationBlockEntity;
import com.hbm_m.inventory.recipes.SolderingRecipes;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SpeedUpgradeProgressionGameTests {
    private static SolderingRecipes.SolderingRecipe source(Item output){
        return SolderingRecipes.recipes.stream().filter(r->r.output.is(output)).findFirst().orElseThrow();
    }
    private static void contract(GameTestHelper h){
        var one=source(ModItems.UPGRADE_SPEED_1.get());var two=source(ModItems.UPGRADE_SPEED_2.get());var three=source(ModItems.UPGRADE_SPEED_3.get());
        h.assertTrue(one.duration==200&&one.consumption==1_000&&one.fluid==null&&one.solder.length==0
                &&one.toppings.length==2&&one.toppings[0].matches(new ItemStack(ModItems.VACUUM_TUBE.get(),4))
                &&one.toppings[0].count()==4&&one.toppings[1].matches(new ItemStack(ModItems.CAPACITOR.get()))
                &&one.pcb.length==2&&one.pcb[0].matches(new ItemStack(ModItems.UPGRADE_TEMPLATE.get()))
                &&one.pcb[1].count()==4&&one.pcb[1].matches(new ItemStack(ModItems.getPowder(ModIngots.RED_COPPER).get(),4))
                &&!one.pcb[1].ingredient().test(new ItemStack(ModItems.getPowder(ModIngots.ADVANCED_ALLOY).get())),
                "Source SpeedI lost its genuine200t/200kHE/template/red-copper(MINGRADE) bill");
        h.assertTrue(two.duration==300&&two.consumption==10_000&&two.fluid==null&&two.solder.length==0
                &&two.toppings[0].count()==8&&two.toppings[0].ingredient().test(new ItemStack(ModItems.MICROCHIP.get()))
                &&!two.toppings[0].ingredient().test(new ItemStack(ModItems.SILICON_CIRCUIT.get()))
                &&two.toppings[1].count()==4&&two.pcb[1].count()==4,
                "Original SpeedII used raw silicon instead of eight actual processed chips or changed work/material counts");
        h.assertTrue(three.duration==400&&three.consumption==25_000&&three.fluid!=null&&three.fluid.amount()==500
                &&three.solder.length==0&&three.toppings[0].count()==16
                &&three.toppings[0].ingredient().test(new ItemStack(ModItems.MICROCHIP.get()))
                &&!three.toppings[0].ingredient().test(new ItemStack(ModItems.SILICON_CIRCUIT.get()))
                &&three.toppings[1].count()==16&&three.pcb[1].count()==4,
                "Original SpeedIII lost its400t/10MHE/500solvent/16processed-chip source bill");
    }
    static ItemStack template(GameTestHelper h){
        var grid=new TransientCraftingContainer(new AbstractContainerMenu(MenuType.CRAFTING,-1){
            @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
            @Override public boolean stillValid(Player p){return true;}
        },3,3);
        Item wire=ModItems.WIRE_COPPER.get(),plastic=ModItems.getIngot(ModIngots.POLYMER).get(),plate=ModItems.PLATE_POLYMER.get();
        Item[] bill={wire,plastic,wire,plate,ModItems.INTEGRATED_CIRCUIT.get(),plate,wire,plastic,wire};
        for(int i=0;i<bill.length;i++)grid.setItem(i,new ItemStack(bill[i]));
        CraftingRecipe actual=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        h.assertTrue(actual.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m","crafting/upgrade_template"))
                &&actual.getIngredients().size()==9&&actual.getIngredients().get(1).test(new ItemStack(ModItems.getIngot(ModIngots.BAKELITE).get())),
                "Genuine template recipe was shadowed or lost the original ANY_PLASTIC alternative");
        var output=actual.assemble(grid,h.getLevel().registryAccess());
        h.assertTrue(output.is(ModItems.UPGRADE_TEMPLATE.get())&&output.getCount()==1,
                "Actual crafting could not produce one original upgrade template");
        for(var remainder:actual.getRemainingItems(grid))h.assertTrue(remainder.isEmpty(),"Template unexpectedly refunded consumed source circuitry/material");
        for(int i=0;i<9;i++){grid.getItem(i).shrink(1);h.assertTrue(grid.getItem(i).isEmpty(),"Template did not consume one complete original grid bill");}
        return output;
    }
    private static ItemStack redCopper(GameTestHelper h){
        var pos=new BlockPos(26,1,6);h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.SHREDDER.get());
        var be=(MachineShredderBlockEntity)h.getBlockEntity(pos);var inventory=be.getInventory();
        inventory.setStackInSlot(0,new ItemStack(ModItems.getIngot(ModIngots.RED_COPPER).get(),4));
        inventory.setStackInSlot(27,new ItemStack(ModItems.BLADE_STEEL.get()));inventory.setStackInSlot(28,new ItemStack(ModItems.BLADE_STEEL.get()));
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<MachineShredderBlockEntity.PROCESSING_SPEED*4;tick++){
            h.assertTrue(power.receiveEnergy(5,false)==5,"Actual red-copper shredding rejected its finite source payment");
            MachineShredderBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        }
        h.assertTrue(be.getEnergyStored()==0&&inventory.getStackInSlot(0).isEmpty()
                &&inventory.getStackInSlot(9).is(ModItems.getPowder(ModIngots.RED_COPPER).get())&&inventory.getStackInSlot(9).getCount()==4
                &&inventory.getStackInSlot(27).getDamageValue()==4&&inventory.getStackInSlot(28).getDamageValue()==4,
                "Actual MINGRADE ingots did not become four red-copper dusts for1200HE/four blade uses");
        return inventory.extractItem(9,4,false);
    }
    static ItemStack solder(GameTestHelper h,Item output,ItemStack...earned){
        var recipe=source(output);var pos=new BlockPos(18,1,8);
        h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.SOLDERING_STATION.get());
        var be=(MachineSolderingStationBlockEntity)h.getBlockEntity(pos);int[] starts={0,3,5};
        var groups=List.of(recipe.toppings,recipe.pcb,recipe.solder);
        for(int group=0;group<groups.size();group++){int slot=starts[group];for(var line:groups.get(group)){
            var material=Arrays.stream(line.ingredient().getItems()).filter(s->!s.isEmpty()&&!s.is(Items.BARRIER)).findFirst().orElseThrow().copyWithCount(line.count());
            for(var paid:earned)if(!paid.isEmpty()&&line.ingredient().test(paid)){
                h.assertTrue(paid.getCount()==line.count(),"Earned source component did not match its next-stage material count");
                material=paid.copy();paid.shrink(line.count());break;
            }
            be.getItemHandler().setStackInSlot(slot++,material);
        }}
        for(var paid:earned)h.assertTrue(paid.isEmpty(),"Next stage failed to consume a genuinely earned precursor");
        h.assertTrue(be.getCurrentRecipe()==recipe,"Another real soldering recipe shadowed the intended source stage");
        if(recipe.fluid!=null){var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(fluids.fill(new FluidStack(recipe.fluid.type().getFluid(),recipe.fluid.amount()),IFluidHandler.FluidAction.EXECUTE)==recipe.fluid.amount(),
                    "Source upgrade stage could not intake its real process fluid");}
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<recipe.duration;tick++){
            h.assertTrue(power.receiveEnergy((int)recipe.consumption,false)==recipe.consumption,
                    "Source upgrade stage could not receive its actual per-tick payment: "+output);
            MachineSolderingStationBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(be.getEnergyStored()==0,"Source upgrade stage retained unexplained power");
            if(tick+1<recipe.duration)h.assertTrue(be.getItemHandler().getStackInSlot(6).isEmpty(),"Source upgrade stage completed before its paid work finished");
        }
        for(int slot=0;slot<6;slot++)h.assertTrue(be.getItemHandler().getStackInSlot(slot).isEmpty(),"Source upgrade stage duplicated consumed inputs");
        h.assertTrue(be.tank.isEmpty(),"Source upgrade stage did not consume its exact fluid bill");
        var result=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(6,64,false);
        h.assertTrue(result.is(output)&&result.getCount()==1,"Actual paid upgrade stage failed its registered output identity");return result;
    }
    @GameTest(template="solar_facility",batch="speed_upgrade_progression",timeoutTicks=400)
    public static void actualTemplateAndRedCopperBuildSpeedOneTwoThreeThenTheSourceQuantumComputer(GameTestHelper h){
        contract(h);
        var one=solder(h,ModItems.UPGRADE_SPEED_1.get(),template(h),redCopper(h));
        var two=solder(h,ModItems.UPGRADE_SPEED_2.get(),one);
        var three=solder(h,ModItems.UPGRADE_SPEED_3.get(),two);
        var computer=solder(h,ModItems.QUANTUM_COMPUTER.get(),three);
        h.assertTrue(computer.is(ModItems.QUANTUM_COMPUTER.get())&&computer.getCount()==1,
                "The actual source template→SpeedI→SpeedII→SpeedIII chain could not supply its quantum-computer prerequisite");
        h.succeed();
    }
}
