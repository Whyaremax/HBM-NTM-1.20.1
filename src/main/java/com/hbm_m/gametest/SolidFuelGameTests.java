package com.hbm_m.gametest;

import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.SolidFuelItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelGameTests {
    private static ItemStack[] fuels(){return new ItemStack[]{new ItemStack(ModItems.SOLID_FUEL.get()),new ItemStack(ModItems.SOLID_FUEL_BF.get())};}
    private static void forgeEnergyTag(ItemStack stack){var tag=new CompoundTag();tag.putInt("BurnTime",Integer.MAX_VALUE);tag.putLong("energy",Long.MAX_VALUE);tag.putDouble("heat",Double.POSITIVE_INFINITY);stack.setTag(tag);}

    @GameTest(template="silex_beam",batch="solid_fuel")
    public static void actualVanillaFurnacesUseOriginalBurnDurationsAndIgnoreInventedFuelNbt(GameTestHelper h){
        int index=0;
        for(var fuel:fuels()){
            int expected=index==0?SolidFuelItem.NORMAL_BURN_TICKS:SolidFuelItem.BALEFIRE_BURN_TICKS;var plain=fuel.copy();forgeEnergyTag(fuel);var before=fuel.copy();
            h.assertTrue(ForgeHooks.getBurnTime(plain,RecipeType.SMELTING)==expected&&ForgeHooks.getBurnTime(fuel,RecipeType.SMELTING)==expected&&ItemStack.matches(fuel,before),"Actual Forge fuel API trusts NBT or changed published plain-stack compatibility");
            var pos=new BlockPos(3+index*4,1,3);h.setBlock(pos,Blocks.FURNACE);var furnace=(FurnaceBlockEntity)h.getBlockEntity(pos);furnace.setItem(0,new ItemStack(Items.SAND));furnace.setItem(1,fuel);
            AbstractFurnaceBlockEntity.serverTick(h.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace);
            h.assertTrue(furnace.saveWithoutMetadata().getInt("BurnTime")==expected&&furnace.getItem(1).isEmpty(),"Vanilla furnace did not ignite exactly one real solid-fuel item");
            for(int tick=1;tick<200;tick++)AbstractFurnaceBlockEntity.serverTick(h.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace);
            h.assertTrue(furnace.getItem(0).isEmpty()&&furnace.getItem(2).is(Items.GLASS)&&furnace.getItem(2).getCount()==1&&furnace.saveWithoutMetadata().getInt("BurnTime")==expected-199,"Real vanilla smelting lost its200 paid cooking ticks or duplicated fuel");index++;
        }
        h.assertTrue(HazardSystem.getHazardLevelFromStack(new ItemStack(ModItems.SOLID_FUEL_BF.get()),HazardRegistry.RADIATION)==1000F&&HazardSystem.getHazardLevelFromStack(new ItemStack(ModItems.SOLID_FUEL.get()),HazardRegistry.RADIATION)==0F&&HazardSystem.getHazardLevelFromStack(new ItemStack(Items.COAL),HazardRegistry.RADIATION)==0F,"Explicit Balefire1000rad assignment leaked to ordinary or external fuels");h.succeed();
    }

    @GameTest(template="silex_beam",batch="solid_fuel")
    public static void rotarySourceProfilesConsumeOneFuelAndExactFiniteSteamAcrossReloadWithoutElectricalBypass(GameTestHelper h){
        int index=0;
        for(var fuel:fuels()){
            forgeEnergyTag(fuel);int ticks=index==0?2400:24000;double heat=index==0?1.5:10;int workTicks=index==0?67:10;int steam=(int)Math.ceil(100*(10*Math.log10(heat)+1));
            h.assertTrue(MachineRotaryFurnaceBlockEntity.fuelTicks(fuel)==ticks&&MachineRotaryFurnaceBlockEntity.fuelHeat(fuel)==heat,"New Forge burn support double-scaled Rotary's source-specific fuel/heat profile");
            var machine=RotaryFurnaceGameTests.place(h);machine.getInventory().setStackInSlot(0,new ItemStack(Items.IRON_INGOT));machine.getInventory().setStackInSlot(1,new ItemStack(Items.COAL));machine.getInventory().setStackInSlot(4,fuel);var fluids=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);int exhaust=0;
            for(int tick=0;tick<workTicks;tick++){
                h.assertTrue(machine.transferFluid(ModFluids.STEAM.getSource(),0,steam)==0,"Actual rotary source rejected finite paid steam");MachineRotaryFurnaceBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);
                exhaust+=fluids.drain(new FluidStack(ModFluids.SPENTSTEAM.getSource(),120),IFluidHandler.FluidAction.EXECUTE).getAmount();
                if(tick==0){var saved=machine.saveWithoutMetadata();machine.load(saved);h.assertTrue(machine.getBurnTime()==ticks-1,"Reload reset paid solid-fuel burn state");}
            }
            h.assertTrue(machine.getOutputMaterial()==MaterialType.STEEL&&machine.getOutputAmount()==1000&&machine.getInventory().getStackInSlot(0).isEmpty()&&machine.getInventory().getStackInSlot(1).isEmpty()&&machine.getInventory().getStackInSlot(4).isEmpty()&&machine.getBurnTime()==ticks-workTicks&&machine.getAllTanks()[1].isEmpty()&&exhaust*100+machine.getSteamRemainder()==steam*workTicks,"Rotary minted work/steam or lost a real solid-fuel source invoice: profile="+index+" burn="+machine.getBurnTime()+" output="+machine.getOutputAmount());
            h.assertTrue(!machine.getCapability(ForgeCapabilities.ENERGY).isPresent()&&machine.getEnergyStored()==0,"Rotary invented electrical input/output from solid fuel");int burn=machine.getBurnTime();MachineRotaryFurnaceBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);h.assertTrue(machine.getBurnTime()==burn&&machine.getOutputAmount()==1000,"Idle machine consumed fuel or replayed an alloy batch");index++;
        }h.succeed();
    }
}
