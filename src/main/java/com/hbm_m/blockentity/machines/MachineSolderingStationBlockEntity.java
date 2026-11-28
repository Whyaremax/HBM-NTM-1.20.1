package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineSolderingStationMenu;
import com.hbm_m.inventory.recipes.SolderingRecipes;
import com.hbm_m.inventory.recipes.SolderingRecipes.SolderingRecipe;
import com.hbm_m.api.energy.ItemEnergyAccess;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.recipe.CompressorRecipes;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class MachineSolderingStationBlockEntity extends BaseMachineBlockEntity implements IFluidStandardReceiverMK2 {

    // ─── Slot map (11 total) ──────────────────────────────────────────────────
    public static final int SLOTS      = 11;
    public static final int SLOT_TOP0  = 0, SLOT_TOP1 = 1, SLOT_TOP2 = 2; // toppings
    public static final int SLOT_PCB0  = 3, SLOT_PCB1 = 4;                // PCB (2 slots)
    public static final int SLOT_SOLDER = 5;                               // solder (1 slot)
    public static final int SLOT_OUT   = 6;  // output
    public static final int SLOT_BAT   = 7;  // battery
    public static final int SLOT_FLUID = 8;  // fluid-ID item
    public static final int SLOT_UPG1  = 9, SLOT_UPG2 = 10; // upgrades

    // ─── Energy constants ─────────────────────────────────────────────────────
    public static final long MAX_ENERGY  = 100_000L;
    public static final long CONSUMPTION =   2_000L;
    public static final long MAX_RECIPE_POWER=1_000_000L,MAX_BUFFER=MAX_RECIPE_POWER*20;
    private int workVersion=1;
    private String paidFingerprint="";
    private boolean capsLive=true;
    private int capGeneration;
    private LazyOptional<IItemHandler> items=LazyOptional.of(ItemsPort::new);
    private LazyOptional<IFluidHandler> fluids=LazyOptional.of(FluidPort::new);
    private LazyOptional<IEnergyReceiver> nativeEnergy=LazyOptional.of(EnergyPort::new);
    private LazyOptional<IEnergyStorage> forgeEnergy=LazyOptional.of(()->new LongEnergyWrapper(new EnergyPort(),null));

    // ─── Processing state ─────────────────────────────────────────────────────
    public int  progress    = 0;
    public int  processTime = 200;
    public long consumption = CONSUMPTION;

    // ─── Fluid tank (solder flux / coolant) ──────────────────────────────────
    /** Welding fluid (8,000 mb as in the original). */
    public final FluidTank tank = new FluidTank(8_000);

    // ─── Feature flags ────────────────────────────────────────────────────────
    /**
     * When true, prevents processing no-fluid recipes while a fluid is present
     * in the tank (avoids accidental dry-welding when flux is loaded).
     */
    public boolean collisionPrevention = false;

    // ─── Constructor ──────────────────────────────────────────────────────────

    public MachineSolderingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLDERING_STATION_BE.get(), pos, state, SLOTS, MAX_ENERGY, MAX_RECIPE_POWER);
    }

    /** Exposes the machine inventory for SlotItemHandler in the menu. */
    public com.hbm_m.platform.ModItemStackHandler getItemHandler() { return inventory; }

    // ─── Collision Prevention toggle ──────────────────────────────────────────

    /** Called server-side by the GUI toggle packet. */
    public void toggleCollisionPrevention() {
        collisionPrevention = !collisionPrevention;
        setChanged();
        if (level != null)
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }

    // ─── Tick ─────────────────────────────────────────────────────────────────

    public static void tick(Level level, BlockPos pos, BlockState state, MachineSolderingStationBlockEntity be) {
        if (level.isClientSide || !be.live() || be.workVersion!=1) return;
        var recipe=be.getCurrentRecipe();
        // Publish the selected source substance to native pipe subscriptions, but never
        // relabel retained contents or compressed storage. Pure simulation never comes here.
        var selectedFluid=be.selectedFluid();
        if(selectedFluid!=null&&be.tank.isEmpty()&&be.tank.getPressure()==0)be.tank.conform(selectedFluid);
        var fingerprint=recipe==null?"":be.fingerprint(recipe);
        if(!fingerprint.equals(be.paidFingerprint)) {be.progress=0;be.paidFingerprint=fingerprint;}
        if(recipe!=null) {
            be.processTime=recipe.duration; be.consumption=recipe.consumption;
            if(be.progress<0||be.progress>=be.processTime)be.progress=0;
        } else {be.processTime=200;be.consumption=CONSUMPTION;}
        // Actual legacy solderer buffer is consumption*20 (not the precision assembler's*100).
        // Retargeting never destroys already-paid stored energy.
        be.energy=Math.max(0,Math.min(MAX_BUFFER,be.energy));
        be.capacity=Math.max(be.energy,Math.max(MAX_ENERGY,recipe==null?0:recipe.consumption*20));
        ItemEnergyAccess.getHbmProvider(be.inventory.getStackInSlot(SLOT_BAT)).ifPresent(provider->{
            long got=provider.extractEnergy(Math.max(0,be.capacity-be.energy),false);
            if(got>0)be.energy+=Math.min(got,be.capacity-be.energy);
        });
        boolean canProcess=recipe!=null&&be.canProcess(recipe);

        if (canProcess) {
            be.progress++;
            be.energy = Math.max(0, be.energy - be.consumption);
            if (be.progress >= be.processTime) {
                be.progress = 0;
                be.consumeItems(recipe);
                ItemStack out = be.inventory.getStackInSlot(SLOT_OUT);
                if (out.isEmpty()) {
                    be.inventory.setStackInSlot(SLOT_OUT, recipe.output.copy());
                } else {
                    out.grow(recipe.output.getCount());
                }
                if (recipe.fluid != null) recipe.fluid.consume(be.tank);
                be.setChanged();
            }
        }
        // Missing power, wrong/full output, or temporary fluid starvation pauses paid work.
        // An actual recipe/material identity change resets it above before any new payment.
        be.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
    }

    public @Nullable SolderingRecipe getCurrentRecipe(){
        var recipe=SolderingRecipes.getRecipe(inventory.getStackInSlot(0),inventory.getStackInSlot(1),
                inventory.getStackInSlot(2),inventory.getStackInSlot(3),inventory.getStackInSlot(4),inventory.getStackInSlot(5));
        return recipe!=null&&recipe.duration>0&&recipe.duration<=1_000_000&&recipe.consumption>0
                &&recipe.consumption<=MAX_RECIPE_POWER&&!recipe.output.isEmpty()?recipe:null;
    }
    private String fingerprint(SolderingRecipe recipe){
        var text=new StringBuilder(recipe.output.save(new CompoundTag()).toString()).append('|').append(recipe.duration).append('|').append(recipe.consumption);
        for(var group:java.util.List.of(recipe.toppings,recipe.pcb,recipe.solder))for(var item:group)
            text.append('|').append(item.ingredient().toJson()).append('*').append(item.count());
        if(recipe.fluid!=null)text.append('|').append(recipe.fluid.type().getName()).append('*').append(recipe.fluid.amount());
        for(int i=0;i<6;i++){var item=inventory.getStackInSlot(i);text.append('|').append(BuiltInRegistries.ITEM.getKey(item.getItem())).append('/').append(item.getTag());}
        return text.toString();
    }

    private void consumeItems(SolderingRecipe recipe) {
        consumeGroup(recipe.toppings, SLOT_TOP0, SLOT_TOP2 + 1);
        consumeGroup(recipe.pcb,      SLOT_PCB0, SLOT_PCB1 + 1);
        consumeGroup(recipe.solder,   SLOT_SOLDER, SLOT_SOLDER + 1);
    }

    private void consumeGroup(SolderingRecipes.SolderingIngredient[] required, int from, int to) {
        for (SolderingRecipes.SolderingIngredient ing : required) {
            for (int i = from; i < to; i++) {
                ItemStack s = inventory.getStackInSlot(i);
                if (ing.matches(s)) { s.shrink(ing.count()); break; }
            }
        }
    }

    public boolean canProcess() {
        var recipe=getCurrentRecipe();return recipe!=null&&canProcess(recipe);
    }
    private boolean canProcess(SolderingRecipe recipe) {
        if (workVersion!=1||energy < recipe.consumption) return false;
        // Collision prevention: don't process a fluid-less recipe if tank has fluid.
        if (collisionPrevention && recipe.fluid==null && tank.getFill() > 0) return false;
        if(recipe.fluid!=null&&(tank.getPressure()!=0||!recipe.fluid.satisfiedBy(tank)))return false;
        // Output slot must be empty or stackable
        ItemStack out = inventory.getStackInSlot(SLOT_OUT);
        return out.isEmpty() || ItemStack.isSameItemSameTags(out,recipe.output)
                && (long)out.getCount()+recipe.output.getCount()<=out.getMaxStackSize();
    }

    // ─── Progress helpers (for GUI) ───────────────────────────────────────────

    public int getProgressScaled(int scale) {
        return processTime > 0 ? progress * scale / processTime : 0;
    }

    public int getProgress()    { return progress;    }
    public int getMaxProgress() { return processTime; }
    private final ContainerData data=new ContainerData(){
        @Override public int getCount(){return 16;}
        @Override public int get(int i){if(i<0||i>=16)return 0;
            if(i<4)return (int)(getEnergyStored()>>>(i*16))&65535;
            if(i<8)return (int)(getMaxEnergyStored()>>>((i-4)*16))&65535;
            if(i<10)return progress>>>((i-8)*16)&65535;
            if(i<12)return processTime>>>((i-10)*16)&65535;
            return i==12?(collisionPrevention?1:0):i==13?(workVersion==1?1:0):i==14?(canProcess()?1:0):0;
        }
        @Override public void set(int i,int value){}
    };
    public ContainerData getData(){return data;}
    public ContainerData getContainerData(){return data;}

    private boolean live(){return capsLive&&level!=null&&!isRemoved()&&level.hasChunkAt(worldPosition)
            &&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean isLoaded(){return live();}
    @Override public long getMaxEnergyStored(){var recipe=getCurrentRecipe();return Math.max(energy,
            Math.max(MAX_ENERGY,recipe==null?0:recipe.consumption*20));}
    @Override public long getReceiveSpeed(){var recipe=getCurrentRecipe();return recipe==null?CONSUMPTION:recipe.consumption;}
    @Override public long receiveEnergy(long amount,boolean simulate){
        if(!live()||level.isClientSide||workVersion!=1||amount<=0)return 0;
        long accepted=Math.min(Math.max(0,getMaxEnergyStored()-energy),Math.min(getReceiveSpeed(),amount));
        if(!simulate&&accepted>0){capacity=getMaxEnergyStored();energy+=accepted;setChanged();}return accepted;
    }
    @Override public boolean canReceive(){return live()&&workVersion==1&&energy<getMaxEnergyStored();}
    @Override public void setEnergyStored(long amount){energy=Math.max(0,Math.min(MAX_BUFFER,amount));capacity=getMaxEnergyStored();setChanged();}
    @Override public FluidTank[] getAllTanks(){return new FluidTank[]{tank};}
    @Override public FluidTank[] getReceivingTanks(){return workVersion==1?getAllTanks():FluidTank.EMPTY_ARRAY;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return live();}
    /** Source slot8 selects fluid before items arrive. Never mutate identifier/tank during a query. */
    private @Nullable Fluid selectedFluid(){
        var identifier=inventory.getStackInSlot(SLOT_FLUID);
        if(!identifier.isEmpty()){
            if(!(identifier.getItem() instanceof com.hbm_m.item.liquids.FluidIdentifierItem))return null;
            var selected=com.hbm_m.item.liquids.FluidIdentifierItem.getType(identifier,true);
            return CompressorRecipes.validFluid(selected)&&SolderingRecipes.recipes.stream()
                    .anyMatch(r->r.fluid!=null&&r.fluid.type().getFluid()==selected)?selected:null;
        }
        var recipe=getCurrentRecipe();
        return recipe!=null&&recipe.fluid!=null&&CompressorRecipes.validFluid(recipe.fluid.type().getFluid())
                ?recipe.fluid.type().getFluid():null;
    }
    @Override public long getDemand(Fluid fluid,int pressure){
        return live()&&!level.isClientSide&&workVersion==1&&pressure==0&&selectedFluid()==fluid
                &&CompressorRecipes.validFluid(fluid)
                &&tank.getPressure()==0&&(tank.isEmpty()||tank.getStoredFluid()==fluid)
                ?Math.max(0,8_000-tank.getFill()):0;
    }
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){
        if(amount<=0)return amount;int accepted=(int)Math.min(amount,getDemand(fluid,pressure));
        if(accepted<=0)return amount;
        if(tank.isEmpty()&&tank.getPressure()==0)tank.conform(fluid);
        return amount-tank.fillNativeMb(fluid,pressure,accepted);
    }
    private final class EnergyPort implements IEnergyReceiver {
        private final int born=capGeneration;
        private final java.util.function.BooleanSupplier parent;
        EnergyPort(){this(()->true);}EnergyPort(java.util.function.BooleanSupplier parent){this.parent=parent;}
        private boolean valid(){return born==capGeneration&&live()&&parent.getAsBoolean();}
        @Override public Object energyStorageIdentity(){return MachineSolderingStationBlockEntity.this;}
        @Override public boolean canConnectEnergy(Direction side){return valid();}
        @Override public long getEnergyStored(){return valid()?energy:0;}
        @Override public long getMaxEnergyStored(){return valid()?MachineSolderingStationBlockEntity.this.getMaxEnergyStored():0;}
        @Override public void setEnergyStored(long value){if(valid()&&!level.isClientSide)MachineSolderingStationBlockEntity.this.setEnergyStored(value);}
        @Override public long getReceiveSpeed(){return valid()?MachineSolderingStationBlockEntity.this.getReceiveSpeed():0;}
        @Override public Priority getPriority(){return Priority.NORMAL;}
        @Override public long receiveEnergy(long amount,boolean simulate){return valid()?MachineSolderingStationBlockEntity.this.receiveEnergy(amount,simulate):0;}
        @Override public boolean canReceive(){return valid()&&MachineSolderingStationBlockEntity.this.canReceive();}
    }
    private final class ItemsPort implements IItemHandler {
        private final int born=capGeneration;
        private final java.util.function.BooleanSupplier parent;
        ItemsPort(){this(()->true);}ItemsPort(java.util.function.BooleanSupplier parent){this.parent=parent;}
        private boolean valid(){return born==capGeneration&&live()&&parent.getAsBoolean();}
        @Override public int getSlots(){return 7;}
        @Override public int getSlotLimit(int slot){return slot>=0&&slot<7?64:0;}
        @Override public ItemStack getStackInSlot(int slot){return valid()&&slot>=0&&slot<7?inventory.getStackInSlot(slot).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return valid()&&workVersion==1&&slot>=0&&slot<6&&isItemValidForSlot(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return isItemValid(slot,stack)&&!level.isClientSide?inventory.insertItem(slot,stack,simulate):stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return valid()&&!level.isClientSide&&slot==SLOT_OUT&&amount>0?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    private final class FluidPort implements IFluidHandler {
        private final int born=capGeneration;
        private final java.util.function.BooleanSupplier parent;
        FluidPort(){this(()->true);}FluidPort(java.util.function.BooleanSupplier parent){this.parent=parent;}
        private boolean valid(){return born==capGeneration&&live()&&parent.getAsBoolean();}
        @Override public int getTanks(){return 1;}
        @Override public int getTankCapacity(int i){return valid()&&i==0?8_000:0;}
        @Override public FluidStack getFluidInTank(int i){return valid()&&i==0&&!tank.isEmpty()?new FluidStack(tank.getStoredFluid(),tank.getFill()):FluidStack.EMPTY;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return valid()&&i==0&&!stack.isEmpty()&&!stack.hasTag()&&getDemand(stack.getFluid(),0)>0;}
        @Override public int fill(FluidStack stack,FluidAction action){if(!isFluidValid(0,stack))return 0;
            int n=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?n-(int)transferFluid(stack.getFluid(),0,n):n;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return !valid()||stack.isEmpty()||stack.hasTag()||stack.getFluid()!=tank.getStoredFluid()?FluidStack.EMPTY:drain(stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){if(!valid()||level.isClientSide||amount<=0||tank.isEmpty()||tank.getPressure()!=0)return FluidStack.EMPTY;
            int n=Math.min(amount,tank.getFill());var fluid=tank.getStoredFluid();if(action.execute())tank.drainMb(n);return new FluidStack(fluid,n);}
    }
    private void rebuildCaps(){items.invalidate();fluids.invalidate();nativeEnergy.invalidate();forgeEnergy.invalidate();capsLive=true;capGeneration++;
        items=LazyOptional.of(ItemsPort::new);fluids=LazyOptional.of(FluidPort::new);
        nativeEnergy=LazyOptional.of(EnergyPort::new);forgeEnergy=LazyOptional.of(()->new LongEnergyWrapper(new EnergyPort(),null));}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){
        if(cap==ForgeCapabilities.ITEM_HANDLER)return items.cast();if(cap==ForgeCapabilities.FLUID_HANDLER)return fluids.cast();
        if(cap==ForgeCapabilities.ENERGY)return forgeEnergy.cast();
        if(cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return nativeEnergy.cast();
        if(cap==ModCapabilities.HBM_ENERGY_PROVIDER)return LazyOptional.empty();return super.getMachineCapability(cap,side);
    }
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){
        int born=capGeneration,partBorn=part.getCapabilityGeneration();
        boolean energyCap=cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR
                ||cap==ModCapabilities.HBM_ENERGY_RECEIVER;
        java.util.function.BooleanSupplier parent=()->born==capGeneration&&live()&&!part.isRemoved()
                &&partBorn==part.getCapabilityGeneration()&&level.hasChunkAt(part.getBlockPos())
                &&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos())
                &&part.getPartRole()==com.hbm_m.multiblock.PartRole.UNIVERSAL_CONNECTOR
                &&(side==null||(energyCap?part.getAllowedEnergySides():part.getAllowedFluidSides()).isEmpty()
                    ||(energyCap?part.getAllowedEnergySides():part.getAllowedFluidSides()).contains(side));
        if(!parent.getAsBoolean())return LazyOptional.empty();
        if(cap==ForgeCapabilities.ITEM_HANDLER)return LazyOptional.of(()->new ItemsPort(parent)).cast();
        if(cap==ForgeCapabilities.FLUID_HANDLER)return LazyOptional.of(()->new FluidPort(parent)).cast();
        if(cap==ForgeCapabilities.ENERGY)return LazyOptional.of(()->new LongEnergyWrapper(new EnergyPort(parent),null)).cast();
        if(cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)
            return LazyOptional.of(()->new EnergyPort(parent)).cast();
        return LazyOptional.empty();
    }
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;items.invalidate();fluids.invalidate();nativeEnergy.invalidate();forgeEnergy.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void onLoad(){super.onLoad();rebuildCaps();}

    // ─── Slot validation ──────────────────────────────────────────────────────

    @Override
    protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        if(slot<0||slot>=SLOTS)return false;
        if(slot==SLOT_BAT)return ItemEnergyAccess.getHbmProvider(stack).isPresent();
        if(slot==SLOT_FLUID)return stack.getItem() instanceof com.hbm_m.item.liquids.FluidIdentifierItem;
        // Upgrade effects are not ported. Existing stored upgrades remain recoverable through
        // the GUI, but new insertions must not pretend they have functional effects.
        if(slot==SLOT_UPG1||slot==SLOT_UPG2)return false;
        if (slot == SLOT_OUT) return false;
        if (slot < 3) {
            if (SolderingRecipes.toppings.isEmpty()) return true;
            return SolderingRecipes.toppings.stream().anyMatch(i -> i.test(stack));
        }
        if (slot < SLOT_SOLDER) {
            if (SolderingRecipes.pcb.isEmpty()) return true;
            return SolderingRecipes.pcb.stream().anyMatch(i -> i.test(stack));
        }
        if (slot == SLOT_SOLDER) {
            if (SolderingRecipes.solder.isEmpty()) return true;
            return SolderingRecipes.solder.stream().anyMatch(i -> i.test(stack));
        }
        return false;
    }

    // ─── MenuProvider ─────────────────────────────────────────────────────────

    @Override
    protected Component getDefaultName() { return Component.translatable("block.hbm_m.soldering_station"); }
    @Override
    public Component getDisplayName()    { return getDefaultName(); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return MachineSolderingStationMenu.create(id, inv, this);
    }

    // ─── NBT ──────────────────────────────────────────────────────────────────

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("progress",    progress);
        tag.putInt("processTime", processTime);
        tag.putBoolean("collision", collisionPrevention);
        tag.putInt("solderWorkVersion",workVersion);
        tag.putString("paidFingerprint",paidFingerprint);
        tank.writeToNBT(tag, "tank");
    }

    @Override
    public void load(CompoundTag tag) {
        tag=tag.copy();super.load(tag);
        energy=Math.max(0,Math.min(MAX_BUFFER,energy));capacity=Math.max(MAX_ENERGY,energy);
        workVersion=tag.contains("solderWorkVersion")?tag.getInt("solderWorkVersion"):1;
        paidFingerprint=tag.getString("paidFingerprint");
        progress            = tag.contains("solderWorkVersion")&&workVersion==1?Math.max(0,Math.min(999_999,tag.getInt("progress"))):0;
        processTime         = tag.getInt("processTime");
        if (processTime <= 0||processTime>1_000_000) processTime = 200;
        collisionPrevention = tag.getBoolean("collision");
        tag.putInt("tank_max",8_000);tank.readFromNBT(tag, "tank");
    }
}
