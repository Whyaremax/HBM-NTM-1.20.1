package com.hbm_m.gametest;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Independent source quotes: Forge fuel, family modifiers, two truncations and ash invoice. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelHeaterFuelGameTests {
    private record Row(Item item,int forge,int base,int ovenTicks,int multiplier,SolidFuelHeaterFuel.AshKind ash){}
    private static Row coal(Item item,int forge){int base=(int)(forge*1.25D);return new Row(item,forge,base,(int)(base*.125D),2,SolidFuelHeaterFuel.AshKind.COAL);}
    private static Row misc(Item item,int forge){return new Row(item,forge,forge,(int)(forge*.125D),1,SolidFuelHeaterFuel.AshKind.MISC);}
    private static Row wood(Item item,int forge){return new Row(item,forge,forge,(int)(forge*.125D),1,SolidFuelHeaterFuel.AshKind.WOOD);}
    private static List<Row> sourceRows(){return List.of(
            coal(Items.COAL,1600),coal(ModItems.getPowders(ModPowders.COAL).get(),1600),coal(ModItems.LIGNITE.get(),1200),coal(ModItems.LIGNITE_POWDER.get(),1200),
            coal(ModItems.COAL_COKE.get(),3200),coal(ModItems.LIGNITE_COKE.get(),3200),coal(ModItems.PETROLEUM_COKE.get(),3200),
            coal(ModItems.COAL_BRIQUETTE.get(),2000),coal(ModItems.LIGNITE_BRIQUETTE.get(),1600),wood(ModItems.WOOD_BRIQUETTE.get(),400),wood(ModItems.POWDER_SAWDUST.get(),100),
            new Row(ModItems.SOLID_FUEL.get(),3200,4800,600,3,SolidFuelHeaterFuel.AshKind.MISC),
            new Row(ModItems.SOLID_FUEL_PRESTO.get(),8000,12000,1500,3,SolidFuelHeaterFuel.AshKind.MISC),
            new Row(ModItems.SOLID_FUEL_PRESTO_TRIPLET.get(),40000,60000,7500,3,SolidFuelHeaterFuel.AshKind.MISC),
            new Row(ModItems.SOLID_FUEL_BF.get(),32000,16000,2000,15,SolidFuelHeaterFuel.AshKind.MISC),
            new Row(ModItems.SOLID_FUEL_PRESTO_BF.get(),80000,40000,5000,15,SolidFuelHeaterFuel.AshKind.MISC),
            new Row(ModItems.SOLID_FUEL_PRESTO_TRIPLET_BF.get(),400000,200000,25000,15,SolidFuelHeaterFuel.AshKind.MISC),
            new Row(ModItems.ROCKET_FUEL.get(),6400,9600,1200,5,SolidFuelHeaterFuel.AshKind.MISC),
            misc(ModItems.SCRAP.get(),50),misc(ModItems.DUST.get(),25),misc(ModItems.POWDER_FIRE.get(),6400),misc(ModItems.CRYSTAL_COAL.get(),6400),
            misc(ModItems.BIOMASS.get(),400),misc(ModItems.BIOMASS_COMPRESSED.get(),800),misc(ModItems.COAL_INFERNAL.get(),4800),misc(ModItems.BOOK_GUIDE.get(),200),
            misc(ModItems.WOOD_ASH_POWDER.get(),100),misc(ModItems.COAL_ASH_POWDER.get(),200),misc(ModItems.MISC_ASH_POWDER.get(),100),
            misc(ModItems.FLY_ASH_POWDER.get(),200),misc(ModItems.SOOT_POWDER.get(),100));}
    @GameTest(template="empty",batch="solid_heater_fuels")
    public static void allPublishedSourceFuelIdentitiesPreserveWholeTickModifiersHeatAndUnshortenedAshCredit(GameTestHelper h){
        for(var row:sourceRows())for(boolean oven:new boolean[]{false,true})for(boolean forged:new boolean[]{false,true}){
            var stack=new ItemStack(row.item(),64);
            if(forged){stack.getOrCreateTag().putLong("energy",Long.MAX_VALUE);stack.getOrCreateTag().putInt("BurnTime",Integer.MAX_VALUE);stack.getOrCreateTag().putDouble("heat",Double.POSITIVE_INFINITY);}
            var before=stack.copy();var quote=SolidFuelHeaterFuel.resolve(stack,oven);int heat=(oven?500:100)*row.multiplier(),ticks=oven?row.ovenTicks():row.base();
            h.assertTrue(ForgeHooks.getBurnTime(stack,null)==row.forge()&&quote!=null&&quote.forgeTicks()==row.forge()&&quote.baseTime()==row.base()
                    &&quote.burnTicks()==ticks&&quote.heatPerTick()==heat&&quote.ashKind()==row.ash()
                    &&quote.potentialTU()==((long)ticks+1)*heat&&ItemStack.matches(before,stack),"Source burn quote changed identity, ash credit, truncation or trusted forged fuel NBT: "+stack+"/oven="+oven);
        }
        var lignite=SolidFuelHeaterFuel.resolve(new ItemStack(ModItems.LIGNITE.get()),true);var sawdust=SolidFuelHeaterFuel.resolve(new ItemStack(ModItems.POWDER_SAWDUST.get()),true);
        h.assertTrue(lignite.baseTime()==1500&&lignite.burnTicks()==187&&sawdust.baseTime()==100&&sawdust.burnTicks()==12,
                "Heating Oven combined the two source integer truncations or credited shortened ash units");
        h.assertTrue(SolidFuelHeaterFuel.resolve(new ItemStack(Items.STONE),false)==null&&SolidFuelHeaterFuel.resolve(ItemStack.EMPTY,true)==null,
                "Nonfuel/empty item obtained free heat");
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_SOURCE_FUEL_QUOTES_PASS sourceIdentities={} bothHeaters=true exactForgeTimes=true doubleTruncation=true unshortenedAshBaseTime=true ignitionExtraEpoch=true forgedNbtReadOnly=true",sourceRows().size());h.succeed();
    }
    @GameTest(template="empty",batch="solid_heater_fuels")
    public static void actualVanillaWoodAndLavaFuelKeepTheirNativeBurnAndContainerContracts(GameTestHelper h){
        for(var item:List.of(Items.OAK_LOG,Items.OAK_PLANKS,Items.OAK_SAPLING))for(boolean oven:new boolean[]{false,true}){
            var stack=new ItemStack(item);int forge=ForgeHooks.getBurnTime(stack,null);var quote=SolidFuelHeaterFuel.resolve(stack,oven);
            h.assertTrue(forge>0&&quote!=null&&quote.baseTime()==forge&&quote.burnTicks()==(oven?(int)(forge*.125D):forge)
                    &&quote.heatPerTick()==(oven?500:100)&&quote.ashKind()==SolidFuelHeaterFuel.AshKind.WOOD,"Vanilla wood fuel lost its actual source family: "+item);
        }
        for(boolean oven:new boolean[]{false,true}){
            var source=new ItemStack(Items.LAVA_BUCKET);var before=source.copy();var quote=SolidFuelHeaterFuel.resolve(source,oven);
            h.assertTrue(quote!=null&&quote.forgeTicks()==20000&&quote.baseTime()==20000&&quote.burnTicks()==(oven?2500:20000)
                    &&quote.container().is(Items.BUCKET)&&quote.container().getCount()==1&&ItemStack.matches(source,before),"Lava fuel lost its real finite container/heat invoice");
            var returned=quote.container();returned.shrink(1);h.assertTrue(quote.container().getCount()==1,"Fuel remainder observations share mutable bucket state");
        }
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_VANILLA_FUEL_QUOTES_PASS actualForgeWoodFuel=true actualLava20000=true ordinaryEmptyBucketReturn=true quoteReadsDoNotConsume=true noTagHazards=true");h.succeed();
    }
}
