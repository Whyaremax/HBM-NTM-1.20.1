package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.HeaterElectricBlock;
import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real optional Mekanism Joules/cable transport; no optional discovery signatures. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ElectricHeaterMekanismGameTests {
    private static ResourceLocation mek(String path){return ResourceLocation.fromNamespaceAndPath("mekanism",path);}
    private static double cubeJoules(Object cube){
        try{var container=cube.getClass().getMethod("getEnergyContainer").invoke(cube);return ((Number)container.getClass().getMethod("getEnergy").invoke(container)).doubleValue();}
        catch(ReflectiveOperationException failure){throw new AssertionError("Cannot observe actual Energy Cube Joules",failure);}
    }
    private static double cableJoules(Object transmitter){
        try{return ((Number)transmitter.getClass().getMethod("getBufferWithFallback").invoke(transmitter)).doubleValue();}
        catch(ReflectiveOperationException failure){throw new AssertionError("Cannot observe actual Universal Cable Joules",failure);}
    }
    @SuppressWarnings({"unchecked","rawtypes"})
    private static void outputConfiguration(Object cube)throws ReflectiveOperationException{
        var transmission=(Class<? extends Enum>)Class.forName("mekanism.common.lib.transmitter.TransmissionType");
        var data=(Class<? extends Enum>)Class.forName("mekanism.common.tile.component.config.DataType");
        var relative=(Class<? extends Enum>)Class.forName("mekanism.api.RelativeSide");
        var energy=Enum.valueOf(transmission,"ENERGY");var output=Enum.valueOf(data,"OUTPUT");
        var config=cube.getClass().getMethod("getConfig").invoke(cube);var info=config.getClass().getMethod("getConfig",transmission).invoke(config,energy);
        info.getClass().getMethod("fill",data).invoke(info,output);info.getClass().getMethod("setEjecting",boolean.class).invoke(info,true);
        for(var side:relative.getEnumConstants())config.getClass().getMethod("sideChanged",transmission,relative).invoke(config,energy,side);
    }
    @SuppressWarnings({"unchecked","rawtypes"})
    private static Object pullCable(GameTestHelper h,BlockPos absolutePosition)throws ReflectiveOperationException{
        var block=BuiltInRegistries.BLOCK.get(mek("basic_universal_cable"));h.assertTrue(block!=Blocks.AIR,"Actual Mekanism Universal Cable missing");
        // Controller connection positions are absolute; GameTestHelper setters
        // and lookups would apply the template transform for a second time.
        h.getLevel().setBlock(absolutePosition,block.defaultBlockState(),3);var tile=h.getLevel().getBlockEntity(absolutePosition);
        h.assertTrue(tile!=null&&h.getLevel().getBlockState(absolutePosition).is(block),"Real Universal Cable tile missing at absolute facade-adjacent position "+absolutePosition);
        var transmitter=tile.getClass().getMethod("getTransmitter").invoke(tile);
        var type=(Class<? extends Enum>)Class.forName("mekanism.common.lib.transmitter.ConnectionType");var pull=Enum.valueOf(type,"PULL");
        transmitter.getClass().getMethod("setConnectionTypeRaw",Direction.class,type).invoke(transmitter,Direction.NORTH,pull);
        transmitter.getClass().getMethod("onModeChange",Direction.class).invoke(transmitter,Direction.NORTH);
        transmitter.getClass().getMethod("refreshConnections").invoke(transmitter);return transmitter;
    }
    @GameTest(template="fusion_facility",batch="electric_heater_actual_mekanism",timeoutTicks=300)
    public static void finiteRealEnergyCubeAndUniversalCablePayExactlyFiftySourceHeaterEpochs(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectMekanism")){h.succeed();return;}
        h.assertTrue(ModList.get().isLoaded("mekanism"),"Required actual Mekanism runtime absent");
        var at=new BlockPos(12,2,14);for(int x=-3;x<=3;x++)for(int z=-5;z<=2;z++)h.setBlock(at.offset(x,0,z),Blocks.AIR);
        h.setBlock(at,ModBlocks.ELECTRIC_HEATER.get().defaultBlockState().setValue(HeaterElectricBlock.FACING,Direction.NORTH));
        var heater=(HeaterElectricBlockEntity)h.getBlockEntity(at);h.assertTrue(heater.isFacilityReady()&&heater.setSetting(1),"Actual heater did not form or accept source setting1");
        var facade=heater.getPowerConnection();var port=h.getLevel().getBlockEntity(facade.position());
        h.assertTrue(port!=null,"Real heater facade tile missing at absolute connection position "+facade.position());
        var receiver=port.getCapability(ForgeCapabilities.ENERGY,facade.side()).orElseThrow(AssertionError::new);
        h.assertTrue(receiver.canReceive()&&!receiver.canExtract()&&!heater.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Heater cable test bypassed facade or exported electrical input");
        var cubeBlock=BuiltInRegistries.BLOCK.get(mek("basic_energy_cube"));h.assertTrue(cubeBlock!=Blocks.AIR,"Actual basic Energy Cube missing");
        var cubeAt=facade.position().north(2);h.getLevel().setBlock(cubeAt,cubeBlock.defaultBlockState(),3);BlockEntity cube=h.getLevel().getBlockEntity(cubeAt);
        h.assertTrue(cube!=null&&h.getLevel().getBlockState(cubeAt).is(cubeBlock),"Real Energy Cube tile missing at absolute power-source position "+cubeAt+"; facade="+facade.position());
        var charging=cube.getCapability(ForgeCapabilities.ENERGY,Direction.UP).orElseThrow(AssertionError::new);int supplied=0;
        for(int tries=0;supplied<10000&&tries<256;tries++){int accepted=charging.receiveEnergy(10000-supplied,false);h.assertTrue(accepted>0,"Real finite Energy Cube rejected its normal FE input");supplied+=accepted;}
        h.assertTrue(supplied==10000,"Cube fixture failed to pay exactly10000realFE");double initialJ=cubeJoules(cube);h.assertTrue(initialJ>0,"FE cube charge did not become actual Joules");
        outputConfiguration(cube);var transmitter=pullCable(h,facade.position().north());double joulesPerFe=initialJ/10000D;
        CombinationThermalTestDriver.observe(h,()->{
            double retainedJ=cubeJoules(cube)+cableJoules(transmitter);double accountedJ=retainedJ+heater.getReceivedHE()*joulesPerFe;
            h.assertTrue(Math.abs(accountedJ-initialJ)<.01,"Actual cube/cable/facade transfer lost or minted energy: initialJ="+initialJ+" retainedJ="+retainedJ+" receivedHE="+heater.getReceivedHE());
            h.assertTrue(heater.getReceivedHE()==heater.getConsumedHE()+heater.getPower()
                    &&heater.getGeneratedTU()==heater.getHeatStored()+heater.getLostTU()+heater.getExportedTU()
                    &&heater.getPulledTU()==0&&heater.getPullLossTU()==0,"Actual cable-fed HE/TU heater ledger failed");
        });
        CombinationThermalTestDriver.when(h,()->heater.getReceivedHE()==10000&&heater.getPower()==0,()->{
            h.assertTrue(heater.getConsumedHE()==10000&&heater.getGeneratedTU()==5000&&cubeJoules(cube)==0D&&cableJoules(transmitter)==0D
                    &&receiver.extractEnergy(10000,false)==0&&h.getLevel().getBlockEntity(facade.position())==port,
                    "Actual finite Mekanism Cube/Cable did not pay fifty200HE→100TU source epochs");
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_MEKANISM_PORT_PASS actualEnergyCube=true actualUniversalCable=true actualOutwardFacade=true finite10000FE=true paidEpochs50=true generated5000TU=true measuredInitialJoules={} joulesPerFE={} naturalTicks=true noHeatOrWorkInjection=true",initialJ,joulesPerFe);h.succeed();
        });
    }
}
