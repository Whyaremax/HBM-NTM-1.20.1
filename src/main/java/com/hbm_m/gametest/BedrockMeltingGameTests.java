package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.inventory.material.MaterialStack;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.industrial.BedrockOreFragments;
import com.hbm_m.item.industrial.BedrockOreFragments.Kind;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual paid crucible work; no rounded whole-ingot substitute for fragments. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class BedrockMeltingGameTests {
    private static final BlockPos POS = new BlockPos(5,3,5);
    private static MachineCrucibleBlockEntity place(GameTestHelper h) {
        h.setBlock(POS,ModBlocks.CRUCIBLE.get());
        return (MachineCrucibleBlockEntity)h.getBlockEntity(POS);
    }
    private static void ticks(GameTestHelper h,MachineCrucibleBlockEntity machine,int count) {
        for(int step=0;step<count;step++)MachineCrucibleBlockEntity.serverTick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);
    }
    private static void charge(GameTestHelper h,MachineCrucibleBlockEntity machine,int amount) {
        var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int remaining=amount;remaining>0;){int accepted=power.receiveEnergy(Math.min(500,remaining),false);h.assertTrue(accepted>0,"Crucible rejected actual FE heat");remaining-=accepted;}
    }
    private static int whole(MachineCrucibleBlockEntity machine,MaterialType type) {
        return machine.getMoltenPool().stream().filter(stack->stack.type==type).mapToInt(stack->stack.amount).sum();
    }
    @GameTest(template="empty",batch="bedrock_melting")
    public static void onlyExplicitHotIsotopeFragmentsEmitAndNaturalSmallPortionsStaySafe(GameTestHelper h) {
        for(var kind:Kind.values()){
            float expected=switch(kind){case RADIUM->7.5F/9F;case POLONIUM->75F/9F;case TECHNETIUM->2.75F/9F;default->0F;};
            float actual=com.hbm_m.hazard.HazardSystem.getHazardLevelFromStack(BedrockOreFragments.stack(kind,1),com.hbm_m.hazard.HazardRegistry.RADIATION);
            h.assertTrue(Math.abs(actual-expected)<.00001F,"Fragment radiation is not its explicitly assigned material fraction: "+kind+"="+actual);
        }
        h.succeed();
    }
    @GameTest(template="silex_beam",batch="bedrock_melting",timeoutTicks=400)
    public static void nineRealIronFragmentsMeltToExactlyOneIngotAcrossSaveReload(GameTestHelper h) {
        var machine=place(h);machine.getModItemStackHandler().setStackInSlot(0,BedrockOreFragments.stack(Kind.IRON,9));charge(h,machine,6000);
        ticks(h,machine,200);
        h.assertTrue(whole(machine,MaterialType.IRON)==111&&machine.getFractionalMeltNinths(MaterialType.IRON)==1,"First source fragment was rounded or inflated");
        var snapshot=machine.saveWithoutMetadata();machine.load(snapshot);ticks(h,machine,1600);
        h.assertTrue(machine.getItemHandler().getStackInSlot(0).isEmpty()&&whole(machine,MaterialType.IRON)==1000
                &&machine.getFractionalMeltNinths(MaterialType.IRON)==0&&machine.heat==600,"Nine paid source fragments lost mass/carry/heat through reload");
        var entry=CrucibleSmeltingRecipes.resolve(BedrockOreFragments.stack(Kind.IRON,1));
        h.assertTrue(entry!=null&&entry.exactInputCount()==9&&entry.exactOutputMb()==1000,"JEI/audit common exact-batch contract is wrong");h.succeed();
    }
    @GameTest(template="silex_beam",batch="bedrock_melting",timeoutTicks=400)
    public static void distinctElementFractionsNeverPoolAndFractionalVolumeReservesCapacity(GameTestHelper h) {
        var machine=place(h);charge(h,machine,2000);
        machine.getModItemStackHandler().setStackInSlot(0,BedrockOreFragments.stack(Kind.IRON,1));ticks(h,machine,200);
        machine.getModItemStackHandler().setStackInSlot(0,BedrockOreFragments.stack(Kind.GOLD,8));ticks(h,machine,400);
        h.assertTrue(whole(machine,MaterialType.IRON)==111&&whole(machine,MaterialType.GOLD)==222
                &&machine.getFractionalMeltNinths(MaterialType.IRON)==1&&machine.getFractionalMeltNinths(MaterialType.GOLD)==2,"Different elements borrowed each other's fractional mass");
        // A genuine earned fraction also occupies tank volume. Fill remaining
        // whole-mB space explicitly to test the boundary, not to claim production.
        machine.getMoltenPool().clear();machine.getMoltenPool().add(new MaterialStack(MaterialType.IRON,18000));
        int before=machine.getItemHandler().getStackInSlot(0).getCount();charge(h,machine,1000);ticks(h,machine,200);
        h.assertTrue(machine.getItemHandler().getStackInSlot(0).getCount()==before&&whole(machine,MaterialType.IRON)==18000,"Fractional/whole tank overflow consumed an input");h.succeed();
    }
    @GameTest(template="silex_beam",batch="bedrock_melting")
    public static void oldSavesAndInvalidFractionalPersistenceCannotMintMaterial(GameTestHelper h) {
        var machine=place(h);var old=machine.saveWithoutMetadata();old.remove("melt_ninths");machine.load(old);
        for(var type:MaterialType.values())h.assertTrue(machine.getFractionalMeltNinths(type)==0,"Legacy save gained a fraction");
        var fractions=new ListTag();
        for(int value:new int[]{-1,9,Integer.MAX_VALUE}){var entry=new CompoundTag();entry.putInt("material",MaterialType.IRON.id);entry.putInt("ninths",value);fractions.add(entry);}
        var unknown=new CompoundTag();unknown.putInt("material",Integer.MAX_VALUE);unknown.putInt("ninths",8);fractions.add(unknown);
        old.put("melt_ninths",fractions);old.putInt("progress",Integer.MAX_VALUE);machine.load(old);
        h.assertTrue(machine.getFractionalMeltNinths(MaterialType.IRON)==0&&machine.getMoltenPool().isEmpty()&&machine.getData().get(0)<200,"Corrupt fractional/progress save minted material");h.succeed();
    }

    @GameTest(template="silex_beam",batch="bedrock_melting")
    public static void oldRawForgeHeaterCannotMutateHeatAfterInvalidationRevivalOrRemoval(GameTestHelper h) {
        var machine=place(h);var optional=machine.getCapability(ForgeCapabilities.ENERGY);var old=optional.orElseThrow(AssertionError::new);
        h.assertTrue(old.receiveEnergy(500,true)==500&&machine.heat==0&&old.receiveEnergy(500,false)==500&&machine.heat==500,"Actual heater simulation/execution contract failed");
        machine.invalidateCaps();h.assertTrue(!optional.isPresent()&&old.receiveEnergy(500,false)==0&&old.receiveEnergy(500,true)==0&&old.getEnergyStored()==0&&machine.heat==500,"Invalidated rawFE heater remained active");
        machine.reviveCaps();var fresh=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(fresh.receiveEnergy(500,false)==500&&old.receiveEnergy(500,false)==0&&machine.heat==1000&&!fresh.canExtract()&&fresh.extractEnergy(500,false)==0,"Old heater generation revived or heater invented FE export");
        h.setBlock(POS,net.minecraft.world.level.block.Blocks.AIR);h.assertTrue(fresh.receiveEnergy(500,false)==0&&machine.heat==1000,"Removed crucible accepted power through captured rawFE handler");h.succeed();
    }
}
