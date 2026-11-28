package com.hbm_m.gametest;

import com.hbm_m.api.fluids.ForgeFluidHandlerAdapter;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.blockentity.machines.MachinePyroOvenBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.MoldCastingRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Genuine source catalyst, construction and useful paid coproduct processing. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ReformerProgressionGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static Item ingot(ModIngots material){return ModItems.getIngot(material).get();}
    private static ItemStack stack(Item item,int count){return new ItemStack(item,count);}
    private static TransientCraftingContainer grid(Item plastic,Item bismoid,Item cobalt){
        var grid=new TransientCraftingContainer(new AbstractContainerMenu(null,-1){
            @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
            @Override public boolean stillValid(Player player){return true;}
        },3,3);
        for(int slot:new int[]{0,2,3,5,6,8})grid.setItem(slot,new ItemStack(plastic));
        grid.setItem(1,new ItemStack(cobalt));grid.setItem(7,new ItemStack(cobalt));grid.setItem(4,new ItemStack(bismoid));return grid;
    }
    private static CraftingRecipe catalystRecipe(GameTestHelper h){return (CraftingRecipe)h.getLevel().getRecipeManager().byKey(id("crafting/catalytic_converter")).orElseThrow();}
    private static ItemStack catalyst(GameTestHelper h,Item plastic,Item bismoid,Item cobalt){
        var grid=grid(plastic,bismoid,cobalt);var expected=catalystRecipe(h);
        h.assertTrue(expected.matches(grid,h.getLevel()),"Genuine6hardplastic/2CoDust/1BiOrAs catalyst source bill rejected");
        var matches=h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().filter(row->row.matches(grid,h.getLevel())).toList();
        h.assertTrue(matches.size()==1&&matches.get(0).getId().equals(expected.getId()),"Conflicting source catalyst crafting pattern shadows the actual producer: "+matches.stream().map(row->row.getId().toString()).toList());
        var actual=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        var result=actual.assemble(grid,h.getLevel().registryAccess());
        h.assertTrue(ItemStack.matches(result,new ItemStack(ModItems.CATALYTIC_CONVERTER.get()))&&!result.hasTag()
                &&actual.getRemainingItems(grid).stream().allMatch(ItemStack::isEmpty),"Source catalyst crafting invented material/NBT or lost a container");
        int paid=0;for(int slot=0;slot<9;slot++){h.assertTrue(grid.removeItem(slot,1).getCount()==1,"Catalyst did not consume all nine source cells");paid++;}
        h.assertTrue(paid==9&&grid.isEmpty(),"Catalyst crafting retained unpaid input material");return result;
    }
    @GameTest(template="pwr_vessel",batch="reformer_progression")
    public static void actualCatalystCraftingAcceptsOnlySourceHardPlasticsCobaltDustAndElementalBismoids(GameTestHelper h){
        var recipe=catalystRecipe(h);var cobalt=ModItems.getPowder(ModIngots.COBALT).get();
        h.assertTrue(recipe.getIngredients().size()==9,"Original catalyst PCP/PBP/PCP grid changed");
        for(var plastic:List.of(ingot(ModIngots.POLYMER_COMPOSITE),ingot(ModIngots.PVC)))for(var bismoid:List.of(ingot(ModIngots.BISMUTH),ingot(ModIngots.ARSENIC)))
            catalyst(h,plastic,bismoid,cobalt);
        for(var invalid:List.of(ingot(ModIngots.POLYMER),ingot(ModIngots.BAKELITE),ingot(ModIngots.RUBBER)))
            h.assertTrue(!recipe.matches(grid(invalid,ingot(ModIngots.BISMUTH),cobalt),h.getLevel()),"Soft plastic/rubber silently replaced source PC/PVC");
        for(var invalid:List.of(ingot(ModIngots.BISMUTH_BRONZE),ingot(ModIngots.ARSENIC_BRONZE),Items.COPPER_INGOT))
            h.assertTrue(!recipe.matches(grid(ingot(ModIngots.POLYMER_COMPOSITE),invalid,cobalt),h.getLevel()),"A bronze or ordinary metal replaced source elemental Bi/As");
        h.assertTrue(!recipe.matches(grid(ingot(ModIngots.POLYMER_COMPOSITE),ingot(ModIngots.BISMUTH),ingot(ModIngots.COBALT)),h.getLevel()),"A cobalt ingot replaced source cobalt dust");
        var shortBill=grid(ingot(ModIngots.POLYMER_COMPOSITE),ingot(ModIngots.BISMUTH),cobalt);shortBill.setItem(8,ItemStack.EMPTY);
        h.assertTrue(!recipe.matches(shortBill,h.getLevel()),"Catalyst waived one of its six original hard-plastic ingots");
        // Actual bound optional tag members, never arbitrary synthetic tag mutation.
        for(int position:new int[]{0,1,4})for(var member:recipe.getIngredients().get(position).getItems()){
            String namespace=BuiltInRegistries.ITEM.getKey(member.getItem()).getNamespace();if(namespace.equals("hbm_m")||namespace.equals("minecraft"))continue;
            var accepted=grid(ingot(ModIngots.POLYMER_COMPOSITE),ingot(ModIngots.BISMUTH),cobalt);
            if(position==0)for(int slot:new int[]{0,2,3,5,6,8})accepted.setItem(slot,member.copyWithCount(1));
            else if(position==1){accepted.setItem(1,member.copyWithCount(1));accepted.setItem(7,member.copyWithCount(1));}else accepted.setItem(4,member.copyWithCount(1));
            h.assertTrue(recipe.matches(accepted,h.getLevel()),"Real third-party material tag substitution failed the complete catalyst recipe");
            for(var hazard:List.of(HazardRegistry.RADIATION,HazardRegistry.HOT,HazardRegistry.HYDROACTIVE,HazardRegistry.BLINDING,HazardRegistry.EXPLOSIVE,HazardRegistry.DIGAMMA))
                h.assertTrue(HazardSystem.getHazardLevelFromStack(member,hazard)==0,"Catalyst material recipe tags transferred HBM hazards to foreign items");
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="reformer_progression")
    public static void genuineReformerConstructionConsumesAllOriginalMaterialMassAndPaidAssemblyWithEitherResistantAlloy(GameTestHelper h){
        var recipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("reformer")).orElseThrow();
        h.assertTrue(recipe.getDuration()==200&&recipe.getPowerConsumption()==100&&recipe.getInputDisplaySlots().size()==8,"Original Reformer construction work or eight material lines changed");
        h.assertTrue(MoldCastingRecipes.getCost(ItemCastMold.MoldType.PLATE_CAST)==2000
                &&MoldCastingRecipes.getCost(ItemCastMold.MoldType.SHELL)==1000&&MoldCastingRecipes.getCost(ItemCastMold.MoldType.PIPE)==1000
                &&ItemStack.matches(MoldCastingRecipes.getOutput(ItemCastMold.MoldType.PLATE_CAST,MaterialType.STEEL),new ItemStack(ModItems.PLATE_CAST_STEEL.get()))
                &&ItemStack.matches(MoldCastingRecipes.getOutput(ItemCastMold.MoldType.SHELL,MaterialType.STEEL),new ItemStack(ModItems.SHELL_STEEL.get()))
                &&ItemStack.matches(MoldCastingRecipes.getOutput(ItemCastMold.MoldType.PIPE,MaterialType.STEEL),new ItemStack(ModItems.PIPE_STEEL.get())),"Actual mold masses no longer support source3/4/3→modern2/1/1 construction normalization");
        int index=0;for(var resistant:List.of(ingot(ModIngots.TCALLOY),ingot(ModIngots.CDALLOY))){
            var result=WatzProgressionGameTests.assemble(h,"reformer",List.of(stack(ModItems.PLATE_CAST_STEEL.get(),18),stack(ModItems.PLATE_COPPER.get(),8),stack(ingot(ModIngots.NIOBIUM),8),
                    stack(resistant,4),stack(ModItems.SHELL_STEEL.get(),12),stack(ModItems.PIPE_STEEL.get(),24),stack(ModItems.MOTOR.get(),1),stack(ModItems.BISMOID_CIRCUIT.get(),1)));
            h.assertTrue(result.is(ModItems.CATALYTIC_REFORMER.get())&&result.getCount()==1,"Actual paid source assembler returned the wrong Reformer identity");
            var be=ReformerGameTests.build(h,new BlockPos(12+index++*20,1,12),Direction.NORTH);
            h.assertTrue(be.isFacilityReady()&&be.getInventory().getSlots()==11&&be.getAllTanks().length==4&&be.getMaxEnergyStored()==1000000,
                    "Actually craftable Reformer did not form the original11-slot/four-tank/1MHE facility");
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="reformer_progression",timeoutTicks=240)
    public static void craftedReusableCatalystRunsActualNativeAndForgePoweredReformingThenItsEarnedCoproductsFeedRealMachines(GameTestHelper h){
        // Finite NAPHTHA and advanced craft stock are inputs, not a claim this
        // fixture mines their complete upstream chain. The audit owns reachability.
        var crafted=catalyst(h,ingot(ModIngots.POLYMER_COMPOSITE),ingot(ModIngots.BISMUTH),ModItems.getPowder(ModIngots.COBALT).get());
        var expectedCatalyst=crafted.copy();var be=ReformerGameTests.build(h,new BlockPos(12,1,12),Direction.NORTH);
        be.getInventory().setStackInSlot(10,crafted);h.assertTrue(be.setSelectedFluid(ModFluids.NAPHTHA.getSource()),"Real Reformer could not select source NAPHTHA");
        var connection=be.getConnectionPositions().get(0);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(connection.position());
        var power=part.getCapability(ForgeCapabilities.ENERGY,connection.side()).orElseThrow(AssertionError::new);
        var input=new ForgeFluidHandlerAdapter(h.getLevel(),connection.position(),connection.side(),ModFluids.NAPHTHA.getSource());
        var before=be.saveWithoutMetadata();h.assertTrue(input.getDemand(ModFluids.NAPHTHA.getSource(),0)>=5000&&power.receiveEnergy(20000,true)==20000&&before.equals(be.saveWithoutMetadata()),"Real native/Forge input probes mutated the source facility");
        h.assertTrue(input.transferFluid(ModFluids.NAPHTHA.getSource(),1,5000)==5000&&input.transferFluid(ModFluids.NAPHTHA.getSource(),0,5000)==0,"Physical native Reformer input laundered pressure or refused exact5000NAPHTHA");
        for(int cycle=0;cycle<50;cycle++)h.assertTrue(power.receiveEnergy(20000,false)==20000,"Actual physical FE receiver refused a complete source20kHE payment");
        h.assertTrue(be.getEnergyStored()==1000000,"Finite fifty-cycle Reformer invoice did not fit its actual1MHE buffer");
        h.runAfterDelay(55,()->{
            h.assertTrue(be.getAllTanks()[0].isEmpty()&&be.getAllTanks()[1].getStoredFluid()==ModFluids.REFORMATE.getSource()&&be.getAllTanks()[1].getFill()==2500
                    &&be.getAllTanks()[2].getStoredFluid()==ModFluids.PETROLEUM.getSource()&&be.getAllTanks()[2].getFill()==750
                    &&be.getAllTanks()[3].getStoredFluid()==ModFluids.HYDROGEN.getSource()&&be.getAllTanks()[3].getFill()==500&&be.getEnergyStored()==0
                    &&ItemStack.matches(be.getInventory().getStackInSlot(10),expectedCatalyst),"Actual fifty world-epoch reactions lost a coproduct, catalyst or exact1MHE/5000NAPHTHA invoice");
            var products=part.getCapability(ForgeCapabilities.FLUID_HANDLER,connection.side()).orElseThrow(AssertionError::new);
            var fractionPos=new BlockPos(34,1,12);h.setBlock(fractionPos,ModBlocks.FRACTION_TOWER.get());var fraction=(MachineFractionTowerBlockEntity)h.getBlockEntity(fractionPos);
            h.assertTrue(fraction.setSelectedFluid(ModFluids.REFORMATE.getSource()),"Actual Fraction Tower rejected earned reformate");
            var fractionInput=fraction.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(products.drain(new FluidStack(ModFluids.REFORMATE.getSource(),500),IFluidHandler.FluidAction.SIMULATE).getAmount()==500
                    &&fractionInput.fill(new FluidStack(ModFluids.REFORMATE.getSource(),500),IFluidHandler.FluidAction.SIMULATE)==500,"Earned reformate cannot traverse actual downstream fluid ports");
            var reformate=products.drain(new FluidStack(ModFluids.REFORMATE.getSource(),500),IFluidHandler.FluidAction.EXECUTE);
            h.assertTrue(reformate.getAmount()==500&&fractionInput.fill(reformate,IFluidHandler.FluidAction.EXECUTE)==500,"Actual earned reformate transfer lost material");
            var pyro=PyroOvenGameTests.build(h,new BlockPos(48,1,12),Direction.NORTH);pyro.getInventory().setStackInSlot(1,new ItemStack(Items.COAL));
            h.assertTrue(pyro.setSelectedFluid(ModFluids.HYDROGEN.getSource()),"Real electric Pyro Oven could not select earned hydrogen");
            var pyroFluids=pyro.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            var hydrogen=products.drain(new FluidStack(ModFluids.HYDROGEN.getSource(),500),IFluidHandler.FluidAction.EXECUTE);
            h.assertTrue(hydrogen.getAmount()==500&&hydrogen.getFluid()==ModFluids.HYDROGEN.getSource()&&pyroFluids.fill(hydrogen,IFluidHandler.FluidAction.EXECUTE)==500,"Real Pyro Oven could not consume exact earned500H2");
            var pyroPower=pyro.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for(int tick=0;tick<100;tick++)h.assertTrue(pyroPower.receiveEnergy(10000,false)==10000,"Actual finite downstream electric Pyro invoice rejected");
            h.runAfterDelay(105,()->{
                h.assertTrue(fraction.getInputTanks()[0].isEmpty()&&fraction.getOutputTanks()[0].getStoredFluid()==ModFluids.AROMATICS.getSource()&&fraction.getOutputTanks()[0].getFill()==200
                        &&fraction.getOutputTanks()[1].getStoredFluid()==ModFluids.XYLENE.getSource()&&fraction.getOutputTanks()[1].getFill()==300,"Five actual Fraction Tower cycles lost earned200aromatics/300xylene");
                h.assertTrue(pyro.getTanks()[0].isEmpty()&&pyro.getInventory().getStackInSlot(1).isEmpty()&&pyro.getInventory().getStackInSlot(2).isEmpty()
                        &&pyro.getTanks()[1].getStoredFluid()==ModFluids.HEAVYOIL.getSource()&&pyro.getTanks()[1].getFill()==1000&&pyro.getTanks()[2].isEmpty()&&pyro.getEnergyStored()==0,
                        "Actual earned hydrogen+coal/1MHE did not complete the real100tick heavy-oil source recipe");
                h.assertTrue(be.getAllTanks()[0].isEmpty()&&be.getAllTanks()[1].getFill()==2000&&be.getAllTanks()[2].getFill()==750&&be.getAllTanks()[3].isEmpty()
                        &&be.getEnergyStored()==0&&ItemStack.matches(be.getInventory().getStackInSlot(10),expectedCatalyst),"Useful downstream recovery lost retained Reformer coproducts, consumed reusable catalyst or replayed unpaid reactions");h.succeed();
            });
        });
    }
}
