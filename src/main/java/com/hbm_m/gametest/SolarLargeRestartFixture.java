package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.mojang.authlib.GameProfile;
import dev.architectury.event.events.common.TickEvent;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;

/** Opt-in disposable-world fixture: real disk persistence, real tool/link, no synthetic reflector heat. */
final class SolarLargeRestartFixture {
    private static final BlockPos LARGE=new BlockPos(-1120,200,8), BOILER=new BlockPos(-1200,218,8),
            MIRROR=new BlockPos(-1194,200,8), TOOL_BARREL=MIRROR.east(4);
    private static final GameProfile TOOL_USER=new GameProfile(UUID.fromString("5879d36f-febd-4736-9e38-c455c9555081"),"[hbm-solar]");
    private static boolean verified;
    private static int actualTicks;
    private static long checkedAt=Long.MIN_VALUE;

    private static void load(ServerLevel level,BlockPos center){
        // Explicit test-driver loads, never machine production forcing. These
        // coordinates belong only to the disposable restart smoke world.
        for(int x:new int[]{-4,0,4})for(int z:new int[]{-4,0,4})level.getChunkAt(center.offset(x,0,z));
    }
    private static void clear(ServerLevel level,BlockPos center){
        load(level,center);level.setBlockAndUpdate(center,Blocks.AIR.defaultBlockState());
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int y=0;y<=3;y++)
            level.setBlockAndUpdate(center.offset(x,y,z),Blocks.AIR.defaultBlockState());
    }
    static void prepare(ServerLevel level){
        clear(level,LARGE);clear(level,BOILER);
        load(level,MIRROR);load(level,TOOL_BARREL);
        level.setBlockAndUpdate(MIRROR,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(TOOL_BARREL,Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(LARGE,ModBlocks.MACHINE_LARGE_TURBINE.get().defaultBlockState());
        if(!(level.getBlockEntity(LARGE) instanceof MachineLargeTurbineBlockEntity turbine)||!turbine.isFacilityReady())
            throw new AssertionError("Large-turbine restart fixture did not form its original physical body");
        turbine.getTanks()[0].fillMb(ModFluids.STEAM.getSource(),1000);
        MachineLargeTurbineBlockEntity.tick(level,LARGE,turbine.getBlockState(),turbine);
        assertLarge(turbine,800,2,400);turbine.setChanged();

        level.setBlockAndUpdate(BOILER,ModBlocks.SOLAR_BOILER.get().defaultBlockState());
        level.setBlockAndUpdate(MIRROR,ModBlocks.SOLAR_MIRRORS.get().defaultBlockState());
        if(!(level.getBlockEntity(BOILER) instanceof MachineSolarBoilerBlockEntity boiler)||!boiler.facilityReady()
                ||!(level.getBlockEntity(MIRROR) instanceof MachineSolarMirrorsBlockEntity mirror))
            throw new AssertionError("Solar restart fixture did not form the real boiler and reflector");
        boiler.getTanks()[0].fillMb(Fluids.WATER,123);boiler.getTanks()[1].fillMb(ModFluids.STEAM.getSource(),200);
        // Exercise the actual item workflow through a physical top part, then
        // persist that same selected tool in a normal vanilla container.
        var player=FakePlayerFactory.get(level,TOOL_USER);
        var previousItem=player.getMainHandItem();var previousPosition=player.position();boolean previousSneaking=player.isShiftKeyDown();
        var tool=new ItemStack(ModItems.MIRROR_TOOL.get());
        try{
            player.setShiftKeyDown(false);player.setItemInHand(InteractionHand.MAIN_HAND,tool);
            player.setPos(BOILER.getX()+.5,BOILER.getY()+3,BOILER.getZ()+.5);useTool(player,BOILER.above(2));
            player.setPos(MIRROR.getX()+.5,MIRROR.getY()+1,MIRROR.getZ()+.5);useTool(player,MIRROR);
            assertToolAndTarget(level,tool,mirror);
            level.setBlockAndUpdate(TOOL_BARREL,Blocks.BARREL.defaultBlockState());
            if(!(level.getBlockEntity(TOOL_BARREL) instanceof BarrelBlockEntity barrel))throw new AssertionError("Selected solar tool storage was not created");
            barrel.setItem(0,tool.copy());barrel.setChanged();
        }finally{
            player.setItemInHand(InteractionHand.MAIN_HAND,previousItem);player.setShiftKeyDown(previousSneaking);
            player.setPos(previousPosition.x,previousPosition.y,previousPosition.z);
        }
        // One real reflector can contribute at most4, less than the50 needed
        // for any operation. Shutdown timing/daylight therefore cannot consume
        // these saved buffers, even if the chunks happen to remain ticking.
        MachineSolarMirrorsBlockEntity.tick(level,MIRROR,mirror.getBlockState(),mirror);
        MachineSolarBoilerBlockEntity.tick(level,BOILER,boiler.getBlockState(),boiler);
        assertSolar(boiler);boiler.setChanged();mirror.setChanged();
    }
    private static void useTool(net.minecraftforge.common.util.FakePlayer player,BlockPos clicked){
        var hit=new BlockHitResult(Vec3.atCenterOf(clicked),Direction.UP,clicked,false);
        if(!player.getMainHandItem().getItem().useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction())
            throw new AssertionError("Production MirrorTool.useOn did not handle a real solar fixture block");
    }
    private static void assertToolAndTarget(ServerLevel level,ItemStack tool,MachineSolarMirrorsBlockEntity mirror){
        if(!tool.is(ModItems.MIRROR_TOOL.get())||tool.getCount()!=1||!tool.hasTag()
                ||!tool.getTag().contains("SolarTarget")||tool.getTag().getLong("SolarTarget")!=BOILER.above().asLong()
                ||!level.dimension().location().toString().equals(tool.getTag().getString("SolarDimension"))
                ||!BOILER.above().equals(mirror.getTargetPos())||!BOILER.equals(mirror.getBoilerPos()))
            throw new AssertionError("Solar real tool selection/link identity or dimension did not survive");
    }
    private static void assertLarge(MachineLargeTurbineBlockEntity turbine,int input,int output,long energy){
        if(!turbine.isFacilityReady()||turbine.getTanks()[0].getCapacityMb()!=512_000||turbine.getTanks()[1].getCapacityMb()!=10_240_000
                ||turbine.getMaxEnergyStored()!=100_000_000||turbine.getTanks()[0].getTankType()!=ModFluids.STEAM.getSource()
                ||turbine.getTanks()[1].getTankType()!=ModFluids.SPENTSTEAM.getSource()
                ||turbine.getTanks()[0].getFill()!=input||turbine.getTanks()[1].getFill()!=output||turbine.getEnergyStored()!=energy)
            throw new AssertionError("Large turbine lost/duplicated saved stages, physical structure or persistent electrical buffer: input="+turbine.getTanks()[0].getFill()+", output="+turbine.getTanks()[1].getFill()+", HE="+turbine.getEnergyStored());
    }
    private static void assertSolar(MachineSolarBoilerBlockEntity boiler){
        if(!boiler.facilityReady()||boiler.getWaterCapacity()!=16_000||boiler.getSteamCapacity()!=1_600_000
                ||boiler.getWaterAmount()!=123||boiler.getSteamAmount()!=200
                ||boiler.getTanks()[0].getTankType()!=Fluids.WATER||boiler.getTanks()[1].getTankType()!=ModFluids.STEAM.getSource()
                ||boiler.getHeatInput()<0||boiler.getHeatInput()>4||boiler.getActiveMirrorCount()>1||boiler.getThroughput()!=0)
            throw new AssertionError("Solar restart fixture lost a stored fluid stage or invented base/accumulating reflector heat");
        if(boiler.getDemand(Fluids.WATER,0)!=15_877||boiler.getFluidAvailable(ModFluids.STEAM.getSource(),0)!=200)
            throw new AssertionError("Reloaded solar native-fluid ports do not reflect the actual retained buffers");
    }
    static void recover(ServerLevel level){
        for(var pos:new BlockPos[]{LARGE,BOILER,MIRROR,TOOL_BARREL})load(level,pos);
        if(!(level.getBlockEntity(LARGE) instanceof MachineLargeTurbineBlockEntity turbine))throw new AssertionError("Large turbine did not deserialize from disk");
        assertLarge(turbine,800,2,400);
        for(int tick=0;tick<20;tick++)MachineLargeTurbineBlockEntity.tick(level,LARGE,turbine.getBlockState(),turbine);
        assertLarge(turbine,0,10,2000);
        for(int tick=0;tick<20;tick++)MachineLargeTurbineBlockEntity.tick(level,LARGE,turbine.getBlockState(),turbine);
        assertLarge(turbine,0,10,2000);
        if(!(level.getBlockEntity(BOILER) instanceof MachineSolarBoilerBlockEntity boiler)
                ||!(level.getBlockEntity(MIRROR) instanceof MachineSolarMirrorsBlockEntity mirror)
                ||!(level.getBlockEntity(TOOL_BARREL) instanceof BarrelBlockEntity barrel))
            throw new AssertionError("Solar boiler, aimed reflector or real selected tool container did not deserialize");
        assertSolar(boiler);assertToolAndTarget(level,barrel.getItem(0),mirror);
        verified=false;actualTicks=0;checkedAt=Long.MIN_VALUE;
        TickEvent.SERVER_POST.register(server->{
            if(verified||server!=level.getServer()||checkedAt==level.getGameTime())return;
            checkedAt=level.getGameTime();
            // Explicit test-driver calls ensure these loaded (not force-ticketed)
            // chunks get exercised even if they are outside entity-ticking range.
            for(var pos:new BlockPos[]{LARGE,BOILER,MIRROR,TOOL_BARREL})if(!level.hasChunkAt(pos))
                throw new AssertionError("Restart solar fixture unloaded before its five real-tick observations");
            if(!(level.getBlockEntity(BOILER) instanceof MachineSolarBoilerBlockEntity liveBoiler)
                    ||!(level.getBlockEntity(MIRROR) instanceof MachineSolarMirrorsBlockEntity liveMirror)
                    ||!(level.getBlockEntity(LARGE) instanceof MachineLargeTurbineBlockEntity liveTurbine)
                    ||!(level.getBlockEntity(TOOL_BARREL) instanceof BarrelBlockEntity liveBarrel))
                throw new AssertionError("Restart solar fixture disappeared before real-tick verification");
            MachineSolarMirrorsBlockEntity.tick(level,MIRROR,liveMirror.getBlockState(),liveMirror);
            MachineSolarBoilerBlockEntity.tick(level,BOILER,liveBoiler.getBlockState(),liveBoiler);
            assertSolar(liveBoiler);assertToolAndTarget(level,liveBarrel.getItem(0),liveMirror);assertLarge(liveTurbine,0,10,2000);
            if(++actualTicks>=5){
                verified=true;
                MainRegistry.LOGGER.info("HBM_SOLAR_LARGE_RESTART_PASS largePartial800and2and400=true largeFinal10and2000=true originalCapacities=true retainedSolar123and200=true aimedMirror=true realToolNbt=true fiveActualTicks=true noFreeBaseHeat=true noReplay=true");
            }
        });
    }
    static boolean isVerified(){return verified;}
}
