package com.hbm_m.compat.jei;

import com.google.gson.JsonParser;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.MixerRecipes;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

/** Actual source egg/raw-fish/sunflower pages, including ingredient shapes and real draw-canvas bounds. */
public final class MixerFeedstockJeiClientSmoke {
    private static int page=-1,ticks,frames;
    private static List<MixerRecipes.MixerRecipe> rows;
    private static MixerRecipes.MixerRecipe selected;
    private static final AtomicBoolean saved=new AtomicBoolean();
    private static boolean capturing;
    private static String drawBounds;
    private static final String[] NAMES={"egg","fish","sunflower"};
    private MixerFeedstockJeiClientSmoke(){}

    public static void rendered(MixerRecipes.MixerRecipe recipe,IRecipeSlotsView slots,GuiGraphics graphics){
        if(!Boolean.getBoolean("hbm_m.clientSmoke")||recipe!=selected)return;
        var inputs=slots.getSlotViews(RecipeIngredientRole.INPUT);
        var outputs=slots.getSlotViews(RecipeIngredientRole.OUTPUT);
        require(inputs.size()==(page==0?2:1)&&outputs.size()==1,"Mixer feedstock contains phantom or missing ingredient slots");
        var fluidInputs=inputs.stream().flatMap(s->s.getIngredients(ForgeTypes.FLUID_STACK)).toList();
        var items=inputs.stream().flatMap(s->s.getItemStacks()).toList();
        var output=outputs.get(0).getIngredients(ForgeTypes.FLUID_STACK).toList();
        require(output.size()==1&&output.get(0).getFluid()==recipe.output()&&output.get(0).getAmount()==recipe.outputAmount(),"Actual Mixer output ingredient is wrong");
        if(page==0){
            require(fluidInputs.size()==1&&fluidInputs.get(0).getFluid()==ModFluids.RADIOSOLVENT.getSource()&&fluidInputs.get(0).getAmount()==500&&items.size()==1&&items.get(0).is(Items.EGG),"Egg must show one egg plus genuine500mB radiosolvent");
        }else if(page==1){
            require(fluidInputs.isEmpty()&&items.size()==4&&items.stream().allMatch(s->s.is(Items.COD)||s.is(Items.SALMON)||s.is(Items.TROPICAL_FISH)||s.is(Items.PUFFERFISH)),"Raw fish recipe must show its four real raw-fish alternatives and no fluid input");
        }else require(fluidInputs.isEmpty()&&items.size()==1&&items.get(0).is(Items.SUNFLOWER),"Sunflower recipe must show only the genuine solid feed");
        require(items.stream().allMatch(s->!s.isEmpty()&&!s.is(Items.BARRIER)&&s.getCount()==1),"Mixer feedstock has an empty tag or wrong item quantity");
        // Category's genuine16px rectangles:12/36/60/154 atY10. No invisible extra slot is accepted above.
        for(int x:new int[]{12,36,60,154})require(x>=0&&x+16<=MixerJeiCategory.WIDTH&&10+16<=MixerJeiCategory.HEIGHT,"Mixer ingredient escapes its category");
        var c=Minecraft.getInstance();var pose=graphics.pose().last().pose();
        var a=new org.joml.Vector4f(0,0,0,1).mul(pose);
        var b=new org.joml.Vector4f(MixerJeiCategory.WIDTH,MixerJeiCategory.HEIGHT,0,1).mul(pose);
        require(Float.isFinite(a.x())&&Float.isFinite(a.y())&&a.x()>=0&&a.y()>=0&&b.x()>a.x()&&b.y()>a.y()&&b.x()<=c.getWindow().getGuiScaledWidth()&&b.y()<=c.getWindow().getGuiScaledHeight(),"Actual Mixer feedstock DRAW canvas escapes viewport: "+a+".."+b);
        drawBounds=a.x()+","+a.y()+".."+b.x()+","+b.y();frames++;
    }

