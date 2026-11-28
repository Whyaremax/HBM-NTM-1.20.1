package com.hbm_m.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.PurexRecipe;
import io.netty.buffer.Unpooled;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class WatzProgressionGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static ItemStack stack(Item item,int count){return new ItemStack(item,count);}
    private static ItemStack ingot(ModIngots material,int count){return stack(ModItems.getIngot(material).get(),count);}
    static TransientCraftingContainer grid(){return new TransientCraftingContainer(new AbstractContainerMenu(null,-1){
        @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
        @Override public boolean stillValid(Player player){return true;}
    },3,3);}
    static ItemStack craft(GameTestHelper h,String path,List<ItemStack> inputs){
        var grid=grid();for(int slot=0;slot<inputs.size();slot++)grid.setItem(slot,inputs.get(slot).copyWithCount(1));
        var recipe=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();
        h.assertTrue(recipe.matches(grid,h.getLevel()),"Original WATZ crafting bill did not match: "+path);
        // Actual vanilla dispatcher must accept the registered crafting subtype too.
        var found=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        var expected=recipe.assemble(grid,h.getLevel().registryAccess());
        h.assertTrue(ItemStack.matches(found.assemble(grid,h.getLevel().registryAccess()),expected),"An older conflicting recipe shadowed the WATZ bill: "+path);
        return expected;
    }
    private static List<ItemStack> fuelBill(Item material){return List.of(ItemStack.EMPTY,stack(material,1),ItemStack.EMPTY,
            stack(material,1),ingot(ModIngots.GRAPHITE,1),stack(material,1),ItemStack.EMPTY,stack(material,1),ItemStack.EMPTY);}
    @GameTest(template="pwr_vessel",batch="watz_progression")
    public static void allTwelveFuelItemsReadYieldWithoutMutationAndRejectCorruptIndependentState(GameTestHelper h){
        h.assertTrue(ModItems.WATZ_PELLETS.size()==24,"WATZ lost a source kind or a distinct spent identity");
        for(var kind:WatzFuelDefinition.values()){
            var fresh=WatzPellets.stack(kind,WatzPelletItem.State.FRESH,1);var spent=WatzPellets.stack(kind,WatzPelletItem.State.DEPLETED,1);
            h.assertTrue(fresh.getMaxStackSize()==16&&spent.getMaxStackSize()==16&&WatzPelletItem.getYield(fresh)==500_000_000&&!fresh.hasTag()
                    &&WatzPelletItem.getYield(spent)==0&&!spent.hasTag(),"Fuel display mutated pristine recipe/EMC state: "+kind);
            var copy=fresh.copy();WatzPelletItem.setYield(copy,25);h.assertTrue(WatzPelletItem.getYield(copy)==25&&WatzPelletItem.getYield(fresh)==500_000_000&&!fresh.hasTag(),"Fuel copies share mutable burnup: "+kind);
            WatzPelletItem.setYield(copy,Double.MAX_VALUE);h.assertTrue(WatzPelletItem.getYield(copy)==500_000_000,"Yield overflow expanded source energy");
            WatzPelletItem.setYield(copy,-1);h.assertTrue(WatzPelletItem.getYield(copy)==0,"Negative yield persisted");
            for(double value:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){WatzPelletItem.setYield(copy,value);h.assertTrue(WatzPelletItem.getYield(copy)==0,"Nonfinite yield persisted");}
            copy.getOrCreateTag().putString(WatzPelletItem.YIELD_KEY,"500000000");h.assertTrue(WatzPelletItem.getYield(copy)==0,"Wrong-type yield became fresh fuel");
            WatzPelletItem.setYield(spent,500_000_000);h.assertTrue(WatzPelletItem.getYield(spent)==0,"A depleted identity was refueled by NBT");
            var saved=ItemStack.of(copy.save(new net.minecraft.nbt.CompoundTag()));h.assertTrue(WatzPelletItem.getYield(saved)==0&&saved.is(copy.getItem()),"Fuel save/reload changed source identity/burnup");
        }h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="watz_progression")
    public static void tenHbmFuelSourcesUseFourRealIngotsGraphiteAndOriginalIsotopeBlendMass(GameTestHelper h){
        var sources=Map.ofEntries(Map.entry(WatzFuelDefinition.SCHRABIDIUM,ModItems.getIngot(ModIngots.SCHRABIDIUM).get()),Map.entry(WatzFuelDefinition.HES,ModItems.INGOT_HES.get()),
                Map.entry(WatzFuelDefinition.MES,ModItems.getIngot(ModIngots.SCHRABIDIUM_FUEL).get()),Map.entry(WatzFuelDefinition.LES,ModItems.INGOT_LES.get()),
                Map.entry(WatzFuelDefinition.HEN,ModItems.getIngot(ModIngots.NEPTUNIUM).get()),Map.entry(WatzFuelDefinition.MEU,ModItems.getIngot(ModIngots.URANIUM_FUEL).get()),
                Map.entry(WatzFuelDefinition.MEP,ModItems.getIngot(ModIngots.PU_MIX).get()),Map.entry(WatzFuelDefinition.LEAD,ModItems.getIngot(ModIngots.LEAD).get()),
                Map.entry(WatzFuelDefinition.BORON,ModItems.getIngot(ModIngots.BORON).get()),Map.entry(WatzFuelDefinition.DU,ModItems.getIngot(ModIngots.URANIUM238).get()));
        for(var entry:sources.entrySet()){
            var result=craft(h,"watz/pellet_"+entry.getKey().id(),fuelBill(entry.getValue()));
            h.assertTrue(ItemStack.matches(result,WatzPellets.stack(entry.getKey(),WatzPelletItem.State.FRESH,1))&&!result.hasTag(),"Fuel recipe used a guessed isotope, hidden NBT or incomplete source mass");
            var shortGrid=grid();var bill=fuelBill(entry.getValue());for(int i=0;i<9;i++)shortGrid.setItem(i,bill.get(i).copy());shortGrid.setItem(1,ItemStack.EMPTY);
            var recipe=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(id("watz/pellet_"+entry.getKey().id())).orElseThrow();
            h.assertTrue(!recipe.matches(shortGrid,h.getLevel()),"Fuel recipe waived one original ingot");
        }
        h.assertTrue(craft(h,"watz/mix_hes",List.of(stack(ModItems.NUGGET_SCHRABIDIUM.get(),1),stack(ModItems.NUGGET_SCHRABIDIUM.get(),1),stack(ModItems.NUGGET_SCHRABIDIUM.get(),1),stack(ModItems.NUGGET_SCHRABIDIUM.get(),1),stack(ModItems.NUGGET_SCHRABIDIUM.get(),1),stack(ModItems.NUGGET_NEPTUNIUM.get(),1),stack(ModItems.NUGGET_NEPTUNIUM.get(),1),stack(ModItems.NUGGET_BERYLLIUM.get(),1),stack(ModItems.NUGGET_BERYLLIUM.get(),1))).is(ModItems.INGOT_HES.get()),"Original HES5Sa2Np2Be blend unavailable");
        h.assertTrue(craft(h,"watz/mix_les",List.of(stack(ModItems.NUGGET_SCHRABIDIUM.get(),1),stack(ModItems.NUGGET_NEPTUNIUM.get(),1),stack(ModItems.NUGGET_NEPTUNIUM.get(),1),stack(ModItems.NUGGET_NEPTUNIUM.get(),1),stack(ModItems.NUGGET_NEPTUNIUM.get(),1),stack(ModItems.NUGGET_BERYLLIUM.get(),1),stack(ModItems.NUGGET_BERYLLIUM.get(),1),stack(ModItems.NUGGET_BERYLLIUM.get(),1),stack(ModItems.NUGGET_BERYLLIUM.get(),1))).is(ModItems.INGOT_LES.get()),"Original LES1Sa4Np4Be blend unavailable");
        for(var kind:List.of("hes","les","mes","meu","mep")){
            var convert=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(id("watz/"+kind+"_billets_to_ingots")).orElseThrow();
            h.assertTrue(convert.getIngredients().size()==3&&convert.getResultItem(h.getLevel().registryAccess()).getCount()==2,"Six-nugget billets lost their3:2 original ingot mass: "+kind);
        }
        for(var pair:Map.of("nqd","naquadah_enriched","nqr","naquadria").entrySet()){
            boolean available=BuiltInRegistries.ITEM.getTag(net.minecraft.tags.TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","ingots/"+pair.getValue()))).map(tag->tag.size()>0).orElse(false);
            h.assertTrue(h.getLevel().getRecipeManager().byKey(id("watz/pellet_"+pair.getKey())).isPresent()==available,"Optional foreign source became an empty-tag barrier or fabricated HBM source");
        }h.succeed();
    }
    static ItemStack assemble(GameTestHelper h,String path,List<ItemStack> bill){
        var recipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();var pos=new BlockPos(4,1,5);
        h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.MACHINE_ASSEMBLER.get());var machine=(MachineAssemblerBlockEntity)h.getBlockEntity(pos);
        var expected=recipe.getResultItem(h.getLevel().registryAccess());var template=new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get());ItemAssemblyTemplate.writeRecipeOutput(template,expected);machine.getInventory().setStackInSlot(4,template);
        h.assertTrue(bill.size()==recipe.getInputDisplaySlots().size(),"WATZ construction waived an original material line: "+path);
        for(int i=0;i<bill.size();i++){var input=bill.get(i);var required=recipe.getInputDisplaySlots().get(i);h.assertTrue(required.count()==input.getCount()&&required.ingredient().test(input),"WATZ construction count/tag mismatch: "+path+" slot"+i);machine.getInventory().setStackInSlot(6+i,input.copy());}
        var energy=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<recipe.getDuration();tick++){h.assertTrue(energy.receiveEnergy(recipe.getPowerConsumption(),false)==recipe.getPowerConsumption(),"WATZ assembler rejected genuine paid FE");MachineAssemblerBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);if(tick+1<recipe.getDuration())h.assertTrue(machine.getInventory().getStackInSlot(5).isEmpty(),"WATZ construction skipped paid processing");}
        h.assertTrue(machine.getEnergyStored()==0&&ItemStack.matches(machine.getInventory().getStackInSlot(5),expected),"Paid WATZ construction failed: "+path);
        for(int i=6;i<18;i++)h.assertTrue(machine.getInventory().getStackInSlot(i).isEmpty(),"WATZ construction duplicated its materials");return machine.getInventory().extractItem(5,64,false);
    }
    @GameTest(template="silex_beam",batch="watz_progression",timeoutTicks=400)
    public static void everyRealWatzComponentConsumesItsMassNormalizedOriginalBillAndPaidAssembly(GameTestHelper h){
        var element=assemble(h,"watzrod",List.of(stack(ModItems.PLATE_CAST_STEEL.get(),3),ingot(ModIngots.ZIRCONIUM,2),ingot(ModIngots.SATURNITE,2),ingot(ModIngots.PVC,4)));
        var cooler=assemble(h,"watzcooler",List.of(stack(ModItems.PLATE_CAST_STEEL.get(),3),stack(ModItems.PLATE_CAST_COPPER.get(),6),ingot(ModIngots.RUBBER,2)));
        for(var resistant:List.of(ModItems.PLATE_WELDED_TCALLOY.get(),ModItems.PLATE_WELDED_CDALLOY.get())){
            var end=assemble(h,"watzcasing",List.of(stack(resistant,3),ingot(ModIngots.BORON,6),stack(ModItems.PLATE_WELDED_STEEL.get(),6)));
            h.assertTrue(end.is(ModBlocks.WATZ_END.get().asItem())&&end.getCount()==6,"End assembly lost the exact double batch");
        }
        var core=assemble(h,"watz/core",List.of(stack(ModItems.ADVANCED_CIRCUIT.get(),4),stack(ModItems.PLATE_CAST_TCALLOY.get(),6),cooler.copyWithCount(1)));
        var pump=assemble(h,"watz/pump",List.of(stack(ModItems.MOTOR_DESH.get(),4),stack(ModItems.PLATE_CAST_CDALLOY.get(),15),stack(ModItems.BISMOID_CIRCUIT.get(),2),stack(ModItems.PIPE_DURA_STEEL.get(),6)));
        h.assertTrue(element.getCount()==3&&core.is(ModBlocks.STRUCT_WATZ_CORE.get().asItem())&&pump.is(ModBlocks.WATZ_PUMP.get().asItem())&&pump.getCount()==2,"Working WATZ structure components did not retain their published identities");
        var bolts=craft(h,"crafting/bolt_highspeed_steel",List.of(ingot(ModIngots.DURA_STEEL,1),ItemStack.EMPTY,ItemStack.EMPTY,ingot(ModIngots.DURA_STEEL,1)));
        h.assertTrue(bolts.is(ModItems.BOLT_DURA.get())&&bolts.getCount()==16,"Original durasteel bolts cannot be crafted");
        var legacy=craft(h,"watz/bolt_legacy_from_dura",List.of(bolts.copyWithCount(1)));
        h.assertTrue(legacy.is(ModItems.BOLT_HIGHSPEED_STEEL.get())&&legacy.getCount()==1,"Published legacy bolt consumers lost material-preserving compatibility");
        var canonical=craft(h,"watz/bolt_dura_from_legacy",List.of(legacy));
        h.assertTrue(canonical.is(ModItems.BOLT_DURA.get())&&canonical.getCount()==1,"Existing legacy bolt stock cannot be used for WATZ bolting");
        h.assertTrue(h.getLevel().getRecipeManager().getRecipes().stream().noneMatch(recipe->recipe.getType()==RecipeType.CRAFTING&&recipe.getResultItem(h.getLevel().registryAccess()).is(ModItems.WATZ_POWERPLANT.get())),"A free formed-controller crafting shortcut bypasses the111-block WATZ facility");
        h.succeed();
    }
    @GameTest(template="silex_beam",batch="watz_progression",timeoutTicks=400)
    public static void everyOwnedSpentKindPaysAllOriginalPurexPowerSolventsAndKeepsThreeSolidsAndMud(GameTestHelper h){
        for(var kind:WatzFuelDefinition.values()){
            var optional=h.getLevel().getRecipeManager().byKey(id("purex/watz_"+kind.id()));
            if(kind==WatzFuelDefinition.NQD||kind==WatzFuelDefinition.NQR){boolean available=BuiltInRegistries.ITEM.getTag(net.minecraft.tags.TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","nuggets/naquadria"))).map(tag->tag.size()>0).orElse(false);h.assertTrue(optional.isPresent()==available,"Foreign WATZ PUREX condition differs from original shared naquadria-product availability");if(optional.isEmpty())continue;}
            var recipe=(PurexRecipe)optional.orElseThrow();var pos=new BlockPos(4,1,5);h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.MACHINE_PUREX.get());var machine=(MachinePurexBlockEntity)h.getBlockEntity(pos);
            int[] sourceCounts=switch(kind){case SCHRABIDIUM->new int[]{15,3};case HES->new int[]{17,1};case LES->new int[]{9,9};case LEAD->new int[]{6,12};default->new int[]{12,6};};
            h.assertTrue(recipe.getDuration()==60&&recipe.getPowerConsumption()==10_000&&recipe.getItemOutputs().size()==3&&recipe.getFluidOutputs().size()==1
                    &&machine.setSelectedRecipeId(recipe.getId()),"WATZ PUREX lost its original600kHE four-coproduct contract");
            h.assertTrue(recipe.getItemOutputs().get(0).getCount()==sourceCounts[0]&&recipe.getItemOutputs().get(1).getCount()==sourceCounts[1]
                    &&ItemStack.matches(recipe.getItemOutputs().get(2),new ItemStack(ModItems.NUCLEAR_WASTE.get(),2)),"Original WATZ recovery mass changed: "+kind);
            var input=recipe.getItemInputs().get(0);h.assertTrue(!input.ingredient().test(WatzPellets.stack(kind,WatzPelletItem.State.FRESH,1))&&!input.ingredient().test(new ItemStack(ModItems.NUCLEAR_WASTE.get())),"Fresh fuel/generic waste acquired guessed irradiated isotope outputs");
            machine.getInventory().setStackInSlot(4,WatzPellets.stack(kind,WatzPelletItem.State.DEPLETED,1));var fluids=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(fluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(),500),IFluidHandler.FluidAction.EXECUTE)==500&&fluids.fill(new FluidStack(ModFluids.NITRIC_ACID.getSource(),250),IFluidHandler.FluidAction.EXECUTE)==250,"PUREX rejected real WATZ solvents");
            var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for(int tick=0;tick<60;tick++){h.assertTrue(power.receiveEnergy(10_000,false)==10_000,"PUREX rejected paid WATZ energy");MachinePurexBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);if(tick<59)h.assertTrue(machine.getInventory().getStackInSlot(7).isEmpty(),"WATZ reprocessing skipped paid ticks");}
            h.assertTrue(machine.getEnergyStored()==0&&machine.getInventory().getStackInSlot(4).isEmpty(),"WATZ PUREX failed to consume exact spent source and600kFE");
            for(int i=0;i<3;i++)h.assertTrue(ItemStack.matches(machine.getInventory().getStackInSlot(7+i),recipe.getItemOutputs().get(i)),"WATZ PUREX lost or duplicated solid coproduct "+kind+"/"+i);
            h.assertTrue(machine.getOutputTanks()[0].getTankType()==ModFluids.WATZ.getSource()&&machine.getOutputTanks()[0].getFill()==1000,"WATZ reprocessing discarded its1000mB radioactive mud");
            for(var tank:machine.getInputTanks())h.assertTrue(tank.isEmpty(),"WATZ PUREX did not consume exact solvent bill");
        }h.succeed();
    }
    private static JsonObject taggedRecipe(){
        var json=new JsonObject();json.addProperty("duration",60);json.addProperty("power",10000);var inputs=new JsonArray();var input=new JsonObject();input.addProperty("item","hbm_m:watz_pellet_depleted_nqd");input.addProperty("count",1);inputs.add(input);json.add("item_inputs",inputs);
        var outputs=new JsonArray();var output=new JsonObject();output.addProperty("output_tag","forge:nuggets/naquadria");output.addProperty("count",12);outputs.add(output);json.add("item_outputs",outputs);return json;
    }
    private static ICondition.IContext context(List<Item> items){return new ICondition.IContext(){
        @Override @SuppressWarnings({"unchecked","rawtypes"}) public <T> Map<ResourceLocation,Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry){
            if(!registry.equals(Registries.ITEM))return Map.of();return (Map)Map.of(ResourceLocation.fromNamespaceAndPath("forge","nuggets/naquadria"),items.stream().map(item->BuiltInRegistries.ITEM.wrapAsHolder(item)).toList());
        }
    };}
    @GameTest(template="pwr_vessel",batch="watz_progression")
    public static void optionalPurexOutputUsesPendingReloadTagsCanonicalSelectionAndConcreteServerWire(GameTestHelper h){
        var json=taggedRecipe();var serializer=PurexRecipe.Serializer.INSTANCE;
        var recipe=serializer.fromJson(id("test/watz_tag"),json,context(List.of(Items.IRON_NUGGET,Items.GOLD_NUGGET)));
        h.assertTrue(ItemStack.matches(recipe.getItemOutputs().get(0),new ItemStack(Items.GOLD_NUGGET,12)),"Pending-reload output tag did not select deterministic lexicographic first item");
        var reverse=serializer.fromJson(id("test/watz_tag"),json,context(List.of(Items.GOLD_NUGGET,Items.IRON_NUGGET)));
        h.assertTrue(ItemStack.matches(reverse.getItemOutputs().get(0),recipe.getItemOutputs().get(0)),"Unstable tag iteration changed PUREX source product");
        var buffer=new FriendlyByteBuf(Unpooled.buffer());try{serializer.toNetwork(buffer,recipe);var client=serializer.fromNetwork(recipe.getId(),buffer);h.assertTrue(ItemStack.matches(client.getItemOutputs().get(0),recipe.getItemOutputs().get(0)),"Recipe sync re-resolved output from unrelated client tags");}finally{buffer.release();}
        for(String extra:List.of("nbt","item","unknown")){var bad=taggedRecipe();bad.getAsJsonArray("item_outputs").get(0).getAsJsonObject().addProperty(extra,"invalid");boolean rejected=false;try{serializer.fromJson(id("test/bad"),bad,context(List.of(Items.GOLD_NUGGET)));}catch(IllegalArgumentException expected){rejected=true;}h.assertTrue(rejected,"Tagged PUREX output accepted unknown/NBT/dual-output fields");}
        boolean emptyRejected=false;try{serializer.fromJson(id("test/empty"),json,context(List.of()));}catch(IllegalArgumentException expected){emptyRejected=true;}h.assertTrue(emptyRejected,"Unconditional empty tag produced a barrier or phantom output");
        var bad=taggedRecipe();bad.getAsJsonArray("item_outputs").get(0).getAsJsonObject().addProperty("count",65);boolean countRejected=false;try{serializer.fromJson(id("test/count"),bad,context(List.of(Items.GOLD_NUGGET)));}catch(IllegalArgumentException expected){countRejected=true;}h.assertTrue(countRejected,"Tagged PUREX output accepted invalid count");
        h.succeed();
    }
    private static long emc(ItemStack stack)throws Exception{var api=Class.forName("moze_intel.projecte.api.ProjectEAPI");var proxy=api.getMethod("getEMCProxy").invoke(null);return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();}
    @GameTest(template="pwr_vessel",batch="watz_progression")
    public static void allFuelStatesAndPortableFluidBearingCoresRemainUntransmutable(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var excluded=net.minecraft.tags.TagKey.create(Registries.ITEM,id("projecte_no_emc"));
        for(var kind:WatzFuelDefinition.values())for(var state:WatzPelletItem.State.values()){
            var fuel=WatzPellets.stack(kind,state,1);h.assertTrue(fuel.is(excluded),"Stateful WATZ fuel is missing its explicit noEMC classification: "+kind+"/"+state);
            h.assertTrue(emc(fuel)==0,"Fresh/spent WATZ source received transmutation value: "+kind+"/"+state);
            for(double yield:new double[]{0,1,250_000_000,500_000_000}){WatzPelletItem.setYield(fuel,yield);h.assertTrue(emc(fuel)==0,"NBT burnup bypassed WATZ noEMC policy");}
        }
        for(var item:List.of(ModBlocks.STRUCT_WATZ_CORE.get().asItem(),ModItems.WATZ_POWERPLANT.get(),ModItems.WATZ_MUD_BUCKET.get())){var core=new ItemStack(item);h.assertTrue(core.is(excluded)&&emc(core)==0,"Portable/creativeWATZ reactor or waste-container state has a plain-refill EMC loophole");core.getOrCreateTagElement("BlockEntityTag").putInt("mud",1000);h.assertTrue(emc(core)==0,"Carried reactor fluid NBT bypasses noEMC");}
        h.succeed();
    }
}
