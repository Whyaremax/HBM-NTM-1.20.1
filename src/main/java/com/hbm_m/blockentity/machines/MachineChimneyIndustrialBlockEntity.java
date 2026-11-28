package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidReceiverMK2;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.AshCaptureMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Source industrial vent/capture, without the legacy global pollution side effects. */
public final class MachineChimneyIndustrialBlockEntity extends AshFacilityBlockEntity implements IFluidReceiverMK2 {
    public static final int MAX_ACCEPT_PER_CALL=AshCaptureMath.MAX_BATCH,ACTIVE_TICKS=20;
    private int version=1,onTicks,packetTicks;
    private long acceptedSmoke,capturedSmoke,ventedSmoke;
    public MachineChimneyIndustrialBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.CHIMNEY_INDUSTRIAL_BE.get(),pos,state,0);rebuildPortViews();}
    public static boolean acceptsType(Fluid fluid){return fluid==ModFluids.SMOKE.getSource()||fluid==ModFluids.SMOKE_LEADED.getSource()||fluid==ModFluids.SMOKE_POISON.getSource();}
    public boolean isCaptureStateValid(){return version==1&&acceptedSmoke>=0&&capturedSmoke>=0&&ventedSmoke>=0&&capturedSmoke<=Long.MAX_VALUE-ventedSmoke&&capturedSmoke+ventedSmoke==acceptedSmoke;}
    public int getOnTicks(){return onTicks;}public boolean isActive(){return onTicks>0;}
    public long getAcceptedSmoke(){return acceptedSmoke;}public long getCapturedSmoke(){return capturedSmoke;}public long getVentedSmoke(){return ventedSmoke;}
    /** Accepted mB, not remainder; simulation changes no persisted resources/counters. */
    public int acceptSmoke(Fluid fluid,int pressure,long amount,boolean simulate){
        if(level==null||level.isClientSide||!isFacilityReady()||!isCaptureStateValid()||pressure!=0||!acceptsType(fluid)||amount<=0||!level.hasChunkAt(worldPosition.below()))return 0;
        int accepted=(int)Math.min(Math.min(amount,MAX_ACCEPT_PER_CALL),Long.MAX_VALUE-acceptedSmoke);if(accepted<=0)return 0;
        var below=level.getBlockEntity(worldPosition.below());boolean capture=false;
        if(below instanceof MachineAshpitBlockEntity ashpit){accepted=ashpit.captureSmoke(accepted,simulate);capture=true;}
        else if(level.getBlockState(worldPosition.below()).is(ModBlocks.ASHPIT.get())||isMisalignedAshpit(below))return 0;
        // Source: without an ash drawer the stack still vents but recovers no
        // material. A present invalid/full drawer instead backpressures safely.
        if(accepted>0&&!simulate){acceptedSmoke+=accepted;if(capture)capturedSmoke+=accepted;else ventedSmoke+=accepted;onTicks=ACTIVE_TICKS;setChanged();}
        return accepted;
    }
    private boolean isMisalignedAshpit(@Nullable net.minecraft.world.level.block.entity.BlockEntity below){
        if(!(below instanceof UniversalMachinePartBlockEntity part)||part.getControllerPos()==null)return false;
        var owner=part.getControllerPos();return !level.hasChunkAt(owner)||level.getBlockEntity(owner) instanceof MachineAshpitBlockEntity||level.getBlockState(owner).is(ModBlocks.ASHPIT.get());
    }
    @Override public long getDemand(Fluid fluid,int pressure){return acceptSmoke(fluid,pressure,MAX_ACCEPT_PER_CALL,true);}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){return amount<=0?amount:amount-acceptSmoke(fluid,pressure,amount,false);}
    @Override public FluidTank[] getAllTanks(){return FluidTank.EMPTY_ARRAY;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return acceptsType(fluid)&&side!=null&&side.getAxis().isHorizontal()&&isFacilityReady();}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineChimneyIndustrialBlockEntity be){
        if(level.isClientSide){if(be.onTicks>0)be.onTicks--;return;}if(!be.isLoaded())return;
        if(be.isFacilityReady()&&level.getGameTime()%20==0)for(var fluid:new Fluid[]{ModFluids.SMOKE.getSource(),ModFluids.SMOKE_LEADED.getSource(),ModFluids.SMOKE_POISON.getSource()})for(var side:Direction.Plane.HORIZONTAL){var neighbor=pos.relative(side,2);if(level.hasChunkAt(neighbor))be.trySubscribe(fluid,level,neighbor,side);}
        if(be.onTicks>0)be.onTicks--;
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.telemetryDirty){be.telemetryDirty=false;be.sendUpdateToClient();}}
    }
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return false;}
    @Override protected boolean automationRole(PartRole role){return role==PartRole.FLUID_CONNECTOR;}
    @Override protected boolean partAllows(UniversalMachinePartBlockEntity part,@Nullable Direction side){return side==null||part.getAllowedFluidSides().contains(side);}
    @Override protected boolean coreAllows(@Nullable Direction side){return side==null;}
    @Override protected PortView newPortView(@Nullable UniversalMachinePartBlockEntity part){return new Smoke(part);}
    private final class Smoke extends PortView implements IFluidHandler {
        private final LazyOptional<IFluidHandler> capability=LazyOptional.of(()->this);
        Smoke(@Nullable UniversalMachinePartBlockEntity part){super(part);}
        @Override protected <T> LazyOptional<T> capability(Capability<T> type){return type==ForgeCapabilities.FLUID_HANDLER?capability.cast():LazyOptional.empty();}
        @Override protected void invalidate(){capability.invalidate();}
        @Override public int getTanks(){return 1;}@Override public FluidStack getFluidInTank(int tank){return FluidStack.EMPTY;}
        @Override public int getTankCapacity(int tank){return tank==0?MAX_ACCEPT_PER_CALL:0;}
        @Override public boolean isFluidValid(int tank,FluidStack fluid){return live()&&tank==0&&!fluid.isEmpty()&&!fluid.hasTag()&&getDemand(fluid.getFluid(),0)>0;}
        @Override public int fill(FluidStack fluid,FluidAction action){return !live()||fluid.isEmpty()||fluid.hasTag()?0:acceptSmoke(fluid.getFluid(),0,fluid.getAmount(),!action.execute());}
        @Override public FluidStack drain(FluidStack fluid,FluidAction action){return FluidStack.EMPTY;}@Override public FluidStack drain(int amount,FluidAction action){return FluidStack.EMPTY;}
    }
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.chimney_industrial");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return null;}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-1,0,-1),worldPosition.offset(2,23,2));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("chimneyVersion",version);tag.putLong("acceptedSmoke",acceptedSmoke);tag.putLong("capturedSmoke",capturedSmoke);tag.putLong("ventedSmoke",ventedSmoke);}
    @Override public void load(CompoundTag tag){loading=true;try{super.load(tag);energy=capacity=0;version=tag.contains("chimneyVersion")?tag.getInt("chimneyVersion"):1;
        if(tag.contains("chimneyVersion")&&!tag.contains("chimneyVersion",Tag.TAG_INT))version=-1;
        for(var key:new String[]{"acceptedSmoke","capturedSmoke","ventedSmoke"})if(tag.contains(key)&&!tag.contains(key,Tag.TAG_LONG))version=-1;
        acceptedSmoke=tag.getLong("acceptedSmoke");capturedSmoke=tag.getLong("capturedSmoke");ventedSmoke=tag.getLong("ventedSmoke");onTicks=0;refreshStructure();
    }finally{loading=false;}}
    @Override public CompoundTag getUpdateTag(){var tag=super.getUpdateTag();tag.putInt("onTicksDisplay",onTicks);return tag;}
    @Override public void handleUpdateTag(CompoundTag tag){super.handleUpdateTag(tag);onTicks=Math.max(0,Math.min(ACTIVE_TICKS,tag.getInt("onTicksDisplay")));}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet){if(level!=null&&level.isClientSide){var tag=com.hbm_m.platform.PlatformHooks.getItemTag(packet);if(tag!=null)handleUpdateTag(tag);}}
}

