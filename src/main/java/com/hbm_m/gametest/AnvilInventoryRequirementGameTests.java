package com.hbm_m.gametest;

import com.google.gson.JsonParser;
import com.hbm_m.block.machines.anvils.AnvilTier;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.AnvilRecipe;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual Minecraft ingredients/NBT/packet contracts; the server uses this same allocation API. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class AnvilInventoryRequirementGameTests {
    private static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","qa/anvil_inventory_bill");
    private static Ingredient plastic(){return Ingredient.of(TagKey.<Item>create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","ingots/plastic")));}
    private static AnvilRecipe recipe(List<ItemStack> legacy,List<AnvilRecipe.InventoryRequirement> requirements){return new AnvilRecipe(ID,ItemStack.EMPTY,ItemStack.EMPTY,legacy,List.of(new AnvilRecipe.ResultEntry(new ItemStack(Items.STICK),1F)),AnvilTier.IRON,null,null,AnvilRecipe.OverlayType.CONSTRUCTION,true,true,requirements);}
    @GameTest(template="empty",batch="anvil_inventory_bill")
    public static void packetPreservesLargeExactNbtAndTaggedCounts(GameTestHelper h){
        var exact=new ItemStack(Items.PAPER,256);exact.getOrCreateTag().putString("owner","source-bill");
        var original=recipe(List.of(exact),List.of(new AnvilRecipe.InventoryRequirement(plastic(),4)));
        var buffer=new FriendlyByteBuf(Unpooled.buffer());
        try{AnvilRecipe.Serializer.INSTANCE.toNetwork(buffer,original);var restored=AnvilRecipe.Serializer.INSTANCE.fromNetwork(ID,buffer);
            h.assertTrue(buffer.readableBytes()==0&&restored.getInventoryInputs().size()==1&&restored.getInventoryInputs().get(0).getCount()==256&&restored.getInventoryRequirements().size()==2,"Exact legacy bill count or packet framing changed");
            var old=restored.getInventoryRequirements().get(0);h.assertTrue(old.count()==256&&old.matches(exact)&&!old.matches(new ItemStack(Items.PAPER)),"Exact tagged legacy bill lost NBT identity");
            var tagged=restored.getInventoryRequirements().get(1);h.assertTrue(tagged.count()==4&&tagged.matches(new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get()))&&tagged.matches(new ItemStack(ModItems.getIngot(ModIngots.BAKELITE).get())),"Counted plastic alternatives changed across the actual recipe packet");
        }finally{buffer.release();}
        MainRegistry.LOGGER.info("HBM_ANVIL_INVENTORY_PACKET_PASS legacyExactNBT=true count256NotSignedByte=true countedTagAlternatives=true exactPacketFraming=true");h.succeed();
    }
    @GameTest(template="empty",batch="anvil_inventory_bill")
    public static void actualOverlappingIngredientsUseOneFiniteSharedInventory(GameTestHelper h){
        var polymer=ModItems.getIngot(ModIngots.POLYMER).get();var bakelite=ModItems.getIngot(ModIngots.BAKELITE).get();
        var source=recipe(List.of(new ItemStack(polymer)),List.of(new AnvilRecipe.InventoryRequirement(plastic(),3)));
        var inventory=new SimpleContainer(new ItemStack(polymer),new ItemStack(bakelite,3));
        var plan=source.planInventory(inventory,1);h.assertTrue(plan!=null&&plan[0]==1&&plan[1]==3&&source.maxInventoryCrafts(inventory,64)==1,"Broad plastic matched away the exact polymer or failed mixed alternatives");
        h.assertTrue(inventory.getItem(0).getCount()==1&&inventory.getItem(1).getCount()==3,"Planning mutated player materials");
        var impossible=new SimpleContainer(new ItemStack(polymer,3));h.assertTrue(source.planInventory(impossible,1)==null&&source.maxInventoryCrafts(impossible,64)==0&&impossible.getItem(0).getCount()==3,"Exact and tag bills spent the same stack twice or consumed a failed plan");
        MainRegistry.LOGGER.info("HBM_ANVIL_INVENTORY_ALLOCATION_PASS actualBoundTag=true exactAndBroadOverlap=true mixedAlternatives=true noDoubleSpend=true planningReadOnly=true");h.succeed();
    }
    @GameTest(template="empty",batch="anvil_inventory_bill")
    public static void legacyAndTaggedJsonBillsCombineAndMalformedCountsFailClosed(GameTestHelper h){
        var json=JsonParser.parseString("{\"tier\":\"iron\",\"required_items\":[{\"item\":\"minecraft:paper\",\"count\":2}],\"inventory_inputs\":[{\"item\":\"minecraft:copper_ingot\",\"count\":8}],\"requirements\":[{\"ingredient\":{\"tag\":\"forge:ingots/plastic\"},\"count\":4}],\"output\":{\"item\":\"minecraft:stick\"}}").getAsJsonObject();
        var parsed=AnvilRecipe.Serializer.INSTANCE.fromJson(ID,json);h.assertTrue(parsed.getInventoryInputs().size()==2&&parsed.getInventoryRequirements().size()==3&&parsed.getInventoryRequirements().get(2).count()==4,"JSON aliases or new counted requirements silently replaced another bill");
        for(int invalid:new int[]{0,-1,1_000_001}){json.getAsJsonArray("requirements").get(0).getAsJsonObject().addProperty("count",invalid);boolean rejected=false;try{AnvilRecipe.Serializer.INSTANCE.fromJson(ID,json);}catch(RuntimeException expected){rejected=true;}h.assertTrue(rejected,"Invalid counted requirement was accepted: "+invalid);}
        MainRegistry.LOGGER.info("HBM_ANVIL_INVENTORY_JSON_PASS bothLegacyAliases=true additiveTaggedBills=true invalidCountsRejected=true");h.succeed();
    }
}
