package com.hbm_m.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterAsh;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Read-only source witnesses, never registered crafting recipes, seeds or EMC conversions. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelHeaterAuditExportGameTests {
    public static void append(JsonArray recipes){
        for(var item:BuiltInRegistries.ITEM){
            var fuel=item.getDefaultInstance();if(fuel.isEmpty()||fuel.hasTag()||fuel.isDamageableItem())continue;
            var quote=SolidFuelHeaterFuel.resolve(fuel,false);if(quote==null)continue;
            var ash=SolidFuelHeaterAsh.fullOutput(quote);if(ash.isEmpty())continue;
            var oven=SolidFuelHeaterFuel.resolve(fuel,true);var container=quote.container();
            if(oven==null||oven.baseTime()!=quote.baseTime()||oven.ashKind()!=quote.ashKind()||!ItemStack.matches(oven.container(),container)
                    ||container.hasTag()||container.isDamageableItem())continue;
            var key=BuiltInRegistries.ITEM.getKey(item);var row=new JsonObject();
            row.addProperty("id","hbm_m:runtime/solid_fuel_ash/"+key.getNamespace()+"/"+key.getPath());row.addProperty("type","hbm_m:solid_fuel_ash");
            row.addProperty("source","One genuine plain fuel ignition in an actual Firebox OR Heating Oven above a working Ashpit; exact full-ash batch, retained fractional credit and separate container. Sequential drawer recovery; not a crafting recipe, EMC conversion or price anchor.");
            var input=new JsonObject();input.addProperty("kind","item");var alternatives=new JsonArray();alternatives.add(key.toString());input.add("alternatives",alternatives);input.addProperty("count",1);
            var inputs=new JsonArray();inputs.add(input);row.add("inputs",inputs);var outputs=new JsonArray();addOutputs(outputs,ash.get());if(!container.isEmpty())addOutputs(outputs,container);row.add("outputs",outputs);
            row.addProperty("power",0);row.addProperty("fuel_base_time",quote.baseTime());row.addProperty("fuel_forge_ticks",quote.forgeTicks());
            row.addProperty("ash_kind",quote.ashKind().name().toLowerCase(java.util.Locale.ROOT));row.addProperty("ash_threshold",MachineAshpitBlockEntity.FUEL_ASH_THRESHOLD);
            row.addProperty("ash_full_items",SolidFuelHeaterAsh.fullItems(quote));row.addProperty("ash_remainder_units",SolidFuelHeaterAsh.remainder(quote));
            row.addProperty("container_item",container.isEmpty()?"":BuiltInRegistries.ITEM.getKey(container.getItem()).toString());row.addProperty("container_count",container.isEmpty()?0:container.getCount());
            row.addProperty("sequential_ashpit_recovery",true);row.addProperty("ash_output_is_guaranteed_minimum",true);recipes.add(row);
        }
    }
    private static void addOutputs(JsonArray outputs,ItemStack stack){
        // This is a complete sequential-recovery resource invoice, not one
        // simultaneously occupied Minecraft inventory slot. Keep huge third-
        // party fuel quotes exact without expanding them into thousands of slots.
        var output=new JsonObject();output.addProperty("kind","item");output.addProperty("id",BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());output.addProperty("count",stack.getCount());outputs.add(output);
    }
    private static JsonObject row(JsonArray rows,String fuel){return java.util.stream.StreamSupport.stream(rows.spliterator(),false).map(value->value.getAsJsonObject())
            .filter(value->value.getAsJsonArray("inputs").get(0).getAsJsonObject().getAsJsonArray("alternatives").get(0).getAsString().equals(fuel)).findFirst().orElseThrow();}
    @GameTest(template="empty",batch="solid_heater_audit")
    public static void readOnlyFullAshExportRetainsRealSingleFuelCountsContainersAndUnpricedRemainders(GameTestHelper h){
        var rows=new JsonArray();append(rows);h.assertTrue(!rows.isEmpty(),"No real source fuel can produce a complete ash item");
        for(var element:rows){var row=element.getAsJsonObject();var inputs=row.getAsJsonArray("inputs");h.assertTrue(inputs.size()==1&&inputs.get(0).getAsJsonObject().get("count").getAsInt()==1,"Ash export fabricated fuel quantity or an energy source");
            var key=ResourceLocation.parse(inputs.get(0).getAsJsonObject().getAsJsonArray("alternatives").get(0).getAsString());var quote=SolidFuelHeaterFuel.resolve(new ItemStack(BuiltInRegistries.ITEM.get(key)),false);
            int count=0;var full=SolidFuelHeaterAsh.fullOutput(quote).orElseThrow();
            for(var output:row.getAsJsonArray("outputs")){var value=output.getAsJsonObject();var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse(value.get("id").getAsString()));int amount=value.get("count").getAsInt();
                h.assertTrue(item!=Items.AIR&&amount>0&&(item==full.getItem()?amount==full.getCount():amount<=item.getMaxStackSize()),"Ash export introduced AIR/zero output or changed whole-batch/container quantity");if(item==full.getItem())count+=amount;}
            h.assertTrue(count==full.getCount()&&row.get("ash_remainder_units").getAsInt()==SolidFuelHeaterAsh.remainder(quote),"Read-only export lost full-batch ash or banked source credit");}
        var coal=row(rows,"minecraft:coal");var rocket=row(rows,"hbm_m:rocket_fuel");var lava=row(rows,"minecraft:lava_bucket");var large=row(rows,"hbm_m:solid_fuel_presto_triplet_bf");
        h.assertTrue(coal.get("ash_full_items").getAsInt()==1&&coal.get("ash_remainder_units").getAsInt()==0&&rocket.get("ash_full_items").getAsInt()==4
                &&rocket.get("ash_remainder_units").getAsInt()==1600&&lava.get("ash_full_items").getAsInt()==10&&lava.get("container_item").getAsString().equals("minecraft:bucket")
                &&lava.get("container_count").getAsInt()==1&&large.get("ash_full_items").getAsInt()==100&&large.getAsJsonArray("outputs").size()==1,
                "Real coal/rocket/lava/large-fuel full-batch ash quantities or container changed");
        h.assertTrue(java.util.stream.StreamSupport.stream(rows.spliterator(),false).noneMatch(value->value.getAsJsonObject().get("id").getAsString().endsWith("/hbm_m/dust")),"Partial dust credit became a fake full ash producer");
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_ASH_AUDIT_EXPORT_PASS actualFuelRows={} oneFuelInputs=true coalAsh1=true rocketMisc4Remainder1600=true lavaAsh10Bucket1=true largeFuelExactAsh100OneBoundedEntry=true noPartialAshOrPriceAnchors=true",rows.size());h.succeed();
    }
}
