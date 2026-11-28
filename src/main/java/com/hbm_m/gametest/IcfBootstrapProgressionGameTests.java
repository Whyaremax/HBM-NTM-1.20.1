package com.hbm_m.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import java.util.List;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfBootstrapProgressionGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m","icf_bootstrap/"+path);}
    private static ItemStack stack(Item item,int count){return new ItemStack(item,count);}
    private static ItemStack ingot(ModIngots material,int count){return stack(ModItems.getIngot(material).get(),count);}
    private static TransientCraftingContainer grid(){return new TransientCraftingContainer(new AbstractContainerMenu(null,-1){
        @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
        @Override public boolean stillValid(Player player){return true;}
    },3,3);}
    private static ItemStack craft(GameTestHelper h,String name,List<ItemStack> input){
        var recipe=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();var grid=grid();
        for(int slot=0;slot<9;slot++)grid.setItem(slot,input.get(slot).copy());
        h.assertTrue(recipe.matches(grid,h.getLevel()),"Original ICF bootstrap craft does not match its exact bill: "+name);
        var actual=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        var output=recipe.assemble(grid,h.getLevel().registryAccess());
        h.assertTrue(ItemStack.matches(actual.assemble(grid,h.getLevel().registryAccess()),output),"Another published recipe shadowed the genuine bootstrap route: "+name);return output;
    }
    @GameTest(template="pwr_vessel",batch="icf_bootstrap")
    public static void actualOriginalPneumaticPartsCraftAProperFourIngotCasingBoltgunWithoutFreeCredit(GameTestHelper h){
        var piston=craft(h,"piston_pneumatic",List.of(ItemStack.EMPTY,new ItemStack(Items.IRON_INGOT),ItemStack.EMPTY,
            new ItemStack(Items.COPPER_INGOT),new ItemStack(ModItems.PLATE_IRON.get()),new ItemStack(Items.COPPER_INGOT),
            ItemStack.EMPTY,new ItemStack(Items.IRON_INGOT),ItemStack.EMPTY));
        h.assertTrue(piston.is(ModItems.PISTON_PNEUMATIC.get())&&piston.getCount()==4&&!piston.hasTag(),"Pneumatic construction changed its original four-part output or fabricated a stateful substitute");
        var bill=List.of(ingot(ModIngots.DURA_STEEL,1),piston.copyWithCount(1),new ItemStack(ModItems.SHELL_STEEL.get()),
            new ItemStack(ModItems.SHELL_STEEL.get()),ingot(ModIngots.RUBBER,1),ingot(ModIngots.DURA_STEEL,1),
            new ItemStack(ModItems.SHELL_STEEL.get()),ingot(ModIngots.DURA_STEEL,1),new ItemStack(ModItems.SHELL_STEEL.get()));
        var boltgun=craft(h,"boltgun",bill);
        h.assertTrue(boltgun.is(ModItems.BOLTGUN.get())&&boltgun.getCount()==1&&!boltgun.hasTag()
            &&com.hbm_m.item.tool.IcfComponentConversions.readCredit(boltgun,"steel").orElseThrow().milliIngots()==0,
            "Crafted boltgun was not genuinely empty/plain or acquired unearned material credit");
        var incomplete=grid();for(int slot=0;slot<9;slot++)incomplete.setItem(slot,bill.get(slot).copy());
        incomplete.setItem(3,ItemStack.EMPTY);incomplete.setItem(6,ItemStack.EMPTY);incomplete.setItem(8,ItemStack.EMPTY);
        h.assertTrue(!((CraftingRecipe)h.getLevel().getRecipeManager().byKey(id("boltgun")).orElseThrow()).matches(incomplete,h.getLevel()),
            "Unnormalized one-modern-shell recipe underpaid the original four-ingot casing");h.succeed();
    }
    @GameTest(template="solar_facility",batch="icf_bootstrap")
    public static void actualPaidAssemblerBuildsAshpitAndBothMassExactIndustrialChimneys(GameTestHelper h){
        var ashRecipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("ashpit")).orElseThrow();
        var chimneyRecipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("industrial_chimney")).orElseThrow();
        h.assertTrue(ashRecipe.getDuration()==100&&ashRecipe.getPowerConsumption()==100&&chimneyRecipe.getDuration()==100&&chimneyRecipe.getPowerConsumption()==100,
            "Documented modern anvil-to-assembler envelope changed its real paid cost");
        var ashpit=WatzProgressionGameTests.assemble(h,"icf_bootstrap/ashpit",List.of(new ItemStack(Blocks.STONE,8),new ItemStack(ModItems.PLATE_STEEL.get(),2),new ItemStack(Items.IRON_INGOT,4)));
        h.assertTrue(ashpit.is(ModBlocks.ASHPIT.get().asItem())&&ashpit.getCount()==1,"Actual assembler did not consume the genuine source ashpit bill");
        var chimney=WatzProgressionGameTests.assemble(h,"icf_bootstrap/industrial_chimney",List.of(new ItemStack(ModItems.PLATE_STEEL.get(),32),
            ingot(ModIngots.STEEL,3),new ItemStack(Blocks.WHITE_CONCRETE,64),new ItemStack(Blocks.BLACK_CONCRETE,64),new ItemStack(ModItems.FILTER_COAL.get(),8)));
        h.assertTrue(chimney.is(ModBlocks.CHIMNEY_INDUSTRIAL.get().asItem())&&chimney.getCount()==2,"Real chimney assembly lost its exact128concrete/17.5steel/4filter-per-machine bill");h.succeed();
    }
    private static long count(JsonObject recipe,String field,String kind,String identity){
        long total=0;for(var element:recipe.getAsJsonArray(field)){var part=element.getAsJsonObject();if(!part.get("kind").getAsString().equals(kind))continue;
            boolean matches=field.equals("outputs")?part.get("id").getAsString().equals(identity):part.getAsJsonArray("alternatives").asList().stream().anyMatch(value->value.getAsString().equals(identity));
            if(matches)total+=part.get("count").getAsLong();}return total;
    }
    @GameTest(template="pwr_vessel",batch="icf_bootstrap")
    public static void actualAuditInvoicesKeepTwoWorldConversionsEveryFreshBoltAndBothTorchFuelBills(GameTestHelper h){
        var rows=new JsonArray();RecipeAuditExportGameTests.exportIcfWorldConversions(rows);h.assertTrue(rows.size()==3,"World-conversion catalog is incomplete");
        int welds=0,bolts=0;for(var element:rows){var row=element.getAsJsonObject();
            h.assertTrue(row.get("world_operations").getAsInt()==2&&row.get("credit_remaining_milli_ingots").getAsInt()==0,"Audit created reusable free NBT credit");
            if(row.get("type").getAsString().equals("hbm_m:icf_bolting")){
                bolts++;h.assertTrue(count(row,"inputs","item","hbm_m:icf_component_structure")==2&&count(row,"inputs","item","hbm_m:plate_cast_steel")==3
                    &&count(row,"inputs","item","hbm_m:bolt_dura")==8&&count(row,"inputs","facility","hbm_m:boltgun")==1
                    &&count(row,"outputs","item","hbm_m:icf_component_structure_bolted")==2,"Audit underpaid actual two-bolt conversion material/tool invoice");
            }else{
                welds++;boolean acetylene=count(row,"inputs","facility","hbm_m:acetylene_torch")==1;
                h.assertTrue(count(row,"inputs","item","hbm_m:icf_component_vessel")==2&&count(row,"inputs","item","hbm_m:plate_cast_bbronze")==3
                    &&count(row,"outputs","item","hbm_m:icf_component_vessel_welded")==2,"Audit underpaid actual two-weld material invoice");
                h.assertTrue(acetylene?count(row,"inputs","fluid","hbm_m:unsaturateds")==40&&count(row,"inputs","fluid","hbm_m:oxygen")==20
                    :count(row,"inputs","facility","hbm_m:blowtorch")==1&&count(row,"inputs","fluid","hbm_m:gas")==500,"Audit skipped one physical weld's fuel charge");
            }
        }h.assertTrue(welds==2&&bolts==1,"Audit lost a genuine physical conversion or torch alternative");h.succeed();
    }
}
