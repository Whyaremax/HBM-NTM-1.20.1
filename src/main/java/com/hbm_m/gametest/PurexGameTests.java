package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachinePurexBlock;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.recipe.PurexRecipe;
import com.hbm_m.recipe.index.ModRecipeIndex;
import com.hbm_m.recipe.index.RecipeFingerprint;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemBlueprintFolder;
import dev.architectury.fluid.FluidStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import io.netty.buffer.Unpooled;

/** Dedicated-server tests of the actual PUREX controller, not recipe-registration smoke checks. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class PurexGameTests {
    private static final BlockPos POS=new BlockPos(3,1,3);
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static PurexRecipe recipe(String name,int duration){return new PurexRecipe(id("gametest/purex_"+name),
            List.of(new PurexRecipe.CountedIngredient(Ingredient.of(Items.IRON_INGOT),2)),
            List.of(new PurexRecipe.FluidIngredient(BuiltInRegistries.FLUID.getKey(Fluids.WATER),500)),
            List.of(new ItemStack(Items.GOLD_INGOT,2),new ItemStack(Items.DIAMOND),new ItemStack(Items.EMERALD),new ItemStack(Items.REDSTONE,3),new ItemStack(Items.LAPIS_LAZULI,4),new ItemStack(Items.QUARTZ,5)),
            List.of(FluidStack.create(Fluids.LAVA,100)),duration,100,ItemStack.EMPTY,null,null);}
    private static void withRecipe(GameTestHelper h,PurexRecipe recipe,Consumer<MachinePurexBlockEntity> action){
        var manager=h.getLevel().getRecipeManager();var old=new ArrayList<Recipe<?>>(manager.getRecipes());
        try{var changed=new ArrayList<>(old);changed.add(recipe);manager.replaceRecipes(changed);ModRecipeIndex.invalidateAll();
            h.setBlock(POS,ModBlocks.MACHINE_PUREX.get());action.accept((MachinePurexBlockEntity)h.getBlockEntity(POS));
        }finally{manager.replaceRecipes(old);ModRecipeIndex.invalidateAll();}h.succeed();
    }
    private static void tick(MachinePurexBlockEntity be){MachinePurexBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void feed(GameTestHelper h,MachinePurexBlockEntity be,PurexRecipe recipe){
        h.assertTrue(be.setSelectedRecipeId(recipe.getId()),"PUREX rejected registered selection");
        be.getInventory().setStackInSlot(4,new ItemStack(Items.IRON_INGOT,2));be.getInputTanks()[0].fillMb(Fluids.WATER,500);be.setEnergyStored(100_000);
    }
    @GameTest(template="empty",batch="purex") public static void sixCoproductsAreAtomicAndBlockedOutputsPausePaidWork(GameTestHelper h){
        var recipe=recipe("atomic",10);withRecipe(h,recipe,be->{feed(h,be,recipe);for(int i=0;i<5;i++)tick(be);
            h.assertTrue(be.getProgress()==5&&be.getEnergyStored()==99_500,"PUREX did not consume continuous power");
            for(int slot=7;slot<13;slot++)be.getInventory().setStackInSlot(slot,new ItemStack(Items.DIRT,64));
            for(int i=0;i<20;i++)tick(be);
            h.assertTrue(be.getProgress()==5&&be.getEnergyStored()==99_500&&be.getInventory().getStackInSlot(4).getCount()==2&&be.getInputTanks()[0].getFill()==500,"Blocked coproduct voided inputs, paid work or power");
            for(int slot=7;slot<13;slot++)be.getInventory().setStackInSlot(slot,ItemStack.EMPTY);
            for(int i=0;i<5;i++)tick(be);
            for(int i=0;i<6;i++)h.assertTrue(ItemStack.matches(be.getInventory().getStackInSlot(7+i),recipe.getItemOutputs().get(i)),"Missing or duplicated PUREX coproduct "+i);
            h.assertTrue(be.getInventory().getStackInSlot(4).isEmpty()&&be.getInputTanks()[0].isEmpty()&&be.getOutputTanks()[0].getFill()==100&&be.getEnergyStored()==99_000,"PUREX batch is not mass/energy exact");
        });
    }
    @GameTest(template="empty",batch="purex") public static void forgeNativePortsProtectActiveFeedAndStaleRawHandlersStayInvalid(GameTestHelper h){
        var recipe=recipe("ports",10);withRecipe(h,recipe,be->{h.assertTrue(be.setSelectedRecipeId(recipe.getId()),"Selection failed");
            var optional=be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP);var fluids=optional.orElseThrow(AssertionError::new);
            var itemOptional=be.getCapability(ForgeCapabilities.ITEM_HANDLER);var items=itemOptional.orElseThrow(AssertionError::new);
            var energyOptional=be.getCapability(ForgeCapabilities.ENERGY);var energy=energyOptional.orElseThrow(AssertionError::new);
            h.assertTrue(energy.receiveEnergy(1000,true)==1000&&be.getEnergyStored()==0&&energy.receiveEnergy(1000,false)==1000,"PUREX Forge power simulation/receive failed");
            var water=new net.minecraftforge.fluids.FluidStack(Fluids.WATER,500);
            h.assertTrue(fluids.fill(water,FluidAction.SIMULATE)==500&&be.getInputTanks()[0].isEmpty(),"Fluid simulation mutated input");
            h.assertTrue(fluids.fill(water,FluidAction.EXECUTE)==500&&be.getDemand(Fluids.WATER,0)==23_500,"Forge/native input mismatch");
            h.assertTrue(fluids.fill(new net.minecraftforge.fluids.FluidStack(Fluids.LAVA,100),FluidAction.EXECUTE)==0&&be.transferFluid(Fluids.LAVA,0,100)==100,"Wrong fluid entered PUREX");
            h.assertTrue(fluids.drain(500,FluidAction.EXECUTE).isEmpty(),"Automation stole active recipe feed");
            h.assertTrue(items.getSlots()==9&&items.insertItem(3,new ItemStack(Items.DIRT),false).getCount()==1,"Automation exposed utility/output insertion");
            be.invalidateCaps();h.assertTrue(!optional.isPresent()&&!itemOptional.isPresent()&&!energyOptional.isPresent(),"Capabilities remained valid after invalidate");be.reviveCaps();
            h.assertTrue(fluids.fill(water,FluidAction.EXECUTE)==0&&items.insertItem(0,new ItemStack(Items.IRON_INGOT),false).getCount()==1&&energy.receiveEnergy(1000,false)==0,"Captured pre-revival raw handler became live again");
            h.assertTrue(be.setSelectedRecipeId(null)&&be.isRecoveryPaused(),"Explicit recovery did not pause");
            var fresh=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(fresh.drain(500,FluidAction.EXECUTE).getAmount()==500&&be.getInputTanks()[0].isEmpty(),"Recovery cannot return retained inputs");tick(be);
            h.assertTrue(be.getSelectedRecipeId()==null&&be.isRecoveryPaused(),"Recovery auto-selected itself back into processing");
        });
    }
    @GameTest(template="empty",batch="purex") public static void legacySpeedAndPowerUpgradesUseOriginalMultipliers(GameTestHelper h){
        var recipe=recipe("upgrades",100);withRecipe(h,recipe,be->{feed(h,be,recipe);
            be.getInventory().setStackInSlot(2,new ItemStack(ModItems.UPGRADE_SPEED_3.get()));be.getInventory().setStackInSlot(3,new ItemStack(ModItems.UPGRADE_POWER_3.get()));
            tick(be);h.assertTrue(be.getProgress()==2&&be.getEnergyStored()==99_675,"PUREX speed3/power3 differs from original speed2, power3.25 multipliers");
        });
    }
    @GameTest(template="empty",batch="purex") public static void pooledRecipeRequiresInstalledFolderAndRemovalCancelsWithoutMaterialLoss(GameTestHelper h){
        var basic=recipe("pool",20);var pooled=new PurexRecipe(basic.getId(),basic.getItemInputs(),basic.getFluidInputs(),basic.getItemOutputs(),basic.getFluidOutputs(),20,100,null,null,"purex_test_pool");
        withRecipe(h,pooled,be->{h.assertTrue(!be.setSelectedRecipeId(pooled.getId()),"PUREX allowed pooled recipe without folder");
            var folder=new ItemStack(ModItems.BLUEPRINT_FOLDER.get());ItemBlueprintFolder.writeBlueprintPool(folder,"purex_test_pool");be.getInventory().setStackInSlot(1,folder);feed(h,be,pooled);tick(be);
            h.assertTrue(be.getProgress()==1,"Authorized pooled recipe did not run");be.getInventory().setStackInSlot(1,ItemStack.EMPTY);tick(be);
            h.assertTrue(be.getProgress()==0&&be.getSelectedRecipeId()==null&&be.getInventory().getStackInSlot(4).getCount()==2&&be.getInputTanks()[0].getFill()==500,"Folder removal lost inputs or continued unauthorized paid work");
        });
    }
    @GameTest(template="empty",batch="purex") public static void unchangedSaveResumesAndChangedSixthCoproductCancelsPaidWork(GameTestHelper h){
        var recipe=recipe("reload",20);withRecipe(h,recipe,be->{feed(h,be,recipe);for(int i=0;i<8;i++)tick(be);
            var saved=be.saveWithFullMetadata();var restored=new MachinePurexBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(saved);tick(restored);
            h.assertTrue(restored.getProgress()==9&&restored.getEnergyStored()==99_100&&restored.getInputTanks()[0].getFill()==500,"Unchanged save did not resume paid work exactly");
            var outputs=new ArrayList<>(recipe.getItemOutputs());outputs.set(5,new ItemStack(Items.NETHERITE_INGOT,5));
            var changed=new PurexRecipe(recipe.getId(),recipe.getItemInputs(),recipe.getFluidInputs(),outputs,recipe.getFluidOutputs(),recipe.getDuration(),recipe.getPowerConsumption(),ItemStack.EMPTY,null,null);
            h.assertTrue(!RecipeFingerprint.of(changed).equals(RecipeFingerprint.of(recipe)),"Sixth coproduct is missing from PUREX fingerprint");
            var manager=h.getLevel().getRecipeManager();var replacement=new ArrayList<Recipe<?>>(manager.getRecipes());replacement.removeIf(r->r.getId().equals(recipe.getId()));replacement.add(changed);manager.replaceRecipes(replacement);ModRecipeIndex.invalidateAll();
            var changedRestore=new MachinePurexBlockEntity(be.getBlockPos(),be.getBlockState());changedRestore.setLevel(h.getLevel());changedRestore.load(saved);tick(changedRestore);
            h.assertTrue(changedRestore.getProgress()<=1&&changedRestore.getInventory().getStackInSlot(4).getCount()==2&&changedRestore.getInputTanks()[0].getFill()==500&&changedRestore.getInventory().getStackInSlot(7).isEmpty(),"Changed recipe reused old paid work or lost ingredients");
        });
    }
    @GameTest(template="empty",batch="purex") public static void incompatibleRetargetRetainsFluidsAndRequiresExplicitRecovery(GameTestHelper h){
        var recipe=recipe("retarget",10);withRecipe(h,recipe,be->{feed(h,be,recipe);tick(be);
            var changed=new PurexRecipe(id("gametest/purex_lava_feed"),recipe.getItemInputs(),List.of(new PurexRecipe.FluidIngredient(BuiltInRegistries.FLUID.getKey(Fluids.LAVA),500)),recipe.getItemOutputs(),List.of(),10,100,ItemStack.EMPTY,null,null);
            var manager=h.getLevel().getRecipeManager();var definitions=new ArrayList<Recipe<?>>(manager.getRecipes());definitions.add(changed);manager.replaceRecipes(definitions);ModRecipeIndex.invalidateAll();
            h.assertTrue(!be.setSelectedRecipeId(changed.getId())&&be.getInputTanks()[0].getStoredFluid()==Fluids.WATER&&be.getProgress()==1,"Retarget silently destroyed retained fluids or active work");
            be.setSelectedRecipeId(null);var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(fluid.drain(500,FluidAction.EXECUTE).getAmount()==500,"Retained fluid is stranded");
            h.assertTrue(be.setSelectedRecipeId(changed.getId())&&fluid.fill(new net.minecraftforge.fluids.FluidStack(Fluids.LAVA,500),FluidAction.EXECUTE)==500,"Recovered tank cannot accept explicitly selected new feed");
        });
    }
    @GameTest(template="empty",batch="purex") public static void originalFiveCubeHasBaseRingPortsAndNoUpperAutomation(GameTestHelper h){
        h.setBlock(POS,ModBlocks.MACHINE_PUREX.get());var be=(MachinePurexBlockEntity)h.getBlockEntity(POS);var base=be.getBlockPos();
        int parts=0,ports=0;for(int y=0;y<5;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
            if(x==0&&y==0&&z==0)continue;
            h.assertTrue(h.getLevel().getBlockEntity(base.offset(x,y,z)) instanceof UniversalMachinePartBlockEntity,"Missing PUREX structural cell");
            var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(base.offset(x,y,z));parts++;
            boolean ring=y==0&&(Math.abs(x)==2||Math.abs(z)==2);
            boolean exposed=part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent();
            h.assertTrue(exposed==ring,"PUREX connector roles do not match original base ring");if(exposed)ports++;
        }h.assertTrue(parts==124&&ports==16,"PUREX dimensions or ring-port count differ from legacy");h.succeed();
    }
    @GameTest(template="empty",batch="purex") public static void boundedRecipeNetworkRoundtripKeepsAllSixOutputs(GameTestHelper h){
        var recipe=recipe("network",200);var buffer=new FriendlyByteBuf(Unpooled.buffer());try{PurexRecipe.Serializer.INSTANCE.toNetwork(buffer,recipe);var restored=PurexRecipe.Serializer.INSTANCE.fromNetwork(recipe.getId(),buffer);
            h.assertTrue(restored.getItemOutputs().size()==6&&RecipeFingerprint.of(restored).equals(RecipeFingerprint.of(recipe)),"PUREX wire format lost coproducts/counts/fluids");
        }finally{buffer.release();}
        boolean rejected=false;try{new PurexRecipe(id("bad"),recipe.getItemInputs(),recipe.getFluidInputs(),java.util.Collections.nCopies(7,new ItemStack(Items.DIAMOND)),List.of(),10,100,null,null,null);}catch(IllegalArgumentException expected){rejected=true;}
        h.assertTrue(rejected,"PUREX parser accepted a seventh item output");h.succeed();
    }
}
