package com.hbm_m.blockentity.machines.watz;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.WatzComponentBlock;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.radiation.ChunkRadiationManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/** Versioned, loaded-only reaction-product journal with one shared server work budget. */
@Mod.EventBusSubscriber(modid=RefStrings.MODID)
public final class WatzIncidentSavedData extends SavedData {
    public static final int VERSION=1,MAX_CELLS=258;
    private static final String NAME="hbm_watz_incidents";
    private static final ResourceLocation PAYLOAD=ResourceLocation.fromNamespaceAndPath("hbm_m","reactor/watz_overflow");
    private static final Map<MinecraftServer,Budget> BUDGETS=new WeakHashMap<>();
    public enum Product{AIR,MUD,DETACH}
    public record Cell(BlockPos position,Product product,@Nullable BlockState expected){
        public Cell{if(position==null||product==null)throw new IllegalArgumentException("Incomplete WATZ product cell");position=position.immutable();}
    }
    public record Incident(UUID id,BlockPos controller,BlockPos center,List<Cell> cells,String cause){
        public Incident{
            if(id==null||controller==null||center==null||cells==null||cells.isEmpty()||cells.size()>MAX_CELLS
                    ||!("waste_overflow".equals(cause)||"unsafe_dismantle".equals(cause)))throw new IllegalArgumentException("Invalid WATZ incident");
            controller=controller.immutable();center=center.immutable();cells=List.copyOf(cells);
            if(center.getX()!=controller.getX()||center.getZ()!=controller.getZ()||center.getY()<controller.getY()||center.getY()>controller.getY()+5)
                throw new IllegalArgumentException("WATZ effect center outside captured reactor");
            Set<BlockPos> seen=new HashSet<>();
            for(var cell:cells){
                var pos=cell.position();
                if(Math.abs((long)pos.getX()-controller.getX())>3||Math.abs((long)pos.getZ()-controller.getZ())>3
                        ||pos.getY()<controller.getY()||pos.getY()>controller.getY()+5)
                    throw new IllegalArgumentException("WATZ product outside captured7x7x6 envelope");
                if(!seen.add(pos))throw new IllegalArgumentException("Duplicate WATZ aftermath position");
            }
        }
        public List<BlockPos> requiredChunks(){
            var chunks=new LinkedHashSet<BlockPos>();chunks.add(chunk(controller));for(var cell:cells)chunks.add(chunk(cell.position()));return List.copyOf(chunks);
        }
    }
    private static final class Entry{
        final Incident incident;final List<BlockPos> chunks;int checks,cursor;boolean effects,radiation;
        Entry(Incident incident){this.incident=incident;chunks=incident.requiredChunks();}
    }
    private static final class Budget{
        int tick=Integer.MIN_VALUE,checks,writes,entries,effects,dimension;
        void refresh(MinecraftServer server){if(tick==server.getTickCount())return;tick=server.getTickCount();int work=Math.max(1,Math.min(4096,ModClothConfig.get().watzIncidentWorkBudget));checks=writes=entries=work;effects=Math.max(1,work/64);}
    }
    private final Map<UUID,Entry> pending=new LinkedHashMap<>();
    private final LinkedHashSet<UUID> schedule=new LinkedHashSet<>(),finished=new LinkedHashSet<>();
    private final Set<UUID> cancelled=new HashSet<>();
    private final Map<BlockPos,UUID> owners=new HashMap<>();
    private final Map<Long,Set<UUID>> chunkOwners=new HashMap<>();
    private void index(Entry entry){for(var pos:entry.chunks)chunkOwners.computeIfAbsent(chunkKey(pos),ignored->new LinkedHashSet<>()).add(entry.incident.id());}
    private void unindex(Entry entry){for(var pos:entry.chunks){long key=chunkKey(pos);var ids=chunkOwners.get(key);if(ids!=null){ids.remove(entry.incident.id());if(ids.isEmpty())chunkOwners.remove(key);}}}
    private static long chunkKey(BlockPos pos){return net.minecraft.world.level.ChunkPos.asLong(pos.getX()>>4,pos.getZ()>>4);}
    public static WatzIncidentSavedData get(ServerLevel level){return level.getDataStorage().computeIfAbsent(WatzIncidentSavedData::load,WatzIncidentSavedData::new,NAME);}
    public static @Nullable WatzIncidentSavedData getIfPresent(ServerLevel level){return level.getDataStorage().get(WatzIncidentSavedData::load,NAME);}
    public boolean isPending(UUID id){return pending.containsKey(id);}
    public boolean isTerminal(UUID id){return finished.contains(id);}
    public boolean isCancelled(UUID id){return cancelled.contains(id);}
    public boolean hasPendingController(BlockPos controller){return owners.containsKey(controller);}
    public @Nullable UUID forController(BlockPos controller){return owners.get(controller);}
    public int pendingCount(){return pending.size();}
    public record View(UUID id,BlockPos center,BlockPos controller,String cause,int processedPositions,int totalPositions,int requiredChunkCount,boolean effectsSubmitted){}
    public List<View> pendingViews(){return pending.values().stream().map(entry->new View(entry.incident.id(),entry.incident.center(),entry.incident.controller(),entry.incident.cause(),entry.cursor,entry.incident.cells().size(),entry.chunks.size(),entry.effects)).toList();}
    public boolean register(Incident incident){
        if(isTerminal(incident.id())||isPending(incident.id())||owners.containsKey(incident.controller()))return false;
        var entry=new Entry(incident);pending.put(incident.id(),entry);index(entry);owners.put(incident.controller(),incident.id());schedule.add(incident.id());setDirty();return true;
    }
    public boolean cancel(UUID id){
        var entry=pending.remove(id);if(entry==null)return false;
        unindex(entry);
        owners.remove(entry.incident.controller(),id);schedule.remove(id);finished.add(id);cancelled.add(id);setDirty();return true;
    }
    public void process(ServerLevel level){
        var budget=BUDGETS.computeIfAbsent(level.getServer(),ignored->new Budget());budget.refresh(level.getServer());
        int attempts=Math.min(budget.entries,schedule.size());
        for(int i=0;i<attempts&&budget.entries>0;i++){
            var it=schedule.iterator();UUID id=it.next();it.remove();budget.entries--;
            var entry=pending.get(id);if(entry==null)continue;processEntry(level,entry,budget);
            if(pending.containsKey(id))schedule.add(id);
        }
    }
    private void processEntry(ServerLevel level,Entry entry,Budget budget){
        while(entry.checks<entry.chunks.size()){
            if(budget.checks<=0)return;budget.checks--;
            if(!level.hasChunkAt(entry.chunks.get(entry.checks))){entry.checks=0;return;}entry.checks++;
        }
        var incident=entry.incident;
        if(!entry.effects){
            if(budget.effects<=0)return;budget.effects--;entry.effects=true;setDirty();
            if(level.getBlockEntity(incident.controller()) instanceof MachineWatzPowerplantBlockEntity reactor)reactor.consumeForFailure(incident.id());
            // Shared entity/effect definitions; terrain is the exact captured
            // reactor wreck below, not an unrelated nuclear sphere/crater.
            ExplosionService.get(level.getServer()).enqueueScenarioWithId(incident.id(),level,PAYLOAD,incident.center(),7,false,false,false,false,0,false,true,true,BombEffectProfile.STANDARD);
            level.playSound(null,incident.center(),com.hbm_m.sound.ModSounds.RBMK_EXPLOSION.get(),SoundSource.BLOCKS,50F,1F);
        }
        while(entry.cursor<incident.cells().size()){
            if(budget.checks<=0||budget.writes<=0)return;budget.checks--;
            var cell=incident.cells().get(entry.cursor);
            if(!level.hasChunkAt(cell.position())){entry.checks=0;return;}
            budget.writes--;commitCell(level,incident,cell);entry.cursor++;setDirty();
        }
        if(!entry.radiation){
            entry.radiation=true;setDirty();var config=ModClothConfig.get();
            if(config.enableRadiation&&config.enableNuclearRadiation)ChunkRadiationManager.incrementRad(level,incident.center().getX(),incident.center().getY(),incident.center().getZ(),1000);
        }
        pending.remove(incident.id());unindex(entry);schedule.remove(incident.id());owners.remove(incident.controller(),incident.id());finished.add(incident.id());setDirty();
    }
    private static void commitCell(ServerLevel level,Incident incident,Cell cell){
        var pos=cell.position();var current=level.getBlockState(pos);var be=level.getBlockEntity(pos);
        if(current.is(ModBlocks.WATZ_MUD.get()))return; // Never recreate a source from a replayed flowing cell.
        boolean own=be instanceof WatzComponentBlockEntity part&&incident.controller().equals(part.getControllerPos());
        boolean controller=pos.equals(incident.controller())&&be instanceof MachineWatzPowerplantBlockEntity reactor&&incident.id().equals(reactor.getFailureId());
        // Other live reactor segments are not debris above this incident.
        if(be instanceof MachineWatzPowerplantBlockEntity&&!controller)return;
        if(be instanceof WatzComponentBlockEntity part&&part.getControllerPos()!=null&&!own)return;
        boolean snapshot=cell.expected()!=null&&current.equals(cell.expected());
        if(cell.product()==Product.AIR){
            if(own||snapshot||current.is(ModBlocks.WATZ_PUMP.get()))WatzAssembly.mutate(()->level.setBlock(pos,Blocks.AIR.defaultBlockState(),3));
        }else if(cell.product()==Product.MUD){
            if(own||controller||current.isAir()||snapshot&&current.is(ModBlocks.WATZ_POWERPLANT.get()))
                WatzAssembly.mutate(()->level.setBlock(pos,ModBlocks.WATZ_MUD.get().defaultBlockState(),3));
        }else if(own){((WatzComponentBlockEntity)be).detachForFailure(incident.id());}
    }
    private static BlockPos chunk(BlockPos pos){return new BlockPos((pos.getX()>>4)<<4,0,(pos.getZ()>>4)<<4);}
    @SubscribeEvent public static void unloaded(ChunkEvent.Unload event){
        if(!(event.getLevel() instanceof ServerLevel level))return;var data=getIfPresent(level);if(data==null)return;
        // Only incidents indexed to this chunk are invalidated, not every
        // pending reactor in a busy world.
        var ids=data.chunkOwners.get(event.getChunk().getPos().toLong());
        if(ids!=null)for(var id:ids){var entry=data.pending.get(id);if(entry!=null)entry.checks=0;}
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;var server=ServerLifecycleHooks.getCurrentServer();if(server==null)return;
        var levels=new ArrayList<ServerLevel>();for(var level:server.getAllLevels()){var data=getIfPresent(level);if(data!=null&&data.pendingCount()>0)levels.add(level);}
        if(levels.isEmpty())return;var budget=BUDGETS.computeIfAbsent(server,ignored->new Budget());budget.refresh(server);
        int start=Math.floorMod(budget.dimension++,levels.size());for(int i=0;i<levels.size();i++)getIfPresent(levels.get((start+i)%levels.size())).process(levels.get((start+i)%levels.size()));
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){BUDGETS.remove(event.getServer());}
    @Override public CompoundTag save(CompoundTag tag){
        tag.putInt("version",VERSION);var entries=new ListTag();
        for(var entry:pending.values()){
            var incident=entry.incident;var saved=new CompoundTag();saved.putUUID("id",incident.id());saved.putLong("controller",incident.controller().asLong());saved.putLong("center",incident.center().asLong());saved.putString("cause",incident.cause());
            saved.putInt("cursor",entry.cursor);saved.putBoolean("effects",entry.effects);saved.putBoolean("radiation",entry.radiation);var cells=new ListTag();
            for(var cell:incident.cells()){
                var value=new CompoundTag();value.putLong("pos",cell.position().asLong());value.putString("product",cell.product().name());
                if(cell.expected()!=null)value.put("expected",NbtUtils.writeBlockState(cell.expected()));cells.add(value);
            }
            saved.put("cells",cells);entries.add(saved);
        }
        tag.put("pending",entries);var terminals=new ListTag();for(UUID id:finished){var terminal=new CompoundTag();terminal.putUUID("id",id);terminal.putBoolean("cancelled",cancelled.contains(id));terminals.add(terminal);}tag.put("finished",terminals);return tag;
    }
    public static WatzIncidentSavedData load(CompoundTag tag){
        if(tag.getInt("version")!=VERSION)throw new IllegalArgumentException("Unsupported WATZ incident journal version");
        var result=new WatzIncidentSavedData();var entries=tag.getList("pending",Tag.TAG_COMPOUND);var terminals=tag.getList("finished",Tag.TAG_COMPOUND);
        if(entries.size()>65_536||terminals.size()>1_048_576)throw new IllegalArgumentException("Oversized WATZ incident journal");
        for(int i=0;i<terminals.size();i++){
            var saved=terminals.getCompound(i);if(!saved.hasUUID("id")||!result.finished.add(saved.getUUID("id")))throw new IllegalArgumentException("Invalid/duplicate WATZ terminal UUID");
            if(saved.getBoolean("cancelled"))result.cancelled.add(saved.getUUID("id"));
        }
        long total=0;
        for(int i=0;i<entries.size();i++){
            var saved=entries.getCompound(i);var raw=saved.getList("cells",Tag.TAG_COMPOUND);total+=raw.size();
            if(!saved.hasUUID("id")||!saved.contains("controller",Tag.TAG_LONG)||!saved.contains("center",Tag.TAG_LONG)||raw.isEmpty()||raw.size()>MAX_CELLS||total>1_048_576)throw new IllegalArgumentException("Malformed WATZ pending incident");
            var cells=new ArrayList<Cell>();
            for(int j=0;j<raw.size();j++){
                var value=raw.getCompound(j);if(!value.contains("pos",Tag.TAG_LONG)||!value.contains("product",Tag.TAG_STRING))throw new IllegalArgumentException("Incomplete WATZ product cell");
                cells.add(new Cell(BlockPos.of(value.getLong("pos")),Product.valueOf(value.getString("product")),value.contains("expected",Tag.TAG_COMPOUND)?NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),value.getCompound("expected")):null));
            }
            var incident=new Incident(saved.getUUID("id"),BlockPos.of(saved.getLong("controller")),BlockPos.of(saved.getLong("center")),cells,saved.getString("cause"));
            var entry=new Entry(incident);entry.cursor=saved.getInt("cursor");entry.effects=saved.getBoolean("effects");entry.radiation=saved.getBoolean("radiation");
            if(result.finished.contains(incident.id())||result.pending.containsKey(incident.id())||result.owners.containsKey(incident.controller())||entry.cursor<0||entry.cursor>cells.size()
                    ||entry.cursor>0&&!entry.effects||entry.radiation&&entry.cursor!=cells.size())throw new IllegalArgumentException("Conflicting/invalid WATZ incident cursor");
            result.pending.put(incident.id(),entry);result.index(entry);result.schedule.add(incident.id());result.owners.put(incident.controller(),incident.id());
        }
        return result;
    }
}
