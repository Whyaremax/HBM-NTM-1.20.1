package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.heat.IHeatSource;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.block.machines.MachineCombinationOvenBlock;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.sound.ModSounds;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineCombinationOvenMenu;
import com.hbm_m.recipe.CombinationOvenRecipe;
import com.hbm_m.recipe.CombinationSmokeProcess;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.capability.ModCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Source heat-driven pyrolysis. Old fluid-INPUT recipes remain explicitly separate compatibility mode. */
public final class MachineCombinationOvenBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int SLOT_INPUT=0,SLOT_OUTPUT=1,SLOT_CONTAINER_INPUT=2,SLOT_CONTAINER_OUTPUT=3,TANK_CAPACITY=24000,MAX_HEAT=100000,PROCESS_HEAT=20000,DATA_COUNT=8;
    public static final double DIFFUSION=.25;
    public static final int SMOKE_CAPACITY=CombinationSmokeProcess.CAPACITY,SMOKE_PER_INTERVAL=CombinationSmokeProcess.PER_INTERVAL,SMOKE_WORK_INTERVAL=CombinationSmokeProcess.WORK_INTERVAL;
    private int progress,currentDuration=1,heat,lastHeatConsumed,stateVersion=1,generation,packetTicks;
    private boolean active,loading,capsLive=true,dirty;
    private String paidFingerprint="";
    private final FluidTank tank=new FluidTank(TANK_CAPACITY){@Override public void onContentsChanged(){if(!loading){setChanged();dirty=true;}}};
    private final FluidTank smoke=new FluidTank(ModFluids.SMOKE.getSource(),SMOKE_CAPACITY){@Override public void onContentsChanged(){if(!loading){setChanged();dirty=true;}}};
    private CombinationSmokeProcess.State smokeState=CombinationSmokeProcess.empty();
    private @Nullable CompoundTag quarantinedSmoke;
    private long lastProcessEpoch=Long.MIN_VALUE;
    private @Nullable net.minecraft.nbt.Tag quarantinedProcessEpoch;
    private int assemblyVersion=1,fingerprintVersion=2;
    private boolean legacyRecovery,migrateLegacyFingerprint,formed;
    private @Nullable net.minecraft.nbt.Tag quarantinedAssembly,quarantinedFingerprintVersion;
    private BlockState checkedState;private long checkedAt=Long.MIN_VALUE;
    private record Member(BlockPos position){}private record Owned(Member member,UniversalMachinePartBlockEntity part,int generation){}
    public record Connection(BlockPos position,Direction side){}
    private java.util.List<Member> members=java.util.List.of();private java.util.List<Owned> owned=java.util.List.of();
    private java.util.List<BlockPos> chunks=java.util.List.of();private java.util.List<Connection> connections=java.util.List.of();
    private Endpoint rootEndpoint;private final java.util.Map<BlockPos,Endpoint> partEndpoints=new java.util.HashMap<>();
    private static boolean attemptedEffects;private static java.lang.reflect.Method clientEffects;
    private final ContainerData data=new ContainerData(){
        @Override public int getCount(){return DATA_COUNT;}
        @Override public int get(int index){return switch(index){case 0->progress&65535;case 1->progress>>>16;case 2->currentDuration&65535;case 3->currentDuration>>>16;case 4->heat&65535;case 5->heat>>>16;case 6->getCurrentRecipe()!=null&&getCurrentRecipe().isPyrolysis()?1:0;case 7->active?1:0;default->0;};}
        @Override public void set(int index,int value){}
    };
    public MachineCombinationOvenBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.COMBINATION_OVEN_BE.get(),pos,state,4,0L,0L,0L);rebuildCaps();}
    private boolean live(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineCombinationOvenBlockEntity be){if(!be.live())return;if(!level.isClientSide)be.serverTick();else be.clientTick();}
    private void clientTick(){
        if(!attemptedEffects){attemptedEffects=true;try{clientEffects=Class.forName("com.hbm_m.client.effect.CombinationOvenClientEffects").getMethod("tick",BlockPos.class,boolean.class);}catch(ReflectiveOperationException unavailable){com.hbm_m.main.MainRegistry.LOGGER.warn("Combination furnace client effects unavailable",unavailable);}}
        if(clientEffects!=null)try{clientEffects.invoke(null,worldPosition,active&&!legacyRecovery&&isFacilityReady());}catch(ReflectiveOperationException ignored){}
    }
    private void serverTick(){
        // Heat diffusion, paid work and native transport are one server-world
        // transaction. A second callback, including after reload in this same
        // epoch, must not spend another invoice or manufacture another batch.
        long epoch=level.getGameTime();
        if(stateVersion!=1||epoch<0||epoch<=lastProcessEpoch||quarantinedProcessEpoch!=null||quarantinedFingerprintVersion!=null||fingerprintVersion<1||fingerprintVersion>2)return;
        // Compact saves are recoverable records, never free permission to expand
        // into adjacent builds. Keep every thermal/work/epoch credit untouched
        // until the player explicitly rebuilds or relocates the full facility.
        if(!isFacilityReady()){
            if(active){active=false;lastHeatConsumed=0;setChanged();sendUpdateToClient();}
            return;
        }
        lastProcessEpoch=epoch;setChanged();
        int previousHeat=heat,previousProgress=progress;boolean previousActive=active;active=false;lastHeatConsumed=0;
        if(stateVersion==1){
            pullHeat();recoverContainer();var recipe=getCurrentRecipe();String fingerprint=recipe==null?"":fingerprint(recipe);
            if(migrateLegacyFingerprint&&recipe!=null){
                boolean equivalent=(!recipe.isThermal()||recipe.hasItemOutput()&&recipe.hasFluidOutput())&&paidFingerprint.equals(legacyFingerprint(recipe));
                if(equivalent)paidFingerprint=fingerprint;
                migrateLegacyFingerprint=false;fingerprintVersion=2;
            }
            if(!fingerprint.equals(paidFingerprint)){progress=0;paidFingerprint=fingerprint;}
            if(recipe!=null)currentDuration=recipe.getDuration();
            if(recipe!=null&&progress>=recipe.getDuration())progress=0;
            if(recipe!=null&&canProcess(recipe)){
                currentDuration=recipe.getDuration();int work=recipe.isPyrolysis()?Math.min(heat/100,Math.max(0,currentDuration-progress)):1;
                if(work>0){
                    if(recipe.isPyrolysis()){
                        recordPaidSmokeEpoch();
                        // A corrupt/overflowed smoke ledger quarantines this
                        // entire reaction before committing heat or products.
                        if(stateVersion!=1)return;
                        heat-=work;lastHeatConsumed=work;
                    }
                    progress+=work;active=true;if(progress>=currentDuration){complete(recipe);progress=0;}
                }
            }
            // Original retained-output provision is recipe-independent: the last
            // earned batch must keep leaving through the source33faces, even
            // after its final input has been consumed.
            if(epoch%20==0)for(var connection:getConnectionPositions()){
                var target=connection.position().relative(connection.side());if(!level.hasChunkAt(target))continue;
                if(!tank.isEmpty())tryProvide(tank,level,target,connection.side());
                if(!smoke.isEmpty())tryProvide(smoke,level,target,connection.side());
                if(recipe!=null&&!recipe.isThermal()&&recipe.getFluidAmount()>0)trySubscribe(recipe.getFluid(),level,target,connection.side());
            }
            if(active&&recipe!=null&&recipe.isThermal()){
                if(epoch%10==0){
                    level.playSound(null,worldPosition,ModSounds.COMBINATION_OPERATE.get(),net.minecraft.sounds.SoundSource.BLOCKS,.25F,.5F);
                    if(ModClothConfig.get().enableHotHazard)for(var entity:level.getEntities((net.minecraft.world.entity.Entity)null,new AABB(worldPosition.getX()-.5,worldPosition.getY()+2,worldPosition.getZ()-.5,worldPosition.getX()+1.5,worldPosition.getY()+4,worldPosition.getZ()+1.5)))entity.setSecondsOnFire(5);
                }
            }
        }
        dirty|=previousHeat!=heat||previousProgress!=progress||previousActive!=active;
        if(dirty)setChanged();if(++packetTicks>=5){packetTicks=0;if(dirty)sendUpdateToClient();dirty=false;}
    }
    private void recoverContainer(){
        if(tank.isEmpty()||tank.getPressure()!=0||inventory.getStackInSlot(SLOT_CONTAINER_INPUT).isEmpty())return;
        var slots=new ItemStack[4];for(int i=0;i<4;i++)slots[i]=inventory.getStackInSlot(i).copy();
        if(tank.unloadTank(SLOT_CONTAINER_INPUT,SLOT_CONTAINER_OUTPUT,slots)){
            inventory.setStackInSlot(SLOT_CONTAINER_INPUT,slots[SLOT_CONTAINER_INPUT]);inventory.setStackInSlot(SLOT_CONTAINER_OUTPUT,slots[SLOT_CONTAINER_OUTPUT]);dirty=true;setChanged();
        }
    }
    private void recordPaidSmokeEpoch(){
        if(smokeState==null||quarantinedSmoke!=null)return;
        if(smoke.getFill()!=smokeState.buffered())throw new IllegalStateException("Combination smoke buffer bypassed its paid ledger");
        CombinationSmokeProcess.State next;
        try{next=CombinationSmokeProcess.paidEpoch(smokeState,level.getGameTime());}
        catch(ArithmeticException invalid){quarantinedSmoke=writeSmoke();smokeState=null;stateVersion=-1;active=false;setChanged();return;}
        if(next==smokeState)return;
        long newlyVented=next.vented()-smokeState.vented();smokeState=next;smoke.setFluid(ModFluids.SMOKE.getSource(),next.buffered());dirty=true;setChanged();
        if(newlyVented>0&&level instanceof net.minecraft.server.level.ServerLevel server)
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,worldPosition.getX()+.5,worldPosition.getY()+1.1,worldPosition.getZ()+.5,2,.15,.1,.15,.015);
    }
    private int takeSmoke(int amount){
        int taken=Math.min(Math.max(0,amount),smoke.getFill());if(taken==0)return 0;
        if(smokeState!=null){if(smokeState.buffered()!=smoke.getFill())throw new IllegalStateException("Unbalanced smoke extraction");smokeState=CombinationSmokeProcess.extract(smokeState,taken);}
        else if(quarantinedSmoke!=null)quarantinedSmoke.putInt("buffered",smoke.getFill()-taken);
        smoke.drainMb(taken);dirty=true;setChanged();return taken;
    }
    public FluidTank getSmokeTank(){return smoke;}public int getSmokeWorkTicks(){return smokeState==null?0:smokeState.workTicks();}
    public long getGeneratedSmoke(){return smokeState==null?0:smokeState.generated();}public long getVentedSmoke(){return smokeState==null?0:smokeState.vented();}
    public long getExtractedSmoke(){return smokeState==null?0:smokeState.extracted();}public boolean isSmokeStateValid(){return smokeState!=null&&quarantinedSmoke==null;}
    private void pullHeat(){
        if(heat>=MAX_HEAT)return;var below=worldPosition.below();
        if(level.hasChunkAt(below)){
            var source=level.getBlockEntity(below);
            if(source instanceof UniversalMachinePartBlockEntity part&&part.getControllerPos()!=null&&level.hasChunkAt(part.getControllerPos()))source=level.getBlockEntity(part.getControllerPos());
            if(source instanceof IHeatSource thermal){
                long difference=Math.max(0,thermal.getHeatStored())-heat;if(difference==0)return;
                if(difference>0){long request=Math.min(MAX_HEAT-heat,Math.max(1,(long)Math.ceil(difference*DIFFUSION)));
                    int gained=(int)Math.max(0,Math.min(request,thermal.extractHeat(request,false)));if(gained>0){heat+=gained;return;}}
            }
        }
        heat=Math.max(0,heat-Math.max(heat/1000,1));
    }
    public @Nullable CombinationOvenRecipe getCurrentRecipe(){
        if(level==null)return null;var input=inventory.getStackInSlot(SLOT_INPUT);if(input.isEmpty())return null;
        for(var recipe:level.getRecipeManager().getAllRecipesFor(CombinationOvenRecipe.Type.INSTANCE))if(recipe.matchesInput(input))return recipe;return null;
    }
    private String legacyFingerprint(CombinationOvenRecipe recipe){var input=inventory.getStackInSlot(SLOT_INPUT);return recipe.getId()+"|"+recipe.getInput().toJson()+"|"+recipe.getInputCount()+"|"+recipe.getOutput().save(new CompoundTag())+"|"+recipe.getDuration()+"|"+recipe.getFluidId()+"|"+recipe.getFluidAmount()+"|"+recipe.getFluidOutputId()+"|"+recipe.getFluidOutputAmount()+"|"+input.getItem()+"|"+input.getTag();}
    private String fingerprint(CombinationOvenRecipe recipe){return recipe.getMode()+"|"+legacyFingerprint(recipe);}
    private boolean canProcess(CombinationOvenRecipe recipe){
        var input=inventory.getStackInSlot(SLOT_INPUT);if(input.getCount()<recipe.getInputCount()||tank.getFill()>TANK_CAPACITY||tank.getPressure()!=0)return false;
        var output=inventory.getStackInSlot(SLOT_OUTPUT);var expected=recipe.getOutput();
        if(recipe.hasItemOutput()&&!output.isEmpty()&&(!ItemStack.isSameItemSameTags(output,expected)||(long)output.getCount()+expected.getCount()>output.getMaxStackSize()))return false;
        if(recipe.isThermal())return !recipe.hasFluidOutput()||com.hbm_m.recipe.CompressorRecipes.validFluid(recipe.getFluidOutput())&&(tank.isEmpty()||tank.getStoredFluid()==recipe.getFluidOutput())&&(long)tank.getFill()+recipe.getFluidOutputAmount()<=TANK_CAPACITY;
        return recipe.getFluidAmount()==0||tank.getStoredFluid()==recipe.getFluid()&&tank.getFill()>=recipe.getFluidAmount();
    }
    private void complete(CombinationOvenRecipe recipe){
        if(recipe.hasFluidOutput()){
            if(tank.isEmpty())tank.conform(recipe.getFluidOutput());
            if(tank.fillNativeMb(recipe.getFluidOutput(),0,recipe.getFluidOutputAmount())!=recipe.getFluidOutputAmount())throw new IllegalStateException("Validated pyrolysis coproduct rejected its atomic batch");
        }else if(recipe.getFluidAmount()>0)tank.drainMb(recipe.getFluidAmount());
        if(recipe.hasItemOutput()){var output=inventory.getStackInSlot(SLOT_OUTPUT);if(output.isEmpty())inventory.setStackInSlot(SLOT_OUTPUT,recipe.getOutput());else output.grow(recipe.getOutput().getCount());}
        inventory.getStackInSlot(SLOT_INPUT).shrink(recipe.getInputCount());
    }
    public int getHeat(){return heat;}public int getMaxHeat(){return MAX_HEAT;}public int getLastHeatConsumed(){return lastHeatConsumed;}public boolean isActive(){return active;}
    public long getLastProcessEpoch(){return lastProcessEpoch;}
    public boolean isProcessEpochValid(){return quarantinedProcessEpoch==null;}
    public FluidTank getTank(){return tank;}public int getProgress(){return progress;}public int getMaxProgress(){return currentDuration;}public int getProgressScaled(int scale){return currentDuration<=0?0:(int)((long)progress*scale/currentDuration);}
    public ContainerData getData(){return data;}public ContainerData getContainerData(){return data;}
    @Override public FluidTank[] getAllTanks(){return new FluidTank[]{tank,smoke};}
    @Override public FluidTank[] getReceivingTanks(){var recipe=getCurrentRecipe();return stateVersion==1&&isFacilityReady()&&recipe!=null&&!recipe.isPyrolysis()&&recipe.getFluidAmount()>0?new FluidTank[]{tank}:FluidTank.EMPTY_ARRAY;}
    @Override public FluidTank[] getSendingTanks(){return stateVersion==1&&isFacilityReady()?getAllTanks():FluidTank.EMPTY_ARRAY;}
    @Override public boolean isLoaded(){return live();}
    @Override public boolean canConnect(Fluid fluid,Direction side){return isFacilityReady();}
    @Override public long getDemand(Fluid fluid,int pressure){var recipe=getCurrentRecipe();return live()&&!level.isClientSide&&isFacilityReady()&&stateVersion==1&&pressure==0&&recipe!=null&&!recipe.isPyrolysis()&&recipe.getFluidAmount()>0&&fluid==recipe.getFluid()&&(tank.isEmpty()||tank.getStoredFluid()==fluid)&&tank.getPressure()==0?Math.max(0,TANK_CAPACITY-tank.getFill()):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){int accepted=(int)Math.min(Math.max(0,amount),getDemand(fluid,pressure));if(accepted<=0)return amount;if(tank.isEmpty())tank.conform(fluid);return amount-tank.fillNativeMb(fluid,pressure,accepted);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){if(!live()||level.isClientSide||!isFacilityReady()||stateVersion!=1)return 0;long amount=!tank.isEmpty()&&tank.getStoredFluid()==fluid&&tank.getPressure()==pressure?tank.getFill():0;return amount+(fluid==ModFluids.SMOKE.getSource()&&pressure==0?smoke.getFill():0);}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount<=0||getFluidAvailable(fluid,pressure)<=0)return;int main=!tank.isEmpty()&&tank.getStoredFluid()==fluid&&tank.getPressure()==pressure?(int)Math.min(amount,tank.getFill()):0;if(main>0)tank.drainMb(main);amount-=main;if(amount>0&&fluid==ModFluids.SMOKE.getSource()&&pressure==0)takeSmoke((int)Math.min(Integer.MAX_VALUE,amount));}
    private void topology(){
        var state=getBlockState();if(state==checkedState)return;checkedState=state;checkedAt=Long.MIN_VALUE;formed=false;owned=java.util.List.of();
        if(!(state.getBlock() instanceof MachineCombinationOvenBlock block)){members=java.util.List.of();chunks=java.util.List.of();connections=java.util.List.of();return;}
        var facing=state.getValue(MachineCombinationOvenBlock.FACING);var helper=block.getStructureHelper();
        members=helper.getStructureMap().keySet().stream().map(local->new Member(helper.getRotatedPos(worldPosition,local,facing))).toList();
        chunks=members.stream().map(member->new ChunkPos(member.position())).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();
        var faces=new java.util.ArrayList<Connection>();
        for(int y=0;y<2;y++)for(int j=-1;j<=1;j++){
            faces.add(new Connection(worldPosition.offset(-1,y,j),Direction.WEST));faces.add(new Connection(worldPosition.offset(1,y,j),Direction.EAST));
            faces.add(new Connection(worldPosition.offset(j,y,-1),Direction.NORTH));faces.add(new Connection(worldPosition.offset(j,y,1),Direction.SOUTH));
        }
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)faces.add(new Connection(worldPosition.offset(x,1,z),Direction.UP));
        connections=java.util.List.copyOf(faces);
    }
    public java.util.List<Connection> getConnectionPositions(){topology();return connections;}
    public java.util.List<Connection> getConnections(){return getConnectionPositions();}
    public void refreshStructure(){checkedState=null;checkedAt=Long.MIN_VALUE;formed=false;owned=java.util.List.of();}
    public boolean isLegacyRecoveryMode(){return legacyRecovery||assemblyVersion!=1||quarantinedAssembly!=null;}
    private boolean stillOwned(Owned entry){var part=entry.part();return !part.isRemoved()&&entry.generation()==part.getCapabilityGeneration()&&worldPosition.equals(part.getControllerPos())&&part.getPartRole()==PartRole.FLUID_CONNECTOR;}
    public boolean isFacilityReady(){
        if(!live()||isLegacyRecoveryMode())return false;topology();if(members.size()!=17)return false;
        for(var chunk:chunks)if(!level.hasChunkAt(chunk)){formed=false;checkedAt=Long.MIN_VALUE;owned=java.util.List.of();return false;}
        boolean intact=formed&&owned.size()==17&&owned.stream().allMatch(this::stillOwned);
        long now=level.getGameTime();if(!intact||checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){
            if(!formed&&checkedAt==now)return false;checkedAt=now;formed=true;var checked=new java.util.ArrayList<Owned>();
            for(var member:members){
                if(!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=PartRole.FLUID_CONNECTOR){formed=false;break;}
                checked.add(new Owned(member,part,part.getCapabilityGeneration()));
            }owned=formed?java.util.List.copyOf(checked):java.util.List.of();
        }return formed;
    }
    public boolean isValidFluidPart(UniversalMachinePartBlockEntity part){
        if(!isFacilityReady()||part.isRemoved()||part.getPartRole()!=PartRole.FLUID_CONNECTOR||!worldPosition.equals(part.getControllerPos())||!level.hasChunkAt(part.getBlockPos())||level.getBlockEntity(part.getBlockPos())!=part)return false;
        return members.stream().anyMatch(member->member.position().equals(part.getBlockPos()));
    }
    public boolean canPlayerAccess(Player player){
        if(player==null||player.level()!=level||player.isSpectator()||!live()||!level.mayInteract(player,worldPosition))return false;
        if(player.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)<=64)return true;
        topology();for(var member:members){var at=member.position();if(player.distanceToSqr(at.getX()+.5,at.getY()+.5,at.getZ()+.5)<=64&&level.hasChunkAt(at)&&level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&worldPosition.equals(part.getControllerPos()))return true;}
        return false;
    }
    public boolean tryRebuildFacility(Player player){
        if(level==null||level.isClientSide||!canPlayerAccess(player)||quarantinedAssembly!=null||assemblyVersion<0||assemblyVersion>1||!(getBlockState().getBlock() instanceof MachineCombinationOvenBlock block))return false;
        if(isFacilityReady())return true;var facing=getBlockState().getValue(MachineCombinationOvenBlock.FACING);
        if(!block.canOccupy(level,worldPosition,facing,true))return false;
        topology();for(var member:members)if(!level.mayInteract(player,member.position())||!player.mayUseItemAt(member.position(),Direction.UP,player.getMainHandItem()))return false;
        block.getStructureHelper().placeStructure(level,worldPosition,facing,block);assemblyVersion=1;legacyRecovery=false;refreshStructure();
        if(!isFacilityReady()){legacyRecovery=true;return false;}
        active=false;dirty=true;setChanged();sendUpdateToClient();return true;
    }
    private final class Endpoint {
        final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;
        final LazyOptional<IFluidHandler> fluid=LazyOptional.of(()->new Port(this));final LazyOptional<IItemHandler> item=LazyOptional.of(()->new ItemPort(this));
        Endpoint(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}
        boolean valid(){return born==generation&&live()&&(part==null||partGeneration==part.getCapabilityGeneration()&&isValidFluidPart(part));}
        void invalidate(){fluid.invalidate();item.invalidate();}
    }
    private final class Port implements IFluidHandler {
        private final Endpoint endpoint;Port(Endpoint endpoint){this.endpoint=endpoint;}private boolean valid(){return endpoint.valid();}
        @Override public int getTanks(){return 2;}@Override public FluidStack getFluidInTank(int index){var selected=index==0?tank:index==1?smoke:null;return !valid()||selected==null||selected.isEmpty()||selected.getPressure()!=0?FluidStack.EMPTY:new FluidStack(selected.getStoredFluid(),selected.getFill());}
        @Override public int getTankCapacity(int index){return index==0?TANK_CAPACITY:index==1?SMOKE_CAPACITY:0;}@Override public boolean isFluidValid(int index,FluidStack stack){return valid()&&index==0&&!stack.isEmpty()&&!stack.hasTag()&&getDemand(stack.getFluid(),0)>0;}
        @Override public int fill(FluidStack stack,FluidAction action){if(!isFluidValid(0,stack))return 0;int amount=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?amount-(int)transferFluid(stack.getFluid(),0,amount):amount;}
        private FluidStack drainSelected(FluidTank selected,int amount,FluidAction action){if(!valid()||amount<=0||selected.isEmpty()||selected.getPressure()!=0||action.execute()&&level.isClientSide)return FluidStack.EMPTY;int n=Math.min(amount,selected.getFill());Fluid fluid=selected.getStoredFluid();if(action.execute()){if(selected==smoke)takeSmoke(n);else selected.drainMb(n);}return new FluidStack(fluid,n);}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){if(stack.isEmpty()||stack.hasTag())return FluidStack.EMPTY;return !tank.isEmpty()&&tank.getStoredFluid()==stack.getFluid()?drainSelected(tank,stack.getAmount(),action):stack.getFluid()==ModFluids.SMOKE.getSource()?drainSelected(smoke,stack.getAmount(),action):FluidStack.EMPTY;}
        @Override public FluidStack drain(int amount,FluidAction action){return drainSelected(tank.isEmpty()?smoke:tank,amount,action);}
    }
    private final class ItemPort implements IItemHandler {
        private final Endpoint endpoint;ItemPort(Endpoint endpoint){this.endpoint=endpoint;}private boolean valid(){return endpoint.valid();}
        @Override public int getSlots(){return 2;}@Override public int getSlotLimit(int slot){return slot>=0&&slot<2?64:0;}
        @Override public ItemStack getStackInSlot(int slot){return valid()&&slot>=0&&slot<2?inventory.getStackInSlot(slot).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return valid()&&stateVersion==1&&isFacilityReady()&&slot==SLOT_INPUT&&isItemValidForSlot(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return isItemValid(slot,stack)&&!level.isClientSide?inventory.insertItem(slot,stack,simulate):stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return valid()&&!level.isClientSide&&slot==SLOT_OUTPUT&&amount>0?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    private void rebuildCaps(){capsLive=true;generation++;rootEndpoint=new Endpoint(null);partEndpoints.clear();}
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> capability,@Nullable Direction side){
        if(!isValidFluidPart(part))return LazyOptional.empty();var endpoint=partEndpoints.get(part.getBlockPos());
        if(endpoint==null||endpoint.part!=part||endpoint.partGeneration!=part.getCapabilityGeneration()){if(endpoint!=null)endpoint.invalidate();endpoint=new Endpoint(part);partEndpoints.put(part.getBlockPos(),endpoint);}
        if(capability==ForgeCapabilities.FLUID_HANDLER)return endpoint.fluid.cast();if(capability==ForgeCapabilities.ITEM_HANDLER)return endpoint.item.cast();return LazyOptional.empty();
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability,@Nullable Direction side){
        if(capability==ForgeCapabilities.FLUID_HANDLER)return rootEndpoint==null?LazyOptional.empty():rootEndpoint.fluid.cast();if(capability==ForgeCapabilities.ITEM_HANDLER)return rootEndpoint==null?LazyOptional.empty():rootEndpoint.item.cast();
        if(capability==ForgeCapabilities.ENERGY||capability==ModCapabilities.HBM_ENERGY_CONNECTOR||capability==ModCapabilities.HBM_ENERGY_RECEIVER||capability==ModCapabilities.HBM_ENERGY_PROVIDER)return LazyOptional.empty();
        return super.getMachineCapability(capability,side);
    }
    @Override public boolean canConnectEnergy(Direction side){return false;}@Override public boolean canReceive(){return false;}@Override public boolean canExtract(){return false;}
    @Override public long receiveEnergy(long amount,boolean simulate){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public void setEnergyStored(long amount){super.setEnergyStored(0);}
    @Override public void invalidateCaps(){capsLive=false;generation++;if(rootEndpoint!=null)rootEndpoint.invalidate();for(var endpoint:partEndpoints.values())endpoint.invalidate();partEndpoints.clear();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();rebuildCaps();}@Override public void onChunkUnloaded(){invalidateCaps();super.onChunkUnloaded();}
    @Override protected void setupFluidCapability(){}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.combination_oven");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){
        if(stack.isEmpty())return false;
        if(slot==SLOT_CONTAINER_INPUT)return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
        return slot==SLOT_INPUT&&(level==null||level.getRecipeManager().getAllRecipesFor(CombinationOvenRecipe.Type.INSTANCE).stream().anyMatch(recipe->recipe.matchesInput(stack)));
    }
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new MachineCombinationOvenMenu(id,inventory,this);}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("combinationVersion",stateVersion);tag.putInt("progress",progress);tag.putInt("duration",currentDuration);tag.putInt("heat",heat);tag.putBoolean("active",active);tag.putString("paidFingerprint",paidFingerprint);tank.writeToNBT(tag,"tank");tag.put("comboSmoke",writeSmoke());tag.put("comboProcessEpoch",writeProcessEpoch());tag.put("comboAssembly",writeAssembly());tag.put("comboFingerprintVersion",quarantinedFingerprintVersion!=null?quarantinedFingerprintVersion.copy():net.minecraft.nbt.IntTag.valueOf(fingerprintVersion));}
    private net.minecraft.nbt.Tag writeAssembly(){if(quarantinedAssembly!=null)return quarantinedAssembly.copy();var tag=new CompoundTag();tag.putInt("version",1);tag.putBoolean("legacyRecovery",legacyRecovery||assemblyVersion!=1);return tag;}
    private void readAssembly(CompoundTag parent){
        quarantinedAssembly=null;assemblyVersion=1;legacyRecovery=false;
        if(!parent.contains("comboAssembly")){assemblyVersion=0;legacyRecovery=true;return;}
        var saved=parent.getCompound("comboAssembly");
        if(!parent.contains("comboAssembly",net.minecraft.nbt.Tag.TAG_COMPOUND)||!saved.getAllKeys().equals(java.util.Set.of("version","legacyRecovery"))||!saved.contains("version",net.minecraft.nbt.Tag.TAG_INT)||saved.getInt("version")!=1||!saved.contains("legacyRecovery",net.minecraft.nbt.Tag.TAG_BYTE)||saved.getByte("legacyRecovery")<0||saved.getByte("legacyRecovery")>1){quarantinedAssembly=parent.get("comboAssembly").copy();assemblyVersion=-1;legacyRecovery=true;return;}
        legacyRecovery=saved.getBoolean("legacyRecovery");
    }
    /** One finite controller drop owns inventory and fluids together; no loose second inventory. */
    public CompoundTag portableState(){
        var tag=saveWithoutMetadata();tag.putBoolean("active",false);
        // Placement of this item has already passed the full18-cell preflight.
        if(quarantinedAssembly==null){var assembly=new CompoundTag();assembly.putInt("version",1);assembly.putBoolean("legacyRecovery",false);tag.put("comboAssembly",assembly);}
        return tag;
    }
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.getX()-1,worldPosition.getY(),worldPosition.getZ()-1,worldPosition.getX()+2,worldPosition.getY()+5,worldPosition.getZ()+2);}
    private net.minecraft.nbt.Tag writeProcessEpoch(){
        if(quarantinedProcessEpoch!=null)return quarantinedProcessEpoch.copy();
        var tag=new CompoundTag();tag.putInt("version",1);tag.putLong("lastEpoch",lastProcessEpoch);return tag;
    }
    private void readProcessEpoch(CompoundTag parent){
        // Old saves have a reliable paid-smoke epoch even though their process
        // callback was not independently fenced. Retain that migration floor.
        lastProcessEpoch=smokeState==null||smokeState.lastEpoch()<0?Long.MIN_VALUE:smokeState.lastEpoch();quarantinedProcessEpoch=null;
        if(!parent.contains("comboProcessEpoch"))return;
        var saved=parent.getCompound("comboProcessEpoch");
        if(!parent.contains("comboProcessEpoch",net.minecraft.nbt.Tag.TAG_COMPOUND)
                ||!saved.getAllKeys().equals(java.util.Set.of("version","lastEpoch"))
                ||!saved.contains("version",net.minecraft.nbt.Tag.TAG_INT)||saved.getInt("version")!=1
                ||!saved.contains("lastEpoch",net.minecraft.nbt.Tag.TAG_LONG)
                ||saved.getLong("lastEpoch")<0&&saved.getLong("lastEpoch")!=Long.MIN_VALUE){
            quarantinedProcessEpoch=parent.get("comboProcessEpoch").copy();stateVersion=-1;active=false;return;
        }
        lastProcessEpoch=saved.getLong("lastEpoch");
    }
    private CompoundTag writeSmoke(){if(quarantinedSmoke!=null)return quarantinedSmoke.copy();var tag=new CompoundTag();tag.putInt("version",1);tag.putInt("buffered",smokeState.buffered());tag.putInt("workTicks",smokeState.workTicks());tag.putLong("generated",smokeState.generated());tag.putLong("extracted",smokeState.extracted());tag.putLong("vented",smokeState.vented());tag.putLong("lastEpoch",smokeState.lastEpoch());return tag;}
    private void readSmoke(CompoundTag parent){
        smokeState=CombinationSmokeProcess.empty();quarantinedSmoke=null;var saved=parent.getCompound("comboSmoke");
        if(parent.contains("comboSmoke")){
            try{
                var fields=java.util.Set.of("version","buffered","workTicks","generated","extracted","vented","lastEpoch");
                if(!parent.contains("comboSmoke",net.minecraft.nbt.Tag.TAG_COMPOUND)||!saved.getAllKeys().equals(fields)
                        ||!saved.contains("version",3)||saved.getInt("version")!=1||!saved.contains("buffered",3)||!saved.contains("workTicks",3)
                        ||!saved.contains("generated",4)||!saved.contains("extracted",4)||!saved.contains("vented",4)||!saved.contains("lastEpoch",4))throw new IllegalArgumentException("Unsupported smoke schema");
                smokeState=new CombinationSmokeProcess.State(saved.getInt("buffered"),saved.getInt("workTicks"),saved.getLong("generated"),saved.getLong("extracted"),saved.getLong("vented"),saved.getLong("lastEpoch"));
            }catch(IllegalArgumentException invalid){quarantinedSmoke=saved.copy();smokeState=null;stateVersion=-1;active=false;}
        }
        var raw=new CompoundTag();raw.putString("smoke_type","hbm_m:smoke");raw.putInt("smoke_max",SMOKE_CAPACITY);raw.putInt("smoke_amount",smokeState!=null?smokeState.buffered():Math.max(0,saved.getInt("buffered")));raw.putShort("smoke_p",(short)0);smoke.readFromNBT(raw,"smoke");
    }
    @Override public void load(CompoundTag source){loading=true;try{
        var tag=source.copy();super.load(tag);capacity=energy=0;stateVersion=tag.contains("combinationVersion")?tag.getInt("combinationVersion"):1;
        currentDuration=Math.max(1,Math.min(1_000_000,tag.getInt("duration")));progress=Math.max(0,Math.min(currentDuration-1,tag.getInt("progress")));heat=Math.max(0,Math.min(MAX_HEAT,tag.getInt("heat")));
        active=tag.getBoolean("active")&&stateVersion==1;paidFingerprint=tag.getString("paidFingerprint");if(stateVersion!=1)progress=0;
        tag.putInt("tank_max",TANK_CAPACITY);tank.readFromNBT(tag,"tank");readSmoke(tag);readProcessEpoch(tag);readAssembly(tag);
        quarantinedFingerprintVersion=null;fingerprintVersion=tag.contains("comboFingerprintVersion")?tag.getInt("comboFingerprintVersion"):1;
        if(tag.contains("comboFingerprintVersion")&&(!tag.contains("comboFingerprintVersion",net.minecraft.nbt.Tag.TAG_INT)||fingerprintVersion<1||fingerprintVersion>2))quarantinedFingerprintVersion=tag.get("comboFingerprintVersion").copy();
        migrateLegacyFingerprint=stateVersion==1&&fingerprintVersion==1&&quarantinedFingerprintVersion==null;
        if(isLegacyRecoveryMode()||quarantinedFingerprintVersion!=null)active=false;refreshStructure();
    }finally{loading=false;}}
}
