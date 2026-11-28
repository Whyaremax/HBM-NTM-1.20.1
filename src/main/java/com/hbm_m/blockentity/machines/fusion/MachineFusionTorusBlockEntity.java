package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.advancement.GenerationStreak;
import com.hbm_m.api.fluids.IFluidConnectorMK2;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.FusionTorusMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.FusionRecipes;
import com.hbm_m.sound.ClientSoundBootstrap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;

/** Actual cooled, continuously fuelled source torus. It never turns lost cooling into an invented explosion. */
public final class MachineFusionTorusBlockEntity extends FusionMachineBlockEntity {
    public static final long ENERGY_CAPACITY=10_000_000;
    public static final long STARTUP_ENERGY = 2_000_000L;
    private final GenerationStreak sustainedPeak = new GenerationStreak("torus_peak", 20_000_000_000_000L, 1_200);

    void recordElectricalOutput(long tick, long generated) {
        sustainedPeak.record(this, tick, generated);
    }
    public static final int TANK_CAPACITY=4000,DATA_COUNT=13;
    public static final float TARGET_TEMPERATURE=123,AMBIENT_TEMPERATURE=293;
    private final FluidTank[] process,coolant,all;
    private final List<FusionPort> fusionPorts;
    private ResourceLocation selectedRecipe;
    private String paidFingerprint="";
    private double progress,bonus,fuelConsumption,neutronFlux;
    private float temperature=293,red,green,blue;
    private long klystronEnergy,plasmaEnergy;
    private long lastReactionTick = Long.MIN_VALUE;
    private int connectionMask,packetTicks,stateVersion=1;
    private boolean active,recoveryPaused,tilted,wasAssembled,cachedFormed;
    private long checkedAt=Long.MIN_VALUE;
    private float magnet,previousMagnet,magnetSpeed;
    private final ContainerData data=new ContainerData(){@Override public int getCount(){return DATA_COUNT;}@Override public int get(int i){if(i<0||i>=DATA_COUNT)return 0;if(i<8)return (int)((i<4?energy:capacity)>>>(16*(i%4)))&65535;return switch(i){case 8->(int)Math.round(progress*10000);case 9->(int)Math.round(bonus*10000);case 10->(int)Math.round(fuelConsumption*10000);case 11->active?1:0;case 12->connectionMask;default->0;};}@Override public void set(int i,int value){}};
    public MachineFusionTorusBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.TORUS_BE.get(),pos,state,3,ENERGY_CAPACITY);
        process=new FluidTank[]{makeTank(ModFluids.NONE.getSource(),4000),makeTank(ModFluids.NONE.getSource(),4000),makeTank(ModFluids.NONE.getSource(),4000),makeTank(ModFluids.NONE.getSource(),4000)};
        coolant=new FluidTank[]{makeTank(ModFluids.PERFLUOROMETHYL_COLD.getSource(),4000),makeTank(ModFluids.PERFLUOROMETHYL.getSource(),4000)};all=new FluidTank[]{coolant[0],coolant[1],process[0],process[1],process[2],process[3]};
        var ports=new ArrayList<FusionPort>();for(var face:Direction.Plane.HORIZONTAL){var at=pos.relative(face,7).above(2);ports.add(new FusionPort(at,face,FusionPort.Kind.IGNITION_INPUT));ports.add(new FusionPort(at,face,FusionPort.Kind.PLASMA_OUTPUT));}fusionPorts=List.copyOf(ports);
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineFusionTorusBlockEntity be){
        if(level.isClientSide){be.clientTick();return;}if(!be.isLoaded())return;FusionNetworkCoordinator.register(be);
        if(be.wasAssembled&&Math.floorMod(level.getGameTime()+pos.asLong(),20)==0&&FusionTorusAssembly.allLoaded((ServerLevel)level,pos)&&!FusionTorusAssembly.formed((ServerLevel)level,be)){FusionTorusAssembly.dismantle((ServerLevel)level,be,null);return;}
        // The other ports are proxies that subscribe on their own ticks.
        // Native ducts do not wrap the bottom-center controller port.
        var below=pos.below();
        if(!level.isOutsideBuildHeight(below)&&level.hasChunkAt(below)
                &&level.getBlockEntity(below) instanceof IFluidConnectorMK2&&be.isFacilityReady()){
            for(var tank:be.getReceivingTanks())
                be.trySubscribe(tank.getTankType(),level,below,Direction.DOWN);
            for(var tank:be.getSendingTanks())
                if(!tank.isEmpty())be.tryProvide(tank,level,below,Direction.DOWN);
        }
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.networkDirty){be.sendUpdateToClient();be.networkDirty=false;}}
    }
    public void markAssembled(){wasAssembled=true;refreshStructure();}
    @Override public void refreshStructure(){super.refreshStructure();checkedAt=Long.MIN_VALUE;cachedFormed=false;}
    @Override public boolean isFacilityReady(){if(!isLoaded()||!(level instanceof ServerLevel server))return level!=null&&level.isClientSide&&wasAssembled;if(!FusionTorusAssembly.allLoaded(server,worldPosition)){checkedAt=Long.MIN_VALUE;return false;}long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;cachedFormed=FusionTorusAssembly.formed(server,this);}return cachedFormed;}
    @Override public List<FusionPort> getFusionPorts(){return fusionPorts;}
    int connectionBit(FusionPort port){return switch(port.outward()){case NORTH->1;case SOUTH->2;case WEST->4;case EAST->8;default->0;};}
    @Override public void beginFusionTick(long time){
        active=false;klystronEnergy=0;plasmaEnergy=0;fuelConsumption=0;neutronFlux=0;
        if(stateVersion!=1)return;
        chargeFromBatterySlot(0);float old=temperature;temperature=Math.min(293,temperature+2.5F);
        if(temperature>123&&coolant[0].getPressure()==0&&coolant[1].getPressure()==0&&coolant[0].getStoredFluid()==ModFluids.PERFLUOROMETHYL_COLD.getSource()&&(coolant[1].isEmpty()||coolant[1].getStoredFluid()==ModFluids.PERFLUOROMETHYL.getSource())){
            int n=Math.min((int)Math.ceil(Math.min(temperature-123,7.5F)/.5F),Math.min(coolant[0].getFill(),Math.max(0,4000-coolant[1].getFill())));if(n>0){if(coolant[1].isEmpty())coolant[1].conform(ModFluids.PERFLUOROMETHYL.getSource());if(coolant[1].fillNativeMb(ModFluids.PERFLUOROMETHYL.getSource(),0,n)!=n)throw new IllegalStateException("Validated fusion cooling output rejected");coolant[0].drainMb(n);temperature-=n*.5F;}
        }
        if(old!=temperature)markFusionChanged();if(Math.floorMod(time+worldPosition.asLong(),20)==0)checkFoundation();
    }
    private void checkFoundation(){
        boolean old=tilted;tilted=false;if(ModClothConfig.get().enableFusionFoundationCheck){int valid=0;for(int x=0;x<6;x++)for(int z=0;z<6;z++){var at=worldPosition.offset(-5+x*2,-1,-5+z*2);if(!level.hasChunkAt(at)){tilted=true;continue;}var state=level.getBlockState(at);if(state.isFaceSturdy(level,at,Direction.UP)&&state.isSolidRender(level,at)&&state.getBlock().getExplosionResistance()>=Blocks.STONE.getExplosionResistance())valid++;}tilted|=valid<35;}if(old!=tilted)markFusionChanged();
    }
    void receiveIgnition(long amount){if(amount>0)klystronEnergy=Math.min(1_000_000_000L,klystronEnergy+Math.min(amount,1_000_000_000L));}
    void runFusionTick(int collectors,int connections){
        connectionMask=connections;var recipe=getCurrentRecipe();String fingerprint=recipe==null?"":fingerprint(recipe);
        if(!paidFingerprint.equals(fingerprint)){progress=0;bonus=0;paidFingerprint=fingerprint;markFusionChanged();}
        if(stateVersion!=1||recipe==null||recoveryPaused||tilted||temperature>123||klystronEnergy<recipe.ignitionEnergy()||!configureRecipe(recipe)||!canFit(recipe))return;
        for(var tank:all)if(tank.getFill()>4000)return;
        double factor=getSpeedScaled(ENERGY_CAPACITY,energy);for(int i=0;i<recipe.inputs().size();i++)factor=Math.min(factor,getSpeedScaled(4000,process[i].getFill()));if(factor<=0)return;
        long now = getLastFusionTick();
        // A skipped reaction tick ends the run and the next successful tick pays for startup.
        long cost = lastReactionTick == now - 1
                ? (long) Math.ceil(recipe.magnetPower() * factor)
                : STARTUP_ENERGY;
        if (energy < cost) return;
        for(int i=0;i<recipe.inputs().size();i++){var tank=process[i];var input=recipe.inputs().get(i);if(tank.getPressure()!=0||tank.getStoredFluid()!=input.fluid()||tank.getFill()<(int)Math.ceil(input.amount()*factor))return;}
        setEnergyStored(energy-cost);for(int i=0;i<recipe.inputs().size();i++)process[i].drainMb((int)Math.ceil(recipe.inputs().get(i).amount()*factor));
        lastReactionTick = now;
        double step=factor/recipe.duration();progress+=step;bonus=Math.min(1.5,bonus+step*Math.min(4,Math.max(0,collectors))*.5);if(progress>=1-1e-12&&canFit(recipe)){produce(recipe);progress=Math.max(0,progress-1);}if(bonus>=1-1e-12&&canFit(recipe)){produce(recipe);bonus=Math.max(0,bonus-1);}
        active=true;plasmaEnergy=(long)Math.ceil(recipe.thermalOutput()*factor);fuelConsumption=factor;neutronFlux=recipe.neutronFlux()*factor;red=recipe.red();green=recipe.green();blue=recipe.blue();markFusionChanged();
        Milestones.award(this, "torus");
    }
    private boolean retainedCompatible(FusionRecipes.Entry recipe){for(int i=0;i<3;i++)if(!process[i].isEmpty()&&(i>=recipe.inputs().size()||process[i].getPressure()!=0||process[i].getStoredFluid()!=recipe.inputs().get(i).fluid()))return false;return process[3].isEmpty()||!recipe.fluidOutputs().isEmpty()&&process[3].getPressure()==0&&process[3].getStoredFluid()==recipe.fluidOutputs().get(0).getFluid();}
    private boolean configureRecipe(FusionRecipes.Entry recipe){if(!retainedCompatible(recipe))return false;for(int i=0;i<3;i++){var type=i<recipe.inputs().size()?recipe.inputs().get(i).fluid():ModFluids.NONE.getSource();if(process[i].isEmpty()&&process[i].getTankType()!=type)process[i].conform(type);}var output=recipe.fluidOutputs().isEmpty()?ModFluids.NONE.getSource():recipe.fluidOutputs().get(0).getFluid();if(process[3].isEmpty()&&process[3].getTankType()!=output)process[3].conform(output);return true;}
    private boolean canFit(FusionRecipes.Entry recipe){if(!recipe.itemOutputs().isEmpty()){var output=recipe.itemOutputs().get(0);var stored=inventory.getStackInSlot(2);if(!stored.isEmpty()&&!ItemStack.isSameItemSameTags(stored,output)||stored.getCount()+output.getCount()>output.getMaxStackSize())return false;}if(!recipe.fluidOutputs().isEmpty()){var output=recipe.fluidOutputs().get(0);if(!process[3].isEmpty()&&process[3].getStoredFluid()!=output.getFluid()||process[3].getPressure()!=0||process[3].getFill()+output.getAmount()>4000)return false;}return true;}
    private void produce(FusionRecipes.Entry recipe){if(!recipe.itemOutputs().isEmpty()){var output=recipe.itemOutputs().get(0);var stored=inventory.getStackInSlot(2);inventory.setStackInSlot(2,stored.isEmpty()?output:stored.copyWithCount(stored.getCount()+output.getCount()));}if(!recipe.fluidOutputs().isEmpty()){var output=recipe.fluidOutputs().get(0);if(process[3].fillNativeMb(output.getFluid(),0,output.getAmount())!=output.getAmount())throw new IllegalStateException("Validated fusion coproduct output rejected");}}
    private static String fingerprint(FusionRecipes.Entry r){return r.id()+"|"+r.inputs().stream().map(i->BuiltInRegistries.FLUID.getKey(i.fluid())+":"+i.amount()).toList()+"|"+r.ignitionEnergy()+"|"+r.thermalOutput()+"|"+r.neutronFlux()+"|"+r.magnetPower()+"|"+r.duration()+"|"+r.itemOutputs().stream().map(i->BuiltInRegistries.ITEM.getKey(i.getItem())+":"+i.getCount()).toList()+"|"+r.fluidOutputs().stream().map(f->BuiltInRegistries.FLUID.getKey(f.getFluid())+":"+f.getAmount()).toList();}
    public boolean setSelectedRecipeId(@Nullable ResourceLocation id) {
        if (level == null || level.isClientSide) return false;
        var recipe = id == null ? null : FusionRecipes.get(id);
        if (id != null && (recipe == null || !retainedCompatible(recipe))) return false;
        if (java.util.Objects.equals(id, selectedRecipe)) return true;
        selectedRecipe = id;
        progress = bonus = 0;
        paidFingerprint = "";
        lastReactionTick = Long.MIN_VALUE;
        if (recipe != null) configureRecipe(recipe);
        markFusionChanged();
        sendUpdateToClient();
        return true;
    }
    public @Nullable ResourceLocation getSelectedRecipeId(){return selectedRecipe;}public @Nullable FusionRecipes.Entry getCurrentRecipe(){return selectedRecipe==null?null:FusionRecipes.get(selectedRecipe);}public List<FusionRecipes.Entry> getAvailableRecipes(){return FusionRecipes.all();}
    public boolean setRecoveryPaused(boolean value) {
        if (level == null || level.isClientSide || !value && stateVersion != 1) return false;
        recoveryPaused = value;
        active = false;
        if (value) lastReactionTick = Long.MIN_VALUE;
        markFusionChanged();
        sendUpdateToClient();
        return true;
    }
    public boolean isRecoveryPaused(){return recoveryPaused;}
    @Override public void onChunkUnloaded() {
        lastReactionTick = Long.MIN_VALUE;
        super.onChunkUnloaded();
    }
    public FluidTank[] getProcessTanks(){return process;}public FluidTank[] getCoolantTanks(){return coolant;}public FluidTank[] getTanks(){return all;}@Override public FluidTank[] getAllTanks(){return all;}
    @Override public FluidTank[] getReceivingTanks(){if(recoveryPaused)return FluidTank.EMPTY_ARRAY;var recipe=getCurrentRecipe();var result=new FluidTank[1+(recipe==null?0:recipe.inputs().size())];result[0]=coolant[0];for(int i=1;i<result.length;i++)result[i]=process[i-1];return result;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?all:new FluidTank[]{coolant[1],process[3]};}
    public ContainerData getData(){return data;}public double getProgress(){return progress;}public double getBonus(){return bonus;}public double getFuelConsumption(){return fuelConsumption;}public float getTemperature(){return temperature;}public long getKlystronEnergy(){return klystronEnergy;}public long getPlasmaEnergy(){return plasmaEnergy;}public double getNeutronFlux(){return neutronFlux;}public float getRed(){return red;}public float getGreen(){return green;}public float getBlue(){return blue;}public int getConnectionMask(){return connectionMask;}public boolean isActive(){return active;}public boolean isTilted(){return tilted;}
    public static double getSpeedScaled(double max,double stored){return max<=0?0:Math.max(0,Math.min(1,stored/max*2));}
    public float getMagnet(float partial){return previousMagnet+(magnet-previousMagnet)*partial;}public float getMagnetSpeed(){return magnetSpeed;}
    private void clientTick(){previousMagnet=magnet;magnetSpeed=Math.max(0,Math.min(30*(float)getSpeedScaled(ENERGY_CAPACITY,energy),magnetSpeed+(active?.25F:-.25F)));magnet+=magnetSpeed;if(magnet>=360){magnet-=360;previousMagnet-=360;}ClientSoundBootstrap.updateTurbineSound(this,magnetSpeed>0,50,()->{try{return Class.forName("com.hbm_m.sound.FusionTorusSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}});}
    @Override public boolean canConnectEnergy(Direction side){return (side==null||side==Direction.DOWN)&&isFacilityReady();}@Override public boolean canConnect(net.minecraft.world.level.material.Fluid fluid,Direction side){return (side==null||side==Direction.DOWN)&&isFacilityReady();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){return super.getMachineCapability(cap,side==Direction.DOWN?null:side);}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return slot==0&&isEnergyProviderItem(stack)||slot==1&&stack.is(ModItems.BLUEPRINTS.get());}@Override protected boolean canInsertFusionItem(int slot,ItemStack stack){return false;}@Override protected boolean canExtractFusionItem(int slot){return slot==2;}@Override protected int fusionSlotLimit(int slot){return slot==2?64:1;}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.fusion_torus");}@Override public Component getDisplayName(){return getDefaultName();}@Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){Milestones.rememberOperatorIfAbsent(this, player);sendUpdateToClient();return new FusionTorusMenu(id,inventory,this);}public boolean stillValid(Player player){return level!=null&&level.getBlockEntity(worldPosition)==this&&player.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)<=1024;}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-8,0,-8),worldPosition.offset(9,5,9));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("fusionTorusVersion",stateVersion);if(selectedRecipe!=null)tag.putString("SelectedRecipe",selectedRecipe.toString());for(int i=0;i<all.length;i++)all[i].writeToNBT(tag,"fusionTank"+i);tag.putFloat("temperature",temperature);tag.putDouble("progress",progress);tag.putDouble("bonus",bonus);tag.putString("paidFingerprint",paidFingerprint);tag.putBoolean("wasAssembled",wasAssembled);tag.putBoolean("recoveryPaused",recoveryPaused);tag.putBoolean("active",active);tag.putBoolean("tilted",tilted);tag.putLong("klystronEnergy",klystronEnergy);tag.putLong("plasmaEnergy",plasmaEnergy);tag.putDouble("fuelConsumption",fuelConsumption);tag.putInt("connectionMask",connectionMask);tag.putFloat("plasmaRed",red);tag.putFloat("plasmaGreen",green);tag.putFloat("plasmaBlue",blue);}
    @Override public void load(CompoundTag source){loading=true;try{var tag=source.copy();super.load(tag);lastReactionTick=Long.MIN_VALUE;stateVersion=tag.contains("fusionTorusVersion")?tag.getInt("fusionTorusVersion"):1;capacity=ENERGY_CAPACITY;energy=Math.max(0,Math.min(energy,capacity));for(int i=0;i<all.length;i++){if(tag.contains("fusionTank"+i+"_amount"))tag.putInt("fusionTank"+i+"_max",4000);all[i].readFromNBT(tag,"fusionTank"+i);}var raw=tag.getString("SelectedRecipe");selectedRecipe=raw.isBlank()?null:ResourceLocation.tryParse(raw);if(selectedRecipe!=null&&selectedRecipe.getPath().isEmpty())selectedRecipe=null;temperature=tag.contains("temperature")&&Float.isFinite(tag.getFloat("temperature"))?Math.max(122.5F,Math.min(293,tag.getFloat("temperature"))):293;progress=finite(tag.getDouble("progress"),0,1);bonus=finite(tag.getDouble("bonus"),0,1.5);paidFingerprint=tag.getString("paidFingerprint");var recipe=getCurrentRecipe();if(recipe==null||!fingerprint(recipe).equals(paidFingerprint)){progress=bonus=0;paidFingerprint="";}wasAssembled=tag.getBoolean("wasAssembled");recoveryPaused=tag.getBoolean("recoveryPaused")||stateVersion!=1;active=tag.getBoolean("active");tilted=tag.getBoolean("tilted");klystronEnergy=Math.max(0,Math.min(1_000_000_000,tag.getLong("klystronEnergy")));plasmaEnergy=Math.max(0,Math.min(1_000_000_000,tag.getLong("plasmaEnergy")));fuelConsumption=finite(tag.getDouble("fuelConsumption"),0,1);connectionMask=tag.getInt("connectionMask")&15;red=(float)finite(tag.getFloat("plasmaRed"),0,1);green=(float)finite(tag.getFloat("plasmaGreen"),0,1);blue=(float)finite(tag.getFloat("plasmaBlue"),0,1);refreshStructure();}finally{loading=false;}}
    private static double finite(double value,double min,double max){return Double.isFinite(value)?Math.max(min,Math.min(max,value)):min;}
}
