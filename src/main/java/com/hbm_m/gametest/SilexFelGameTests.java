package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.block.machines.MachineSilexBlock;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.blockentity.machines.MachineSilexBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.SilexRecipe;
import com.hbm_m.recipe.SilexWavelength;
import com.hbm_m.recipe.index.ModRecipeIndex;
import com.hbm_m.recipe.index.RecipeFingerprint;
import io.netty.buffer.Unpooled;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real powered FEL geometry and chemistry, never direct wavelength/solution injection. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SilexFelGameTests {
    private static final BlockPos FEL=new BlockPos(6,1,4),SILEX=FEL.east(8);
    private record Rig(MachineFelBlockEntity fel,MachineSilexBlockEntity silex){}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static ItemStack crystal(String name){var item=BuiltInRegistries.ITEM.get(id("laser_crystal_"+name));if(item==Items.AIR)throw new AssertionError("Missing real FEL crystal "+name);return new ItemStack(item);}
    private static SilexRecipe recipe(String name,SilexWavelength wave){return new SilexRecipe(id("gametest/silex_"+name),Ingredient.of(Items.IRON_INGOT),null,900,100,wave,List.of(new SilexRecipe.WeightedOutput(new ItemStack(Items.GOLD_NUGGET),6),new SilexRecipe.WeightedOutput(new ItemStack(Items.DIAMOND),3)));}
    private static void withRecipe(GameTestHelper h,SilexRecipe recipe,Consumer<Rig> action){var manager=h.getLevel().getRecipeManager();var old=new ArrayList<Recipe<?>>(manager.getRecipes());try{var recipes=new ArrayList<>(old);recipes.add(recipe);manager.replaceRecipes(recipes);ModRecipeIndex.invalidateAll();h.setBlock(FEL,ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING,Direction.EAST));h.setBlock(SILEX,ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING,Direction.EAST));var rig=new Rig((MachineFelBlockEntity)h.getBlockEntity(FEL),(MachineSilexBlockEntity)h.getBlockEntity(SILEX));action.accept(rig);}finally{manager.replaceRecipes(old);ModRecipeIndex.invalidateAll();}h.succeed();}
    private static void tick(MachineSilexBlockEntity be){MachineSilexBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void pulse(Rig rig){MachineFelBlockEntity.tick(rig.fel.getLevel(),rig.fel.getBlockPos(),rig.fel.getBlockState(),rig.fel);tick(rig.silex);}
    private static void run(Rig rig,int count){for(int i=0;i<count;i++)pulse(rig);}
    private static void loadSolid(GameTestHelper h,Rig rig){rig.silex.getInventory().setStackInSlot(0,new ItemStack(Items.IRON_INGOT));h.assertTrue(rig.silex.getTank().fillMb(ModFluids.PEROXIDE.getSource(),900)==900,"Cannot fill peroxide");for(int i=0;i<21;i++)tick(rig.silex);h.assertTrue(rig.silex.getCurrentFill()==900&&rig.silex.getInventory().getStackInSlot(0).isEmpty()&&rig.silex.getTank().isEmpty()&&rig.silex.getProgress()==0,"Item dissolution did not conserve one source and900mB peroxide without fabricating laser progress");rig.fel.getInventory().setStackInSlot(1,crystal("bismuth"));rig.fel.setEnergyStored(MachineFelBlockEntity.MAX_POWER);rig.fel.setOn(true);}
    private static int count(MachineSilexBlockEntity be,net.minecraft.world.item.Item item){int count=0;for(int slot=4;slot<11;slot++)if(be.getInventory().getStackInSlot(slot).is(item))count+=be.getInventory().getStackInSlot(slot).getCount();return count;}
    @GameTest(template="silex_beam",batch="silex_fel") public static void ninePaidVisibleLaserCyclesProduceExactWeightedPrimeDistribution(GameTestHelper h){var recipe=recipe("prime",SilexWavelength.VISIBLE);withRecipe(h,recipe,rig->{loadSolid(h,rig);run(rig,900);h.assertTrue(count(rig.silex,Items.GOLD_NUGGET)==6&&count(rig.silex,Items.DIAMOND)==3&&rig.silex.getCurrentFill()==0&&rig.silex.getRecipeIndex()%9==0,"Prime137 deterministic cycle lost weighted isotope distribution or solution mass");h.assertTrue(rig.fel.getEnergyStored()==MachineFelBlockEntity.MAX_POWER-900*SilexWavelength.VISIBLE.energyPerTick()&&!rig.fel.isMissingValidSilex(),"FEL did not pay exact external laser energy or detect the aligned chamber");h.assertTrue(!rig.silex.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Passive SILEX advertises an internal power bypass");});}
    @GameTest(template="silex_beam",batch="silex_fel") public static void wavelengthSpeedPowerAndCrystalValidationAreReal(GameTestHelper h){withRecipe(h,recipe("speed",SilexWavelength.IR),rig->{loadSolid(h,rig);run(rig,49);h.assertTrue(rig.silex.getProgress()==98&&count(rig.silex,Items.GOLD_NUGGET)==0,"Visible laser does not double IR separation speed");run(rig,1);h.assertTrue(count(rig.silex,Items.GOLD_NUGGET)==1&&rig.silex.getCurrentFill()==800,"Faster wavelength did not complete exactly one cycle");rig.fel.getInventory().setStackInSlot(1,new ItemStack(Items.DIAMOND));run(rig,100);h.assertTrue(!rig.fel.isActive()&&rig.silex.getProgress()==0&&rig.silex.getCurrentFill()==800,"An arbitrary crystal or missing laser bypassed FEL wavelength validation");});}
    @GameTest(template="silex_beam",batch="silex_fel") public static void weakerUnpoweredAndObstructedLasersCannotAdvanceAChamber(GameTestHelper h){withRecipe(h,recipe("gates",SilexWavelength.VISIBLE),rig->{loadSolid(h,rig);rig.fel.getInventory().setStackInSlot(1,crystal("co2"));run(rig,20);h.assertTrue(rig.silex.getProgress()==0&&rig.silex.getCurrentFill()==900,"Insufficient wavelength separated material");rig.fel.getInventory().setStackInSlot(1,crystal("bismuth"));rig.fel.setEnergyStored(SilexWavelength.VISIBLE.energyPerTick()-1);run(rig,20);h.assertTrue(!rig.fel.isActive()&&rig.silex.getProgress()==0,"An unpaid FEL produced work credits");rig.fel.setEnergyStored(1_000_000);h.setBlock(FEL.east(4).above(),Blocks.BEDROCK);run(rig,20);h.assertTrue(rig.fel.getDistance()==4&&rig.fel.isMissingValidSilex()&&!rig.silex.hasLaser()&&rig.silex.getCurrentFill()==900,"Opaque obstruction did not terminate the bounded beam");h.setBlock(FEL.east(4).above(),Blocks.AIR);run(rig,1);h.assertTrue(rig.silex.getProgress()==1&&rig.silex.hasLaser(),"Clearing the beam did not restore real optical processing");});}
    @GameTest(template="silex_beam",batch="silex_fel") public static void allSevenOutputSlotsBlockWithoutConsumingMoreSolution(GameTestHelper h){withRecipe(h,recipe("queue",SilexWavelength.VISIBLE),rig->{loadSolid(h,rig);for(int slot=4;slot<11;slot++)rig.silex.getInventory().setStackInSlot(slot,new ItemStack(Items.DIRT,64));run(rig,150);h.assertTrue(rig.silex.getCurrentFill()==900&&rig.silex.getProgress()==0,"Congested output queue discarded solution");for(int slot=4;slot<11;slot++)rig.silex.getInventory().setStackInSlot(slot,ItemStack.EMPTY);run(rig,100);h.assertTrue(rig.silex.getCurrentFill()==800&&count(rig.silex,Items.GOLD_NUGGET)==1,"Unblocked queue duplicated or lost a weighted output");});}
    @GameTest(template="silex_beam",batch="silex_fel") public static void actualSolutionProgressAndLaserIdentityResumeThroughSavedBlockEntities(GameTestHelper h){
        withRecipe(h,recipe("restart",SilexWavelength.VISIBLE),rig->{
            loadSolid(h,rig);run(rig,40);tick(rig.silex);
            h.assertTrue(rig.silex.getProgress()==40&&!rig.silex.hasLaser(),"A missing pulse erased already-paid work instead of pausing");
            var chamberTag=rig.silex.saveWithFullMetadata();var laserTag=rig.fel.saveWithFullMetadata();
            var chamber=new MachineSilexBlockEntity(rig.silex.getBlockPos(),rig.silex.getBlockState());chamber.load(chamberTag);
            var laser=new MachineFelBlockEntity(rig.fel.getBlockPos(),rig.fel.getBlockState());laser.load(laserTag);
            h.getLevel().setBlockEntity(chamber);h.getLevel().setBlockEntity(laser);var restored=new Rig(laser,chamber);
            tick(chamber);h.assertTrue(chamber.getProgress()==40&&chamber.getCurrentFill()==900&&chamber.getSolutionRecipeId()!=null,"First post-restart chamber tick erased serialized paid work before FEL tick");
            run(restored,60);
            h.assertTrue(chamber.getCurrentFill()==800&&count(chamber,Items.GOLD_NUGGET)==1&&laser.getEnergyStored()==MachineFelBlockEntity.MAX_POWER-100*SilexWavelength.VISIBLE.energyPerTick(),"Restored real laser/chamber failed exact remaining cycle or replayed energy");
        });
    }
    @GameTest(template="silex_beam",batch="silex_fel") public static void changedRecipeHoldsOriginalSolutionInsteadOfReusingPaidWork(GameTestHelper h){var original=recipe("reload",SilexWavelength.VISIBLE);withRecipe(h,original,rig->{loadSolid(h,rig);run(rig,40);var replacement=new SilexRecipe(original.getId(),original.getItemInput(),null,900,100,SilexWavelength.VISIBLE,List.of(new SilexRecipe.WeightedOutput(new ItemStack(Items.NETHERITE_INGOT),1)));var manager=h.getLevel().getRecipeManager();var all=new ArrayList<Recipe<?>>(manager.getRecipes());all.removeIf(r->r.getId().equals(original.getId()));all.add(replacement);manager.replaceRecipes(all);ModRecipeIndex.invalidateAll();run(rig,100);h.assertTrue(!rig.silex.isRecipeCompatible()&&rig.silex.getCurrentFill()==900&&rig.silex.getProgress()==0&&count(rig.silex,Items.NETHERITE_INGOT)==0,"Recipe reload reinterpreted dissolved identity, retained old work, or voided the solution");h.assertTrue(!rig.silex.setInputFluid(ModFluids.UF6.getSource()),"Incompatible solution was deleted by fluid retargeting");});}
    @GameTest(template="silex_beam",batch="silex_fel") public static void directGasFeedRequiresRealLaserAndPausesForSafeFluidRecovery(GameTestHelper h){var recipe=new SilexRecipe(id("gametest/silex_gas"),Ingredient.EMPTY,id("uf6"),1000,100,SilexWavelength.VISIBLE,List.of(new SilexRecipe.WeightedOutput(new ItemStack(Items.GOLD_NUGGET),1)));withRecipe(h,recipe,rig->{h.assertTrue(rig.silex.setInputFluid(ModFluids.UF6.getSource()),"Direct gas feed cannot be selected");var fluid=rig.silex.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(fluid.fill(new FluidStack(ModFluids.UF6.getSource(),200),FluidAction.SIMULATE)==200&&rig.silex.getTank().isEmpty(),"Gas simulation changed material");fluid.fill(new FluidStack(ModFluids.UF6.getSource(),200),FluidAction.EXECUTE);for(int i=0;i<2;i++)tick(rig.silex);h.assertTrue(rig.silex.getCurrentFill()==100&&rig.silex.getTank().getFill()==100&&rig.silex.getProgress()==0,"Direct feed ignored50mB/t limit or created unpowered work");rig.silex.setRecoveryPaused(true);h.assertTrue(fluid.drain(100,FluidAction.EXECUTE).getAmount()==100&&rig.silex.getCurrentFill()==100,"Recovery cannot drain the last raw gas without deleting solution");rig.silex.setRecoveryPaused(false);rig.fel.getInventory().setStackInSlot(1,crystal("bismuth"));rig.fel.setEnergyStored(2_000_000);rig.fel.setOn(true);run(rig,100);h.assertTrue(rig.silex.getCurrentFill()==0&&count(rig.silex,Items.GOLD_NUGGET)==1,"Direct gas does not complete through a paid external laser");});}
    @GameTest(template="silex_beam",batch="silex_fel") public static void realNativeEnergyAndFluidPortsInvalidateCapturedRawCapabilities(GameTestHelper h){withRecipe(h,recipe("caps",SilexWavelength.VISIBLE),rig->{var sourcePos=rig.fel.getBlockPos().west(4).above();var port=h.getLevel().getBlockEntity(sourcePos);h.assertTrue(port!=null&&port.getCapability(ForgeCapabilities.ENERGY,Direction.WEST).isPresent(),"Missing original rear FEL power port");var energyOptional=rig.fel.getCapability(ForgeCapabilities.ENERGY);var energy=energyOptional.orElseThrow(AssertionError::new);h.assertTrue(energy.receiveEnergy(123456,true)==123456&&rig.fel.getEnergyStored()==0&&energy.receiveEnergy(123456,false)==123456,"FEL rejects external power or mutates simulated power");var fluidOptional=rig.silex.getCapability(ForgeCapabilities.FLUID_HANDLER);var fluid=fluidOptional.orElseThrow(AssertionError::new);var itemsOptional=rig.silex.getCapability(ForgeCapabilities.ITEM_HANDLER);var items=itemsOptional.orElseThrow(AssertionError::new);rig.fel.invalidateCaps();rig.silex.invalidateCaps();rig.fel.reviveCaps();rig.silex.reviveCaps();h.assertTrue(!energyOptional.isPresent()&&!fluidOptional.isPresent()&&!itemsOptional.isPresent()&&energy.receiveEnergy(100,false)==0&&fluid.fill(new FluidStack(ModFluids.PEROXIDE.getSource(),100),FluidAction.EXECUTE)==0&&items.insertItem(0,new ItemStack(Items.IRON_INGOT),false).getCount()==1,"Captured capabilities became live again after revival");});}
    @GameTest(template="empty",batch="silex_fel") public static void boundedDefinitionsRoundtripAndCannotBeMutatedByOutputConsumers(GameTestHelper h){var recipe=recipe("wire",SilexWavelength.VISIBLE);String before=RecipeFingerprint.of(recipe);recipe.getOutputs().get(0).stack().setCount(64);h.assertTrue(RecipeFingerprint.of(recipe).equals(before),"Mutable output stack changed a live SILEX definition");var buffer=new FriendlyByteBuf(Unpooled.buffer());try{SilexRecipe.Serializer.INSTANCE.toNetwork(buffer,recipe);var copy=SilexRecipe.Serializer.INSTANCE.fromNetwork(recipe.getId(),buffer);h.assertTrue(RecipeFingerprint.of(copy).equals(before),"SILEX wire format lost weights/source/wavelength");}finally{buffer.release();}boolean rejected=false;try{new SilexRecipe(id("bad137"),Ingredient.of(Items.IRON_INGOT),null,900,100,SilexWavelength.VISIBLE,List.of(new SilexRecipe.WeightedOutput(new ItemStack(Items.GOLD_NUGGET),137)));}catch(IllegalArgumentException expected){rejected=true;}h.assertTrue(rejected,"Prime137 cursor accepts unreachable weighted outcome bands");h.succeed();}
    @GameTest(template="empty",batch="silex_fel") public static void staleDetachedFelTicksDoNotForceUnloadedChunks(GameTestHelper h){var pos=new BlockPos(25_000_000,200,-25_000_000);h.assertTrue(!h.getLevel().hasChunkAt(pos),"No-force FEL fixture is already loaded");var be=new MachineFelBlockEntity(pos,ModBlocks.FEL.get().defaultBlockState());be.getInventory().setStackInSlot(1,crystal("bismuth"));be.setEnergyStored(1_000_000);be.setOn(true);be.setLevel(h.getLevel());MachineFelBlockEntity.tick(h.getLevel(),pos,be.getBlockState(),be);h.assertTrue(!h.getLevel().hasChunkAt(pos),"FEL discovery forced an unloaded chunk");h.succeed();}
    @GameTest(template="silex_beam",batch="silex_fel") public static void perpendicularTooCloseAndOutOfRangeChambersNeverReceiveWork(GameTestHelper h){
        withRecipe(h,recipe("alignment",SilexWavelength.VISIBLE),rig->{
            rig.fel.getInventory().setStackInSlot(1,crystal("bismuth"));rig.fel.setEnergyStored(2_000_000);rig.fel.setOn(true);
            h.setBlock(SILEX,ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING,Direction.NORTH));pulse(rig);
            h.assertTrue(!rig.silex.hasLaser()&&rig.fel.isMissingValidSilex(),"Perpendicular optical chamber accepted laser");
            h.setBlock(SILEX,Blocks.AIR);var near=FEL.east(5);h.setBlock(near,ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING,Direction.EAST));var nearBe=(MachineSilexBlockEntity)h.getBlockEntity(near);pulse(new Rig(rig.fel,nearBe));
            h.assertTrue(!nearBe.hasLaser()&&rig.fel.isMissingValidSilex(),"Chamber inside original minimum spacing accepted laser");
            h.setBlock(near,Blocks.AIR);var far=FEL.east(25);h.setBlock(far,ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING,Direction.EAST));var farBe=(MachineSilexBlockEntity)h.getBlockEntity(far);pulse(new Rig(rig.fel,farBe));
            h.assertTrue(!farBe.hasLaser()&&rig.fel.getDistance()==24&&rig.fel.isMissingValidSilex(),"FEL processed beyond its bounded24-cell range");
        });
    }
    @GameTest(template="silex_beam",batch="silex_fel") public static void adjacentChambersRequireAnAirGapAndInvalidLayoutIsNotDeleted(GameTestHelper h){
        withRecipe(h,recipe("spacing",SilexWavelength.VISIBLE),rig->{
            var second=SILEX.east(3);h.setBlock(second,ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING,Direction.EAST));var other=(MachineSilexBlockEntity)h.getBlockEntity(second);
            rig.fel.getInventory().setStackInSlot(1,crystal("bismuth"));rig.fel.setEnergyStored(1_000_000);rig.fel.setOn(true);pulse(rig);tick(other);
            h.assertTrue(rig.silex.hasLaser()&&!other.hasLaser()&&h.getBlockEntity(second)==other,"Missing inter-chamber gap was accepted or erased the invalid machine");
        });
    }
    @GameTest(template="silex_beam",batch="silex_fel") public static void beamEffectsRespectIndependentHotAndBlindingHazardToggles(GameTestHelper h){
        withRecipe(h,recipe("hazards",SilexWavelength.VISIBLE),rig->{
            var config=ModClothConfig.get();boolean oldHot=config.enableHotHazard,oldBlind=config.enableBlindingHazard;var pig=EntityType.PIG.create(h.getLevel());if(pig==null)throw new AssertionError("No beam hazard fixture pig");
            try{
                var pos=rig.fel.getBlockPos().east(4).above();pig.moveTo(pos.getX()+.5,pos.getY()+.25,pos.getZ()+.5,0,0);pig.setNoAi(true);h.getLevel().addFreshEntity(pig);
                rig.fel.getInventory().setStackInSlot(1,crystal("bismuth"));rig.fel.setEnergyStored(1_000_000);rig.fel.setOn(true);config.enableHotHazard=false;config.enableBlindingHazard=false;run(rig,20);
                h.assertTrue(!pig.isOnFire()&&!pig.hasEffect(MobEffects.BLINDNESS),"Disabled laser hazards still affected entities");
                config.enableHotHazard=true;config.enableBlindingHazard=true;run(rig,20);
                h.assertTrue(pig.isOnFire()&&pig.hasEffect(MobEffects.BLINDNESS)&&pig.getEffect(MobEffects.BLINDNESS).getDuration()<=60,"Enabled visible beam lacks finite hot/blinding feedback");
            }finally{config.enableHotHazard=oldHot;config.enableBlindingHazard=oldBlind;pig.discard();}
        });
    }
    @GameTest(template="silex_beam",batch="silex_fel",timeoutTicks=220) public static void actualServerTickersDriveARegisteredChemistryRecipeThroughRealFel(GameTestHelper h){
        var recipe=h.getLevel().getRecipeManager().getAllRecipesFor(SilexRecipe.Type.INSTANCE).stream().filter(r->r.getFluidInput()==null&&r.getWavelength().ordinal()<=SilexWavelength.VISIBLE.ordinal()&&r.getItemInput().getItems().length>0).findFirst().orElseThrow();
        h.setBlock(FEL,ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING,Direction.EAST));h.setBlock(SILEX,ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING,Direction.EAST));
        var laser=(MachineFelBlockEntity)h.getBlockEntity(FEL);var chamber=(MachineSilexBlockEntity)h.getBlockEntity(SILEX);
        chamber.getInventory().setStackInSlot(0,recipe.getItemInput().getItems()[0].copyWithCount(1));chamber.getTank().fillMb(ModFluids.PEROXIDE.getSource(),recipe.getDissolvedAmount());
        laser.getInventory().setStackInSlot(1,crystal("bismuth"));laser.setEnergyStored(MachineFelBlockEntity.MAX_POWER);laser.setOn(true);
        h.runAfterDelay(160,()->{
            int produced=0;for(int slot=4;slot<11;slot++)produced+=chamber.getInventory().getStackInSlot(slot).getCount();
            h.assertTrue(produced>0&&chamber.getInventory().getStackInSlot(0).isEmpty()&&chamber.getTank().isEmpty()&&laser.getEnergyStored()<MachineFelBlockEntity.MAX_POWER&&!laser.isMissingValidSilex(),"Actual world tickers did not dissolve and separate a registered source through a paid aligned FEL");h.succeed();
        });
    }
    @GameTest(template="silex_beam",batch="silex_fel") public static void felAutomationEnforcesOneCrystalAndPreservesAllInsertionRemainders(GameTestHelper h){
        withRecipe(h,recipe("crystal_slot",SilexWavelength.VISIBLE),rig->{
            var items=rig.fel.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            var stack=crystal("bismuth").copyWithCount(64);
            h.assertTrue(items.getSlotLimit(1)==1&&items.insertItem(1,stack,true).getCount()==63&&items.getStackInSlot(1).isEmpty()&&stack.getCount()==64,"Simulated crystal insertion ignored the one-item limit or mutated stacks");
            h.assertTrue(items.insertItem(1,stack,false).getCount()==63&&items.getStackInSlot(1).getCount()==1&&stack.getCount()==64,"Executed crystal insertion lost its exact63-item remainder");
            h.assertTrue(items.insertItem(1,stack,false).getCount()==64&&items.getStackInSlot(1).getCount()==1,"Occupied crystal slot accepted a second crystal");
            rig.fel.setOn(true);h.assertTrue(items.extractItem(1,1,false).isEmpty()&&items.getStackInSlot(1).getCount()==1,"Automation removed the crystal while FEL was switched on");
            rig.fel.setOn(false);h.assertTrue(items.extractItem(1,1,true).getCount()==1&&items.getStackInSlot(1).getCount()==1,"Simulated off-state extraction mutated the crystal slot");
            h.assertTrue(items.extractItem(1,1,false).getCount()==1&&items.getStackInSlot(1).isEmpty(),"Switched-off FEL cannot recover its crystal");
            rig.fel.getInventory().setStackInSlot(1,stack.copy());
            h.assertTrue(items.insertItem(1,stack,false).getCount()==64&&items.getStackInSlot(1).getCount()==64,"New slot limit truncated an existing oversized legacy crystal stack");
            rig.fel.invalidateCaps();rig.fel.reviveCaps();
            h.assertTrue(items.getStackInSlot(1).isEmpty()&&items.insertItem(1,stack,false).getCount()==64&&rig.fel.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).getStackInSlot(1).getCount()==64,"Stale item view revived or concealed a lost legacy stack");
        });
    }
}
