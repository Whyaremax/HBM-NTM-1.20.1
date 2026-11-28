package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData.Cell;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData.Incident;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData.Product;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.TickEvent;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** Disposable two-JVM test of a captured reaction after its controller vanished. */
final class WatzIncidentRestartFixture {
    private static final BlockPos CORE=new BlockPos(-1440,300,15),NEIGHBOR=CORE.south(),MARKER=new BlockPos(-1536,200,8);
    private static boolean verified;
    static void prepare(ServerLevel level){
        // Keep the entire reaction footprint genuinely absent. Loading one
        // boundary chunk and placing a nearby vanilla container can naturally
        // promote its neighbor through ordinary chunk-generation work, which
        // is not evidence that the reaction worker forced anything.
        level.getChunkAt(MARKER);
        if(level.hasChunkAt(CORE)||level.hasChunkAt(NEIGHBOR))throw new AssertionError("WATZ pending restart fixture was unexpectedly loaded");
        var queue=WatzIncidentSavedData.get(level);
        // A previous disposable run uses a different UUID. Real tombstones are
        // intentionally never removed just to make a replaying test pass.
        var id=UUID.randomUUID();
        var marker=new net.minecraft.nbt.CompoundTag();marker.putUUID("id",id);
        level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),2);
        var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)level.getBlockEntity(MARKER);
        var note=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER);note.setTag(marker);barrel.setItem(0,note);barrel.setChanged();
        if(!queue.register(new Incident(id,CORE,CORE.above(2),List.of(new Cell(CORE,Product.MUD,null),new Cell(NEIGHBOR,Product.MUD,null)),"waste_overflow")))
            throw new AssertionError("Pending WATZ restart journal was not registered");
        queue.process(level);
        if(!queue.isPending(id)||ExplosionService.get(level.getServer()).find(id).isPresent()||level.hasChunkAt(NEIGHBOR))
            throw new AssertionError("WATZ journal force-loaded or submitted effects before all captured cells existed");
    }
    static void recover(ServerLevel level){
        level.getChunkAt(MARKER);
        var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)level.getBlockEntity(MARKER);
        if(barrel==null||!barrel.getItem(0).hasTag()||!barrel.getItem(0).getTag().hasUUID("id"))throw new AssertionError("WATZ restart marker did not persist");
        var id=barrel.getItem(0).getTag().getUUID("id");var queue=WatzIncidentSavedData.get(level);
        if(!queue.isPending(id))throw new AssertionError("Controller-free pending WATZ incident did not deserialize");
        level.getChunkAt(CORE);level.getChunkAt(NEIGHBOR);
        // Reset only two explicit disposable product cells from earlier QA.
        if(level.getBlockEntity(CORE)!=null)throw new AssertionError("Fixture unexpectedly contains a live reactor controller");
        level.setBlock(CORE,Blocks.AIR.defaultBlockState(),2);level.setBlock(NEIGHBOR,Blocks.AIR.defaultBlockState(),2);verified=false;
        TickEvent.SERVER_POST.register(server->{
            if(verified||server!=level.getServer())return;
            queue.process(level);
            if(queue.isPending(id))return;
            if(!queue.isTerminal(id)||!level.getBlockState(CORE).is(ModBlocks.WATZ_MUD.get())||!level.getBlockState(NEIGHBOR).is(ModBlocks.WATZ_MUD.get()))
                throw new AssertionError("Recovered WATZ failure lost captured products or completion identity");
            verified=true;
            MainRegistry.LOGGER.info("HBM_WATZ_INCIDENT_RESTART_PASS controllerGone=true absentChunkDeferred=true savedCursor=true productsCommitted=true noReplay=true");
        });
    }
    static boolean isVerified(){return verified;}
}
