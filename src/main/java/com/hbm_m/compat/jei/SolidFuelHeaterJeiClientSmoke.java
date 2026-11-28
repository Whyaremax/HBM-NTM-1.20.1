package com.hbm_m.compat.jei;

import com.google.gson.JsonParser;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import com.hbm_m.recipe.SolidFuelHeaterAsh;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Draws source family representatives in both heaters and validates the complete live quote catalog. */
public final class SolidFuelHeaterJeiClientSmoke {
    private static List<SolidFuelHeaterJeiCategory.Display> pages;
    private static int page,ticks,frames;
    private static int captures;
    private static boolean capturing;
    private static final AtomicBoolean captureDone=new AtomicBoolean();
    private static String selected;
    private static String drawBounds;
    private SolidFuelHeaterJeiClientSmoke(){}
    public static void rendered(SolidFuelHeaterJeiCategory.Display row,IRecipeSlotsView slots,GuiGraphics graphics){
        if(!Boolean.getBoolean("hbm_m.clientSmoke")||!row.key().equals(selected))return;
        var input=slots.getSlotViews(RecipeIngredientRole.INPUT).stream().flatMap(slot->slot.getItemStacks()).toList();
        var products=slots.getSlotViews(RecipeIngredientRole.OUTPUT).stream().flatMap(slot->slot.getItemStacks()).toList();
        var expected=new java.util.ArrayList<ItemStack>();SolidFuelHeaterAsh.fullOutput(row.quote()).ifPresent(expected::add);
        if(!row.quote().container().isEmpty())expected.add(row.quote().container());
        if(input.size()!=1||!ItemStack.matches(input.get(0),row.input())||input.get(0).getCount()!=1||products.size()!=expected.size()
                ||products.stream().anyMatch(ItemStack::isEmpty))throw new AssertionError("Solid heater informational input/full-ash/container slot contract differs: "+row.key());
        for(var output:expected)if(products.stream().noneMatch(stack->ItemStack.matches(stack,output)))throw new AssertionError("Actual fuel quote lost full-batch ash or separate container OUTPUT: "+row.key()+"/"+output);
        var catalysts=slots.getSlotViews(RecipeIngredientRole.CATALYST).stream().flatMap(slot->slot.getItemStacks()).toList();
        if(catalysts.size()!=2||catalysts.stream().noneMatch(stack->stack.is(row.machine().getItem()))||catalysts.stream().noneMatch(stack->stack.is(com.hbm_m.block.ModBlocks.ASHPIT.get().asItem())))
            throw new AssertionError("Full-ash discovery omitted actual heater or below-core Ashpit requirement");
        var client=Minecraft.getInstance();var matrix=graphics.pose().last().pose();
        var corners=java.util.List.of(new org.joml.Vector4f(0,0,0,1).mul(matrix),new org.joml.Vector4f(SolidFuelHeaterJeiCategory.WIDTH,0,0,1).mul(matrix),
                new org.joml.Vector4f(SolidFuelHeaterJeiCategory.WIDTH,SolidFuelHeaterJeiCategory.HEIGHT,0,1).mul(matrix),new org.joml.Vector4f(0,SolidFuelHeaterJeiCategory.HEIGHT,0,1).mul(matrix));
        int width=client.getWindow().getGuiScaledWidth(),height=client.getWindow().getGuiScaledHeight();drawBounds=corners.toString();
        for(var corner:corners)if(!Float.isFinite(corner.x())||!Float.isFinite(corner.y())||corner.x()<0||corner.y()<0||corner.x()>width||corner.y()>height)
            throw new AssertionError("Solid heater JEI quote canvas escapes viewport: "+row.key()+" corners="+drawBounds+" scaledWindow="+width+"x"+height+" canvas="+SolidFuelHeaterJeiCategory.WIDTH+"x"+SolidFuelHeaterJeiCategory.HEIGHT);
        if(corners.get(1).x()<=corners.get(0).x()||corners.get(3).y()<=corners.get(0).y())throw new AssertionError("Solid heater JEI quote canvas has an invalid transform: "+drawBounds);
        if(frames==0)MainRegistry.LOGGER.info("HBM_SOLID_HEATER_JEI_DRAW selected={} corners={} scaledWindow={}x{} canvas={}x{}",row.key(),drawBounds,width,height,SolidFuelHeaterJeiCategory.WIDTH,SolidFuelHeaterJeiCategory.HEIGHT);
        frames++;
    }
    public static boolean verify(IJeiRuntime runtime){
        if(runtime==null)return false;
        if(pages==null){
            var actual=runtime.getRecipeManager().createRecipeLookup(SolidFuelHeaterJeiCategory.RECIPE_TYPE).get().toList();
            var expected=SolidFuelHeaterJeiCategory.recipes();
            if(actual.size()!=expected.size()||!actual.stream().map(SolidFuelHeaterJeiCategory.Display::key).collect(java.util.stream.Collectors.toSet())
                    .equals(expected.stream().map(SolidFuelHeaterJeiCategory.Display::key).collect(java.util.stream.Collectors.toSet())))throw new AssertionError("JEI lost/duplicated actual solid-heater fuel quotes");
            for(var row:actual){var quote=SolidFuelHeaterFuel.resolve(row.input(),row.profile());
                if(!row.profile().equals(com.hbm_m.recipe.SolidFuelHeaterProfiles.current(row.oven())))throw new AssertionError("JEI fuel/capacity profile is stale: "+row.key());
                if(quote==null||quote.forgeTicks()!=row.quote().forgeTicks()||quote.baseTime()!=row.quote().baseTime()||quote.burnTicks()!=row.quote().burnTicks()
                        ||quote.heatPerTick()!=row.quote().heatPerTick()||quote.ashKind()!=row.quote().ashKind()||!ItemStack.matches(quote.container(),row.quote().container()))
                    throw new AssertionError("JEI fuel quote differs from actual source resolver: "+row.key());}
            validateTexts(actual);
            var sourceFamilies=Set.of("minecraft:coal","minecraft:oak_log","minecraft:oak_planks","minecraft:oak_sapling","minecraft:lava_bucket",
                    "hbm_m:lignite","hbm_m:coke_coal","hbm_m:coke_lignite","hbm_m:coke_petroleum","hbm_m:briquette_coal","hbm_m:briquette_lignite","hbm_m:briquette_wood",
                    "hbm_m:sawdust_powder","hbm_m:solid_fuel","hbm_m:solid_fuel_bf","hbm_m:rocket_fuel","hbm_m:solid_fuel_presto_triplet_bf","hbm_m:dust");
            pages=actual.stream().filter(row->sourceFamilies.contains(row.key().substring(0,row.key().lastIndexOf('/')))).toList();
            if(pages.size()!=sourceFamilies.size()*2)throw new AssertionError("Canonical source fuel family missing from either heater's JEI catalog: "+pages.size());
            page=0;show(runtime);
        }
        if(page>=pages.size())return true;
        if(capturing){
            if(!captureDone.get())return false;
            var file=Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots").resolve(captureName(page));
            try{if(!java.nio.file.Files.isRegularFile(file)||java.nio.file.Files.size(file)==0)throw new AssertionError("Solid-heater JEI screenshot callback did not produce a nonempty capture: "+file);}
            catch(java.io.IOException failure){throw new AssertionError("Cannot verify solid-heater JEI screenshot "+file,failure);}
            capturing=false;page++;
            if(page==pages.size()){
                if(captures!=36||pages.size()!=36)throw new AssertionError("Solid-heater fuel proof must contain exactly36 completed screenshots, got "+captures);
                selected=null;Minecraft.getInstance().setScreen(null);MainRegistry.LOGGER.info("HBM_SOLID_HEATER_JEI_PASS actualDrawnFuelPages={} screenshots={} allLiveQuotesMatchBackend=true ignitionAndAshUnits=true canonicalEnRu=true containerRemainder=true informationalNotCrafting=true wholeWindows=true",pages.size(),captures);return true;
            }
            show(runtime);return false;
        }
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(Minecraft.getInstance().getWindow().getWindow(),4+(ticks&1),4);
        if(++ticks<6||frames<2)return false;
        window();capturing=true;captureDone.set(false);var client=Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory,captureName(page),client.getMainRenderTarget(),message->{
            captures++;MainRegistry.LOGGER.info("HBM_SOLID_HEATER_JEI_CAPTURE page={} selected={} file={} {}",page,selected,captureName(page),message.getString());captureDone.set(true);
        });
        return false;
    }
    private static String captureName(int index){return "hbm-solid-heater-fuel-"+index+"-jei.png";}
    private static void show(IJeiRuntime runtime){var row=pages.get(page);selected=row.key();ticks=frames=0;
        runtime.getRecipesGui().showRecipes(runtime.getRecipeManager().getRecipeCategory(SolidFuelHeaterJeiCategory.RECIPE_TYPE),List.of(row),List.of());}
    public static void validateTexts(List<SolidFuelHeaterJeiCategory.Display> rows){
        var client=Minecraft.getInstance();
        var probes=new java.util.ArrayList<>(rows);var worst=numericDomainProbes();probes.addAll(worst);
        for(var locale:List.of("en_us","ru_ru"))try(var reader=client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","lang/"+locale+".json")).orElseThrow().openAsReader()){
            var values=JsonParser.parseReader(reader).getAsJsonObject();int largest=0;
            if(!values.has("jei.hbm_m.solid_heater.title"))throw new AssertionError("Missing solid-heater JEI title "+locale);
            for(var row:probes){int y=SolidFuelHeaterJeiCategory.NOTES_Y;for(var note:SolidFuelHeaterJeiCategory.notes(row)){
                if(!(note.getContents() instanceof TranslatableContents text)||!values.has(text.getKey()))throw new AssertionError("Missing solid-heater JEI note "+note+"/"+locale);
                var args=text.getArgs().clone();for(int i=0;i<args.length;i++)if(args[i] instanceof Component component&&component.getContents() instanceof TranslatableContents nested){
                    if(!values.has(nested.getKey()))throw new AssertionError("Missing solid-heater ash kind "+locale);args[i]=values.get(nested.getKey()).getAsString();}
                var translated=Component.literal(String.format(java.util.Locale.ROOT,values.get(text.getKey()).getAsString(),args));
                for(var line:client.font.split(translated,SolidFuelHeaterJeiCategory.WIDTH-6)){if(client.font.width(line)>SolidFuelHeaterJeiCategory.WIDTH-6)throw new AssertionError("Solid-heater JEI note too wide "+locale);y+=SolidFuelHeaterJeiCategory.LINE_STEP;}
            }int bottom=y-SolidFuelHeaterJeiCategory.LINE_STEP+client.font.lineHeight;largest=Math.max(largest,bottom);if(bottom>SolidFuelHeaterJeiCategory.HEIGHT)throw new AssertionError("Solid-heater canonical JEI text overflows "+locale+"/"+row.key()+" bottom="+bottom+" height="+SolidFuelHeaterJeiCategory.HEIGHT+" quote="+row.quote());}
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_JEI_TEXT_PASS locale={} quotes={} numericDomainProbes={} maxBottom={} height={}",locale,rows.size(),worst.size(),largest,SolidFuelHeaterJeiCategory.HEIGHT);
        }catch(java.io.IOException failure){throw new AssertionError(failure);}
    }
    /** Reachable integer-domain extrema, not invented Forge fuels or registered recipes. */
    private static List<SolidFuelHeaterJeiCategory.Display> numericDomainProbes(){
        var result=new java.util.ArrayList<SolidFuelHeaterJeiCategory.Display>();
        // A legitimate external fuel can report Integer.MAX_VALUE Forge ticks.
        // Native config permits up to1e9TU/t, intMAX adjusted/burn ticks,
        // 19-digit potential,1,073,741whole ash and1e9capacity. These are
        // bounded quote/font fixtures, not invented registered fuels or recipes.
        for(boolean oven:new boolean[]{false,true}){
            for(int variant=0;variant<4;variant++){
                int rate=variant==0?1:variant==1?1000:com.hbm_m.recipe.SolidFuelHeaterProfiles.MAX_HEAT;
                int ticks=variant==3?0:Integer.MAX_VALUE;
                var times=new java.util.EnumMap<com.hbm_m.recipe.SolidFuelHeaterProfiles.Family,Double>(com.hbm_m.recipe.SolidFuelHeaterProfiles.Family.class);
                var heats=new java.util.EnumMap<com.hbm_m.recipe.SolidFuelHeaterProfiles.Family,Double>(com.hbm_m.recipe.SolidFuelHeaterProfiles.Family.class);
                for(var family:com.hbm_m.recipe.SolidFuelHeaterProfiles.Family.values()){times.put(family,1D);heats.put(family,variant==0?1D:1000D);}
                var profile=new com.hbm_m.recipe.SolidFuelHeaterProfiles.Profile(variant<2?1:1000000,variant==3?0:1,com.hbm_m.recipe.SolidFuelHeaterProfiles.MAX_HEAT,oven?.5:0,times,heats);
                var ash=variant==0?SolidFuelHeaterFuel.AshKind.WOOD:variant==1?SolidFuelHeaterFuel.AshKind.COAL:SolidFuelHeaterFuel.AshKind.MISC;
                var container=variant==2?new ItemStack(net.minecraft.world.item.Items.BUCKET):ItemStack.EMPTY;
                var quote=new SolidFuelHeaterFuel.Fuel(Integer.MAX_VALUE,Integer.MAX_VALUE,ticks,rate,ash,container);
                if(quote.potentialTU()<1||SolidFuelHeaterAsh.fullItems(quote)!=1073741||SolidFuelHeaterAsh.remainder(quote)<0)throw new AssertionError("Invalid reachable numeric-domain text fixture");
                result.add(new SolidFuelHeaterJeiCategory.Display(new ItemStack(net.minecraft.world.item.Items.COAL),oven,quote,profile));
            }
        }
        return List.copyOf(result);
    }
    private static void window(){var client=Minecraft.getInstance();try{
        if(client.screen==null||!client.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"))throw new AssertionError("Actual solid-heater JEI window absent");
        var field=client.screen.getClass().getDeclaredField("area");field.setAccessible(true);var area=field.get(client.screen);var type=area.getClass();
        int x=(Integer)type.getMethod("getX").invoke(area),y=(Integer)type.getMethod("getY").invoke(area),w=(Integer)type.getMethod("getWidth").invoke(area),h=(Integer)type.getMethod("getHeight").invoke(area);
        if(x<0||y<0||w<=0||h<=0||x+w>client.getWindow().getGuiScaledWidth()||y+h>client.getWindow().getGuiScaledHeight())throw new AssertionError("Whole solid-heater JEI window escapes viewport: "+selected+" window="+x+","+y+".."+(x+w)+","+(y+h)+" scaled="+client.getWindow().getGuiScaledWidth()+"x"+client.getWindow().getGuiScaledHeight()+" canvasHeight="+SolidFuelHeaterJeiCategory.HEIGHT+" corners="+drawBounds);
    }catch(ReflectiveOperationException failure){throw new AssertionError(failure);}}
}
