package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineMiningDrillBlockEntity;
import com.hbm_m.blockentity.nature.OreBedrockBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemBedrockOreBase;
import com.hbm_m.item.tool.ItemOreDensityScanner;
import com.hbm_m.worldgen.BedrockOreDensity;
import com.hbm_m.worldgen.ModWorldGen;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class BedrockResourceGameTests {
    @GameTest(template="empty",batch="bedrock_resources")
    public static void boundedOwnedSampleNbtPreservesLegacyFieldsAndNeverMutatesOrLaundersForeignItems(GameTestHelper h){
        var sample=ItemBedrockOreBase.create(-3144,-3760,1.4);var before=sample.save(new CompoundTag());
        var decoded=ItemBedrockOreBase.decode(sample).orElseThrow();
        for(double value:decoded)h.assertTrue(value==2.8,"Real maximum-fortune source sample lost exact original density");decoded[0]=0;
        h.assertTrue(ItemBedrockOreBase.getOreAmount(sample,BedrockOreDensity.Type.LIGHT)==2.8&&sample.save(new CompoundTag()).equals(before),"Density read mutated sample or shared its decoded buffer");
        var historical=sample.copy();historical.getTag().remove(ItemBedrockOreBase.VERSION_KEY);
        h.assertTrue(ItemBedrockOreBase.decode(historical).isPresent(),"Existing six-key unversioned HBM samples were invalidated");
        var foreign=new ItemStack(Items.IRON_INGOT);foreign.setTag(sample.getTag().copy());
        h.assertTrue(ItemBedrockOreBase.decode(foreign).isEmpty()&&ItemBedrockOreBase.decode(new ItemStack(ModItems.BEDROCK_ORE_BASE.get())).isEmpty(),"Foreign or blank items became source ore");
        for(var type:BedrockOreDensity.Type.values())for(double invalid:new double[]{-1,2.800001,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
            var bad=sample.copy();bad.getTag().putDouble(type.key(),invalid);h.assertTrue(ItemBedrockOreBase.decode(bad).isEmpty(),"Corrupt composition accepted "+type+"="+invalid);
        }
        var missing=sample.copy();missing.getTag().remove("actinide");h.assertTrue(ItemBedrockOreBase.decode(missing).isEmpty(),"Missing original ACTINIDE category was guessed from RAD");
        var future=sample.copy();future.getTag().putInt(ItemBedrockOreBase.VERSION_KEY,2);h.assertTrue(ItemBedrockOreBase.decode(future).isEmpty(),"Unsupported sample schema was silently reinterpreted");
        for(double multiplier:new double[]{0,1.40001,Double.NaN,Double.POSITIVE_INFINITY}){boolean rejected=false;try{ItemBedrockOreBase.create(1,1,multiplier);}catch(IllegalArgumentException expected){rejected=true;}h.assertTrue(rejected,"Invalid source multiplier created ore");}
        h.succeed();
    }
    @GameTest(template="empty",batch="bedrock_resources")
    public static void scannerAndSampleUseTheSameOriginalHighLowNoiseAndExactTierBoundaries(GameTestHelper h){
        var high=ItemOreDensityScanner.readAt(-3144,-3760);var low=ItemOreDensityScanner.readAt(-1000,2000);
        h.assertTrue(high.tier()==4&&high.fluid()==ModFluids.SOLVENT.getSource()&&high.fluidAmount()==2000&&low.tier()==1&&low.fluid()==Fluids.EMPTY&&low.fluidAmount()==0,"Scanner cannot distinguish authentic source high/low deposits");
        for(int[] pos:new int[][]{{-3144,-3760},{-1000,2000},{123,-456},{0,0}}){var reading=ItemOreDensityScanner.readAt(pos[0],pos[1]);var sample=ItemBedrockOreBase.create(pos[0],pos[1],1);
            double total=0;for(var type:BedrockOreDensity.Type.values()){double value=ItemBedrockOreBase.getOreAmount(sample,type);total+=value;h.assertTrue(reading.density(type)==value,"HUD and actual source composition disagree");}
            h.assertTrue(reading.total()==total/6&&reading.tier()==BedrockOreDensity.getTier(total/6),"Scanner tier uses a different density average");
        }
        h.assertTrue(BedrockOreDensity.getTier(.75)==1&&BedrockOreDensity.getTier(Math.nextUp(.75))==2&&BedrockOreDensity.getTier(1)==2&&BedrockOreDensity.getTier(Math.nextUp(1D))==3&&BedrockOreDensity.getTier(1.5)==3&&BedrockOreDensity.getTier(Math.nextUp(1.5))==4,"Original strict tier boundaries changed");
        h.succeed();
    }
    private record SavedCell(BlockState state,CompoundTag nbt){}
    private static void tick(GameTestHelper h,MachineMiningDrillBlockEntity machine){MachineMiningDrillBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);}
    private static List<ItemStack> samples(MachineMiningDrillBlockEntity machine){var list=new ArrayList<ItemStack>();for(int slot=1;slot<=9;slot++){var stack=machine.getInventory().getStackInSlot(slot);if(!stack.isEmpty())list.add(stack.copy());}return list;}
    @GameTest(template="empty",batch="bedrock_resources",timeoutTicks=100)
    public static void actualGeneratedNegativeYDepositsRemainInfiniteButEachDrillCyclePaysTierFluidEnergyAndFortune(GameTestHelper h){
        for(int[] source:new int[][]{{-1000,2000},{-3144,-3760}})mineSample(h,source[0],source[1]);h.succeed();
    }
    /** A genuinely earned sample for downstream QA, with its isolated source terrain restored. */
    public static ItemStack mineSample(GameTestHelper h,int sourceX,int sourceZ){
        var level=h.getLevel();int floor=level.getMinBuildHeight();
            var origin=new BlockPos(sourceX,floor,sourceZ);var drillPos=origin.above(8);var saved=new LinkedHashMap<BlockPos,SavedCell>();
            // Explicit TEST HARNESS chunk arrival, not a production force ticket.
            // These two source-known, bounded QA columns are fully restored.
            for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++){level.getChunkAt(origin.offset(dx,0,dz));for(int dy=0;dy<=12;dy++){var pos=origin.offset(dx,dy,dz);var be=level.getBlockEntity(pos);saved.put(pos,new SavedCell(level.getBlockState(pos),be==null?null:be.saveWithoutMetadata()));}}
            try{
                for(var pos:saved.keySet())level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
                for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)level.setBlock(origin.offset(dx,0,dz),Blocks.BEDROCK.defaultBlockState(),3);
                h.assertTrue(ModWorldGen.BEDROCK_ORE.get().place(NoneFeatureConfiguration.INSTANCE,level,level.getChunkSource().getGenerator(),RandomSource.create(1),origin),"Actual bedrock feature did not create its source deposit");
                var ore=(OreBedrockBlockEntity)level.getBlockEntity(origin);var reading=ItemOreDensityScanner.readAt(origin.getX(),origin.getZ());
                h.assertTrue(ore!=null&&ore.resource.is(ModItems.BEDROCK_ORE_BASE.get())&&ore.tier==reading.tier()&&ore.acidType==reading.fluid()&&ore.acidAmountMb==reading.fluidAmount(),"Worldgen and scanner disagree on actual deposit tier/fluid");
                // Isolate one generated deposit and a cleared test shaft so
                // every charged cycle's production is exactly observable.
                for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(int dy=0;dy<8;dy++)if(dx!=0||dz!=0||dy!=0)level.setBlock(origin.offset(dx,dy,dz),Blocks.AIR.defaultBlockState(),3);
                level.setBlock(drillPos,ModBlocks.MINING_DRILL.get().defaultBlockState(),3);var machine=(MachineMiningDrillBlockEntity)level.getBlockEntity(drillPos);
                machine.getInventory().setStackInSlot(0,new ItemStack(ModItems.DRILLBIT_STEEL.get()));machine.enableDrill=true;machine.setEnergyStored(20_000);
                for(int step=0;step<7;step++)tick(h,machine);
                h.assertTrue(machine.getDrillDepth()==7&&machine.getEnergyStored()==18_600,"Real drill failed to descend to negative-Y bedrock with paid work");
                boolean high=reading.tier()==4;
                var fluids=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                if(high){
                    tick(h,machine);h.assertTrue(samples(machine).isEmpty(),"Tier1 bit bypassed original tier4 deposit");
                    machine.getInventory().setStackInSlot(0,new ItemStack(ModItems.DRILLBIT_TCALLOY.get()));
                    h.assertTrue(fluids.fill(new FluidStack(Fluids.WATER,4000),IFluidHandler.FluidAction.EXECUTE)==4000,"Drill rejected retained wrong-fluid fixture");tick(h,machine);
                    h.assertTrue(samples(machine).isEmpty()&&fluids.getFluidInTank(0).getAmount()==4000,"Wrong bore fluid produced samples or was consumed");
                    h.assertTrue(fluids.drain(4000,IFluidHandler.FluidAction.EXECUTE).getAmount()==4000&&fluids.fill(new FluidStack(ModFluids.SOLVENT.getSource(),4000),IFluidHandler.FluidAction.EXECUTE)==4000,"Empty bore tank could not safely switch to required solvent");
                }
                long before=machine.getEnergyStored();tick(h,machine);var first=samples(machine);
                h.assertTrue(first.size()==1&&first.get(0).getCount()==1&&level.getBlockState(origin).is(ModBlocks.ORE_BEDROCK.get())&&machine.getEnergyStored()==before-200,"Real deposit was exhausted or sample skipped its paid200HE work");
                double mult=high?1.1:1;h.assertTrue(ItemStack.matches(first.get(0),ItemBedrockOreBase.create(origin.getX(),origin.getZ(),mult)),"Drill source composition/fortune differs from scanner field");
                var snapshot=machine.saveWithoutMetadata();machine.load(snapshot);before=machine.getEnergyStored();tick(h,machine);
                h.assertTrue(samples(machine).get(0).getCount()==2&&machine.getEnergyStored()==before-200&&level.getBlockState(origin).is(ModBlocks.ORE_BEDROCK.get()),"Restart replay refunded work, erased source, or lost infinite paid drilling");
                if(high){tick(h,machine);h.assertTrue(samples(machine).get(0).getCount()==2&&fluids.getFluidInTank(0).isEmpty(),"Empty solvent tank continued producing free source material");}
                machine.setEnergyStored(0);tick(h,machine);h.assertTrue(samples(machine).get(0).getCount()==2,"Unpowered drill continued producing source material");
                return first.get(0).copy();
            }finally{
                for(var pos:saved.keySet())level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
                for(var cell:saved.entrySet()){level.setBlock(cell.getKey(),cell.getValue().state(),3);if(cell.getValue().nbt()!=null&&level.getBlockEntity(cell.getKey())!=null)level.getBlockEntity(cell.getKey()).load(cell.getValue().nbt());}
            }
    }
}