    private static void texts(Minecraft c){
        for(String locale:List.of("en_us","ru_ru"))try(var reader=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","lang/"+locale+".json")).orElseThrow().openAsReader()){
            var values=JsonParser.parseReader(reader).getAsJsonObject();int largest=0;
            for(var row:rows){int y=48;for(var note:MixerJeiCategory.notes(row)){
                require(note.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents,"Mixer note is not translated");
                var tr=(net.minecraft.network.chat.contents.TranslatableContents)note.getContents();require(values.has(tr.getKey()),"Missing Mixer canonical note "+tr.getKey());
                var text=String.format(java.util.Locale.ROOT,values.get(tr.getKey()).getAsString(),tr.getArgs());
                for(var line:c.font.split(Component.literal(text),MixerJeiCategory.WIDTH-6)){require(c.font.width(line)<=MixerJeiCategory.WIDTH-6,"Mixer note width "+locale);y+=10;}
            }int bottom=y-10+c.font.lineHeight;require(bottom<=MixerJeiCategory.HEIGHT,"Mixer feedstock canonical notes overflow "+locale+" bottom="+bottom);largest=Math.max(largest,bottom);}
            MainRegistry.LOGGER.info("HBM_COKER_MIXER_TEXT_PASS locale={} rows=3 notesBottom={}",locale,largest);
        }catch(java.io.IOException error){throw new AssertionError(error);}
    }

    public static boolean verify(IJeiRuntime runtime){
        if(page==3)return true;if(runtime==null)return false;var c=Minecraft.getInstance();
        if(page<0){var all=runtime.getRecipeManager().createRecipeLookup(MixerJeiCategory.RECIPE_TYPE).get().toList();require(all.size()==12&&all.equals(MixerJeiCategory.recipes()),"JEI does not expose all twelve supported Mixer recipes");
            rows=List.of(find(all,ModFluids.EGG.getSource()),find(all,ModFluids.FISHOIL.getSource()),find(all,ModFluids.SUNFLOWEROIL.getSource()));
            require(rows.stream().allMatch(r->r.duration()==50&&r.energyPerTick()==50),"Mixer feedstock source work cost changed");texts(c);page=0;show(runtime);
        }
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4+(ticks&1),4);
        if(capturing){if(!saved.get())return false;page++;if(page==3){selected=null;c.setScreen(null);MainRegistry.LOGGER.info("HBM_COKER_MIXER_FEEDSTOCK_JEI_PASS allTwelveRegistered=true actualDrawnPages3=true genuineEggOneFluid=true rawFishAndSunflowerSolidOnly=true noEmptyTagOrNone=true canonicalEnRu=true actualCanvasAndWindows=true");return true;}show(runtime);}
        if(++ticks>=10&&frames>=2){window(c);capturing=true;Screenshot.grab(c.gameDirectory,"hbm-coker-mixer-"+NAMES[page]+"-jei.png",c.getMainRenderTarget(),message->saved.set(true));}
        return false;
    }
    private static MixerRecipes.MixerRecipe find(List<MixerRecipes.MixerRecipe> all,net.minecraft.world.level.material.Fluid fluid){return all.stream().filter(r->r.output()==fluid).findFirst().orElseThrow(()->new AssertionError("Missing actual Mixer feedstock "+fluid));}
    private static void show(IJeiRuntime runtime){selected=rows.get(page);runtime.getRecipesGui().showRecipes(runtime.getRecipeManager().getRecipeCategory(MixerJeiCategory.RECIPE_TYPE),List.of(selected),List.of());ticks=frames=0;capturing=false;saved.set(false);}
    private static void window(Minecraft c){try{
        require(c.screen!=null&&c.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"),"Mixer JEI screen is not visible");
        var field=c.screen.getClass().getDeclaredField("area");field.setAccessible(true);var area=field.get(c.screen);var type=area.getClass();
        int x=(Integer)type.getMethod("getX").invoke(area),y=(Integer)type.getMethod("getY").invoke(area),w=(Integer)type.getMethod("getWidth").invoke(area),h=(Integer)type.getMethod("getHeight").invoke(area);
        require(x>=0&&y>=0&&w>0&&h>0&&x+w<=c.getWindow().getGuiScaledWidth()&&y+h<=c.getWindow().getGuiScaledHeight(),"Mixer whole JEI window escapes viewport");
        MainRegistry.LOGGER.info("HBM_COKER_MIXER_JEI_VIEWPORT_PASS selected={} bounds={}x{}+{},{} actualDrawFrames={} actualDrawCanvas={}",NAMES[page],w,h,x,y,frames,drawBounds);
    }catch(ReflectiveOperationException error){throw new AssertionError(error);}}
    private static void require(boolean valid,String message){if(!valid)throw new AssertionError(message);}
}
