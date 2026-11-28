package com.hbm_m.blockentity.machines.icf;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock.Kind;
import com.hbm_m.block.machines.icf.IcfLaserPartBlock;
import com.hbm_m.block.machines.icf.MachineIcfControllerBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.recipe.IcfLaserCapacity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

/** Original bounded sealed-cell laser. Stored HE is paid; optical output is a transient world-epoch event. */
public final class MachineIcfControllerBlockEntity extends BlockEntity implements IEnergyReceiver {
    private static final ThreadLocal<Integer> MUTATING=ThreadLocal.withInitial(()->0);
    private final Map<BlockPos,Kind> members=new LinkedHashMap<>();
    private List<BlockPos> chunks=List.of();
    private int version=1,generation,cellCount,emitterCount,capacitorCount,turbochargerCount,laserLength,packetTicks;
    private boolean capsLive=true,assembled,recoveryPaused,cachedReady,dirty;
    private Direction assemblyFacing=Direction.NORTH;
    private long energy,beamPower,clientCapacity,lastEpoch=Long.MIN_VALUE,checkedAt=Long.MIN_VALUE;
    private String assemblyError="unassembled";

    public MachineIcfControllerBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.ICF_CONTROLLER_BE.get(),pos,state);}
    public static boolean isMutating(){return MUTATING.get()>0;}
    private static void mutate(Runnable action){int before=MUTATING.get();MUTATING.set(before+1);try{action.run();}finally{MUTATING.set(before);}}
    public int capabilityGeneration(){return generation;}
    public Direction getFacing(){return getBlockState().getValue(MachineIcfControllerBlock.FACING);}
    public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    public boolean isAssembled(){return assembled;}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public long getLastIcfTick(){return lastEpoch;}
    public int getCellCount(){return cellCount;}public int getEmitterCount(){return emitterCount;}
    public int getCapacitorCount(){return capacitorCount;}public int getTurbochargerCount(){return turbochargerCount;}
    public int getLaserLength(){return laserLength;}public long getBeamPower(){return beamPower;}
    public Map<BlockPos,Kind> members(){return Map.copyOf(members);}
    public boolean ownsPosition(BlockPos pos,@Nullable Kind kind){return version==1&&assembled&&kind!=null&&members.get(pos)==kind;}
    public boolean acceptsPart(IcfLaserPartBlockEntity part,int born){
        return born==generation&&part.live()&&part.originalKind()==Kind.PORT&&worldPosition.equals(part.getControllerPos())
                &&ownsPosition(part.getBlockPos(),Kind.PORT)&&isFacilityReady();
    }
    public boolean isFacilityReady(){
        if(!isLoaded()||version!=1||!assembled)return false;
        if(level.isClientSide)return assembled;
        if(assemblyFacing!=getFacing()||members.isEmpty())return false;
        for(var chunk:chunks)if(!level.hasChunkAt(chunk)){checkedAt=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();
        if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){
            checkedAt=now;cachedReady=true;
            for(var entry:members.entrySet()){
                if(!(level.getBlockEntity(entry.getKey()) instanceof IcfLaserPartBlockEntity part)
                        ||!worldPosition.equals(part.getControllerPos())||part.originalKind()!=entry.getValue()
                        ||!level.getBlockState(entry.getKey()).is(ModBlocks.ICF_BLOCK.get())
                        ||level.getBlockState(entry.getKey()).getValue(IcfLaserPartBlock.PORT)!=(entry.getValue()==Kind.PORT)){cachedReady=false;break;}
            }
        }
        return cachedReady;
    }
    public boolean canUse(Player player){return isLoaded()&&!player.isSpectator()&&player.isAlive()&&player.level()==level&&player.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)<=64;}
    public Component status(){return Component.translatable("gui.hbm_m.icf_laser.status",Component.translatable("gui.hbm_m.icf_laser.state."+assemblyError),cellCount,emitterCount);}
    public boolean setRecoveryPaused(boolean pause){if(level==null||level.isClientSide||!pause&&version!=1)return false;recoveryPaused=pause;beamPower=0;laserLength=0;changed();sync();return true;}

    /** Source flood fill: casing terminates traversal; every exposed core face must be sealed. */
    public boolean assemble(){
        if(!(level instanceof ServerLevel server)||!isLoaded()||version!=1)return false;
        if(assembled){if(isFacilityReady())return true;disassemble(null);}
        var found=new LinkedHashMap<BlockPos,Kind>();var visited=new HashSet<BlockPos>();visited.add(worldPosition);
        var queue=new ArrayDeque<BlockPos>();queue.add(worldPosition.relative(getFacing().getOpposite()));
        while(!queue.isEmpty()){
            var at=queue.removeFirst();if(visited.contains(at))continue;
            if(found.size()>=IcfLaserCapacity.MAX_MEMBERS){assemblyError="too_large";changed();sync();return false;}
            if(server.isOutsideBuildHeight(at)||!server.hasChunkAt(at)){assemblyError="unloaded";changed();sync();return false;}
            Kind kind=IcfLaserComponentBlock.kind(server.getBlockState(at).getBlock());
            if(kind==null){assemblyError="unsealed";changed();sync();return false;}
            visited.add(at.immutable());found.put(at.immutable(),kind);
            if(kind!=Kind.CASING&&kind!=Kind.PORT)for(var direction:Direction.values())queue.add(at.relative(direction));
        }
        if(found.isEmpty()){assemblyError="empty";changed();sync();return false;}
        var counts=countComponents(found,getFacing());
        // Recheck the entire snapshot before changing any block, without generating or loading chunks.
        for(var entry:found.entrySet())if(!server.hasChunkAt(entry.getKey())||IcfLaserComponentBlock.kind(server.getBlockState(entry.getKey()).getBlock())!=entry.getValue())return false;
        generation++;members.clear();members.putAll(found);assemblyFacing=getFacing();
        cellCount=counts[0];emitterCount=counts[1];capacitorCount=counts[2];turbochargerCount=counts[3];
        boolean[] placed={true};
        mutate(()->{
            for(var entry:found.entrySet()){
                if(!server.setBlock(entry.getKey(),ModBlocks.ICF_BLOCK.get().defaultBlockState().setValue(IcfLaserPartBlock.PORT,entry.getValue()==Kind.PORT),3)
                        ||!(server.getBlockEntity(entry.getKey()) instanceof IcfLaserPartBlockEntity part)){placed[0]=false;break;}
                part.initialize(worldPosition,entry.getValue());
            }
        });
        if(!placed[0]){disassemble(null);assemblyError="commit_failed";return false;}
        chunks=memberChunks();assembled=true;checkedAt=Long.MIN_VALUE;assemblyError="assembled";changed();sync();IcfSimulationManager.register(this);return true;
    }
    private int[] countComponents(Map<BlockPos,Kind> found,Direction facing){
        var validCells=new HashSet<BlockPos>();
        for(int i=1;i<=found.size();i++){var pos=worldPosition.relative(facing.getOpposite(),i);if(found.get(pos)!=Kind.CELL)break;validCells.add(pos);}
        var emitters=adjacent(found,Kind.EMITTER,validCells);var capacitors=adjacent(found,Kind.CAPACITOR,emitters);
        var turbos=adjacent(found,Kind.TURBO,capacitors);
        return new int[]{validCells.size(),emitters.size(),capacitors.size(),turbos.size()};
    }
    private static Set<BlockPos> adjacent(Map<BlockPos,Kind> found,Kind wanted,Set<BlockPos> neighbors){
        var valid=new HashSet<BlockPos>();for(var entry:found.entrySet())if(entry.getValue()==wanted)
            for(var side:Direction.values())if(neighbors.contains(entry.getKey().relative(side))){valid.add(entry.getKey());break;}
        return valid;
    }
    private List<BlockPos> memberChunks(){var set=new LinkedHashSet<BlockPos>();for(var at:members.keySet())set.add(new BlockPos((at.getX()>>4)<<4,worldPosition.getY(),(at.getZ()>>4)<<4));return List.copyOf(set);}
    public void disassemble(@Nullable BlockPos removed){
        if(isMutating()||!(level instanceof ServerLevel server))return;
        var old=new LinkedHashMap<>(members);assembled=false;generation++;checkedAt=Long.MIN_VALUE;beamPower=0;laserLength=0;
        mutate(()->{for(var entry:old.entrySet())if(!entry.getKey().equals(removed)&&server.hasChunkAt(entry.getKey())
                &&server.getBlockEntity(entry.getKey()) instanceof IcfLaserPartBlockEntity part&&worldPosition.equals(part.getControllerPos())&&part.originalKind()==entry.getValue())
            server.setBlock(entry.getKey(),IcfLaserComponentBlock.block(entry.getValue()).defaultBlockState(),3);});
        members.clear();chunks=List.of();cellCount=emitterCount=capacitorCount=turbochargerCount=0;assemblyError="unassembled";changed();sync();
    }

    public long getLaserCapacity(){
        if(level!=null&&level.isClientSide)return clientCapacity;
        long cap=Math.max(1,Math.min(1_000_000_000L,ModClothConfig.get().icfCapacitorPower));
        long turbo=Math.max(1,Math.min(1_000_000_000L,ModClothConfig.get().icfTurboPower));
        try{return IcfLaserCapacity.calculate(capacitorCount,turbochargerCount,cap,turbo);}catch(IllegalArgumentException invalid){return 0;}
    }
    @Override public long getEnergyStored(){return isLoaded()?energy:0;}
    @Override public long getMaxEnergyStored(){return Math.max(energy,getLaserCapacity());}
    @Override public long getReceiveSpeed(){return isFacilityReady()&&!recoveryPaused?getLaserCapacity():0;}
    @Override public boolean canReceive(){return isFacilityReady()&&!recoveryPaused&&energy<getLaserCapacity();}
    @Override public long receiveEnergy(long offered,boolean simulate){
        if(offered<=0||level==null||level.isClientSide||!canReceive())return 0;
        long paid=Math.min(offered,getLaserCapacity()-energy);if(paid>0&&!simulate){energy+=paid;changed();}return paid;
    }
    @Override public void setEnergyStored(long value){if(level!=null&&!level.isClientSide){energy=Math.max(0,Math.min(IcfLaserCapacity.MAX_BUFFER,value));changed();}}
    @Override public Priority getPriority(){return Priority.NORMAL;}
    /** Only actual owned PORT blocks expose electricity; this is not a one-block FE laser. */
    @Override public boolean canConnectEnergy(Direction side){return false;}
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,@Nullable Direction side){
        if(cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return LazyOptional.empty();
        return super.getCapability(cap,side);
    }

    public void fireIcfLaser(long epoch){
        if(!(level instanceof ServerLevel server)||epoch!=server.getGameTime()||epoch<=lastEpoch||!isLoaded())return;
        lastEpoch=epoch;
        // The replay fence is disk state even when paused or unpowered. Mark
        // the chunk dirty without dirtying unchanged client telemetry packets.
        setChanged();
        if(beamPower!=0||laserLength!=0)changed();beamPower=0;laserLength=0;
        if(!isFacilityReady()||recoveryPaused||version!=1)return;
        long available=getLaserCapacity(),paid=Math.min(energy,available);if(paid<=0)return;
        energy-=paid;beamPower=paid;changed();var facing=getFacing();
        for(int distance=1;distance<50;distance++){
            var at=worldPosition.relative(facing,distance);
            if(server.isOutsideBuildHeight(at)||!server.hasChunkAt(at))break;
            laserLength=distance;var state=server.getBlockState(at);var reactor=reactorAt(server,at);
            if(reactor!=null){reactor.receiveIcfLaser(paid,available,epoch);break;}
            if(!state.isAir()){
                if(ModClothConfig.get().enableIcfLaserBlockDamage&&state.getBlock().getExplosionResistance()<6000)server.destroyBlock(at,false);
                break;
            }
        }
        if(laserLength>0&&ModClothConfig.get().enableIcfLaserEntityDamage&&ModClothConfig.get().enableHotHazard){
            var end=worldPosition.relative(facing,laserLength);
            var box=new AABB(Math.min(worldPosition.getX(),end.getX())+.2,worldPosition.getY()+.2,Math.min(worldPosition.getZ(),end.getZ())+.2,
                    Math.max(worldPosition.getX(),end.getX())+.8,worldPosition.getY()+.8,Math.max(worldPosition.getZ(),end.getZ())+.8);
            for(var entity:server.getEntities((Entity)null,box)){entity.hurt(server.damageSources().inFire(),50);entity.setSecondsOnFire(5);}
        }
    }
    private static @Nullable MachineIcfBlockEntity reactorAt(ServerLevel level,BlockPos hit){
        var be=level.getBlockEntity(hit);
        if(be instanceof MachineIcfBlockEntity reactor)return reactor.isFacilityReady()?reactor:null;
        if(be instanceof IcfComponentBlockEntity part){var owner=part.getControllerPos();
            if(owner!=null&&level.hasChunkAt(owner)&&level.getBlockEntity(owner) instanceof MachineIcfBlockEntity reactor&&reactor.isFacilityReady())return reactor;
        }
        return null;
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineIcfControllerBlockEntity be){
        if(level.isClientSide||!be.isLoaded())return;IcfSimulationManager.register(be);
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.dirty){be.dirty=false;be.sync();}}
    }
    private void changed(){dirty=true;setChanged();}
    private void sync(){if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    @Override public void onLoad(){super.onLoad();if(level instanceof ServerLevel)IcfSimulationManager.register(this);}
    @Override public void invalidateCaps(){capsLive=false;generation++;beamPower=0;laserLength=0;super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();capsLive=true;generation++;}
    @Override public void onChunkUnloaded(){invalidateCaps();IcfSimulationManager.unregister(this);super.onChunkUnloaded();}
    @Override public void setRemoved(){IcfSimulationManager.unregister(this);super.setRemoved();}
    @Override protected void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);tag.putInt("icfLaserVersion",version);tag.putLong("energy",energy);tag.putLong("lastEpoch",lastEpoch);
        tag.putBoolean("assembled",assembled);tag.putBoolean("recoveryPaused",recoveryPaused);tag.putString("assemblyFacing",assemblyFacing.getName());
        var list=new ListTag();for(var entry:members.entrySet()){var row=new CompoundTag();row.putLong("pos",entry.getKey().asLong());row.putString("kind",entry.getValue().name());list.add(row);}tag.put("members",list);
    }
    @Override public void load(CompoundTag tag){
        super.load(tag);version=tag.contains("icfLaserVersion")?tag.getInt("icfLaserVersion"):1;
        energy=Math.max(0,Math.min(IcfLaserCapacity.MAX_BUFFER,tag.getLong("energy")));lastEpoch=tag.contains("lastEpoch")?tag.getLong("lastEpoch"):Long.MIN_VALUE;
        assembled=tag.getBoolean("assembled");recoveryPaused=tag.getBoolean("recoveryPaused")||version!=1;
        var facing=Direction.byName(tag.getString("assemblyFacing"));assemblyFacing=facing!=null&&facing.getAxis().isHorizontal()?facing:Direction.NORTH;
        members.clear();var list=tag.getList("members",Tag.TAG_COMPOUND);boolean valid=list.size()<=IcfLaserCapacity.MAX_MEMBERS;
        for(int i=0;valid&&i<list.size();i++){
            var row=list.getCompound(i);var pos=BlockPos.of(row.getLong("pos"));Kind kind;
            try{kind=Kind.valueOf(row.getString("kind"));}catch(IllegalArgumentException invalid){valid=false;break;}
            if(pos.equals(worldPosition)||Math.abs((long)pos.getX()-worldPosition.getX())+Math.abs((long)pos.getY()-worldPosition.getY())+Math.abs((long)pos.getZ()-worldPosition.getZ())>1024||members.put(pos,kind)!=null)valid=false;
        }
        if(!valid){version=-1;assembled=false;recoveryPaused=true;members.clear();}
        var counts=countComponents(members,assemblyFacing);cellCount=counts[0];emitterCount=counts[1];capacitorCount=counts[2];turbochargerCount=counts[3];
        chunks=memberChunks();beamPower=0;laserLength=0;checkedAt=Long.MIN_VALUE;assemblyError=assembled?"assembled":"unassembled";
    }
    public CompoundTag portableState(){var tag=new CompoundTag();tag.putInt("icfLaserVersion",version);tag.putLong("energy",energy);tag.putBoolean("recoveryPaused",true);return tag;}
    @Override public CompoundTag getUpdateTag(){
        var tag=new CompoundTag();tag.putLong("energy",energy);tag.putLong("capacity",getLaserCapacity());tag.putLong("beamPower",beamPower);
        tag.putInt("length",laserLength);tag.putInt("cells",cellCount);tag.putInt("emitters",emitterCount);tag.putInt("capacitors",capacitorCount);tag.putInt("turbos",turbochargerCount);
        tag.putBoolean("assembled",assembled);tag.putBoolean("paused",recoveryPaused);tag.putString("error",assemblyError);return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag){
        if(level!=null&&!level.isClientSide)return;energy=Math.max(0,Math.min(IcfLaserCapacity.MAX_BUFFER,tag.getLong("energy")));
        beamPower=Math.max(0,Math.min(IcfLaserCapacity.MAX_BUFFER,tag.getLong("beamPower")));laserLength=Math.max(0,Math.min(49,tag.getInt("length")));
        clientCapacity=Math.max(0,Math.min(IcfLaserCapacity.MAX_BUFFER,tag.getLong("capacity")));
        cellCount=Math.max(0,Math.min(1023,tag.getInt("cells")));emitterCount=Math.max(0,Math.min(1023,tag.getInt("emitters")));
        capacitorCount=Math.max(0,Math.min(1023,tag.getInt("capacitors")));turbochargerCount=Math.max(0,Math.min(1023,tag.getInt("turbos")));
        assembled=tag.getBoolean("assembled");recoveryPaused=tag.getBoolean("paused");assemblyError=tag.getString("error");
    }
    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet){var tag=com.hbm_m.platform.PlatformHooks.getItemTag(packet);if(tag!=null)handleUpdateTag(tag);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-50,0,-50),worldPosition.offset(51,1,51));}
}
