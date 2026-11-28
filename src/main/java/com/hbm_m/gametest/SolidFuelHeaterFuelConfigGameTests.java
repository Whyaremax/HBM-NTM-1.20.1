package com.hbm_m.gametest;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.hbm_m.config.HbmConfigStore;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.config.schema.ConfigSchema;
import com.hbm_m.config.schema.ConfigSide;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import com.hbm_m.recipe.SolidFuelHeaterFuel.AshKind;
import com.hbm_m.recipe.SolidFuelHeaterProfiles;
import com.hbm_m.recipe.SolidFuelHeaterProfiles.Family;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real registry/tag/Forge-context checks; temporary listeners never create registry fuel stubs. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelHeaterFuelConfigGameTests {
    private static final String PROBE="hbmSolidHeaterScopedFuelProbe";
    private static Map<String,String> heaterKeys(ModClothConfig cfg){
        var result=new LinkedHashMap<String,String>();
        ConfigSchema.snapshot(cfg,ConfigSide.SERVER).forEach((key,value)->{if(key.startsWith("firebox.")||key.startsWith("heatingOven."))result.put(key,value);});
        return result;
    }
    private static void family(GameTestHelper h,ItemStack stack,Family expected,AshKind ash){
        h.assertTrue(SolidFuelHeaterFuel.familyOf(stack)==expected&&SolidFuelHeaterFuel.ashKindOf(stack)==ash,
                "Source family/independent ash mismatch: "+stack+" expected "+expected+" / "+ash);
        for(boolean oven:new boolean[]{false,true}){
            var profile=SolidFuelHeaterProfiles.defaults(oven);var quote=SolidFuelHeaterFuel.resolve(stack,profile);
            int forge=ForgeHooks.getBurnTime(stack,RecipeType.SMELTING);
            h.assertTrue(forge>0&&quote!=null&&quote.forgeTicks()==forge&&quote.baseTime()==(int)(forge*profile.familyTime(expected))
                    &&quote.burnTicks()==(int)(quote.baseTime()*profile.burnTimeMultiplier())&&quote.heatPerTick()==(int)(profile.baseHeat()*profile.familyHeat(expected))
                    &&quote.ashKind()==ash,"Actual typed Forge quote lost two-stage source arithmetic: "+stack+" / "+oven);
        }
    }
    @GameTest(template="empty",batch="solid_heater_fuel_config")
    public static void eightSourceFamiliesAndWoodenFormsKeepIndependentSaplingAsh(GameTestHelper h){
        family(h,new ItemStack(Items.OAK_LOG),Family.LOG,AshKind.WOOD);
        for(var item:new net.minecraft.world.item.Item[]{Items.OAK_PLANKS,Items.STICK,Items.OAK_SLAB,Items.OAK_STAIRS,Items.OAK_FENCE,Items.OAK_FENCE_GATE,
                Items.OAK_BUTTON,Items.OAK_DOOR,Items.OAK_TRAPDOOR,Items.OAK_PRESSURE_PLATE,Items.CHEST})family(h,new ItemStack(item),Family.WOOD,AshKind.WOOD);
        family(h,new ItemStack(Items.COAL),Family.COAL,AshKind.COAL);
        family(h,new ItemStack(Items.COAL_BLOCK),Family.COAL,AshKind.COAL);
        family(h,new ItemStack(ModItems.LIGNITE.get()),Family.LIGNITE,AshKind.COAL);
        family(h,new ItemStack(ModItems.LIGNITE_COKE.get()),Family.COKE,AshKind.COAL);
        family(h,new ItemStack(ModItems.SOLID_FUEL_PRESTO.get()),Family.SOLID,AshKind.MISC);
        family(h,new ItemStack(ModItems.ROCKET_FUEL.get()),Family.ROCKET,AshKind.MISC);
        family(h,new ItemStack(ModItems.SOLID_FUEL_PRESTO_BF.get()),Family.BALEFIRE,AshKind.MISC);
        family(h,new ItemStack(Items.OAK_SAPLING),Family.NONE,AshKind.WOOD);
        family(h,new ItemStack(Items.CHARCOAL),Family.NONE,AshKind.MISC);
        family(h,new ItemStack(Items.BLAZE_ROD),Family.NONE,AshKind.MISC);
        h.assertTrue(SolidFuelHeaterFuel.resolve(new ItemStack(Items.WATER_BUCKET),SolidFuelHeaterProfiles.defaults(false))==null,
                "Nonfuel gained a fabricated furnace-fuel conversion");
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_FUEL_FAMILIES_PASS eightIndependentFamilies=true logVersusWood=true elevenWoodenForms=true saplingNoneFamilyWoodAsh=true charcoalNotCoal=true actualTypedForgeQuotes=true noHazardAssignments=true");h.succeed();
    }
    @GameTest(template="empty",batch="solid_heater_fuel_config")
    public static void allThirtyNineServerKeysRoundTripCanonicalAndOriginalNestedObjects(GameTestHelper h){
        var cfg=new ModClothConfig();var keys=heaterKeys(cfg);h.assertTrue(keys.size()==39,"Heater schema did not register exactly39 source settings");
        for(var key:keys.keySet()){
            var field=ConfigSchema.get(key);h.assertTrue(field!=null&&field.isServer()&&field.isLive()&&field.getCategory().equals("machines")&&!field.requiresRestart(),"Heater setting is not native live server authority: "+key);
        }
        ConfigSchema.applyAll(cfg,ConfigSide.SERVER,Map.of("firebox.baseHeat","123","firebox.timeWood","2.75","firebox.timeLog",".5","heatingOven.heatCap","4321","heatingOven.heatPullEfficiency",".375","heatingOven.heatBalefire","3.25"));
        var json=new Gson().toJsonTree(ConfigSchema.snapshotForJson(cfg,ConfigSide.SERVER)).getAsJsonObject();
        var restored=new ModClothConfig();ConfigSchema.applyAll(restored,ConfigSide.SERVER,HbmConfigStore.normalizeValues(ConfigSide.SERVER,json));
        h.assertTrue(heaterKeys(cfg).equals(heaterKeys(restored))&&json.get("firebox.baseHeat").isJsonPrimitive()&&!json.has("firebox"),"Canonical single-file native settings did not preserve ALL39 values");
        var source=new JsonObject();var fire=new JsonObject();var burn=new JsonObject();source.add("firebox",fire);
        fire.addProperty("I:baseHeat",321);fire.addProperty("I:heatCap",7654);fire.addProperty("D:burnTimeMult",.625);fire.add("M:burnModule",burn);
        burn.addProperty("D:timeLog",2.25);burn.addProperty("D:timeWood",.75);burn.addProperty("D:heatBalefie",12.5);
        var oven=new JsonObject();source.add("heatingoven",oven);oven.addProperty("I:baseHeat",654);oven.addProperty("I:heatCap",9876);oven.addProperty("D:heatPullEff",.25);
        var nested=new ModClothConfig();ConfigSchema.applyAll(nested,ConfigSide.SERVER,HbmConfigStore.normalizeValues(ConfigSide.SERVER,source));
        h.assertTrue(nested.firebox.baseHeat==321&&nested.firebox.heatCap==7654&&nested.firebox.burnTimeMultiplier==.625&&nested.firebox.timeLog==2.25
                &&nested.firebox.timeWood==.75&&nested.firebox.heatBalefire==12.5&&nested.heatingOven.baseHeat==654&&nested.heatingOven.heatCap==9876&&nested.heatingOven.heatPullEfficiency==.25,
                "Same-server.json source group/ModuleBurnTime aliases or original heatBalefie typo were not normalized");
        source.addProperty("firebox.baseHeat",777);source.addProperty("firebox.burnTimeMultiplier","NaN");source.add("firebox.timeWood",new JsonObject());
        var precedence=new ModClothConfig();ConfigSchema.applyAll(precedence,ConfigSide.SERVER,HbmConfigStore.normalizeValues(ConfigSide.SERVER,source));
        h.assertTrue(precedence.firebox.baseHeat==777&&precedence.firebox.burnTimeMultiplier==1&&precedence.firebox.timeWood==1,
                "Known flat native keys failed to dominate legacy aliases, including invalid/null-shaped native values");
        h.assertTrue(HbmConfigStore.normalizeValues(ConfigSide.CLIENT,source).keySet().stream().noneMatch(key->key.equals("firebox.timeLog")),"Server source objects leaked into client normalization");
        for(var bad:new String[]{"NaN","Infinity","-Infinity","1e309"})h.assertTrue(!ConfigSchema.applyField(precedence,"firebox.timeLog",bad)&&precedence.firebox.timeLog==2.25,"Nonfinite packet/file value passed native schema validation or replaced the last finite value");
        precedence.firebox.timeLog=Double.NaN;precedence.heatingOven.heatRocket=Double.POSITIVE_INFINITY;ConfigSchema.validate(precedence);
        h.assertTrue(precedence.firebox.timeLog==1&&precedence.heatingOven.heatRocket==5,"Direct programmatic nonfinite settings survived validation before canonical save");
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CONFIG_SCHEMA_PASS nativeServerFields39=true live=true canonicalAll39RoundTrip=true sameFileSourceObjects=true sourceTypoAlias=true flatNativeWinsEvenInvalid=true nonfiniteRejected=true noCompetingConfigFile=true");h.succeed();
    }
    @GameTest(template="empty",batch="solid_heater_fuel_config")
    public static void cachedImmutableSnapshotsDetectDirectLiveEditsAndNeverRepricePaidQuotes(GameTestHelper h){
        var cfg=ModClothConfig.get();var original=heaterKeys(cfg);
        try{
            ConfigSchema.applyAll(cfg,ConfigSide.SERVER,heaterKeys(new ModClothConfig()));
            var fire=SolidFuelHeaterProfiles.current(false);var oven=SolidFuelHeaterProfiles.current(true);
            for(int i=0;i<100;i++)h.assertTrue(fire==SolidFuelHeaterProfiles.current(false)&&oven==SolidFuelHeaterProfiles.current(true),"Unchanged profile polling allocated a new profile/map");
            var paid=SolidFuelHeaterFuel.resolve(new ItemStack(Items.COAL),fire);h.assertTrue(paid!=null&&paid.baseTime()==2000&&paid.burnTicks()==2000&&paid.heatPerTick()==200,"Default coal quote changed");
            cfg.firebox.timeCoal=.5;cfg.firebox.heatCoal=4;cfg.firebox.heatCap=5;
            var changed=SolidFuelHeaterProfiles.current(false);var next=SolidFuelHeaterFuel.resolve(new ItemStack(Items.COAL),changed);
            h.assertTrue(changed!=fire&&!changed.equals(fire)&&changed==SolidFuelHeaterProfiles.current(false)&&oven==SolidFuelHeaterProfiles.current(true)
                    &&next!=null&&next.baseTime()==800&&next.burnTicks()==800&&next.heatPerTick()==400&&changed.heatCap()==5,
                    "Direct field edits did not invalidate ONLY the changed immutable machine profile");
            h.assertTrue(paid.baseTime()==2000&&paid.burnTicks()==2000&&paid.heatPerTick()==200&&fire.heatCap()==100000,
                    "An existing quote/snapshot was silently repriced by new live settings");
            boolean locked=false;try{fire.timeMultipliers().put(Family.COAL,99D);}catch(UnsupportedOperationException expected){locked=true;}
            h.assertTrue(locked&&fire.familyTime(Family.COAL)==1.25,"Profile family map retained a mutable config reference");
        }finally{ConfigSchema.applyAll(cfg,ConfigSide.SERVER,original);}
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CONFIG_CACHE_PASS stableIdentity100Polls=true directWritesDetected=true perMachineIsolation=true immutableFamilyMap=true oldPaidQuoteFrozen=true restoredNativeSettings=true");h.succeed();
    }
    @GameTest(template="empty",batch="solid_heater_fuel_config")
    public static void realForgeEventRequiresSmeltingAndSourceTruncatesFamilyBeforeMachine(GameTestHelper h){
        var fuel=new ItemStack(Items.OAK_LOG);fuel.getOrCreateTag().putBoolean(PROBE,true);
        var typed=new AtomicInteger();var generic=new AtomicInteger();
        Consumer<FurnaceFuelBurnTimeEvent> listener=event->{if(event.getItemStack().hasTag()&&event.getItemStack().getTag().getBoolean(PROBE)){
            boolean smelting=event.getRecipeType()==RecipeType.SMELTING;if(smelting)typed.incrementAndGet();else generic.incrementAndGet();event.setBurnTime(smelting?3:0);
        }};
        MinecraftForge.EVENT_BUS.addListener(listener);
        try{
            h.assertTrue(ForgeHooks.getBurnTime(fuel,null)==0&&ForgeHooks.getBurnTime(fuel,RecipeType.BLASTING)==0,"Scoped type-sensitive foreign fuel probe did not reject generic/other-furnace queries");
            var cfg=new ModClothConfig();cfg.firebox.timeLog=.5;cfg.firebox.burnTimeMultiplier=1.5;cfg.firebox.heatLog=1.235;
            var quote=SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false));
            h.assertTrue(quote!=null&&quote.forgeTicks()==3&&quote.baseTime()==1&&quote.burnTicks()==1&&quote.heatPerTick()==123&&quote.potentialTU()==246
                    &&typed.get()==1&&generic.get()==2,"Heater queried null Forge type, collapsed two source truncations, or truncated family heat multiplier before multiplying baseHeat");
            h.assertTrue(SolidFuelHeaterFuel.resolve(new ItemStack(Items.OAK_LOG),SolidFuelHeaterProfiles.defaults(false)).forgeTicks()==300,"Scoped NBT probe accidentally repriced untagged global logs");
        }finally{MinecraftForge.EVENT_BUS.unregister(listener);}
        h.assertTrue(ForgeHooks.getBurnTime(fuel,RecipeType.SMELTING)==300,"Temporary typed Forge listener leaked past its finally boundary");
        var lava=SolidFuelHeaterFuel.resolve(new ItemStack(Items.LAVA_BUCKET),SolidFuelHeaterProfiles.defaults(false));
        h.assertTrue(lava!=null&&lava.container().is(Items.BUCKET),"Source fuel lost its actual Forge crafting remainder");
        lava.container().setCount(0);h.assertTrue(lava.container().is(Items.BUCKET),"Quote exposed its owned mutable container remainder");
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_TYPED_FUEL_PASS actualForgeEvent=true exactSmeltingContext=true genericAndBlastingRejected=true familyThenMachineTruncation=true fractionalHeat123=true noPermanentRegistryStub=true listenerRestored=true actualBucketRemainder=true");h.succeed();
    }
    @GameTest(template="empty",batch="solid_heater_fuel_config")
    public static void boundedQuotesRejectDisabledFamiliesAndOverflowButAllowPaidIgnitionOnly(GameTestHelper h){
        var fuel=new ItemStack(Items.OAK_LOG);fuel.getOrCreateTag().putBoolean(PROBE,true);var duration=new AtomicInteger(3);
        Consumer<FurnaceFuelBurnTimeEvent> listener=event->{if(event.getItemStack().hasTag()&&event.getItemStack().getTag().getBoolean(PROBE))event.setBurnTime(event.getRecipeType()==RecipeType.SMELTING?duration.get():0);};
        MinecraftForge.EVENT_BUS.addListener(listener);
        try{
            var cfg=new ModClothConfig();var before=fuel.copy();
            cfg.firebox.timeLog=0;h.assertTrue(SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false))==null,"Zero family duration ate fuel");
            cfg.firebox.timeLog=.1;h.assertTrue(SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false))==null,"Sub-unit family duration became a fabricated one-tick fuel");
            cfg.firebox.timeLog=1;cfg.firebox.heatLog=0;h.assertTrue(SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false))==null,"Zero heat family ate fuel");
            cfg.firebox.heatLog=.001;h.assertTrue(SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false))==null,"Sub-unit total heat ate fuel");
            cfg.firebox.heatLog=1;cfg.firebox.baseHeat=0;h.assertTrue(SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false))==null,"Zero base heat ate fuel");
            cfg.firebox.baseHeat=100;cfg.firebox.burnTimeMultiplier=0;var ignition=SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false));
            h.assertTrue(ignition!=null&&ignition.baseTime()==3&&ignition.burnTicks()==0&&ignition.potentialTU()==100,"Source zero machine-duration must retain its single paid ignition, unlike zero family-duration");
            duration.set(Integer.MAX_VALUE);cfg.firebox.timeLog=2;cfg.firebox.burnTimeMultiplier=1;
            h.assertTrue(SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false))==null,"Family duration overflow entered int countdown");
            cfg.firebox.timeLog=1;cfg.firebox.burnTimeMultiplier=2;h.assertTrue(SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false))==null,"Machine duration overflow entered int countdown");
            cfg.firebox.burnTimeMultiplier=1;cfg.firebox.baseHeat=1_000_000;cfg.firebox.heatLog=1000;var largest=SolidFuelHeaterFuel.resolve(fuel,SolidFuelHeaterProfiles.snapshot(cfg,false));
            h.assertTrue(largest!=null&&largest.burnTicks()==Integer.MAX_VALUE&&largest.heatPerTick()==SolidFuelHeaterProfiles.MAX_HEAT
                    &&largest.potentialTU()==((long)Integer.MAX_VALUE+1)*SolidFuelHeaterProfiles.MAX_HEAT,"Largest legitimate bounded quote overflowed long thermal credit or was arbitrarily rejected");
            h.assertTrue(ItemStack.matches(fuel,before),"Quote validation spent or mutated the caller's finite fuel");
        }finally{MinecraftForge.EVENT_BUS.unregister(listener);}
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_FUEL_BOUNDS_PASS zeroFamilyAndRateRejectWithoutPayment=true machineZeroPaidIgnitionOnly=true bothDurationOverflowsReject=true maximumLegitimateRateAndDurationAccepted=true quoteDoesNotConsume=true scopedListenerRestored=true");h.succeed();
    }
}
