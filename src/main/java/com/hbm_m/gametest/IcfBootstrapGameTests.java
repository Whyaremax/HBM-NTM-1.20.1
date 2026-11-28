package com.hbm_m.gametest;
import com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock.Kind;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.IcfFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Capacitor-only source optics break the false DNT/turbo -> ICF stellar -> DNT audit cycle. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfBootstrapGameTests {
    @GameTest(template="fusion_facility",batch="icf_no_turbo_bootstrap",timeoutTicks=100)
    public static void twoActualFiveMillionHeBanksWithoutTurbochargersIgniteFreshHydrogenDeuteriumAndEarnStellar(GameTestHelper h){
        var vessel=IcfVesselGameTests.build(h,new BlockPos(24,1,28),Direction.NORTH);var pellet=IcfPelletItem.create(IcfFuel.HYDROGEN,IcfFuel.DEUTERIUM,false);
        h.assertTrue(IcfPelletItem.ignitionEnergy(pellet)==10000000&&IcfPelletItem.getDepletion(pellet)==0,"Source fresh H1/D bootstrap ignition changed");vessel.getInventory().setStackInSlot(0,pellet);
        h.assertTrue(vessel.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.SODIUM.getSource(),5000),IFluidHandler.FluidAction.EXECUTE)==5000,"Finite cold-sodium bootstrap fill rejected");
        var north=IcfLaserFixtures.build(h.getLevel(),vessel.getBlockPos().north(13).above(3),Direction.SOUTH,false);
        var south=IcfLaserFixtures.build(h.getLevel(),vessel.getBlockPos().south(13).above(3),Direction.NORTH,false);
        for(var bank:new MachineIcfControllerBlockEntity[]{north,south}){
            h.assertTrue(bank.getLaserCapacity()==5000000&&bank.getCellCount()==1&&bank.getEmitterCount()==1&&bank.getCapacitorCount()==4&&bank.getTurbochargerCount()==0&&bank.members().values().stream().noneMatch(kind->kind==Kind.TURBO),"Bootstrap silently required a DNT-dependent turbocharger");
            h.assertTrue(h.getLevel().getBlockEntity(IcfLaserFixtures.port(bank)).getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(5000000,false)==5000000,"Actual capacitor-only sourcePORT rejected finite5MHE");
        }
        boolean[] complete={false};h.onEachTick(()->{
            if(complete[0]||IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))==0)return;
            h.assertTrue(north.getEnergyStored()==0&&south.getEnergyStored()==0&&north.getBeamPower()==5000000&&south.getBeamPower()==5000000&&vessel.getLaser()==10000000&&vessel.getMaxLaser()==10000000&&vessel.getHeatup()==12500000&&vessel.getHeat()==10489500&&IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))==10000000&&vessel.getTanks()[0].isEmpty()&&vessel.getTanks()[1].getFill()==5000&&vessel.getTanks()[2].getFill()==1,"Real no-turbo H1/D source cycle failed its exact10MHE/finitepellet/heat/coolant/stellar invoice");
            complete[0]=true;north.setRecoveryPaused(true);south.setRecoveryPaused(true);vessel.setRecoveryPaused(true);
            MainRegistry.LOGGER.info("HBM_ICF_NO_TURBO_BOOTSTRAP_PASS actualTwoSourceBanks=true eachCell1Emitter1Cap4Turbo0=true noDntDependentTurbo=true paidPhysicalPorts10M=true freshH1D=true depletion10M=true heatup12500000=true hotSodium5000=true stellar1=true");h.succeed();
        });
    }
}

