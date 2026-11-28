package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzComponentBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Useful exported power must originate in real pellet depletion, never a test-injected heat/FE buffer. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class WatzPowerLoopGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static int transfer(IFluidHandler from,IFluidHandler to,Fluid type,int requested){
        var offered=from.drain(new FluidStack(type,requested),SIMULATE);if(offered.isEmpty())return 0;
        int accepted=to.fill(offered,SIMULATE);if(accepted<=0)return 0;
        var exact=offered.copy();exact.setAmount(accepted);var paid=from.drain(exact,EXECUTE);
        if(paid.getAmount()!=accepted||paid.getFluid()!=offered.getFluid()||to.fill(paid,EXECUTE)!=accepted)throw new AssertionError("Actual thermal facility port transfer lost material");return accepted;
    }
    private static double fuel(MachineWatzPowerplantBlockEntity reactor){double amount=0;for(int slot=0;slot<4;slot++)amount+=WatzPelletItem.getYield(reactor.getInventory().getStackInSlot(slot));return amount;}

    @GameTest(template="solar_facility",batch="watz_power_loop",timeoutTicks=400)
    public static void realPelletsDriveClosedPrimaryHeatExchangeAndExportableSecondaryTurbinePower(GameTestHelper h){
        var core=new BlockPos(8,1,12);var reactor=WatzReactorGameTests.buildVessel(h.getLevel(),h.absolutePos(core));
        for(int slot=0;slot<4;slot++)reactor.getInventory().setStackInSlot(slot,WatzPellets.stack(WatzFuelDefinition.HES,WatzPelletItem.State.FRESH,1));
        var top=(WatzComponentBlockEntity)h.getLevel().getBlockEntity(reactor.getBlockPos().offset(2,2,0));
        var bottom=(WatzComponentBlockEntity)h.getLevel().getBlockEntity(reactor.getBlockPos().offset(2,0,0));
        var coldPort=top.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
        var hotPort=bottom.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);
        h.assertTrue(coldPort.fill(new FluidStack(ModFluids.COOLANT.getSource(),64_000),EXECUTE)==64_000,"Original physical top port rejected finite primary coolant");
        var heaterPos=new BlockPos(20,1,12);h.setBlock(heaterPos,ModBlocks.HEATEX.get());var heater=(HeatExBlockEntity)h.getBlockEntity(heaterPos);
        h.setBlock(heaterPos.above(),ModBlocks.INDUSTRIAL_BOILER.get());var boiler=(MachineIndustrialBoilerBlockEntity)h.getBlockEntity(heaterPos.above());
        var turbinePos=new BlockPos(32,1,12);h.setBlock(turbinePos,ModBlocks.STEAM_TURBINE.get());var turbine=(MachineSteamTurbineBlockEntity)h.getBlockEntity(turbinePos);
        var condenserPos=new BlockPos(35,1,18);h.setBlock(condenserPos,ModBlocks.STEAM_CONDENSER.get());var condenser=(MachineSteamCondenserBlockEntity)h.getBlockEntity(condenserPos);
        var heaterPort=heater.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var waterPort=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);
        var steamPort=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
        var turbinePort=turbine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var condenserPort=condenser.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var electrical=turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(waterPort.fill(new FluidStack(Fluids.WATER,32_000),EXECUTE)==32_000&&reactor.getHeat()==0&&reactor.getFlux()==0
                &&reactor.getTanks()[1].isEmpty()&&heater.getHeatStored()==0&&boiler.getThermalUnits()==0&&boiler.getEnergyStored()==0
                &&boiler.getSteamAmount()==0&&turbine.getEnergyStored()==0,"WATZ power fixture was primed with injected heat, hot coolant, steam or electricity");
        h.setBlock(core.above(3),ModBlocks.WATZ_PUMP.get());h.setBlock(core.above(5),Blocks.REDSTONE_BLOCK);
        long[] flows=new long[5];int[] steps={0};long[] last={Long.MIN_VALUE};boolean[] finished={false},shutdown={false};double[] stoppedYield={0};
        h.onEachTick(()->{
            if(finished[0]||last[0]==h.getLevel().getGameTime())return;last[0]=h.getLevel().getGameTime();steps[0]++;
            try{
                // WATZ alone needs its explicit once-per-real-world-tick entry;
                // all exchanger/boiler/turbine/condenser work runs on the actual
                // registered world tickers, not a compressed test-clock loop.
                MachineWatzPowerplantBlockEntity.tick(h.getLevel(),reactor.getBlockPos(),reactor.getBlockState(),reactor);
                flows[0]+=transfer(hotPort,heaterPort,ModFluids.COOLANT_HOT.getSource(),1000);
                flows[1]+=transfer(heaterPort,coldPort,ModFluids.COOLANT.getSource(),1000);
                flows[2]+=transfer(steamPort,turbinePort,ModFluids.STEAM.getSource(),1000);
                flows[3]+=transfer(turbinePort,condenserPort,ModFluids.SPENTSTEAM.getSource(),1000);
                transfer(condenserPort,waterPort,Fluids.WATER,8000);flows[4]+=electrical.extractEnergy(100_000,false);
                long primary=reactor.getTanks()[0].getFill()+reactor.getTanks()[1].getFill()+heater.getTanks()[0].getFill()+heater.getTanks()[1].getFill();
                long secondary=100L*boiler.getWaterAmount()+boiler.getSteamAmount()+turbine.getTanks()[0].getFill()
                        +100L*(turbine.getTanks()[1].getFill()+condenser.getTanks()[0].getFill()+condenser.getTanks()[1].getFill());
                h.assertTrue(primary==64_000&&secondary==3_200_000&&reactor.getFailureId()==null&&heater.getEnergyStored()==0&&boiler.getEnergyStored()==0
                        &&!reactor.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Actual primary/secondary loop lost coolant/water, failed or injected electrical heat: primary="+primary+", secondary="+secondary);
                if(!shutdown[0]&&steps[0]>=200){
                    h.assertTrue(reactor.isOn()&&reactor.getHeat()>0&&fuel(reactor)<2_000_000_000D&&fuel(reactor)>0
                            &&flows[0]>0&&flows[1]>0&&flows[2]>0&&flows[3]>0&&flows[4]>0,"Fresh pellets did not make useful turbine power: hot="+flows[0]+", returned="+flows[1]+", steam="+flows[2]+", spent="+flows[3]+", FE="+flows[4]);
                    h.setBlock(core.above(5),Blocks.AIR);shutdown[0]=true;stoppedYield[0]=fuel(reactor);
                }else if(shutdown[0]){
                    h.assertTrue(!reactor.isOn()&&fuel(reactor)==stoppedYield[0],"Actual redstone shutdown continued burning WATZ fuel");
                    if(reactor.safeRecovery()){
                        finished[0]=true;MainRegistry.LOGGER.info("HBM_WATZ_POWER_LOOP_PASS realPellets=true injectedHeat=false primaryMb={} hot={} returned={} steam={} spent={} exportedFE={} realOffRecovery=true actualTicks={}",primary,flows[0],flows[1],flows[2],flows[3],flows[4],steps[0]);h.succeed();
                    }
                }
                if(steps[0]>=350)throw new AssertionError("Real cooled WATZ loop could not reach safe off recovery: heat="+reactor.getHeat());
            }catch(RuntimeException|Error failure){finished[0]=true;h.setBlock(core.above(5),Blocks.AIR);throw failure;}
        });
    }

    @GameTest(template="solar_facility",batch="watz_mud_contact",timeoutTicks=60)
    public static void visibleMudContactHonorsItsToxicToggleAndRequiresTheCompleteHazmatSet(GameTestHelper h){
        boolean[] complete={false};var pos=new BlockPos(12,1,12);
        h.onEachTick(()->{
            if(complete[0]||h.getLevel().getGameTime()%20!=0)return;complete[0]=true;
            var level=h.getLevel();var entity=EntityType.COW.create(level);if(entity==null)throw new AssertionError("Mud contact fixture cow was not created");
            var config=ModClothConfig.get();boolean previous=config.enableToxicGasHazard;
            h.setBlock(pos,ModBlocks.WATZ_MUD.get());var state=h.getBlockState(pos);var at=h.absolutePos(pos);float health=entity.getMaxHealth();
            try{
                entity.setHealth(health);entity.invulnerableTime=0;config.enableToxicGasHazard=false;state.entityInside(level,at,entity);
                h.assertTrue(entity.getHealth()==health,"Disabled visible-mud toxic hazard still harmed a living entity");
                config.enableToxicGasHazard=true;entity.invulnerableTime=0;state.entityInside(level,at,entity);
                h.assertTrue(entity.getHealth()<health,"Unprotected visible mud contact did not apply its real toxic hazard");
                entity.setHealth(health);entity.invulnerableTime=0;
                entity.setItemSlot(EquipmentSlot.HEAD,new ItemStack(ModItems.HAZMAT_HELMET.get()));entity.setItemSlot(EquipmentSlot.CHEST,new ItemStack(ModItems.HAZMAT_CHESTPLATE.get()));
                entity.setItemSlot(EquipmentSlot.LEGS,new ItemStack(ModItems.HAZMAT_LEGGINGS.get()));entity.setItemSlot(EquipmentSlot.FEET,new ItemStack(ModItems.HAZMAT_BOOTS.get()));
                h.assertTrue(ArmorUtil.checkForHazmat(entity),"Actual HBM hazmat equipment was not recognized");state.entityInside(level,at,entity);
                h.assertTrue(entity.getHealth()==health,"Complete hazmat equipment did not prevent visible mud toxicity");
                entity.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);entity.invulnerableTime=0;state.entityInside(level,at,entity);
                h.assertTrue(entity.getHealth()<health,"A partial hazmat set bypassed the explicit full-suit contract");h.succeed();
            }finally{config.enableToxicGasHazard=previous;h.setBlock(pos,Blocks.AIR);entity.discard();}
        });
    }
}
