package com.hbm_m.gametest;

import com.hbm_m.api.fluids.ForgeFluidHandlerAdapter;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.multiblock.PartRole;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Reproduces the real client fault: standalone native nodes exist even without external ducts. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FluidNetSelfRoutingGameTests {
    @GameTest(template="fusion_facility",batch="native_no_self_routing",timeoutTicks=180)
    public static void isolatedSixPortPyroNeverMovesItsOwnHydrogenIntoItsInputOrBypassesOutputBackpressure(GameTestHelper h){
        var pyro=PyroOvenGameTests.build(h,new BlockPos(24,1,24),Direction.NORTH);
        pyro.getInventory().setStackInSlot(1,new ItemStack(ModItems.COAL_TAR.get(),4));
        var hydrogen=ModFluids.HYDROGEN.getSource();pyro.getTanks()[2].conform(hydrogen);h.assertTrue(pyro.getTanks()[2].fillNativeMb(hydrogen,0,24000)==24000,"Explicit blocked coproduct baseline did not fill");
        h.assertTrue(pyro.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(400000,false)==400000,"Finite source400kHE payment rejected");
        var block=(com.hbm_m.block.machines.MachinePyroOvenBlock)pyro.getBlockState().getBlock();int ports=0;
        var rootAdapter=new ForgeFluidHandlerAdapter(h.getLevel(),pyro.getBlockPos(),null,hydrogen);h.assertTrue(rootAdapter.fluidStorageIdentity()==pyro,"Forge root alias lost actual native backing identity");
        for(var local:block.getStructureHelper().getStructureMap().keySet()){
            var at=block.getStructureHelper().getRotatedPos(pyro.getBlockPos(),local,Direction.NORTH);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);
            if(part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR){ports++;var view=new ForgeFluidHandlerAdapter(h.getLevel(),at,part.getAllowedFluidSides().iterator().next(),hydrogen);h.assertTrue(view.fluidStorageIdentity()==pyro,"Distinct physical port alias did not share actual backing machine identity");}
        }
        h.assertTrue(ports==6,"Self-routing fixture did not use all6source physical ports");
        int[] ticks={0},stage={0};boolean[] complete={false};long[] epoch={Long.MIN_VALUE};
        h.onEachTick(()->{
            if(complete[0]||epoch[0]==h.getLevel().getGameTime())return;epoch[0]=h.getLevel().getGameTime();ticks[0]++;
            h.assertTrue(pyro.isFacilityReady(),"Real isolated machine lost a source component");
            if(stage[0]==0){
                h.assertTrue(pyro.getEnergyStored()==400000&&pyro.getProgressTicks()==0&&pyro.getInventory().getStackInSlot(1).getCount()==4&&pyro.getInventory().getStackInSlot(2).isEmpty()&&pyro.getTanks()[0].isEmpty()&&pyro.getTanks()[1].isEmpty()&&pyro.getTanks()[2].getFill()==24000,"Isolated native machine self-pumped its blocked secondary gas or charged work: HE="+pyro.getEnergyStored()+", work="+pyro.getProgressTicks()+", input="+pyro.getTanks()[0].getFill()+", primary="+pyro.getTanks()[1].getFill()+", secondary="+pyro.getTanks()[2].getFill());
                if(ticks[0]==60){var fluid=pyro.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var before=pyro.saveWithoutMetadata();h.assertTrue(fluid.drain(new FluidStack(hydrogen,24000),IFluidHandler.FluidAction.SIMULATE).getAmount()==24000&&before.equals(pyro.saveWithoutMetadata()),"Actual typed cleanup simulation mutated blocked source state");h.assertTrue(fluid.drain(new FluidStack(hydrogen,24000),IFluidHandler.FluidAction.EXECUTE).getAmount()==24000,"Explicit external drain did not release backpressure");stage[0]=1;}
            }else if(pyro.getInventory().getStackInSlot(2).is(ModItems.SOOT_POWDER.get())){
                h.assertTrue(pyro.getEnergyStored()==0&&pyro.getProgressTicks()==0&&pyro.getInventory().getStackInSlot(1).isEmpty()&&pyro.getInventory().getStackInSlot(2).getCount()==1&&pyro.getTanks()[0].isEmpty()&&pyro.getTanks()[1].getFill()==1000&&pyro.getTanks()[2].getFill()==250,"Legitimate external cleanup failed exact paid40tick atomic coproduct cycle");
                complete[0]=true;MainRegistry.LOGGER.info("HBM_FLUID_NO_SELF_ROUTING_PASS realSixPortPyro=true noExternalDucts=true sixtyBlockedTicks=true hydrogen24000Retained=true noOwnInputFeed=true explicitExternalDrain=true paid400000HE=true soot1=true co2_1000=true hydrogen250=true");h.succeed();
            }
        });
    }
}

