package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.HeaterElectricBlock;
import com.hbm_m.block.machines.MachineCombinationOvenBlock;
import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Finite power through the physical facade; real world epochs perform all conversion. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ElectricHeaterGameTests {
    private static HeaterElectricBlockEntity place(GameTestHelper h,BlockPos at,Direction facing){
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)h.setBlock(at.offset(x,0,z),Blocks.AIR);
        h.setBlock(at,ModBlocks.ELECTRIC_HEATER.get().defaultBlockState().setValue(HeaterElectricBlock.FACING,facing));
        var heater=(HeaterElectricBlockEntity)h.getBlockEntity(at);
        h.assertTrue(heater.isFacilityReady()&&!heater.isLegacyRecoveryMode(),"Real Electric Heater placement did not form its original twelve cells");return heater;
    }
    private static IEnergyStorage power(GameTestHelper h,HeaterElectricBlockEntity heater){
        var connection=heater.getPowerConnection();var part=h.getLevel().getBlockEntity(connection.position());
        h.assertTrue(part instanceof UniversalMachinePartBlockEntity,"Physical Electric Heater power proxy missing");
        return part.getCapability(ForgeCapabilities.ENERGY,connection.side()).orElseThrow(AssertionError::new);
    }
    private static void ledger(GameTestHelper h,HeaterElectricBlockEntity heater){
        h.assertTrue(heater.getReceivedHE()==heater.getPower()+heater.getConsumedHE(),"Heater created/lost finite electrical input");
        h.assertTrue(heater.getGeneratedTU()+heater.getPulledTU()==heater.getHeatStored()+heater.getPullLossTU()+heater.getLostTU()+heater.getExportedTU(),
                "Heater heat ledger lost/created TU: generated="+heater.getGeneratedTU()+" rawPulled="+heater.getPulledTU()+" stored="+heater.getHeatStored()
                        +" pullLoss="+heater.getPullLossTU()+" decay="+heater.getLostTU()+" exported="+heater.getExportedTU());
    }
    @GameTest(template="fusion_facility",batch="electric_heater",timeoutTicks=300)
    public static void allFourRotationsExposeOnlyTheRealOutwardPowerFacadeAndPreserveLoweredStorage(GameTestHelper h){
        int index=0;
        for(var facing:List.of(Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST)){
            var heater=place(h,new BlockPos(10+(index%2)*18,2,10+(index/2)*18),facing);index++;
            var block=(HeaterElectricBlock)heater.getBlockState().getBlock();var helper=block.getStructureHelper();
            h.assertTrue(helper.getStructureMap().size()==11&&heater.getPowerConnection().position().equals(heater.getBlockPos().relative(facing,2))
                    &&heater.getPowerConnection().side()==facing&&heater.getConnectionPositions().size()==1,"Heater source facade geometry/rotation changed");
            for(var local:helper.getStructureMap().keySet()){
                var at=helper.getRotatedPos(heater.getBlockPos(),local,facing);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);
                h.assertTrue(heater.getBlockPos().equals(part.getControllerPos()),"Heater cell belongs to another controller");
                for(var side:Direction.values())h.assertTrue(part.getCapability(ForgeCapabilities.ENERGY,side).isPresent()==
                        (at.equals(heater.getPowerConnection().position())&&side==facing),"Casing/wrong-facing cell exposed a phantom energy input");
            }
            for(var side:Direction.values())h.assertTrue(!heater.getCapability(ForgeCapabilities.ENERGY,side).isPresent(),"Heater controller became a phantom electrical connector");
            var power=power(h,heater);h.assertTrue(!power.canExtract()&&power.extractEnergy(100,false)==0&&power.receiveEnergy(100,false)==0,"Off heater accepted power or extracted stored HE");
            h.assertTrue(!heater.setSetting(-1)&&!heater.setSetting(11)&&heater.getSetting()==0&&heater.setSetting(10),"Heater settings escaped the original0..10 controls");
            int capacity=(int)heater.getMaxPower();h.assertTrue(capacity==20*HeaterElectricBlockEntity.consumptionFor(10),"Source power buffer is not twenty operating ticks");
            var before=heater.saveWithoutMetadata();h.assertTrue(power.receiveEnergy(capacity,true)==capacity&&before.equals(heater.saveWithoutMetadata()),"FE simulation mutated heater state");
            h.assertTrue(power.receiveEnergy(Integer.MAX_VALUE,false)==capacity&&power.receiveEnergy(1,false)==0,"Facade ignored its finite source capacity");
            h.assertTrue(heater.setSetting(1)&&heater.getPower()==capacity&&power.getEnergyStored()<=power.getMaxEnergyStored()&&power.receiveEnergy(1,false)==0,
                    "Lowering setting voided paid energy, violated FE capacity view, or allowed over-capacity intake");
            h.assertTrue(heater.setSetting(0)&&heater.getPower()==capacity&&power.receiveEnergy(1,false)==0,"Off control deleted paid energy or permitted intake");ledger(h,heater);
        }
        MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_GEOMETRY_POWER_PASS fourRotations=true twelveCells=true onlyPhysicalOutwardFacade=true noCorePower=true finiteCapacity=true simulateReadOnly=true lowerAndOffPreservePaidEnergy=true");h.succeed();
    }
    @GameTest(template="silex_beam",batch="electric_heater",timeoutTicks=300)
    public static void everySourceSettingConvertsExactlyThreeFinitePaidEpochsAndAccountsForNaturalDecay(GameTestHelper h){
        var heater=place(h,new BlockPos(12,2,10),Direction.NORTH);var power=power(h,heater);int[] setting={0};long[] paidBefore={0},generatedBefore={0};
        CombinationThermalTestDriver.observe(h,()->ledger(h,heater));
        Runnable[] next={null};next[0]=()->{
            if(++setting[0]>10){
                h.assertTrue(heater.getConsumedHE()>0&&heater.getGeneratedTU()==16500&&heater.getLostTU()>0&&heater.getPower()==0,
                        "All ten settings did not deliver exactly3*100*(1+...+10)TU or skipped real decay");
                heater.setSetting(0);MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_SOURCE_SETTINGS_PASS naturalEpochs=true allTenNonzeroSettings=true exactThreePaidEpochsEach=true sourceConsumptionPower1Point4=true generated16500TU=true finiteElectricalAndHeatLedgers=true");h.succeed();return;
            }
            h.assertTrue(heater.setSetting(setting[0])&&heater.getConsumption()==(long)(Math.pow(setting[0],1.4D)*200D)&&heater.getHeatGen()==setting[0]*100,
                    "Original Electric Heater setting math changed: "+setting[0]);paidBefore[0]=heater.getConsumedHE();generatedBefore[0]=heater.getGeneratedTU();
            int finite=(int)heater.getConsumption()*3;h.assertTrue(power.receiveEnergy(finite,false)==finite,"Actual facade refused three finite paid source epochs");
            CombinationThermalTestDriver.when(h,()->heater.getPower()==0,()->{
                h.assertTrue(heater.getConsumedHE()-paidBefore[0]==finite&&heater.getGeneratedTU()-generatedBefore[0]==3L*setting[0]*100,
                        "Setting skipped/duplicated a paid electrical conversion: "+setting[0]);
                long done=heater.getGeneratedTU();CombinationThermalTestDriver.after(h,2,()->{
                    h.assertTrue(heater.getGeneratedTU()==done&&!heater.isActive(),"Unpowered heater continued manufacturing heat");next[0].run();
                });
            });
        };next[0].run();
    }
    @GameTest(template="chimney_facility",batch="electric_heater",timeoutTicks=350)
    public static void actualFiniteFacadePowerDrivesAboveCoreCombinationReactionAndSurvivesSaveReload(GameTestHelper h){
        var at=new BlockPos(12,2,12);var heater=new HeaterElectricBlockEntity[]{place(h,at,Direction.NORTH)};
        var above=at.above();for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=0;y<=1;y++)h.setBlock(above.offset(x,y,z),Blocks.AIR);
        h.setBlock(above,ModBlocks.COMBINATION_OVEN.get().defaultBlockState().setValue(MachineCombinationOvenBlock.FACING,Direction.NORTH));
        var oven=(MachineCombinationOvenBlockEntity)h.getBlockEntity(above);h.assertTrue(oven.isFacilityReady(),"Actual heater consumer did not form18cells");
        h.assertTrue(oven.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).insertItem(0,new ItemStack(ModItems.CRUDE_TAR.get()),false).isEmpty(),"Real Combination Oven rejected source tar");
        heater[0].setSetting(10);var port=power(h,heater[0]);int batch=(int)heater[0].getMaxPower();h.assertTrue(port.receiveEnergy(batch,false)==batch,"Real facade refused the initial finite20-epoch electrical batch");
        boolean[] reloaded={false},refilled={false};long[] paid={0},seen={Long.MIN_VALUE};long started=h.getLevel().getGameTime();
        CombinationThermalTestDriver.observe(h,()->{
            ledger(h,heater[0]);long epoch=oven.getLastProcessEpoch();if(epoch>=0&&epoch>seen[0]){seen[0]=epoch;paid[0]+=oven.getLastHeatConsumed();}
            if(!reloaded[0]&&heater[0].getConsumedHE()>0){
                var saved=heater[0].saveWithoutMetadata();var absolute=heater[0].getBlockPos();var state=heater[0].getBlockState();
                h.getLevel().removeBlockEntity(absolute);var restored=new HeaterElectricBlockEntity(absolute,state);restored.load(saved);h.getLevel().setBlockEntity(restored);heater[0]=restored;reloaded[0]=true;
                h.assertTrue(port.receiveEnergy(1,false)==0&&restored.isFacilityReady(),"Removed source facade remained live or reload lost genuine full facility");ledger(h,restored);
            }
            if(!refilled[0]&&heater[0].getPower()==0){h.assertTrue(power(h,heater[0]).receiveEnergy(batch,false)==batch,"Reloaded physical facade refused second finite batch");refilled[0]=true;}
        });
        CombinationThermalTestDriver.when(h,()->!oven.getInventory().getStackInSlot(1).isEmpty(),()->{
            h.assertTrue(reloaded[0]&&refilled[0]&&heater[0].getReceivedHE()==2L*batch&&paid[0]==20000
                    &&oven.getInventory().getStackInSlot(0).isEmpty()&&oven.getInventory().getStackInSlot(1).is(ModItems.PETROLEUM_COKE.get())
                    &&oven.getInventory().getStackInSlot(1).getCount()==1&&oven.getTank().isEmpty(),"Actual finite powered heater failed source20kTU tar reaction/restart ownership");
            long ovenLoss=heater[0].getExportedTU()-oven.getHeat()-paid[0];
            h.assertTrue(ovenLoss>=0&&ovenLoss<=41*(h.getLevel().getGameTime()-started+2),"Actual heater-to-oven heat exceeded explicit natural decay bound");
            heater[0].setSetting(0);ledger(h,heater[0]);
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_REAL_CONSUMER_PASS naturalWorldTicks=true actualFacadeFE=true finiteTwoBatches=true actual20kTUCombinationReaction=true realSaveReload=true staleFacadeRejected=true noHeatOrWorkInjection=true");h.succeed();
        });
    }
}
