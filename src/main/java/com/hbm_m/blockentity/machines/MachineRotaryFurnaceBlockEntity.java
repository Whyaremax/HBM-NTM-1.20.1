package com.hbm_m.blockentity.machines;

import com.hbm_m.api.block.ICrucibleAcceptor;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineRotaryFurnaceBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.material.MaterialStack;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.inventory.menu.MachineRotaryFurnaceMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Fuel-fired, steam-driven original rotary furnace. No electrical input or instant solid alloy output. */
public final class MachineRotaryFurnaceBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int SLOT_IDENTIFIER=3,SLOT_FUEL=4,MAX_OUTPUT=144000,MAX_PROGRESS=10000;
    private final FluidTank[] tanks=new FluidTank[3];
    private LazyOptional<IFluidHandler> fluidCap=LazyOptional.empty();
    private LazyOptional<IItemHandler> inventoryCap=LazyOptional.empty();
    private boolean capsLive=true,loading,recoveryPaused,active;
    private int generation,burnTime,maxBurnTime,steamUsed,packetTicks;
    private double burnHeat=1;
    /** Source speeds1,1.5,3,10 are exact integer half-tick work units. */
    private int workUnits,workDuration=1;
    private int animation,lastAnimation;
    private double legacyProgress;
    private String paidFingerprint="";
    private @Nullable MaterialStack output;
    private long validationTick=Long.MIN_VALUE;
    private boolean facilityReady;
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){return switch(index){
            case 0->getProgress();case 1->active?1:0;case 2->burnTime&65535;case 3->burnTime>>>16;
            case 4->maxBurnTime&65535;case 5->maxBurnTime>>>16;case 6->steamUsed;
            case 7->output==null?-1:output.type.id;case 8->getOutputAmount()&65535;case 9->getOutputAmount()>>>16;case 10->(int)(burnHeat*1000);case 11->recoveryPaused?1:0;default->0;};}
        @Override public void set(int index,int value){}
        @Override public int getCount(){return 12;}
    };
    public MachineRotaryFurnaceBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.ROTARY_FURNACE_BE.get(),pos,state,5,0L,0L,0L);
        tanks[0]=tank(16000);tanks[1]=tank(12000);tanks[2]=tank(120);
        tanks[0].conform(ModFluids.NONE.getSource());tanks[1].conform(ModFluids.STEAM.getSource());tanks[2].conform(ModFluids.SPENTSTEAM.getSource());rebuildCaps();
    }
    private FluidTank tank(int capacity){return new FluidTank(capacity){@Override public void onContentsChanged(){if(!loading)setChanged();}};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineRotaryFurnaceBlockEntity be){
        if(!level.isClientSide)be.serverTick();
        else{be.lastAnimation=be.animation;if(be.active)be.animation+=(int)Math.max(be.burnHeat,1);}
    }
    private void serverTick(){
        if(!isLoaded())return;
        active=false;
        if(output!=null&&output.amount>0)pourOutput();
        var identifier=inventory.getStackInSlot(SLOT_IDENTIFIER);
        if(identifier.getItem() instanceof IItemFluidIdentifier type)setSelectedFluid(type.getType(level,worldPosition,identifier));
        var inputs=new ItemStack[]{inventory.getStackInSlot(0),inventory.getStackInSlot(1),inventory.getStackInSlot(2)};
        var recipe=RotaryFurnaceRecipes.find(inputs);
        if(recipe==null){workUnits=0;legacyProgress=0;paidFingerprint="";}
        else{
            var fingerprint=fingerprint(recipe,inputs);
            if(!paidFingerprint.equals(fingerprint)){workUnits=0;legacyProgress=0;paidFingerprint=fingerprint;}
            if(legacyProgress>0){workUnits=(int)Math.min(recipe.duration()*2L-1,Math.round(legacyProgress*recipe.duration()*2));legacyProgress=0;}
            if(workDuration!=recipe.duration()){if(workUnits>0&&workDuration!=1)workUnits=0;workDuration=recipe.duration();}
            if(!recoveryPaused&&isFacilityReady()){
                double speed=Math.max(1,burnTime>0?burnHeat:fuelHeat(inventory.getStackInSlot(SLOT_FUEL)));
                // Legacy sub-mB casts drained ceil(cost) but credited floor(cost).
                // Use the ACTUAL integer drain for the persisted100:1 remainder.
                int steam=(int)Math.ceil(recipe.steamPerTick()*(10*Math.log10(speed)+1));
                if(canProcess(recipe,steam)&&(burnTime>0||fuelTicks(inventory.getStackInSlot(SLOT_FUEL))>0)){
                    if(burnTime<=0)ignite();
                    if(burnTime>0){
                        tanks[1].drainMb(steam);int returned=(steamUsed+steam)/100;steamUsed=(steamUsed+steam)%100;
                        if(returned>0)tanks[2].fillMb(ModFluids.SPENTSTEAM.getSource(),returned);
                        workUnits+=(int)Math.round(speed*2);burnTime--;active=true;
                        if(workUnits>=recipe.duration()*2){
                            int[] slots=recipe.match(inputs);
                            // All input, solvent and output checks precede this atomic completion.
                            for(int i=0;i<slots.length;i++){var stack=inventory.getStackInSlot(slots[i]).copy();stack.shrink(recipe.ingredients().get(i).count());inventory.setStackInSlot(slots[i],stack);}
                            if(recipe.fluid()!=null)tanks[0].drainMb(recipe.fluidAmount());
                            if(output==null)output=new MaterialStack(recipe.output(),recipe.amountMb());else output.amount+=recipe.amountMb();
                            // Already-paid overshoot belongs only to this exact recipe's
                            // fingerprint. Changing the input bill still cancels it.
                            workUnits-=recipe.duration()*2;if(workUnits==0)paidFingerprint="";
                        }setChanged();
                    }
                }
            }
        }
        if(++packetTicks>=10){packetTicks=0;sendUpdateToClient();}
    }
    private String fingerprint(RotaryFurnaceRecipes.Entry recipe,ItemStack[] inputs){
        var text=new StringBuilder(recipe.id().toString()).append('|').append(recipe.output().id).append(':').append(recipe.amountMb()).append(':').append(recipe.duration()).append(':').append(recipe.steamPerTick());
        if(recipe.fluid()!=null)text.append('|').append(BuiltInRegistries.FLUID.getKey(recipe.fluid())).append(':').append(recipe.fluidAmount());
        for(var required:recipe.ingredients())text.append('|').append(required.ingredient().toJson()).append(':').append(required.count());
        for(var stack:inputs)text.append('|').append(BuiltInRegistries.ITEM.getKey(stack.getItem())).append(':').append(stack.getTag());
        return text.toString();
    }
    private boolean canProcess(RotaryFurnaceRecipes.Entry recipe,int steam){
        if(steam<=0||steam>tanks[1].getFill()||!VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(),ModFluids.STEAM.getSource()))return false;
        int spent=(steamUsed+steam)/100;
        if(tanks[2].getFill()+spent>120||!tanks[2].isEmpty()&&!VanillaFluidEquivalence.sameSubstance(tanks[2].getStoredFluid(),ModFluids.SPENTSTEAM.getSource()))return false;
        if(recipe.fluid()!=null&&(tanks[0].getFill()<recipe.fluidAmount()||!VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),recipe.fluid())))return false;
        return output==null||output.type==recipe.output()&&output.amount<=MAX_OUTPUT-recipe.amountMb();
    }
    /** Bounded presence-only validation never loads neighboring chunks. */
    public boolean isFacilityReady(){
        if(level==null||!(getBlockState().getBlock() instanceof MachineRotaryFurnaceBlock block))return false;
        var facing=getBlockState().getValue(MachineRotaryFurnaceBlock.FACING);var right=facing.getClockWise();
        int xRadius=right.getStepX()==0?1:2,zRadius=right.getStepZ()==0?1:2;
        for(int x=(worldPosition.getX()-xRadius)>>4;x<=(worldPosition.getX()+xRadius)>>4;x++)for(int z=(worldPosition.getZ()-zRadius)>>4;z<=(worldPosition.getZ()+zRadius)>>4;z++)
            if(!level.hasChunk(x,z))return false;
        long now=level.getGameTime();if(validationTick!=Long.MIN_VALUE&&now>=validationTick&&now-validationTick<20)return facilityReady;
        validationTick=now;facilityReady=false;
        for(var local:block.getStructureHelper().getStructureMap().keySet()){
            if(local.equals(BlockPos.ZERO))continue;var pos=worldPosition.offset(right.getStepX()*local.getX()-facing.getStepX()*local.getZ(),local.getY(),right.getStepZ()*local.getX()-facing.getStepZ()*local.getZ());
            if(!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos()))return false;
        }facilityReady=true;return true;
    }
    private void pourOutput(){
        var right=getBlockState().getValue(MachineRotaryFurnaceBlock.FACING).getClockWise();var start=worldPosition.relative(right,3).above();
        for(int depth=0;depth<=6;depth++){
            var target=start.below(depth);if(level.isOutsideBuildHeight(target)||!level.hasChunkAt(target))return;
            if(level.getBlockState(target).isAir())continue;
            if(!(level.getBlockEntity(target) instanceof ICrucibleAcceptor acceptor))return;
            var offered=new MaterialStack(output.type,Math.min(1000,output.amount));if(!acceptor.canAcceptPartialPour(level,target,Direction.UP,offered.copy()))return;
            var remainder=acceptor.pour(level,target,Direction.UP,offered.copy());int retained=remainder==null?0:remainder.amount;
            if(retained<0||retained>offered.amount||remainder!=null&&remainder.type!=offered.type)return;
            output.amount-=offered.amount-retained;if(output.amount==0)output=null;setChanged();return;
        }
    }
    public static double fuelHeat(ItemStack fuel){var path=BuiltInRegistries.ITEM.getKey(fuel.getItem());if(!path.getNamespace().equals("hbm_m"))return 1;
        if(path.getPath().contains("solid_fuel")&&path.getPath().contains("bf"))return 10;
        if(path.getPath().equals("rocket_fuel"))return 3;
        if(path.getPath().startsWith("solid_fuel"))return 1.5;return 1;
    }
    public static int fuelTicks(ItemStack fuel){
        if(fuel.isEmpty())return 0;var id=BuiltInRegistries.ITEM.getKey(fuel.getItem());long ticks=ForgeHooks.getBurnTime(fuel,RecipeType.SMELTING);double time=1;
        if(id.getNamespace().equals("hbm_m")){
            ticks=switch(id.getPath()){case "solid_fuel"->3200;case "solid_fuel_presto"->8000;case "solid_fuel_presto_triplet"->40000;case "solid_fuel_bf"->32000;case "solid_fuel_presto_bf"->80000;case "solid_fuel_presto_triplet_bf"->400000;case "rocket_fuel"->6400;default->ticks;};
            if(id.getPath().startsWith("solid_fuel")||id.getPath().equals("rocket_fuel"))time=1.5;
        }
        // Original ModuleBurnTime matches ANY_COKE. Separate item identities
        // share the fuel modifier without turning petroleum/lignite into coal.
        if(com.hbm_m.item.industrial.CokeItem.isAnyCoke(fuel))time=1.25;
        return (int)Math.max(0,Math.min(300000,Math.floor(ticks*time/2)));
    }
    private void ignite(){var fuel=inventory.getStackInSlot(SLOT_FUEL);int ticks=fuelTicks(fuel);if(ticks<=0)return;burnHeat=fuelHeat(fuel);maxBurnTime=burnTime=ticks;
        var remainder=fuel.getCraftingRemainingItem();var rest=fuel.copy();rest.shrink(1);inventory.setStackInSlot(SLOT_FUEL,rest);
        if(!remainder.isEmpty()){if(rest.isEmpty())inventory.setStackInSlot(SLOT_FUEL,remainder);else Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),remainder);}setChanged();
    }
    public boolean setSelectedFluid(Fluid fluid){
        if(fluid==null||fluid==net.minecraft.world.level.material.Fluids.EMPTY)return false;
        boolean valid=fluid==ModFluids.NONE.getSource()||RotaryFurnaceRecipes.all().stream().anyMatch(recipe->recipe.fluid()==fluid);
        if(!valid||!tanks[0].isEmpty()&&!VanillaFluidEquivalence.sameSubstance(fluid,tanks[0].getStoredFluid()))return false;
        if(tanks[0].getTankType()!=fluid){tanks[0].conform(fluid);setChanged();}return true;
    }
    public void setRecoveryPaused(boolean paused){recoveryPaused=paused;active=false;setChanged();sendUpdateToClient();}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public int getProgress(){return (int)((long)workUnits*MAX_PROGRESS/(workDuration*2L));}
    public int getMaxProgress(){return MAX_PROGRESS;}
    public double getProgressFraction(){return workUnits/(workDuration*2D);}
    public int getBurnTime(){return burnTime;}
    public int getMaxBurnTime(){return maxBurnTime;}
    public double getBurnHeat(){return burnHeat;}
    public int getSteamRemainder(){return steamUsed;}
    public boolean isActive(){return active;}
    public float getAnim(float partialTick){return net.minecraft.util.Mth.lerp(partialTick,lastAnimation,animation);}
    public @Nullable RotaryFurnaceRecipes.Entry getCurrentRecipe(){return RotaryFurnaceRecipes.find(new ItemStack[]{inventory.getStackInSlot(0),inventory.getStackInSlot(1),inventory.getStackInSlot(2)});}
    public @Nullable MaterialType getOutputMaterial(){return output==null?null:output.type;}
    public int getOutputAmount(){return output==null?0:output.amount;}
    public ContainerData getContainerData(){return data;}
    public FluidTank[] getInputTanks(){return new FluidTank[]{tanks[0],tanks[1]};}
    public FluidTank[] getOutputTanks(){return new FluidTank[]{tanks[2]};}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return recoveryPaused?new FluidTank[0]:getInputTanks();}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:getOutputTanks();}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    private boolean validFluid(Fluid fluid){return fluid!=null&&fluid!=net.minecraft.world.level.material.Fluids.EMPTY&&(fluid==ModFluids.STEAM.getSource()||RotaryFurnaceRecipes.all().stream().anyMatch(recipe->recipe.fluid()==fluid));}
    private boolean accepts(Fluid fluid,int pressure){return isLoaded()&&!recoveryPaused&&pressure==0&&validFluid(fluid)&&(fluid==ModFluids.STEAM.getSource()||tanks[0].isEmpty()||VanillaFluidEquivalence.sameSubstance(fluid,tanks[0].getStoredFluid()));}
    private FluidTank inputFor(Fluid fluid){return fluid==ModFluids.STEAM.getSource()?tanks[1]:tanks[0];}
    @Override public long getDemand(Fluid fluid,int pressure){return accepts(fluid,pressure)?Math.max(0,inputFor(fluid).getCapacityMb()-inputFor(fluid).getFill()):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!accepts(fluid,pressure))return amount;var tank=inputFor(fluid);if(tank.isEmpty()&&tank.getTankType()!=fluid)tank.conform(fluid);return amount-IFluidStandardReceiverMK2.receiverFillReceivingTankMb(tank,fluid,amount);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()?IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid,pressure):0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(isLoaded())IFluidStandardTransceiverMK2.super.useUpFluid(fluid,pressure,amount);}
    private final class FluidPort implements IFluidHandler{
        private final int born=generation;private boolean live(){return born==generation&&isLoaded();}
        @Override public int getTanks(){return 3;}
        @Override public FluidStack getFluidInTank(int slot){return tanks[slot].isEmpty()?FluidStack.EMPTY:new FluidStack(tanks[slot].getStoredFluid(),tanks[slot].getFill());}
        @Override public int getTankCapacity(int slot){return tanks[slot].getCapacityMb();}
        @Override public boolean isFluidValid(int slot,FluidStack fluid){return live()&&!fluid.isEmpty()&&accepts(fluid.getFluid(),0)&&(slot==1&&fluid.getFluid()==ModFluids.STEAM.getSource()||slot==0&&fluid.getFluid()!=ModFluids.STEAM.getSource());}
        @Override public int fill(FluidStack fluid,FluidAction action){if(!live()||fluid.isEmpty()||!accepts(fluid.getFluid(),0))return 0;var tank=inputFor(fluid.getFluid());int accepted=Math.min(fluid.getAmount(),tank.getCapacityMb()-tank.getFill());if(action.execute()&&accepted>0){if(tank.isEmpty()&&tank.getTankType()!=fluid.getFluid())tank.conform(fluid.getFluid());return tank.fillMb(fluid.getFluid(),accepted);}return accepted;}
        @Override public FluidStack drain(FluidStack requested,FluidAction action){return requested.isEmpty()?FluidStack.EMPTY:drainMatching(requested.getFluid(),requested.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(@Nullable Fluid fluid,int amount,FluidAction action){if(!live()||amount<=0)return FluidStack.EMPTY;for(var tank:getSendingTanks())if(!tank.isEmpty()&&(fluid==null||VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))){int count=Math.min(amount,tank.getFill());var type=tank.getStoredFluid();if(action.execute())tank.drainMb(count);return new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(type),count);}return FluidStack.EMPTY;}
    }
    private final class ItemPort implements IItemHandler{
        private final int born=generation;private boolean live(){return born==generation&&isLoaded();}
        @Override public int getSlots(){return 5;}
        @Override public ItemStack getStackInSlot(int slot){return inventory.getStackInSlot(slot).copy();}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){
            if(!live()||recoveryPaused||!isItemValid(slot,stack))return stack;
            int room=Math.max(0,getSlotLimit(slot)-inventory.getStackInSlot(slot).getCount());int offered=Math.min(room,stack.getCount());if(offered==0)return stack;
            var remainder=inventory.insertItem(slot,stack.copyWithCount(offered),simulate);int accepted=offered-remainder.getCount();return accepted==0?stack:stack.copyWithCount(stack.getCount()-accepted);
        }
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return live()&&recoveryPaused?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return slot==SLOT_IDENTIFIER?1:64;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return live()&&isItemValidForSlot(slot,stack);}
    }
    private void rebuildCaps(){capsLive=true;generation++;fluidCap=LazyOptional.of(FluidPort::new);inventoryCap=LazyOptional.of(ItemPort::new);}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability,@Nullable Direction side){
        if(capability==ForgeCapabilities.FLUID_HANDLER)return fluidCap.cast();if(capability==ForgeCapabilities.ITEM_HANDLER)return inventoryCap.cast();
        if(capability==ForgeCapabilities.ENERGY||capability==ModCapabilities.HBM_ENERGY_CONNECTOR||capability==ModCapabilities.HBM_ENERGY_PROVIDER||capability==ModCapabilities.HBM_ENERGY_RECEIVER)return LazyOptional.empty();return super.getMachineCapability(capability,side);
    }
    @Override public void invalidateCaps(){capsLive=false;generation++;fluidCap.invalidate();inventoryCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){if(stack.isEmpty())return false;if(slot==SLOT_FUEL)return fuelTicks(stack)>0;if(slot==SLOT_IDENTIFIER)return stack.getItem() instanceof IItemFluidIdentifier;
        return slot>=0&&slot<3&&RotaryFurnaceRecipes.all().stream().anyMatch(recipe->recipe.ingredients().stream().anyMatch(input->input.ingredient().test(stack)));}
    @Override public void dropInventoryContents(){if(level==null)return;for(int slot=0;slot<5;slot++){var stack=inventory.getStackInSlot(slot).copy();inventory.setStackInSlot(slot,ItemStack.EMPTY);if(!stack.isEmpty())Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),stack);}}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("rotary_version",2);tag.putBoolean("rotary_active",active);tag.putDouble("rotary_progress",getProgressFraction());tag.putInt("rotary_work_units",workUnits);tag.putInt("rotary_work_duration",workDuration);tag.putInt("rotary_burn",burnTime);tag.putInt("rotary_maxBurn",maxBurnTime);tag.putDouble("rotary_burnHeat",burnHeat);tag.putInt("rotary_steamRemainder",steamUsed);tag.putString("rotary_fingerprint",paidFingerprint);tag.putBoolean("rotary_paused",recoveryPaused);if(output!=null){var molten=new CompoundTag();output.writeToNBT(molten);tag.put("rotary_output",molten);}for(int i=0;i<3;i++)tag.put("rotary_tank"+i,tanks[i].writeNBT(new CompoundTag()));}
    @Override public void load(CompoundTag tag){
        loading=true;
        try{
            super.load(tag);
            int duration=tag.getInt("rotary_work_duration"),units=tag.getInt("rotary_work_units");
            workDuration=duration>0&&duration<=400?duration:1;
            workUnits=units>=0&&units<workDuration*2?units:0;
            double saved=tag.getDouble("rotary_progress");
            legacyProgress=!tag.contains("rotary_work_units")&&Double.isFinite(saved)&&saved>=0&&saved<1?saved:0;
            burnTime=Math.max(0,Math.min(300000,tag.getInt("rotary_burn")));
            maxBurnTime=Math.max(burnTime,Math.min(300000,tag.getInt("rotary_maxBurn")));
            double heat=tag.getDouble("rotary_burnHeat");burnHeat=heat==1.5||heat==3||heat==10?heat:1;
            int remainder=tag.getInt("rotary_steamRemainder");steamUsed=remainder>=0&&remainder<100?remainder:0;
            paidFingerprint=tag.getString("rotary_fingerprint");if(paidFingerprint.length()>65536){paidFingerprint="";workUnits=0;legacyProgress=0;}
            recoveryPaused=tag.getBoolean("rotary_paused");
            active=tag.getBoolean("rotary_active");
            output=tag.contains("rotary_output")?MaterialStack.readFromNBT(tag.getCompound("rotary_output")):null;
            if(output!=null){output.amount=Math.max(0,Math.min(MAX_OUTPUT,output.amount));if(output.isEmpty())output=null;}
            for(int i=0;i<3;i++)if(tag.contains("rotary_tank"+i))tanks[i].readNBT(tag.getCompound("rotary_tank"+i));
            validationTick=Long.MIN_VALUE;facilityReady=false;
        }finally{loading=false;}
    }
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-3,0,-3),worldPosition.offset(4,5,4));}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.rotary_furnace");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new MachineRotaryFurnaceMenu(id,inventory,this);}
}
