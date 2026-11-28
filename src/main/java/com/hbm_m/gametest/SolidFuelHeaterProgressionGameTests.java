package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.anvils.AnvilTier;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.MachinePressBlockEntity;
import com.hbm_m.compat.jei.JeiAnvilLayout;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.AnvilRecipe;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Original tier2 heater bills, earned fireclay/steel forms and real anvil dispatch. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelHeaterProgressionGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static AnvilRecipe recipe(GameTestHelper h,boolean oven){return (AnvilRecipe)h.getLevel().getRecipeManager()
            .byKey(id("anvil/steel/craft_"+(oven?"heating_oven":"firebox"))).orElseThrow();}
    private static ItemStack machine(boolean oven){return new ItemStack(oven?ModBlocks.HEATING_OVEN.get():ModBlocks.FIREBOX.get());}
    private static void bill(GameTestHelper h,AnvilRecipe recipe,boolean oven,boolean sourceJson){
        var required=recipe.getInventoryRequirements();
        h.assertTrue(recipe.getRequiredTier()==AnvilTier.STEEL&&!recipe.canCraftOn(AnvilTier.IRON)&&recipe.canCraftOn(AnvilTier.OIL)
                &&!recipe.usesMachineInputs()&&!recipe.requiresBlueprint()&&required.size()==3&&recipe.getOutputs().size()==1
                &&ItemStack.matches(recipe.getOutputs().get(0).stack(),machine(oven))&&recipe.getOutputs().get(0).chance()==1F,
                "Solid heater source tier2 construction changed: "+oven);
        h.assertTrue(required.get(0).count()==(oven?16:1)&&required.get(0).matches(new ItemStack(oven?ModItems.FIREBRICK.get():Items.FURNACE))
                &&required.get(1).count()==(oven?4:8)&&required.get(1).matches(new ItemStack(ModItems.PLATE_STEEL.get()))
                &&required.get(2).count()==8&&required.get(2).matches(new ItemStack(Items.COPPER_INGOT)),"Solid heater lost its actual refractory/plate/copper bill");
        if(oven)h.assertTrue(!required.get(0).matches(new ItemStack(Items.BRICK)),"Ordinary bricks silently replace original refractory firebricks");
        if(sourceJson)h.assertTrue(required.get(1).ingredient().toJson().toString().contains("forge:plates/steel")
                &&required.get(2).ingredient().toJson().toString().contains("forge:ingots/copper"),"Source ore dictionary construction was narrowed to HBM-only exact materials");
        boundTag(h,required.get(1),"plates/steel");boundTag(h,required.get(2),"ingots/copper");
        h.assertTrue(JeiAnvilLayout.inputAlternatives(recipe).size()==3,"JEI did not preserve the three counted construction requirements");
    }
    private static void boundTag(GameTestHelper h,AnvilRecipe.InventoryRequirement requirement,String path){
        var tag=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));
        var bound=BuiltInRegistries.ITEM.getTag(tag).orElseThrow().stream().map(net.minecraft.core.Holder::value).collect(java.util.stream.Collectors.toSet());
        var displayed=requirement.displayStacks().stream().map(ItemStack::getItem).collect(java.util.stream.Collectors.toSet());
        var materialized=java.util.Arrays.stream(requirement.ingredient().getItems()).map(ItemStack::getItem).collect(java.util.stream.Collectors.toSet());
        h.assertTrue(!bound.isEmpty()&&displayed.equals(bound)&&materialized.equals(bound)
                &&requirement.displayStacks().stream().allMatch(stack->stack.getCount()==requirement.count()),
                "Original or network material alternatives/counts differ from ALL bound Forge members: "+path);
        for(var item:BuiltInRegistries.ITEM){
            var probe=new ItemStack(item);boolean expected=bound.contains(item);
            h.assertTrue(requirement.matches(probe)==expected,"Material membership omitted a bound substitute or accepted an outside item: "+path+"/"+BuiltInRegistries.ITEM.getKey(item));
            if(!probe.isEmpty()){
                probe.getOrCreateTag().putString("roundTripWitness","same material, independent state");
                h.assertTrue(requirement.matches(probe)==expected,"Network material alternatives changed tag-based item/NBT membership: "+path+"/"+BuiltInRegistries.ITEM.getKey(item));
            }
        }
    }
    @GameTest(template="empty",batch="solid_heater_progression")
    public static void publishedTierTwoConstructionIdsPreserveSourceBillsTagsAndNetwork(GameTestHelper h){
        for(boolean oven:new boolean[]{false,true}){
            var source=recipe(h,oven);bill(h,source,oven,true);var packet=new FriendlyByteBuf(Unpooled.buffer());
            try{
                AnvilRecipe.Serializer.INSTANCE.toNetwork(packet,source);var restored=AnvilRecipe.Serializer.INSTANCE.fromNetwork(source.getId(),packet);bill(h,restored,oven,false);
                h.assertTrue(packet.readableBytes()==0&&source.getId().equals(restored.getId())&&source.getRequiredTier()==restored.getRequiredTier()
                        &&source.getOverlay()==restored.getOverlay()&&source.consumesA()==restored.consumesA()&&source.consumesB()==restored.consumesB()
                        &&java.util.Objects.equals(source.getBlueprintPool(),restored.getBlueprintPool())
                        &&ItemStack.matches(source.getInputA(),restored.getInputA())&&ItemStack.matches(source.getInputB(),restored.getInputB())
                        &&ItemStack.matches(source.getDisplayStack(),restored.getDisplayStack()),"Construction packet changed identity/NBT/controls or left unread bytes");
                for(var tier:AnvilTier.values())h.assertTrue(source.canCraftOn(tier)==restored.canCraftOn(tier),"Construction packet changed inclusive anvil tier bounds");
                for(int slot=0;slot<source.getInventoryRequirements().size();slot++){
                    var original=source.getInventoryRequirements().get(slot);var decoded=restored.getInventoryRequirements().get(slot);
                    h.assertTrue(original.count()==decoded.count()&&ItemStack.matches(original.exactStack(),decoded.exactStack())
                            &&original.displayStacks().size()==decoded.displayStacks().size(),"Construction packet changed exact-stack/NBT/count semantics: "+slot);
                    for(var alternative:original.displayStacks())h.assertTrue(decoded.matches(alternative)&&decoded.displayStacks().stream().anyMatch(stack->ItemStack.matches(stack,alternative)),"Construction packet lost a complete source substitute: "+alternative);
                }
                for(int output=0;output<source.getOutputs().size();output++)h.assertTrue(ItemStack.matches(source.getOutputs().get(output).stack(),restored.getOutputs().get(output).stack())
                        &&source.getOutputs().get(output).chance()==restored.getOutputs().get(output).chance(),"Construction packet changed output stack/NBT/chance");
            }
            finally{packet.release();}
            h.assertTrue(h.getLevel().getRecipeManager().getRecipes().stream().filter(row->row.getResultItem(h.getLevel().registryAccess()).is(machine(oven).getItem()))
                    .allMatch(row->row instanceof AnvilRecipe),"A crafting/assembler shortcut bypassed the actual steel-anvil construction gate");
        }
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CONSTRUCTION_CATALOG_PASS publishedIds=true originalTier2=true furnace1SteelPlate8Copper8=true firebrick16SteelPlate4Copper8=true forgeMaterialTags=true actualNetworkCodec=true noFallback=true");h.succeed();
    }
    @GameTest(template="silex_beam",batch="solid_heater_progression")
    public static void realAnvilRejectsWrongTierAndEveryShortBillAndAcceptsCountedTagAlternatives(GameTestHelper h){
        var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.fromString("89ff8d72-79d6-4825-a573-e2b48becb980"),"[hbm-solid-heater]"));player.getInventory().clearContent();
        try{for(boolean oven:new boolean[]{false,true}){
            var source=recipe(h,oven);var requirements=source.getInventoryRequirements();
            var alternatives=new ArrayList<List<ItemStack>>();
            for(var plate:requirements.get(1).displayStacks())alternatives.add(List.of(requirements.get(0).displayStacks().get(0),plate,requirements.get(2).displayStacks().get(0)));
            for(var copper:requirements.get(2).displayStacks())alternatives.add(List.of(requirements.get(0).displayStacks().get(0),requirements.get(1).displayStacks().get(0),copper));
            for(var materials:alternatives){
                player.getInventory().clearContent();for(int slot=0;slot<3;slot++)player.getInventory().setItem(slot,materials.get(slot).copy());
                var at=new BlockPos(18,1,5);h.setBlock(at,Blocks.AIR);h.setBlock(at,ModBlocks.ANVIL_IRON.get());var iron=(AnvilBlockEntity)h.getBlockEntity(at);iron.setSelectedRecipeId(source.getId());
                var before=player.getInventory().save(new net.minecraft.nbt.ListTag());
                h.assertTrue(!iron.craft(player,false)&&before.equals(player.getInventory().save(new net.minecraft.nbt.ListTag())),"Tier1 produced tier2 heater or consumed rejected materials");
                h.setBlock(at,Blocks.AIR);h.setBlock(at,ModBlocks.ANVIL_STEEL.get());var steel=(AnvilBlockEntity)h.getBlockEntity(at);steel.setSelectedRecipeId(source.getId());
                for(int slot=0;slot<3;slot++){
                    player.getInventory().getItem(slot).shrink(1);var shortBill=player.getInventory().save(new net.minecraft.nbt.ListTag());
                    h.assertTrue(!steel.craft(player,false)&&shortBill.equals(player.getInventory().save(new net.minecraft.nbt.ListTag())),"Short heater bill consumed inventory or constructed a machine: "+oven+"/"+slot);
                    player.getInventory().setItem(slot,materials.get(slot).copy());
                }
                h.assertTrue(steel.craft(player,false),"Actual steel anvil rejected real tagged heater materials");
                int built=0;for(var stack:player.getInventory().items){if(stack.is(machine(oven).getItem()))built+=stack.getCount();else h.assertTrue(stack.isEmpty(),"Paid heater construction retained a source material");}
                h.assertTrue(built==1,"Construction lost or duplicated source heater");
            }
        }}finally{player.getInventory().clearContent();}
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_TAGGED_ANVIL_PASS actualSteelAnvil=true ironRejected=true allRegisteredSteelCopperAlternatives=true allShortBillsAtomic=true exactTwoSourceMachineBills=true");h.succeed();
    }
    @GameTest(template="fusion_facility",batch="solid_heater_progression",timeoutTicks=1400)
    public static void actualFireclayFurnacesAndReusablePlatePressEarnBothHeaterConstructionBills(GameTestHelper h){
        var fireclay=new ItemStack(ModItems.FIRECLAY_BALL.get(),0);
        for(int i=0;i<4;i++){
            var batch=WatzProgressionGameTests.craft(h,"crafting/alclay_fireclay",List.of(new ItemStack(ModItems.ALUMINUM_RAW.get()),new ItemStack(Items.CLAY_BALL),ItemStack.EMPTY,
                    new ItemStack(Items.CLAY_BALL),new ItemStack(Items.CLAY_BALL),ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY));
            h.assertTrue(batch.is(ModItems.FIRECLAY_BALL.get())&&batch.getCount()==4,"Actual source raw-aluminum/clay recipe did not earn four fireclay balls");
            if(fireclay.isEmpty())fireclay=batch;else fireclay.grow(batch.getCount());
        }
        var furnaces=new ArrayList<FurnaceBlockEntity>();
        for(int i=0;i<4;i++){
            var built=vanillaFurnace(h);h.assertTrue(built.is(Items.FURNACE),"Real vanilla cobblestone recipe lost furnace construction");
            var at=new BlockPos(8+i*8,2,8);h.setBlock(at,Blocks.FURNACE);var furnace=(FurnaceBlockEntity)h.getBlockEntity(at);
            furnace.setItem(0,fireclay.split(4));furnace.setItem(1,new ItemStack(Items.COAL));furnaces.add(furnace);
        }
        h.assertTrue(fireclay.isEmpty(),"Four actual furnace inputs duplicated or lost earned fireclay");var furnaceComponent=vanillaFurnace(h);
        var pressAt=new BlockPos(8,2,22);h.setBlock(pressAt,ModBlocks.PRESS.get());var press=(MachinePressBlockEntity)h.getBlockEntity(pressAt);
        var automation=press.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(automation.insertItem(0,new ItemStack(Items.COAL,2),false).isEmpty()
                &&automation.insertItem(1,new ItemStack(ModItems.STAMP_IRON_PLATE.get()),false).isEmpty()
                &&automation.insertItem(2,new ItemStack(ModItems.getIngot(ModIngots.STEEL).get(),12),false).isEmpty(),"Actual plate press rejected finite source steel/fuel/stamp");
        CombinationThermalTestDriver.when(h,()->furnaces.stream().allMatch(furnace->furnace.getItem(2).getCount()==4)&&press.getInventory().getStackInSlot(3).getCount()==12,()->{
            var firebricks=new ItemStack(ModItems.FIREBRICK.get(),0);
            for(var furnace:furnaces){h.assertTrue(furnace.getItem(0).isEmpty()&&furnace.getItem(2).is(ModItems.FIREBRICK.get()),"Real furnace did not consume earned refractory precursor");
                var earned=furnace.removeItem(2,4);if(firebricks.isEmpty())firebricks=earned;else firebricks.grow(earned.getCount());}
            h.assertTrue(firebricks.getCount()==16&&press.getInventory().getStackInSlot(2).isEmpty()&&press.getInventory().getStackInSlot(1).getDamageValue()==12
                    &&press.getInventory().getStackInSlot(0).isEmpty()&&press.saveWithoutMetadata().getInt("burnTime")==800,"Twelve genuine steel plates skipped source ingots, stamp wear or exact2400fuel cost");
            var plates=automation.extractItem(3,12,false);var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.fromString("1221b7e5-bbf3-425c-8b61-00c2df8608f5"),"[hbm-heater-upstream]"));player.getInventory().clearContent();
            try{for(boolean oven:new boolean[]{false,true}){
                player.getInventory().clearContent();player.getInventory().setItem(0,oven?firebricks:furnaceComponent);
                player.getInventory().setItem(1,plates.split(oven?4:8));player.getInventory().setItem(2,new ItemStack(Items.COPPER_INGOT,8));
                var at=new BlockPos(20,2,22);h.setBlock(at,Blocks.AIR);h.setBlock(at,ModBlocks.ANVIL_STEEL.get());var anvil=(AnvilBlockEntity)h.getBlockEntity(at);anvil.setSelectedRecipeId(recipe(h,oven).getId());
                h.assertTrue(anvil.craft(player,false),"Genuine upstream outputs could not construct source solid heater: "+oven);
                int built=0;for(var stack:player.getInventory().items){if(stack.is(machine(oven).getItem()))built+=stack.getCount();else h.assertTrue(stack.isEmpty(),"Earned solid-heater materials were not consumed");}
                h.assertTrue(built==1,"Earned source bill lost/duplicated its heater output");
            }}finally{player.getInventory().clearContent();}
            h.assertTrue(plates.isEmpty(),"Two actual source heater bills failed to consume all twelve earned steel plates");
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_UPSTREAM_PASS originalRawAl4Clay12ToFireclay16=true actualFourNaturalFurnaces=true vanillaFurnaceCrafting=true naturalSteelPress12=true reusableStampWear12=true sourceFuel2400=true originalBothTier2Constructions=true");h.succeed();
        });
    }
    private static ItemStack vanillaFurnace(GameTestHelper h){
        var grid=new TransientCraftingContainer(new AbstractContainerMenu(null,-1){
            @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
            @Override public boolean stillValid(Player player){return true;}
        },3,3);
        for(int slot=0;slot<9;slot++)if(slot!=4)grid.setItem(slot,new ItemStack(Items.COBBLESTONE));
        var actual=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        var original=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("minecraft","furnace")).orElseThrow();
        h.assertTrue(original.matches(grid,h.getLevel())&&actual.assemble(grid,h.getLevel().registryAccess()).is(Items.FURNACE),"Actual vanilla dispatcher rejected ordinary furnace bill");
        return actual.assemble(grid,h.getLevel().registryAccess());
    }
}
