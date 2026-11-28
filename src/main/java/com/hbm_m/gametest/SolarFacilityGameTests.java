package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineSolarBoilerBlock;
import com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tools.MirrorToolItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolarFacilityGameTests {
    private static final BlockPos BOILER=new BlockPos(20,18,12), MIRROR=new BlockPos(16,1,7);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static MachineSolarBoilerBlockEntity boiler(GameTestHelper h){
        h.setBlock(BOILER,ModBlocks.SOLAR_BOILER.get());return (MachineSolarBoilerBlockEntity)h.getBlockEntity(BOILER);
    }
    private static MachineSolarMirrorsBlockEntity mirror(GameTestHelper h,BlockPos local){
        h.setBlock(local,ModBlocks.SOLAR_MIRRORS.get());return (MachineSolarMirrorsBlockEntity)h.getBlockEntity(local);
    }
    private static IFluidHandler fluids(MachineSolarBoilerBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}

    @GameTest(template="solar_facility",batch="solar_facility")
    public static void partialOutputNeverCreatesUnpaidSteamOrLosesProcessWater(GameTestHelper h){
        for(int space=0;space<100;space++){
            var water=new FluidTank(Fluids.WATER,100);var steam=new FluidTank(ModFluids.STEAM.getSource(),1000);
            water.fillMb(Fluids.WATER,10);steam.fillMb(ModFluids.STEAM.getSource(),1000-space);
            h.assertTrue(MachineSolarBoilerBlockEntity.processSolarHeat(water,steam,500)==0&&water.getFill()==10&&steam.getFill()==1000-space,"Sub-100mB output space fabricated solar steam: "+space);
        }
        var water=new FluidTank(Fluids.WATER,100);var steam=new FluidTank(ModFluids.STEAM.getSource(),150);
        water.fillMb(Fluids.WATER,10);
        h.assertTrue(MachineSolarBoilerBlockEntity.processSolarHeat(water,steam,49)==0,"Fractional reflector heat fabricated a complete water operation");
        h.assertTrue(MachineSolarBoilerBlockEntity.processSolarHeat(water,steam,500)==1&&water.getFill()==9&&steam.getFill()==100,"Solar output-space floor lost water or fabricated partial steam");
        h.assertTrue(MachineSolarBoilerBlockEntity.processSolarHeat(water,steam,500)==0&&water.getFill()==9&&steam.getFill()==100,"Fifty leftover output-space mB bypassed exact100:1 expansion");
        h.succeed();
    }

    @GameTest(template="solar_facility",batch="solar_facility")
    public static void heatRejectsWrongFluidsPressureAndMalformedSources(GameTestHelper h){
        var be=boiler(h);var water=be.getTanks()[0];var steam=be.getTanks()[1];
        water.conform(ModFluids.KEROSENE.getSource());water.fillMb(ModFluids.KEROSENE.getSource(),100);
        h.assertTrue(MachineSolarBoilerBlockEntity.processSolarHeat(water,steam,500)==0&&water.getFill()==100,"Solar heat converted an unsupported retained input");
        water.drainMb(100);water.conform(Fluids.WATER);water.fillMb(Fluids.WATER,100);
        var pressured=be.saveWithoutMetadata();pressured.putInt("tank_0_p",1);be.load(pressured);
        h.assertTrue(MachineSolarBoilerBlockEntity.processSolarHeat(water,steam,500)==0,"Solar heat converted unrecognized pressure");
        be.acceptMirrorHeat(be.getBlockPos().below(5),Integer.MAX_VALUE,h.getLevel().getGameTime());
        h.assertTrue(be.getHeatInput()==0&&be.getActiveMirrorCount()==0,"Arbitrary source position or oversized heat entered the thermal source ledger");
        h.succeed();
    }

    @GameTest(template="solar_facility",batch="solar_facility")
    public static void originalMirrorConeAndRangeRejectMaliciousOrUnreachableCoordinates(GameTestHelper h){
        var origin=new BlockPos(0,0,0);
        h.assertTrue(MachineSolarMirrorsBlockEntity.canAimAt(origin,new BlockPos(0,100,0))&&MachineSolarMirrorsBlockEntity.canAimAt(origin,new BlockPos(50,50,0)),"Original100-block upward45-degree link cone was lost");
        for(var aim:List.of(new BlockPos(0,101,0),new BlockPos(51,50,0),new BlockPos(0,-1,0),new BlockPos(Integer.MAX_VALUE,1,Integer.MIN_VALUE)))
            h.assertTrue(!MachineSolarMirrorsBlockEntity.canAimAt(origin,aim),"Invalid source target escaped bounded geometry: "+aim);
        var be=mirror(h,MIRROR);h.assertTrue(!be.setTarget(new BlockPos(30_000_000,200,30_000_000))&&!be.hasTarget(),"Invalid/unloaded target was linked");
        h.succeed();
    }

    @GameTest(template="solar_facility",batch="solar_facility")
    public static void actualToolSelectsMultiblockPartsLinksPersistsAndSafelyClears(GameTestHelper h){
        var be=boiler(h);var reflector=mirror(h,MIRROR);var player=CompatibilityGameTests.makeHeadlessPlayer(h,reflector.getBlockPos().above(2));
        try{
            player.setGameMode(GameType.SURVIVAL);player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.MIRROR_TOOL.get()));
            use(h,player,be.getBlockPos().above(2));use(h,player,reflector.getBlockPos());
            h.assertTrue(reflector.getTargetPos()!=null&&reflector.getTargetPos().equals(be.getBlockPos().above()),"Actual mirror tool failed through a boiler physical part");
            var saved=reflector.saveWithoutMetadata();var clone=new MachineSolarMirrorsBlockEntity(reflector.getBlockPos(),reflector.getBlockState());clone.load(saved);
            h.assertTrue(reflector.getTargetPos().equals(clone.getTargetPos()),"Aimed target did not survive independent save/reload");
            player.setShiftKeyDown(true);use(h,player,reflector.getBlockPos());player.setShiftKeyDown(false);
            h.assertTrue(!reflector.hasTarget()&&clone.hasTarget(),"Safe disarming/clearing also changed an independent saved target");
            player.getMainHandItem().getOrCreateTag().putString("SolarDimension","minecraft:the_nether");use(h,player,reflector.getBlockPos());
            h.assertTrue(!reflector.hasTarget(),"Cross-dimension tool selection silently linked coordinate-colliding blocks");
            h.assertTrue(ModItems.MIRROR_TOOL.get() instanceof MirrorToolItem&&player.getMainHandItem().getCount()==1,"Tool was consumed or remained a registered-only Item");
        }finally{player.discard();}
        h.succeed();
    }
    private static void use(GameTestHelper h,net.minecraft.server.level.ServerPlayer player,BlockPos pos){
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        h.assertTrue(player.gameMode.useItemOn(player,h.getLevel(),player.getMainHandItem(),InteractionHand.MAIN_HAND,hit).consumesAction(),"Real useItemOn did not handle solar targeting");
    }

    @GameTest(template="solar_facility",batch="solar_facility")
    public static void onlyOriginalVerticalPortsExposeConservedWaterSteamAndNoElectricity(GameTestHelper h){
        var be=boiler(h);h.assertTrue(be.facilityReady(),"Solar footprint was not formed");
        var top=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(be.getBlockPos().above(2));
        h.assertTrue(top!=null&&be.getBlockPos().equals(top.getControllerPos())&&top.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent(),"Original top steam/water port is inaccessible");
        h.assertTrue(!be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).isPresent()&&!top.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).isPresent()&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Solar facility invented lateral fluid or electric ports");
        var port=top.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);var saved=be.saveWithoutMetadata();
        h.assertTrue(port.fill(new FluidStack(Fluids.WATER,1000),SIMULATE)==1000&&saved.equals(be.saveWithoutMetadata()),"Solar fill simulation mutated tank state");
        port.fill(new FluidStack(Fluids.WATER,1000),EXECUTE);be.getTanks()[1].fillMb(ModFluids.STEAM.getSource(),100);
        var drain=port.drain(100,EXECUTE);h.assertTrue(drain.getFluid()==ModFluids.STEAM.getSource()&&drain.getAmount()==100&&be.getTanks()[1].isEmpty(),"Final solar output drain lost its fluid identity");
        var raw=fluids(be);var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);be.invalidateCaps();be.reviveCaps();
        var before=be.saveWithoutMetadata();h.assertTrue(raw.fill(new FluidStack(Fluids.WATER,1),EXECUTE)==0&&raw.drain(1,EXECUTE).isEmpty()&&items.insertItem(0,new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET),false).is(net.minecraft.world.item.Items.WATER_BUCKET)&&before.equals(be.saveWithoutMetadata()),"Stale solar capability resurrected after revival");
        var clone=new MachineSolarBoilerBlockEntity(be.getBlockPos(),be.getBlockState());clone.load(before);be.getTanks()[0].drainMb(1000);
        h.assertTrue(clone.getWaterAmount()==1000&&clone.getWaterCapacity()==16_000&&clone.getSteamCapacity()==1_600_000,"Published solar buffers or independent save snapshot were lost");
        h.succeed();
    }

    @GameTest(template="solar_facility",batch="solar_facility",timeoutTicks=150)
    public static void realAimedReflectorsProduceOnlyCompleteDaylightHeatAndDoNotReplaySamples(GameTestHelper h){
        var level=h.getLevel();long oldTime=level.getDayTime();boolean oldRain=level.isRaining(),oldThunder=level.isThundering();
        level.setDayTime(6000);level.setWeatherParameters(0,0,false,false);
        // This fixture needs genuine open sky, not the underground chamber
        // produced by min-height GameTest origins in a reused terrain world.
        // Place the complete small scene above its actual highest terrain.
        var origin=h.absolutePos(BlockPos.ZERO);int surface=origin.getY();
        for(int x=0;x<40;x++)for(int z=0;z<24;z++)surface=Math.max(surface,level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,origin.getX()+x,origin.getZ()+z));
        var raised=origin.atY(surface+1);var receiver=raised.offset(BOILER);
        h.assertTrue(receiver.getY()+3<level.getMaxBuildHeight(),"Disposable solar stage has no room above retained terrain");
        level.setBlockAndUpdate(receiver,ModBlocks.SOLAR_BOILER.get().defaultBlockState());
        var be=(MachineSolarBoilerBlockEntity)level.getBlockEntity(receiver);fluids(be).fill(new FluidStack(Fluids.WATER,100),EXECUTE);
        var mirrors=new ArrayList<MachineSolarMirrorsBlockEntity>();
        for(int i=0;i<13;i++){
            var at=raised.offset(MIRROR).offset(i%9,0,i/9);level.setBlockAndUpdate(at,ModBlocks.SOLAR_MIRRORS.get().defaultBlockState());
            var m=(MachineSolarMirrorsBlockEntity)level.getBlockEntity(at);h.assertTrue(m.setTargetBoiler(be.getBlockPos()),"Valid aimed mirror could not link");mirrors.add(m);
        }
        Runnable cleanup=()->{for(var m:mirrors)level.setBlockAndUpdate(m.getBlockPos(),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(receiver,Blocks.AIR.defaultBlockState());level.setDayTime(oldTime);level.setWeatherParameters(0,0,oldRain,oldThunder);};
        com.hbm_m.main.MainRegistry.LOGGER.info("HBM_SOLAR_SKY_FIXTURE mirrors=13 stageY={} receiverY={} actualOpenSky=true",raised.getY(),receiver.getY());
        h.runAfterDelay(40,()->{
            try{
                h.assertTrue(be.getHeatInput()==52&&be.getActiveMirrorCount()==13&&be.getThroughput()==1&&be.getSteamAmount()>0&&be.getWaterAmount()*100+be.getSteamAmount()==10_000,"Actual source heat/50-heat operation or water conservation failed: heat="+be.getHeatInput()+", mirrors="+be.getActiveMirrorCount()+", steam="+be.getSteamAmount()+", formed="+be.facilityReady()+", day="+level.isDay()+", time="+level.getDayTime()+", dark="+level.getSkyDarken()+", sky="+level.canSeeSky(mirrors.get(0).getBlockPos().above())+", light="+level.getBrightness(net.minecraft.world.level.LightLayer.SKY,mirrors.get(0).getBlockPos().above())+", mirrorActive="+mirrors.get(0).getHeatContribution()+", mirrorSky="+mirrors.get(0).hasSkyAccess()+", target="+mirrors.get(0).getTargetPos());
                MachineSolarBoilerBlockEntity.tick(level,be.getBlockPos(),be.getBlockState(),be);
                var saved=be.saveWithoutMetadata();
                for(var m:mirrors)MachineSolarMirrorsBlockEntity.tick(level,m.getBlockPos(),m.getBlockState(),m);
                MachineSolarBoilerBlockEntity.tick(level,be.getBlockPos(),be.getBlockState(),be);
                h.assertTrue(saved.equals(be.saveWithoutMetadata()),"Repeated same-tick calls replayed heat or thermal work");
                for(var m:mirrors)m.clearTarget();
            }catch(RuntimeException|Error failure){cleanup.run();throw failure;}
            h.runAfterDelay(3,()->{
                try{
                int water=be.getWaterAmount(),steam=be.getSteamAmount();
                h.assertTrue(be.getHeatInput()==0&&be.getActiveMirrorCount()==0&&be.getThroughput()==0,"Cleared links kept contributing anonymous neighborhood heat");
                for(var m:mirrors)m.setTargetBoiler(be.getBlockPos());level.setDayTime(18000);
                h.runAfterDelay(3,()->{
                    try{h.assertTrue(be.getWaterAmount()==water&&be.getSteamAmount()==steam&&!be.isActive()&&mirrors.stream().allMatch(m->m.getHeatContribution()==0),"Nighttime retained/replayed daytime heat or invented base sunlight");h.succeed();}
                    finally{cleanup.run();}
                });
                }catch(RuntimeException|Error failure){cleanup.run();throw failure;}
            });
        });
    }
}
