package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineMiningDrillBlockEntity;
import com.hbm_m.blockentity.machines.MachineOreSlopperBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.nature.OreBedrockBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemBedrockOreBase;
import com.hbm_m.item.industrial.BedrockOreFragments;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.tool.ItemOreDensityScanner;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.worldgen.BedrockOreDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Actual drill samples, one completed cycle and paid599/600 second cycle survive separate JVMs. */
final class OreSlopperRestartFixture {
    private static final BlockPos CORE=new BlockPos(-1760,200,8),DRILL=new BlockPos(-1808,200,8),MARKER=CORE.north(6);
    private static final BlockPos CRUCIBLE=new BlockPos(-1888,200,8);
    private static void load(ServerLevel level,BlockPos pos){for(int x:new int[]{-4,0,4})for(int z:new int[]{-4,0,4})level.getChunkAt(pos.offset(x,0,z));}
    private static void clear(ServerLevel level,BlockPos pos){load(level,pos);level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int y=-1;y<5;y++)level.setBlock(pos.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);}
    private static MachineOreSlopperBlockEntity machine(ServerLevel level){if(!(level.getBlockEntity(CORE) instanceof MachineOreSlopperBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Original Slopper restart physical facility missing");return be;}
    private static IEnergyStorage power(ServerLevel level){return level.getBlockEntity(CORE.north(3)).getCapability(ForgeCapabilities.ENERGY,Direction.NORTH).orElseThrow(()->new AssertionError("Source front port cannot receive real externalFE"));}
    private static int count(MachineOreSlopperBlockEntity be,BedrockOreDensity.Type type){int n=0;for(int slot=3;slot<=8;slot++){var item=be.getInventory().getStackInSlot(slot);if(item.is(ItemBedrockOreBase.outputItem(type)))n+=item.getCount();}return n;}
    static void prepare(ServerLevel level){
        clear(level,CORE);clear(level,DRILL);load(level,MARKER);level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),3);
        level.setBlock(DRILL,ModBlocks.MINING_DRILL.get().defaultBlockState(),3);level.setBlock(DRILL.below(),ModBlocks.ORE_BEDROCK.get().defaultBlockState(),3);
        if(!(level.getBlockEntity(DRILL) instanceof MachineMiningDrillBlockEntity drill)||!(level.getBlockEntity(DRILL.below()) instanceof OreBedrockBlockEntity deposit))throw new AssertionError("Real drill/deposit block entities unavailable");
        var reading=ItemOreDensityScanner.readAt(DRILL.getX(),DRILL.getZ());deposit.resource=new ItemStack(ModItems.BEDROCK_ORE_BASE.get());deposit.tier=reading.tier();deposit.acidType=reading.fluid();deposit.acidAmountMb=reading.fluidAmount();deposit.setChanged();
        drill.getInventory().setStackInSlot(MachineMiningDrillBlockEntity.SLOT_DRILLBIT,new ItemStack(ModItems.DRILLBIT_FERRO_DIAMOND.get()));drill.enableDrill=true;
        long cost=drill.getEnergyPerTick()*2;if(drill.receiveEnergy(cost,false)!=cost)throw new AssertionError("Actual drill rejected finite two-extraction power");
        if(reading.fluidAmount()>0){var fluids=drill.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);int required=Math.multiplyExact(reading.fluidAmount(),2);if(fluids.fill(new FluidStack(reading.fluid(),required),IFluidHandler.FluidAction.EXECUTE)!=required)throw new AssertionError("Actual drill rejected authentic scanner-specified borefluid");}
        for(int i=0;i<2;i++)MachineMiningDrillBlockEntity.tick(level,DRILL,drill.getBlockState(),drill);
        drill.enableDrill=false;drill.setChanged();var sample=drill.getInventory().extractItem(1,2,false);
        if(sample.getCount()!=2||ItemBedrockOreBase.decode(sample).isEmpty()||drill.getEnergyStored()!=0||!level.getBlockState(DRILL.below()).is(ModBlocks.ORE_BEDROCK.get()))throw new AssertionError("Actual paid repeatable drill did not preserve deposit and produce exactly two natural-density samples");
        var expected=ItemBedrockOreBase.decode(sample).orElseThrow();for(var type:BedrockOreDensity.Type.values())if(Math.abs(expected[type.ordinal()]-reading.densities().get(type.ordinal())*1.4)>1e-12)throw new AssertionError("Real drill sample differed from density scanner+originalfortune");
        level.setBlock(CORE,ModBlocks.ORE_SLOPPER.get().defaultBlockState(),3);var be=machine(level);be.getInventory().setStackInSlot(2,sample);
        if(be.transferFluid(Fluids.WATER,0,2000)!=0)throw new AssertionError("Slopper rejected finite native water for two cycles");
        var energy=power(level);if(energy.receiveEnergy(100000,false)!=100000)throw new AssertionError("PhysicalSlopper FE port rejected first100k");OreSlopperGameTests.tick(be,500);
        if(energy.receiveEnergy(100000,false)!=100000)throw new AssertionError("PhysicalSlopper FE port rejected second100k");OreSlopperGameTests.tick(be,500);
        if(energy.receiveEnergy(39800,false)!=39800)throw new AssertionError("PhysicalSlopper FE port rejected final39800");OreSlopperGameTests.tick(be,199);
        var note=new ItemStack(Items.PAPER);for(var type:BedrockOreDensity.Type.values())note.getOrCreateTag().putDouble(type.key(),expected[type.ordinal()]);
        if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity barrel))throw new AssertionError("Restart metadata container absent");barrel.setItem(0,note);barrel.setItem(1,new ItemStack(ModItems.FLUID_BARREL.get()));barrel.setChanged();assertPending(be,expected);be.setChanged();prepareFractionalMelt(level);
    }
    private static void assertPending(MachineOreSlopperBlockEntity be,double[] composition){
        if(be.getProgress()!=599||be.getMaxProgress()!=600||be.getEnergyStored()!=0||be.getInventory().getStackInSlot(2).getCount()!=1||be.getTanks()[0].getFill()!=1000||be.getTanks()[1].getFill()!=1000||be.getTanks()[1].getStoredFluid()!=ModFluids.SLOP.getSource())throw new AssertionError("Paid599/600 work, unchanged source or actual water/slop buffers did not persist: progress="+be.getProgress()+", energy="+be.getEnergyStored());
        var actual=ItemBedrockOreBase.decode(be.getInventory().getStackInSlot(2)).orElseThrow();for(var type:BedrockOreDensity.Type.values()){int i=type.ordinal();if(actual[i]!=composition[i]||count(be,type)!=(int)Math.floor(composition[i])||Math.abs(be.getFraction(type)-(composition[i]%1))>1e-10)throw new AssertionError("First completed cycle/paid fractional remainder changed across restart: "+type);}
    }
    static void recover(ServerLevel level){
        load(level,CORE);load(level,DRILL);load(level,MARKER);var be=machine(level);
        if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity barrel)||!barrel.getItem(0).is(Items.PAPER)||!barrel.getItem(1).is(ModItems.FLUID_BARREL.get()))throw new AssertionError("Actual Slopper restart metadata/recovery barrel missing");
        double[] expected=new double[6];for(var type:BedrockOreDensity.Type.values())expected[type.ordinal()]=barrel.getItem(0).getTag().getDouble(type.key());assertPending(be,expected);
        if(power(level).receiveEnergy(200,false)!=200)throw new AssertionError("Last paidSlopper tick could not receive externalFE");OreSlopperGameTests.tick(be,1);
        for(var type:BedrockOreDensity.Type.values()){double amount=expected[type.ordinal()]*2;if(count(be,type)!=(int)Math.floor(amount)||Math.abs(be.getFraction(type)-(amount%1))>1e-10)throw new AssertionError("Second complete natural-density cycle lost sorted/fractional mass: "+type);}
        var fluids=level.getBlockEntity(CORE.north(3)).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);var exhaust=fluids.drain(new FluidStack(ModFluids.SLOP.getSource(),2000),IFluidHandler.FluidAction.EXECUTE);var container=barrel.getItem(1).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        if(exhaust.getAmount()!=2000||container.fill(exhaust,IFluidHandler.FluidAction.EXECUTE)!=2000)throw new AssertionError("RealSlopper slop could not be recovered into its actual item barrel");barrel.setItem(1,container.getContainer().copy());barrel.setChanged();
        OreSlopperGameTests.tick(be,3);if(be.getEnergyStored()!=0||be.getProgress()!=0||!be.getInventory().getStackInSlot(2).isEmpty()||!be.getTanks()[0].isEmpty()||!be.getTanks()[1].isEmpty())throw new AssertionError("CompletedSlopper cycle replayed or retained unpaid material");
        recoverFractionalMelt(level);
        MainRegistry.LOGGER.info("HBM_SLOPPER_RESTART_PASS actualDrill=true naturalSixDensities=true finiteBoreFluid=true finite239800Plus200FE=true original600Ticks=true paid599Recovered=true fractionalCredit=true exact2000WaterToSlop=true realBarrelRecovery=true noReplay=true");
    }
    private static MachineCrucibleBlockEntity crucible(ServerLevel level){if(!(level.getBlockEntity(CRUCIBLE) instanceof MachineCrucibleBlockEntity be))throw new AssertionError("Actual fractional-melt crucible is missing");return be;}
    private static void heat(MachineCrucibleBlockEntity be,int amount){var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);for(int remaining=amount;remaining>0;){int accepted=power.receiveEnergy(Math.min(500,remaining),false);if(accepted<=0)throw new AssertionError("Actual fractional-melt FE heater rejected finite paid heat");remaining-=accepted;}}
    private static void meltTicks(ServerLevel level,MachineCrucibleBlockEntity be,int ticks){for(int i=0;i<ticks;i++)MachineCrucibleBlockEntity.serverTick(level,CRUCIBLE,be.getBlockState(),be);}
    private static void assertFractionalMelt(MachineCrucibleBlockEntity be,int whole,int ninths,int items){
        int amount=0;for(var molten:be.getMoltenPool()){if(molten.type!=MaterialType.IRON)throw new AssertionError("Fractional iron fixture acquired another material");amount+=molten.amount;}
        for(var type:MaterialType.values())if(type!=MaterialType.IRON&&be.getFractionalMeltNinths(type)!=0)throw new AssertionError("Fractional iron fixture acquired a foreign-element credit");
        var source=be.getItemHandler().getStackInSlot(0);
        if(amount!=whole||be.getFractionalMeltNinths(MaterialType.IRON)!=ninths||source.getCount()!=items||items>0&&!source.is(BedrockOreFragments.stack(BedrockOreFragments.Kind.IRON,1).getItem())||be.heat!=0||be.getData().get(0)!=0)
            throw new AssertionError("Fractional-melt checkpoint changed: whole="+amount+", ninths="+be.getFractionalMeltNinths(MaterialType.IRON)+", items="+source.getCount()+", heat="+be.heat+", progress="+be.getData().get(0));
    }
    private static void prepareFractionalMelt(ServerLevel level){
        clear(level,CRUCIBLE);level.setBlock(CRUCIBLE,ModBlocks.CRUCIBLE.get().defaultBlockState(),3);var be=crucible(level);
        be.getModItemStackHandler().setStackInSlot(0,BedrockOreFragments.stack(BedrockOreFragments.Kind.IRON,9));heat(be,600);meltTicks(level,be,200);
        // Exactly600FE pays200ticks of3TU loss/work. The remaining eight
        // fragments cannot advance during shutdown because no heat remains.
        assertFractionalMelt(be,111,1,8);be.heat=0;be.setChanged();
    }
    private static void recoverFractionalMelt(ServerLevel level){
        load(level,CRUCIBLE);var be=crucible(level);assertFractionalMelt(be,111,1,8);heat(be,4800);meltTicks(level,be,1600);assertFractionalMelt(be,1000,0,0);
        meltTicks(level,be,3);assertFractionalMelt(be,1000,0,0);be.setChanged();
        MainRegistry.LOGGER.info("HBM_FRACTIONAL_MELT_RESTART_PASS actualTypedFragments9=true finite5400FE=true first111MbPlusOneNinth=true diskCarry=true remainingEightPaid=true exact1000Mb=true noRounding=true noReplay=true");
    }
}
