package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCrackingTowerBlock;
import com.hbm_m.blockentity.machines.MachineCrackingTowerBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.CrackingRecipes;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CrackerGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static MachineCrackingTowerBlockEntity build(GameTestHelper h,BlockPos pos,Direction facing){h.setBlock(pos,ModBlocks.CRACKING_TOWER.get().defaultBlockState().setValue(MachineCrackingTowerBlock.FACING,facing));var be=(MachineCrackingTowerBlockEntity)h.getBlockEntity(pos);h.assertTrue(be.isFacilityReady(),"Actual368-cell compound cracker did not form");return be;}
    private static void tick(MachineCrackingTowerBlockEntity be){MachineCrackingTowerBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static IFluidHandler fluid(MachineCrackingTowerBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static void feed(GameTestHelper h,MachineCrackingTowerBlockEntity be,int input,int steam){var handler=fluid(be);h.assertTrue(handler.fill(new FluidStack(be.getSelectedFluid(),input),EXECUTE)==input&&handler.fill(new FluidStack(ModFluids.STEAM.getSource(),steam),EXECUTE)==steam,"Actual cracker rejected finite source feed/steam");}
    @GameTest(template="fusion_facility",batch="cracker")
    public static void allTwelveOriginalRowsConsumeFiniteActualSteamAndProduceEveryDeclaredCoproduct(GameTestHelper h){
        h.assertTrue(CrackingRecipes.all().size()==12,"Original cracking catalog lost rows");var machines=new ArrayList<MachineCrackingTowerBlockEntity>();int i=0;
        for(var row:CrackingRecipes.all()){var be=build(h,new BlockPos(8+(i%4)*14,1,8+(i/4)*14),Direction.NORTH);i++;h.assertTrue(be.setSelectedFluid(row.input()),"Bound source row cannot be selected: "+row.id());feed(h,be,100,200);machines.add(be);}
        h.runAfterDelay(6,()->{for(var be:machines){var row=be.getCurrentRecipe();var tanks=be.getAllTanks();h.assertTrue(tanks[0].isEmpty()&&tanks[1].isEmpty()&&tanks[2].getStoredFluid()==row.left()&&tanks[2].getFill()==row.leftAmount()&&tanks[3].getFill()==row.rightAmount()&&(row.rightAmount()==0||tanks[3].getStoredFluid()==row.right())&&tanks[4].getStoredFluid()==ModFluids.SPENTSTEAM.getSource()&&tanks[4].getFill()==2,"Actual finite cracking invoice differs: "+row.id());h.assertTrue(be.getEnergyStored()==0&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent()&&!be.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR).isPresent(),"Passive source cracking acquired fake electrical processing");}h.succeed();});
    }
    @GameTest(template="fusion_facility",batch="cracker")
    public static void onlyTwoBatchesPerWorldEpochAndFreshInstanceReloadCannotReplayTheSameEpoch(GameTestHelper h){
        var be=build(h,new BlockPos(12,1,12),Direction.NORTH);be.setRecoveryPaused(true);feedWhilePaused(h,be,400,800);be.setRecoveryPaused(false);var restored=build(h,new BlockPos(28,1,12),Direction.NORTH);var checked=new AtomicBoolean();
        h.onEachTick(()->{if(checked.get()||h.getLevel().getGameTime()%5!=0)return;checked.set(true);tick(be);for(int n=0;n<20;n++)tick(be);
            h.assertTrue(be.getAllTanks()[0].getFill()==200&&be.getAllTanks()[1].getFill()==400&&be.getAllTanks()[2].getFill()==160&&be.getAllTanks()[3].getFill()==40&&be.getAllTanks()[4].getFill()==4,"Duplicate callbacks exceeded two real source batches");
            var saved=be.saveWithoutMetadata();restored.load(saved);for(int n=0;n<20;n++)tick(restored);h.assertTrue(restored.getAllTanks()[0].getFill()==200&&restored.getAllTanks()[4].getFill()==4&&restored.getLastProcessingEpoch()==be.getLastProcessingEpoch(),"Fresh-instance load replayed the persisted processing epoch");
            h.runAfterDelay(6,()->{h.assertTrue(be.getAllTanks()[0].isEmpty()&&restored.getAllTanks()[0].isEmpty()&&be.getAllTanks()[4].getFill()==8&&restored.getAllTanks()[4].getFill()==8&&saved.getInt("tank0_amount")==200&&saved.getInt("tank4_amount")==4,"Next distinct epoch failed exact remaining two batches or mutated the old disk snapshot");h.succeed();});
        });
    }
    private static void feedWhilePaused(GameTestHelper h,MachineCrackingTowerBlockEntity be,int input,int steam){be.setRecoveryPaused(false);feed(h,be,input,steam);be.setRecoveryPaused(true);}
    @GameTest(template="fusion_facility",batch="cracker")
    public static void eachFullOrWrongCoproductAtomicallyBackpressuresAllInputsAndRecoveryNeverRetypesThem(GameTestHelper h){
        var machines=new ArrayList<MachineCrackingTowerBlockEntity>();
        for(int i=0;i<3;i++){var be=build(h,new BlockPos(10+i*16,1,12),Direction.NORTH);feed(h,be,100,200);var tank=be.getAllTanks()[i+2];tank.fillNativeMb(tank.getTankType(),0,tank.getCapacityMb());machines.add(be);}
        h.runAfterDelay(6,()->{for(var be:machines){h.assertTrue(be.getAllTanks()[0].getFill()==100&&be.getAllTanks()[1].getFill()==200&&!be.setSelectedFluid(ModFluids.WOODOIL.getSource()),"One full coproduct consumed feed or a recipe change erased retained contents");var handler=fluid(be);h.assertTrue(handler.drain(new FluidStack(be.getSelectedFluid(),100),EXECUTE).isEmpty(),"Normal output automation extracted unpaid input");be.setRecoveryPaused(true);var saved=be.saveWithoutMetadata();h.assertTrue(handler.drain(new FluidStack(be.getSelectedFluid(),100),SIMULATE).getAmount()==100&&saved.equals(be.saveWithoutMetadata()),"Recovery SIMULATE consumed input or altered source epoch");h.assertTrue(handler.drain(new FluidStack(be.getSelectedFluid(),100),EXECUTE).getAmount()==100&&handler.drain(new FluidStack(ModFluids.STEAM.getSource(),200),EXECUTE).getAmount()==200,"Explicit recovery trapped paid source feed/steam");for(int n=0;n<5;n++)handler.drain(Integer.MAX_VALUE,EXECUTE);h.assertTrue(be.setSelectedFluid(ModFluids.KEROSENE.getSource()),"Fully recovered empty tanks cannot select the source single-output recipe");}
            var wrong=machines.get(0);var saved=wrong.saveWithoutMetadata();saved.putString("tank2_type","minecraft:lava");saved.putInt("tank2_amount",10);wrong.load(saved);wrong.setRecoveryPaused(false);feed(h,wrong,100,200);
            h.runAfterDelay(5,()->{h.assertTrue(wrong.getAllTanks()[0].getFill()==100&&wrong.getAllTanks()[1].getFill()==200&&wrong.getAllTanks()[2].getStoredFluid()==Fluids.LAVA&&wrong.getAllTanks()[2].getFill()==10,"Recipe setup relabeled/voided retained incompatible fluid");h.succeed();});
        });
    }
    @GameTest(template="fusion_facility",batch="cracker")
    public static void allFourOrientationsKeepAbsoluteCompoundCellsAndExactlyEightOutwardFluidPorts(GameTestHelper h){
        int index=0;for(var face:Direction.Plane.HORIZONTAL){var be=build(h,new BlockPos(12+(index%2)*24,1,12+(index/2)*24),face);index++;var block=(MachineCrackingTowerBlock)be.getBlockState().getBlock();var helper=block.getStructureHelper();h.assertTrue(helper.getStructureMap().size()==367&&be.getConnectionPositions().size()==8&&block.getOffset()==3,"Absolute source368cells/eightports/offset3 changed");
            h.assertTrue(helper.getStructureMap().containsKey(new BlockPos(0,14,-1))&&!helper.getStructureMap().containsKey(new BlockPos(0,14,2)),"Upper tower was independently recentered instead of retaining original absolute position");
            int ports=0;for(var local:helper.getStructureMap().keySet()){var at=helper.getRotatedPos(be.getBlockPos(),local,face);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);if(part.getPartRole()==PartRole.FLUID_CONNECTOR){ports++;var connection=be.getConnectionPositions().stream().filter(point->point.position().equals(at)).findFirst().orElseThrow();h.assertTrue(part.getAllowedFluidSides().equals(java.util.Set.of(connection.side()))&&be.isValidFluidPart(part)&&part.getCapability(ForgeCapabilities.FLUID_HANDLER,connection.side()).isPresent()&&!part.getCapability(ForgeCapabilities.FLUID_HANDLER,connection.side().getOpposite()).isPresent()&&!part.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Actual rotated fluid port exposes wrong faces or energy");}else h.assertTrue(!be.isValidFluidPart(part)&&!part.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(),"Opaque casing became an unmarked fluid port");}
            h.assertTrue(ports==8&&!be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent()&&!be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).isPresent(),"Controller facade gained extra physical fluid ports");
        }h.succeed();
    }
    @GameTest(template="fusion_facility",batch="cracker")
    public static void stalePartViewsWrongPressureFutureSchemaAndUnloadedTopologyCannotCreateFreeCracking(GameTestHelper h)throws Exception{
        var be=build(h,new BlockPos(12,1,12),Direction.NORTH);var connection=be.getConnectionPositions().get(0);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(connection.position());var old=part.getCapability(ForgeCapabilities.FLUID_HANDLER,connection.side()).orElseThrow(AssertionError::new);var saved=be.saveWithoutMetadata();
        h.assertTrue(old.fill(new FluidStack(ModFluids.BITUMEN.getSource(),100),SIMULATE)==100&&saved.equals(be.saveWithoutMetadata()),"Physical port simulation changed actual stored source materials");part.invalidateCaps();part.reviveCaps();h.assertTrue(old.fill(new FluidStack(ModFluids.BITUMEN.getSource(),100),EXECUTE)==0,"Captured old physical port revived after invalidation");var current=part.getCapability(ForgeCapabilities.FLUID_HANDLER,connection.side()).orElseThrow(AssertionError::new);h.assertTrue(current.fill(new FluidStack(ModFluids.BITUMEN.getSource(),100),EXECUTE)==100,"Current physical port failed to revive");
        var compressed=be.saveWithoutMetadata();compressed.putShort("tank0_p",(short)1);be.load(compressed);h.assertTrue(fluid(be).getFluidInTank(0).isEmpty()&&fluid(be).fill(new FluidStack(ModFluids.BITUMEN.getSource(),100),EXECUTE)==0,"Forge input laundered retained positive-pressure source fluid");be.setRecoveryPaused(true);h.assertTrue(fluid(be).drain(100,EXECUTE).isEmpty()&&be.getFluidAvailable(ModFluids.BITUMEN.getSource(),1)==100,"Pressure recovery advertised compressed feed as raw Forge fluid");be.useUpFluid(ModFluids.BITUMEN.getSource(),1,100);
        h.assertTrue(be.setSelectedFluid(ModFluids.BITUMEN.getSource())&&be.getAllTanks()[0].getPressure()==0&&be.setRecoveryPaused(false)&&fluid(be).fill(new FluidStack(ModFluids.BITUMEN.getSource(),100),EXECUTE)==100,"Fully recovered empty feed remained permanently stuck at obsolete pressure");
        var future=be.saveWithoutMetadata();future.putInt("crackerVersion",99);future.putLong("energy",Long.MAX_VALUE);future.putLong("capacity",Long.MAX_VALUE);be.load(future);h.assertTrue(!be.isProcessingStateValid()&&be.getEnergyStored()==0&&be.getMaxEnergyStored()==0&&fluid(be).fill(new FluidStack(ModFluids.STEAM.getSource(),200),EXECUTE)==0&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Future schema accepted fresh resources or invented stored FE");
        be.load(saved);h.assertTrue(be.isFacilityReady(),"Fresh restored source facility did not revalidate before boundary probe");var field=MachineCrackingTowerBlockEntity.class.getDeclaredField("chunks");field.setAccessible(true);var chunks=field.get(be);var far=new BlockPos(22001120,200,-22001120);h.assertTrue(!h.getLevel().hasChunkAt(far),"No-force boundary probe already loaded");
        try{var replacement=new ArrayList<BlockPos>((java.util.List<BlockPos>)chunks);replacement.add(far);field.set(be,java.util.List.copyOf(replacement));h.assertTrue(be.getDemand(ModFluids.BITUMEN.getSource(),0)==0&&!be.isValidFluidPart(part)&&fluid(be).fill(new FluidStack(ModFluids.BITUMEN.getSource(),100),EXECUTE)==0&&!h.getLevel().hasChunkAt(far),"Unloaded required topology forced terrain or accepted new fluids");}finally{field.set(be,chunks);}h.succeed();
    }
    @GameTest(template="fusion_facility",batch="cracker")
    public static void publishedCounterStubMigratesToAnEmptyPassiveMachineAndPortableFluidsHaveNoBankedEpoch(GameTestHelper h){
        var be=build(h,new BlockPos(12,1,12),Direction.NORTH);var old=new net.minecraft.nbt.CompoundTag();old.putBoolean("active",true);old.putInt("progress",199);old.putInt("max_progress",200);old.putLong("energy",1000000);old.putLong("capacity",1000000);be.load(old);
        h.assertTrue(be.isProcessingStateValid()&&be.getEnergyStored()==0&&be.getMaxEnergyStored()==0&&be.getProgress()<5,"Published inactive counter stub became paid progress or real energy");feed(h,be,100,200);be.setRecoveryPaused(true);var portable=be.portableState();var next=build(h,new BlockPos(28,1,12),Direction.NORTH);next.load(portable);
        h.assertTrue(next.getAllTanks()[0].getFill()==100&&next.getAllTanks()[1].getFill()==200&&next.getLastProcessingEpoch()==Long.MIN_VALUE&&next.isRecoveryPaused()&&portable.getLong("energy")==0,"Portable finite fluids lost mass or carried a cross-world epoch stall/credit");h.succeed();
    }
    @GameTest(template="fusion_facility",batch="cracker")
    public static void actualHeldIdentifierSelectsThroughPhysicalPartsButCannotRetypeFilledTanksOrBypassPlayerAuthority(GameTestHelper h){
        var be=build(h,new BlockPos(12,1,12),Direction.NORTH);var level=h.getLevel();var player=net.minecraftforge.common.util.FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(java.util.UUID.fromString("c013e8a0-3927-4348-b004-d5aeff361044"),"[hbm-cracker-id]"));player.getInventory().clearContent();var previousMenu=player.containerMenu;
        try{
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setShiftKeyDown(false);var pos=be.getBlockPos();player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()-5.5);var held=new net.minecraft.world.item.ItemStack(com.hbm_m.item.ModItems.FLUID_IDENTIFIER.get());player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,held);
            com.hbm_m.item.liquids.FluidIdentifierItem.setType(held,ModFluids.WOODOIL.getSource(),true);var connection=be.getConnectionPositions().get(0);var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(connection.position()),connection.side(),connection.position(),false);
            var used=level.getBlockState(connection.position()).use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            h.assertTrue(used.consumesAction()&&be.getSelectedFluid()==ModFluids.WOODOIL.getSource()&&held.getCount()==1,"Actual identifier interaction through a source physical part did not select its known feed");feed(h,be,50,100);var snapshot=be.saveWithoutMetadata();
            com.hbm_m.item.liquids.FluidIdentifierItem.setType(held,ModFluids.BIOGAS.getSource(),true);level.getBlockState(connection.position()).use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(snapshot.equals(be.saveWithoutMetadata()),"Held identifier relabeled or erased filled feed/steam/output buffers");
            be.setRecoveryPaused(true);fluid(be).drain(new FluidStack(ModFluids.WOODOIL.getSource(),50),EXECUTE);fluid(be).drain(new FluidStack(ModFluids.STEAM.getSource(),100),EXECUTE);com.hbm_m.item.liquids.FluidIdentifierItem.setType(held,Fluids.WATER,true);snapshot=be.saveWithoutMetadata();level.getBlockState(connection.position()).use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(snapshot.equals(be.saveWithoutMetadata()),"Unsupported identifier fluid bypassed the real twelve-row allowlist");
            var upper=pos.offset(0,14,-1);player.setPos(upper.getX()+.5,upper.getY(),upper.getZ()-3.5);com.hbm_m.item.liquids.FluidIdentifierItem.setType(held,ModFluids.BIOGAS.getSource(),true);var upperHit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(upper),Direction.NORTH,upper,false);
            h.assertTrue(be.canPlayerAccess(player)&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>64&&level.getBlockState(upper).use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,upperHit).consumesAction()&&be.getSelectedFluid()==ModFluids.BIOGAS.getSource(),"Player next to an actual upper original tower part could not use the source identifier");
            player.containerMenu=new com.hbm_m.inventory.menu.MachineCrackingTowerMenu(77,player.getInventory(),be);h.assertTrue(player.containerMenu.stillValid(player),"Actual upper-part GUI access still used an invalid core-only radius");com.hbm_m.item.liquids.FluidIdentifierItem.setType(held,ModFluids.WOODOIL.getSource(),true);snapshot=be.saveWithoutMetadata();
            player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);player.containerMenu=new com.hbm_m.inventory.menu.MachineCrackingTowerMenu(78,player.getInventory(),be);level.getBlockState(upper).use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,upperHit);h.assertTrue(!be.canPlayerAccess(player)&&!com.hbm_m.network.CrackingTowerControlC2SPacket.apply(player,pos,net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(ModFluids.WOODOIL.getSource()),false)&&!com.hbm_m.network.CrackingTowerControlC2SPacket.apply(player,pos,null,false)&&snapshot.equals(be.saveWithoutMetadata()),"Spectator mutated selection/recovery through the actual held tool or authenticated GUI packet");
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(pos.getX()+40,pos.getY(),pos.getZ());level.getBlockState(connection.position()).use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(snapshot.equals(be.saveWithoutMetadata()),"Remote player bypassed held-identifier reach authority");
        }finally{player.containerMenu=previousMenu;player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setShiftKeyDown(false);player.getInventory().clearContent();}h.succeed();
    }
}
