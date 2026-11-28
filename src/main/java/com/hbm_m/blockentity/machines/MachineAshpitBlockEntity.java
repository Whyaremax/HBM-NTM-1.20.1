package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.AshpitMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.AshCaptureMath;
import com.hbm_m.recipe.SolidFuelHeaterFuel.AshKind;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Original five-slot ash drawer, with a bounded, atomic shared fly-ash/soot capture invoice. */
public final class MachineAshpitBlockEntity extends AshFacilityBlockEntity {
    public static final int SLOT_COUNT=5,DATA_COUNT=6,FLY_THRESHOLD=AshCaptureMath.FLY_THRESHOLD,SOOT_THRESHOLD=AshCaptureMath.SOOT_THRESHOLD;
    private int version=1,flyRemainder,sootRemainder,packetTicks,clientViewers;
    private long capturedSmoke;
    public static final int FUEL_ASH_THRESHOLD=2000;
    private final long[] fuelAshReceived=new long[3],fuelAshRemainder=new long[3],fuelAshItems=new long[3];
    private long fuelAshEpoch=Long.MIN_VALUE;
    private @Nullable Tag quarantinedFuelAsh;
    private final Set<UUID> viewers=new HashSet<>();
    private float door,previousDoor;
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){return switch(index){case 0->getPlayersUsing();case 1->isFull()?1:0;case 2->flyRemainder&65535;case 3->flyRemainder>>>16&65535;case 4->sootRemainder&65535;case 5->sootRemainder>>>16&65535;default->0;};}
        @Override public void set(int index,int value){}@Override public int getCount(){return DATA_COUNT;}
    };
    public MachineAshpitBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.ASHPIT_BE.get(),pos,state,SLOT_COUNT);rebuildPortViews();}
    public boolean isCaptureStateValid(){return version==1&&AshCaptureMath.validResidues(flyRemainder,sootRemainder);}
    public int getFlyRemainder(){return flyRemainder;}public int getSootRemainder(){return sootRemainder;}public long getCapturedSmoke(){return capturedSmoke;}
    public long getFuelAshReceived(AshKind kind){return fuelAshReceived[kind.ordinal()];}
    public long getFuelAshRemainder(AshKind kind){return fuelAshRemainder[kind.ordinal()];}
    public long getFuelAshItems(AshKind kind){return fuelAshItems[kind.ordinal()];}
    public boolean isFuelAshStateValid(){
        if(quarantinedFuelAsh!=null)return false;
        try{for(int i=0;i<3;i++)if(fuelAshReceived[i]<0||fuelAshRemainder[i]<0||fuelAshItems[i]<0||Math.addExact(fuelAshRemainder[i],Math.multiplyExact(fuelAshItems[i],FUEL_ASH_THRESHOLD))!=fuelAshReceived[i])return false;return true;}
        catch(ArithmeticException invalid){return false;}
    }
    /** Accepted baseTime units, not items. A full drawer retains credits rather than voiding fuel ash. */
    public long acceptFuelAsh(AshKind kind,long offered,boolean simulate){
        if(level==null||level.isClientSide||!isFacilityReady()||!isCaptureStateValid()||!isFuelAshStateValid()||kind==null||offered<=0)return 0;
        int i=kind.ordinal();if(offered>Long.MAX_VALUE-fuelAshReceived[i]||offered>Long.MAX_VALUE-fuelAshRemainder[i])return 0;
        if(!simulate){fuelAshReceived[i]+=offered;fuelAshRemainder[i]+=offered;setChanged();}return offered;
    }
    private void processFuelAsh(){
        if(!isFuelAshStateValid()||!isFacilityReady()||level.getGameTime()<0||level.getGameTime()<=fuelAshEpoch)return;
        fuelAshEpoch=level.getGameTime();
        for(var kind:AshKind.values()){
            int i=kind.ordinal();if(fuelAshRemainder[i]<FUEL_ASH_THRESHOLD)continue;
            var item=new ItemStack(switch(kind){case WOOD->ModItems.WOOD_ASH_POWDER.get();case COAL->ModItems.COAL_ASH_POWDER.get();case MISC->ModItems.MISC_ASH_POWDER.get();});
            for(int pass=0;pass<2;pass++){
                boolean made=false;
                for(int slot=0;slot<SLOT_COUNT;slot++){
                    var old=inventory.getStackInSlot(slot);if(pass==0?old.isEmpty()||!ItemStack.isSameItemSameTags(old,item):!old.isEmpty())continue;
                    if(old.getCount()>=item.getMaxStackSize())continue;
                    inventory.setStackInSlot(slot,item.copyWithCount(old.getCount()+1));fuelAshRemainder[i]-=FUEL_ASH_THRESHOLD;fuelAshItems[i]++;setChanged();made=true;break;
                }
                if(made)break;
            }
        }
    }
    public ContainerData getData(){return data;}
    public boolean isFull(){for(int slot=0;slot<SLOT_COUNT;slot++)if(!inventory.getStackInSlot(slot).isEmpty())return true;return false;}
    public int getPlayersUsing(){return level!=null&&level.isClientSide?clientViewers:viewers.size();}
    public float getDoorAngle(float partial){return previousDoor+(door-previousDoor)*partial;}
    public void startOpen(Player player){if(level!=null&&!level.isClientSide&&!player.isSpectator()&&viewers.add(player.getUUID())){setChanged();sendUpdateToClient();}}
    public void stopOpen(Player player){if(level!=null&&!level.isClientSide&&viewers.remove(player.getUUID())){setChanged();sendUpdateToClient();}}
    /** No calls consume credits/resources during demand or Forge simulation. */
    public int captureSmoke(long offered,boolean simulate){
        if(level==null||level.isClientSide||!isFacilityReady()||!isCaptureStateValid()||offered<=0)return 0;
        int low=0,high=(int)Math.min(AshCaptureMath.MAX_BATCH,offered);
        int flyRoom=0,sootRoom=0,empty=0;var fly=new ItemStack(ModItems.FLY_ASH_POWDER.get());var soot=new ItemStack(ModItems.SOOT_POWDER.get());
        for(int slot=0;slot<SLOT_COUNT;slot++){var stack=inventory.getStackInSlot(slot);if(stack.isEmpty())empty++;else if(ItemStack.isSameItemSameTags(stack,fly))flyRoom+=Math.max(0,fly.getMaxStackSize()-stack.getCount());else if(ItemStack.isSameItemSameTags(stack,soot))sootRoom+=Math.max(0,soot.getMaxStackSize()-stack.getCount());}
        while(low<high){int middle=low+(high-low+1)/2;var quote=AshCaptureMath.quote(flyRemainder,sootRemainder,middle);int flySlots=ceilSlots(Math.max(0,quote.flyItems()-flyRoom),fly.getMaxStackSize()),sootSlots=ceilSlots(Math.max(0,quote.sootItems()-sootRoom),soot.getMaxStackSize());if(flySlots+sootSlots<=empty)low=middle;else high=middle-1;}
        if(simulate||low<=0)return low;
        var quote=AshCaptureMath.quote(flyRemainder,sootRemainder,low);var next=new ItemStack[SLOT_COUNT];for(int slot=0;slot<SLOT_COUNT;slot++)next[slot]=inventory.getStackInSlot(slot).copy();
        place(next,fly,quote.flyItems());place(next,soot,quote.sootItems());
        flyRemainder=quote.flyRemainder();sootRemainder=quote.sootRemainder();capturedSmoke=saturatedAdd(capturedSmoke,low);
        for(int slot=0;slot<SLOT_COUNT;slot++)if(!ItemStack.matches(inventory.getStackInSlot(slot),next[slot]))inventory.setStackInSlot(slot,next[slot]);setChanged();return low;
    }
    private static int ceilSlots(int amount,int stackSize){return amount==0?0:(amount+stackSize-1)/stackSize;}
    private static void place(ItemStack[] slots,ItemStack item,int count){for(int pass=0;pass<2&&count>0;pass++)for(int slot=0;slot<slots.length&&count>0;slot++){var old=slots[slot];if(pass==0?old.isEmpty()||!ItemStack.isSameItemSameTags(old,item):!old.isEmpty())continue;int n=Math.min(count,Math.max(0,item.getMaxStackSize()-old.getCount()));if(n>0){slots[slot]=item.copyWithCount(old.getCount()+n);count-=n;}}if(count!=0)throw new IllegalStateException("Validated atomic ash invoice no longer fits");}
    private static long saturatedAdd(long current,long added){return current>Long.MAX_VALUE-added?Long.MAX_VALUE:current+added;}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineAshpitBlockEntity be){
        if(level.isClientSide){be.previousDoor=be.door;float step=be.door/10+3;be.door=Math.max(0,Math.min(135,be.door+(be.clientViewers>0?step:-step)));return;}
        if(!be.isLoaded())return;be.processFuelAsh();if(++be.packetTicks>=10){be.packetTicks=0;if(be.telemetryDirty){be.telemetryDirty=false;be.sendUpdateToClient();}}
    }
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return false;}
    @Override protected boolean automationRole(PartRole role){return role==PartRole.ITEM_OUTPUT;}
    @Override protected boolean partAllows(UniversalMachinePartBlockEntity part,@Nullable Direction side){return true;}
    @Override protected boolean coreAllows(@Nullable Direction side){return true;}
    @Override protected PortView newPortView(@Nullable UniversalMachinePartBlockEntity part){return new Items(part);}
    private final class Items extends PortView implements IItemHandler {
        private final LazyOptional<IItemHandler> capability=LazyOptional.of(()->this);
        Items(@Nullable UniversalMachinePartBlockEntity part){super(part);}
        @Override protected <T> LazyOptional<T> capability(Capability<T> type){return type==ForgeCapabilities.ITEM_HANDLER?capability.cast():LazyOptional.empty();}
        @Override protected void invalidate(){capability.invalidate();}
        @Override public int getSlots(){return SLOT_COUNT;}@Override public int getSlotLimit(int slot){return slot>=0&&slot<SLOT_COUNT?64:0;}
        @Override public ItemStack getStackInSlot(int slot){return live()&&slot>=0&&slot<SLOT_COUNT?inventory.getStackInSlot(slot).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return false;}@Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return live()&&slot>=0&&slot<SLOT_COUNT?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.ashpit");}@Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new AshpitMenu(id,inventory,this);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-1,0,-1),worldPosition.offset(2,1,2));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("ashpitVersion",version);tag.putInt("flyRemainder",flyRemainder);tag.putInt("sootRemainder",sootRemainder);tag.putLong("capturedSmoke",capturedSmoke);
        if(quarantinedFuelAsh!=null)tag.put("fuelAsh",quarantinedFuelAsh.copy());else{var fuel=new CompoundTag();fuel.putInt("version",1);fuel.putLong("lastEpoch",fuelAshEpoch);fuel.putLongArray("received",fuelAshReceived.clone());fuel.putLongArray("remainder",fuelAshRemainder.clone());fuel.putLongArray("items",fuelAshItems.clone());tag.put("fuelAsh",fuel);}}
    @Override public void load(CompoundTag tag){loading=true;try{super.load(tag);energy=capacity=0;version=tag.contains("ashpitVersion")?tag.getInt("ashpitVersion"):1;
        if(tag.contains("ashpitVersion")&&!tag.contains("ashpitVersion",Tag.TAG_INT)||tag.contains("flyRemainder")&&!tag.contains("flyRemainder",Tag.TAG_INT)||tag.contains("sootRemainder")&&!tag.contains("sootRemainder",Tag.TAG_INT))version=-1;
        flyRemainder=tag.getInt("flyRemainder");sootRemainder=tag.getInt("sootRemainder");capturedSmoke=Math.max(0,tag.getLong("capturedSmoke"));
        quarantinedFuelAsh=null;fuelAshEpoch=Long.MIN_VALUE;java.util.Arrays.fill(fuelAshReceived,0);java.util.Arrays.fill(fuelAshRemainder,0);java.util.Arrays.fill(fuelAshItems,0);
        if(tag.contains("fuelAsh")){
            var raw=tag.get("fuelAsh");boolean valid=raw instanceof CompoundTag fuel&&fuel.contains("version",Tag.TAG_INT)&&fuel.getInt("version")==1&&fuel.contains("lastEpoch",Tag.TAG_LONG)&&(fuel.getLong("lastEpoch")>=0||fuel.getLong("lastEpoch")==Long.MIN_VALUE);
            if(valid){var fuel=(CompoundTag)raw;for(var key:java.util.List.of("received","remainder","items"))if(!fuel.contains(key,Tag.TAG_LONG_ARRAY)||fuel.getLongArray(key).length!=3)valid=false;
                if(valid){System.arraycopy(fuel.getLongArray("received"),0,fuelAshReceived,0,3);System.arraycopy(fuel.getLongArray("remainder"),0,fuelAshRemainder,0,3);System.arraycopy(fuel.getLongArray("items"),0,fuelAshItems,0,3);fuelAshEpoch=fuel.getLong("lastEpoch");valid=isFuelAshStateValid();}}
            if(!valid)quarantinedFuelAsh=raw.copy();
        }
        refreshStructure();
    }finally{loading=false;}}
    @Override public CompoundTag getUpdateTag(){var tag=super.getUpdateTag();tag.putInt("playersUsingDisplay",viewers.size());return tag;}
    @Override public void handleUpdateTag(CompoundTag tag){super.handleUpdateTag(tag);clientViewers=Math.max(0,Math.min(128,tag.getInt("playersUsingDisplay")));}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet){if(level!=null&&level.isClientSide){var tag=com.hbm_m.platform.PlatformHooks.getItemTag(packet);if(tag!=null)handleUpdateTag(tag);}}
}

