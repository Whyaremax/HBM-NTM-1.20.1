package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.ItemEnergyAccess;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.block.machines.MachineSilexBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.util.ContaminationUtil;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.inventory.menu.MachineFelMenu;
import com.hbm_m.item.fekal_electric.ItemCreativeBattery;
import com.hbm_m.recipe.SilexWavelength;
import com.hbm_m.sound.ClientSoundBootstrap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Finite paid, server-authoritative FEL pulses; geometry is bounded to 24 loaded beam cells. */
public class MachineFelBlockEntity extends BaseMachineBlockEntity {
    public static final int SLOT_COUNT=2,BATTERY_SLOT=0,CRYSTAL_SLOT=1,RANGE=24;
    public static final long MAX_POWER=20_000_000;
    private boolean on,active,missingValidSilex=true,capsLive=true,dirty;
    private int distance,packetTicks,hazardTicks,capGeneration;
    private SilexWavelength mode=SilexWavelength.NULL;
    private UUID laserId=UUID.randomUUID();
    private long pulseSerial;
    private final Set<BlockPos> targets=new HashSet<>();
    private @Nullable com.hbm_m.blockentity.crates.TungstenCrateBlockEntity paidCrateTarget;
    private LazyOptional<EnergyPort> energyCap=LazyOptional.empty();
    private LazyOptional<IEnergyStorage> forgeCap=LazyOptional.empty();
    private LazyOptional<IItemHandler> automationCap=LazyOptional.empty();
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){if(index<0||index>=12)return 0;if(index<8)return (int)((index<4?energy:capacity)>>>(16*(index%4)))&65535;return switch(index){case 8->mode.ordinal();case 9->on?1:0;case 10->distance;case 11->missingValidSilex?1:0;default->0;};}
        @Override public void set(int index,int value){}
        @Override public int getCount(){return 12;}
    };
    public MachineFelBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.FEL_BE.get(),pos,state,SLOT_COUNT,MAX_POWER,Integer.MAX_VALUE);rebuildCaps();}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineFelBlockEntity be){
        if(level.isClientSide){ClientSoundBootstrap.updateSound(be,be.active,be::newLoopSound);return;}be.serverTick();
    }
    private void serverTick(){
        if(level==null||!level.hasChunkAt(worldPosition)||isRemoved())return;ensureNetworkInitialized();
        if(inventory.getStackInSlot(0).getItem() instanceof ItemCreativeBattery)setEnergyStored(capacity);else chargeFromBatterySlot(0);
        var previousMode=mode;boolean wasActive=active,wasMissing=missingValidSilex;int oldDistance=distance;
        mode=on?SilexWavelength.forCrystal(inventory.getStackInSlot(1)):SilexWavelength.NULL;long required=mode.energyPerTick();
        targets.clear();active=on&&mode!=SilexWavelength.NULL&&energy>=required;missingValidSilex=true;distance=0;
        if(active){setEnergyStored(energy-required);if(pulseSerial==Long.MAX_VALUE){laserId=UUID.randomUUID();pulseSerial=0;}pulseSerial++;traceBeam();if(++hazardTicks>=20){hazardTicks=0;applyBeamEffects();}}
        else hazardTicks=0;
        dirty|=wasActive!=active||wasMissing!=missingValidSilex||oldDistance!=distance||previousMode!=mode;
        if(dirty)setChanged();if(++packetTicks>=5){packetTicks=0;if(dirty||active)sendUpdateToClient();dirty=false;}
    }
    private void traceBeam(){
        Direction forward=getBlockState().getValue(MachineFelBlock.FACING);int previousCenter=-100;
        for(int step=3;step<RANGE;step++){
            BlockPos cell=worldPosition.relative(forward,step).above();
            if(level.isOutsideBuildHeight(cell)||!level.hasChunkAt(cell)){distance=step;return;}
            var state=level.getBlockState(cell);var blockEntity=level.getBlockEntity(cell);MachineSilexBlockEntity chamber=null;
            if (blockEntity instanceof com.hbm_m.blockentity.crates.TungstenCrateBlockEntity crate) {
                distance = step;
                // A crate stops the beam at every wavelength. Only the two
                // highest wavelengths count toward a paid material batch.
                if (mode == SilexWavelength.GAMMA || mode == SilexWavelength.DRX) {
                    missingValidSilex = false;
                    paidCrateTarget = crate;
                    try {
                        crate.acceptPaidFelPulse(this);
                    } finally {
                        paidCrateTarget = null;
                    }
                }
                return;
            }
            if(blockEntity instanceof UniversalMachinePartBlockEntity part&&part.getControllerPos()!=null&&level.hasChunkAt(part.getControllerPos())&&level.getBlockEntity(part.getControllerPos()) instanceof MachineSilexBlockEntity found)chamber=found;
            else if(blockEntity instanceof MachineSilexBlockEntity found)chamber=found;
            if(chamber!=null){
                var delta=chamber.getBlockPos().subtract(worldPosition);int center=delta.getX()*forward.getStepX()+delta.getZ()*forward.getStepZ();
                var axis=chamber.getBlockState().getValue(MachineSilexBlock.FACING);
                boolean aligned=delta.getY()==0&&delta.getX()==forward.getStepX()*center&&delta.getZ()==forward.getStepZ()*center&&axis.getAxis()==forward.getAxis();
                if(!aligned||center<6||center>RANGE||step!=center-1||center-previousCenter<4){distance=step;return;}
                targets.add(chamber.getBlockPos().immutable());missingValidSilex=false;chamber.acceptLaser(this,mode,pulseSerial);previousCenter=center;step=center+1;distance=Math.min(RANGE,center+2);continue;
            }
            if(state.canOcclude()||state.is(Blocks.TNT)||!state.getFluidState().isEmpty()){
                distance=step;
                // At most one ordinary obstacle per second; never erase BEs or
                // unbreakable blocks, and honor the retained hazard toggle.
                if (hazardTicks >= 19 && ModClothConfig.get().enableHotHazard && blockEntity == null
                        && state.getDestroySpeed(level, cell) >= 0 && state.getBlock().getExplosionResistance() < 75
                        && level.destroyBlock(cell, false)) {
                    var base = cell.below();
                    // The original DRX beam leaves ash under a solid obstacle.
                    // Keep the same paid impact cadence, without replacing
                    // bedrock, liquids, air, or the contents of another machine.
                    if (mode == SilexWavelength.DRX && state.canOcclude() && level.hasChunkAt(base)) {
                        var floor = level.getBlockState(base);
                        if (floor.canOcclude() && floor.getFluidState().isEmpty() && level.getBlockEntity(base) == null
                                && floor.getDestroySpeed(level, base) >= 0 && floor.getBlock().getExplosionResistance() < 75) {
                            level.setBlockAndUpdate(base, ModBlocks.ASH_DIGAMMA.get().defaultBlockState());
                        }
                    }
                    if (Blocks.FIRE.defaultBlockState().canSurvive(level, cell))
                        level.setBlockAndUpdate(cell, Blocks.FIRE.defaultBlockState());
                }
                return;
            }
            distance=RANGE;
        }
    }
    private void applyBeamEffects(){
        if(distance<3||level==null)return;var dir=getBlockState().getValue(MachineFelBlock.FACING);var start=worldPosition.relative(dir,3).above();var end=worldPosition.relative(dir,Math.min(RANGE,distance)).above();
        var area=new AABB(Math.min(start.getX(),end.getX())+.2,start.getY()+.2,Math.min(start.getZ(),end.getZ())+.2,Math.max(start.getX(),end.getX())+.8,start.getY()+.8,Math.max(start.getZ(),end.getZ())+.8);
        int affected=0;var config=ModClothConfig.get();for(var entity:level.getEntitiesOfClass(LivingEntity.class,area)){if(affected++>=32)break;
            if(mode==SilexWavelength.VISIBLE&&config.enableBlindingHazard)entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,60));
            if((mode==SilexWavelength.IR||mode==SilexWavelength.VISIBLE||mode==SilexWavelength.UV)&&config.enableHotHazard)entity.setSecondsOnFire(10);
            if(mode==SilexWavelength.GAMMA&&config.enableRadiation)ContaminationUtil.contaminate(entity,
                    ContaminationUtil.HazardType.RADIATION,ContaminationUtil.ContaminationType.CREATIVE,25);
            if(mode==SilexWavelength.DRX&&config.enableDigammaHazard)ContaminationUtil.applyDigammaData(entity,.1F);
        }
    }
    boolean illuminates(BlockPos target){return active&&targets.contains(target);}
    public long paidTungstenBeamUnits(com.hbm_m.blockentity.crates.TungstenCrateBlockEntity crate) {
        return active && paidCrateTarget == crate ? mode.energyPerTick() : 0;
    }
    UUID getLaserId(){return laserId;}
    public SilexWavelength getMode(){return mode;}
    public boolean isOn(){return on;}
    public void setOn(boolean value){if(level!=null&&level.isClientSide)return;on=value;if(!on){active=false;mode=SilexWavelength.NULL;targets.clear();distance=0;}dirty=true;setChanged();if(level!=null)sendUpdateToClient();}
    public boolean isActive(){return active;}
    public int getDistance(){return distance;}
    public boolean getMissingValidSilex(){return missingValidSilex;}
    public boolean isMissingValidSilex(){return missingValidSilex;}
    public ContainerData getContainerData(){return data;}
    public int getProgress(){return active?1:0;}
    public int getMaxProgress(){return 1;}
    public int getProgressScaled(int scale){return active?scale:0;}
    public void setActive(boolean active){setOn(active);}
    private Object newLoopSound(){try{return Class.forName("com.hbm_m.sound.FelSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition);}catch(ReflectiveOperationException error){throw new IllegalStateException(error);}}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return slot==0?stack.getItem() instanceof ItemCreativeBattery||ItemEnergyAccess.getHbmProvider(stack).isPresent()||ItemEnergyAccess.canForgeExtract(stack):slot==1&&SilexWavelength.forCrystal(stack)!=SilexWavelength.NULL;}
    private boolean live(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    private final class EnergyPort implements IEnergyProvider,IEnergyReceiver {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&MachineFelBlockEntity.this.live();}
        @Override public boolean canConnectEnergy(Direction side){return live();}@Override public long getEnergyStored(){return live()?energy:0;}@Override public long getMaxEnergyStored(){return live()?capacity:0;}@Override public void setEnergyStored(long value){if(live())MachineFelBlockEntity.this.setEnergyStored(value);}@Override public long getReceiveSpeed(){return live()?maxReceive:0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public long receiveEnergy(long amount,boolean simulate){return live()?MachineFelBlockEntity.this.receiveEnergy(amount,simulate):0;}@Override public boolean canReceive(){return live()&&MachineFelBlockEntity.this.canReceive();}@Override public long getProvideSpeed(){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public boolean canExtract(){return false;}
    }
    private final class ItemsPort implements IItemHandler {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&MachineFelBlockEntity.this.live();}
        @Override public int getSlots(){return 2;}
        @Override public ItemStack getStackInSlot(int slot){return live()?inventory.getStackInSlot(slot):ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return 1;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return live()&&isItemValidForSlot(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){
            if(!live()||stack.isEmpty()||!isItemValidForSlot(slot,stack))return stack;
            // The legacy slot holds one crystal/battery, even when its item is
            // stackable. Never truncate previously published oversized stacks.
            int offered=Math.min(stack.getCount(),Math.max(0,1-inventory.getStackInSlot(slot).getCount()));
            if(offered==0)return stack;
            var refused=inventory.insertItem(slot,stack.copyWithCount(offered),simulate);
            int inserted=offered-refused.getCount();
            if(inserted==0)return stack;
            var remainder=stack.copy();remainder.shrink(inserted);return remainder;
        }
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return live()&&!on?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    private void rebuildCaps(){capsLive=true;capGeneration++;var port=new EnergyPort();energyCap=LazyOptional.of(()->port);forgeCap=LazyOptional.of(()->new LongEnergyWrapper(port,null));automationCap=LazyOptional.of(ItemsPort::new);}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.ENERGY)return forgeCap.cast();if(cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return energyCap.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return automationCap.cast();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;energyCap.invalidate();forgeCap.invalidate();automationCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void setRemoved(){if(level!=null&&level.isClientSide)ClientSoundBootstrap.updateSound(this,false,null);super.setRemoved();}
    @Override public AABB getRenderBoundingBox(){var forward=getBlockState().getValue(MachineFelBlock.FACING);return new AABB(worldPosition).expandTowards(forward.getStepX()*Math.max(3,distance),2,forward.getStepZ()*Math.max(3,distance)).expandTowards(-forward.getStepX()*5,0,-forward.getStepZ()*5).inflate(1,0,1);}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("fel_version",1);tag.putBoolean("on",on);tag.putBoolean("active",active);tag.putBoolean("missingValidSilex",missingValidSilex);tag.putInt("distance",distance);tag.putString("mode",mode.name());tag.putUUID("laserId",laserId);tag.putLong("pulseSerial",pulseSerial);}
    @Override public void load(CompoundTag tag){super.load(tag);capacity=MAX_POWER;energy=Math.max(0,Math.min(energy,MAX_POWER));on=tag.getBoolean("on");active=tag.getBoolean("active");missingValidSilex=tag.getBoolean("missingValidSilex");distance=Math.max(0,Math.min(RANGE,tag.getInt("distance")));try{mode=SilexWavelength.parse(tag.getString("mode"));}catch(IllegalArgumentException ignored){mode=SilexWavelength.NULL;}laserId=tag.hasUUID("laserId")?tag.getUUID("laserId"):UUID.randomUUID();pulseSerial=Math.max(0,tag.getLong("pulseSerial"));targets.clear();}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.fel");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player player){sendUpdateToClient();return MachineFelMenu.create(id,inv,this);}
}
