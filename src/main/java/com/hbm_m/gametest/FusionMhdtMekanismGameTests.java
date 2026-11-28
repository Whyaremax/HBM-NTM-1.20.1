package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual optional Joules/FE cable, not a fake Mekanism API implementation. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionMhdtMekanismGameTests {
    @GameTest(template="fusion_facility",batch="fusion_mhdt_mekanism",timeoutTicks=220)
    @SuppressWarnings({"unchecked","rawtypes"})
    public static void actualMekanismPullCableExportsFiniteEarnedMhdPowerThroughItsPhysicalPort(GameTestHelper h){
        if(!Boolean.getBoolean("hbm_m.expectMekanism")){h.succeed();return;}
        h.assertTrue(ModList.get().isLoaded("mekanism"),"Required realMekanism runtime absent");
        var source=FusionMhdtGameTests.build(h,new BlockPos(24,1,24),Direction.NORTH);
        source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),50),IFluidHandler.FluidAction.EXECUTE);
        source.claimFusionTick(h.getLevel().getGameTime());source.receiveFusionPower(1250000,50,1,1,1);
        h.assertTrue(source.getEnergyStored()==20_000_000_000_000L&&source.extractEnergy(19_999_999_900_000L,false)==19_999_999_900_000L,"MHD fixture did not earn its rated pulse");
        var cablePos=new BlockPos(28,1,20);var sinkPos=cablePos.east();h.setBlock(sinkPos,ModBlocks.MACHINE_BATTERY.get());var sink=(MachineBatteryBlockEntity)h.getBlockEntity(sinkPos);sink.modeOnNoSignal=1;sink.setEnergyStored(0);
        var cable=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mekanism","basic_universal_cable"));h.assertTrue(cable!=Blocks.AIR,"Real universal cable missing");h.setBlock(cablePos,cable.defaultBlockState());
        try{
            Object tile=h.getBlockEntity(cablePos),transmitter=tile.getClass().getMethod("getTransmitter").invoke(tile);
            Class<? extends Enum> type=(Class<? extends Enum>)Class.forName("mekanism.common.lib.transmitter.ConnectionType");Object pull=Enum.valueOf(type,"PULL");
            transmitter.getClass().getMethod("setConnectionTypeRaw",Direction.class,type).invoke(transmitter,Direction.WEST,pull);transmitter.getClass().getMethod("onModeChange",Direction.class).invoke(transmitter,Direction.WEST);transmitter.getClass().getMethod("refreshConnections").invoke(transmitter);
        }catch(ReflectiveOperationException e){throw new AssertionError("Cannot configure genuineMekanism pullface",e);}
        h.succeedWhen(()->{h.assertTrue(h.getBlockEntity(sinkPos)==sink&&h.getLevel().getBlockEntity(source.getBlockPos())==source,"MHD/cable fixture was replaced");h.assertTrue(source.getEnergyStored()==0&&sink.getEnergyStored()==100000,"ActualMekanism cable failed exactfiniteMHD export: source="+source.getEnergyStored()+",sink="+sink.getEnergyStored());h.assertTrue(source.getTanks()[0].isEmpty()&&source.getTanks()[1].getFill()==50,"Cable extraction consumed extra coolant");});
    }
}
