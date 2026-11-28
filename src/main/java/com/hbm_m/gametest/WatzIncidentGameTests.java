package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData.Cell;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData.Incident;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData.Product;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.WatzMudFluid;
import com.hbm_m.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Crash recovery, immutable products and visible world-fluid behavior, not registry-only acceptance. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class WatzIncidentGameTests {
    @GameTest(template="empty",batch="watz_incident")
    public static void absentChunksNeverForceLoadAndAdminCancellationPersists(GameTestHelper h) throws Exception {
        var level=h.getLevel();var queue=WatzIncidentSavedData.get(level);var id=UUID.randomUUID();
        var far=new BlockPos(-22_000_000,180,22_000_000);var core=far;
        var incident=new Incident(id,core,core,List.of(new Cell(far,Product.MUD,null)),"waste_overflow");
        var service=ExplosionService.get(level.getServer());
        try{
            h.assertTrue(queue.register(incident)&&!queue.register(incident),"WATZ duplicate identity accepted");
            queue.process(level);
            h.assertTrue(queue.isPending(id)&&!level.hasChunkAt(far)&&service.find(id).isEmpty(),"Deferred WATZ failure force-loaded terrain or submitted effects early");
            var dispatcher=level.getServer().getCommands().getDispatcher();var admin=level.getServer().createCommandSourceStack().withSuppressedOutput();
            h.assertTrue(dispatcher.execute("hbm radiation jobs list",admin)>0,"WATZ journal is invisible to recovery commands");
            try{dispatcher.execute("hbm radiation jobs cancel "+id,admin.withPermission(0));throw new AssertionError("WATZ cancellation lacks permission-level2 protection");}
            catch(com.mojang.brigadier.exceptions.CommandSyntaxException expected){}
            h.assertTrue(queue.isPending(id)&&dispatcher.execute("hbm radiation jobs cancel "+id,admin)==1,"Admin cancellation failed");
            var restored=WatzIncidentSavedData.load(queue.save(new CompoundTag()));
            h.assertTrue(restored.isCancelled(id)&&!restored.register(incident)&&!level.hasChunkAt(far),"Cancelled WATZ replayed or loaded absent chunks");h.succeed();
        }finally{queue.cancel(id);service.cancel(id);}
    }
    @GameTest(template="pwr_vessel",batch="watz_incident",timeoutTicks=100)
    public static void removedControllerProductsResumeAcrossSaveAndObeyOneServerBudget(GameTestHelper h){
        var level=h.getLevel();var config=ModClothConfig.get();int previous=config.watzIncidentWorkBudget;config.watzIncidentWorkBudget=16;
        var queue=new WatzIncidentSavedData();var id=UUID.randomUUID();var core=h.absolutePos(new BlockPos(3,1,3));
        var cells=new ArrayList<Cell>();for(int x=0;x<4;x++)for(int z=0;z<4;z++){
            var pos=core.offset(x,0,z);level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);cells.add(new Cell(pos,Product.MUD,null));
        }
        queue.register(new Incident(id,core,core,cells,"waste_overflow"));
        // A restart can lose the controller but not the captured, paid reaction.
        var restored=WatzIncidentSavedData.load(queue.save(new CompoundTag()));
        h.runAfterDelay(1,()->{try{
            restored.process(level);int cursor=restored.pendingViews().get(0).processedPositions();
            h.assertTrue(cursor>0&&cursor<16,"Journal ignored its combined check/write budget");
            restored.process(level);h.assertTrue(restored.pendingViews().get(0).processedPositions()==cursor,"Calling a second journal worker bypassed the per-server tick budget");
            var next=WatzIncidentSavedData.load(restored.save(new CompoundTag()));
            h.runAfterDelay(1,()->{
                try{
                    next.process(level);h.assertTrue(next.isTerminal(id)&&!next.isPending(id),"Reloaded WATZ cursor did not finish");
                    for(var cell:cells)h.assertTrue(level.getBlockState(cell.position()).is(ModBlocks.WATZ_MUD.get()),"Captured mud product missing after controller removal");
                    h.assertTrue(!next.register(new Incident(id,core,core,cells,"waste_overflow")),"Completed failure replayed");
                    var saved=next.save(new CompoundTag());h.assertTrue(WatzIncidentSavedData.load(saved).isTerminal(id),"Completion tombstone lost");h.succeed();
                }finally{config.watzIncidentWorkBudget=previous;ExplosionService.get(level.getServer()).cancel(id);}
            });
        }catch(Throwable error){config.watzIncidentWorkBudget=previous;ExplosionService.get(level.getServer()).cancel(id);throw error;}});
    }
    @GameTest(template="empty",batch="watz_incident")
    public static void corruptAndDuplicateJournalStateFailsClosed(GameTestHelper h){
        var id=UUID.randomUUID();var pos=h.absolutePos(new BlockPos(2,1,2));
        try{new Incident(id,pos,pos,List.of(new Cell(pos,Product.MUD,null),new Cell(pos,Product.AIR,null)),"waste_overflow");throw new AssertionError("Duplicate cell accepted");}catch(IllegalArgumentException expected){}
        var queue=new WatzIncidentSavedData();queue.register(new Incident(id,pos,pos,List.of(new Cell(pos,Product.MUD,null)),"waste_overflow"));
        var tag=queue.save(new CompoundTag());tag.putInt("version",99);
        try{WatzIncidentSavedData.load(tag);throw new AssertionError("Future journal schema accepted");}catch(IllegalArgumentException expected){}
        tag=queue.save(new CompoundTag());tag.getList("pending",10).getCompound(0).putInt("cursor",1);
        try{WatzIncidentSavedData.load(tag);throw new AssertionError("Product cursor without effect commit accepted");}catch(IllegalArgumentException expected){}
        h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="watz_mud")
    public static void mudIsRealNonRenewableFluidWithBucketCleanupAndLocalCorrosionToggle(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(5,2,5));
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){level.getChunkAt(pos.offset(x,0,z));level.setBlock(pos.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);}
        level.setBlock(pos,ModBlocks.WATZ_MUD.get().defaultBlockState(),3);var fluid=level.getFluidState(pos);
        h.assertTrue(fluid.isSource()&&fluid.getType()==ModFluids.WATZ.getSource()&&WatzMudFluid.surroundingsLoaded(level,pos),"Mud has no actual world fluid");
        ((WatzMudFluid.Source)fluid.getType()).tick(level,pos,fluid);
        h.assertTrue(level.getFluidState(pos.east()).getType().isSame(ModFluids.WATZ.getSource())&&!level.getFluidState(pos.east()).isSource(),"Mud did not flow as nonrenewable viscous fluid");
        h.assertTrue(ModFluids.WATZ.getSource().getBucket()==ModItems.WATZ_MUD_BUCKET.get()&&new ItemStack(ModItems.WATZ_MUD_BUCKET.get()).getCraftingRemainingItem().is(Items.BUCKET),"Mud lacks real bucket/remainder");
        var block=(com.hbm_m.block.generic.WatzMudBlock)ModBlocks.WATZ_MUD.get();var config=ModClothConfig.get();boolean previous=config.watzMudCorrosion;
        try{
            level.setBlock(pos.north(),Blocks.OAK_PLANKS.defaultBlockState(),2);config.watzMudCorrosion=false;block.randomTick(level.getBlockState(pos),level,pos,level.random);
            h.assertTrue(level.getBlockState(pos.north()).is(Blocks.OAK_PLANKS),"Disabled corrosion still ate construction");
            config.watzMudCorrosion=true;block.randomTick(level.getBlockState(pos),level,pos,level.random);h.assertTrue(level.getBlockState(pos.north()).isAir(),"Visible mud did not corrode adjacent source wooden material");
            var recovered=((BucketPickup)block).pickupBlock(level,pos,level.getBlockState(pos));
            h.assertTrue(recovered.is(ModItems.WATZ_MUD_BUCKET.get())&&level.getFluidState(pos).isEmpty(),"Mud source cannot be recovered without editing world files");h.succeed();
        }finally{config.watzMudCorrosion=previous;}
    }
}
