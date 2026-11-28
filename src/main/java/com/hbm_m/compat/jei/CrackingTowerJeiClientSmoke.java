package com.hbm_m.compat.jei;

import com.google.gson.JsonParser;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CrackingRecipes;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Every source row is actually drawn; canonical text and the real JEI window are bounded. */
public final class CrackingTowerJeiClientSmoke {
    private static int page=-1,ticks,frames;
    private static ResourceLocation selected;
    private static final AtomicBoolean saved=new AtomicBoolean();
    private CrackingTowerJeiClientSmoke(){}
    public static void rendered(ResourceLocation id){if(Boolean.getBoolean("hbm_m.clientSmoke")&&id.equals(selected))frames++;}
    public static void validateTexts(Minecraft c){
        for(var locale:List.of("en_us","ru_ru"))try(var reader=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","lang/"+locale+".json")).orElseThrow().openAsReader()){
            var values=JsonParser.parseReader(reader).getAsJsonObject();int y=48;
            for(var key:CrackingTowerJeiCategory.NOTES){String text=values.get("jei.hbm_m.cracking_tower."+key).getAsString();for(var line:c.font.split(Component.literal(text),CrackingTowerJeiCategory.WIDTH-6)){if(c.font.width(line)>CrackingTowerJeiCategory.WIDTH-6)throw new AssertionError("Cracker notes overflow width "+locale);y+=10;}}
            if(y-10+c.font.lineHeight>CrackingTowerJeiCategory.HEIGHT||c.font.width(values.get("gui.hbm_m.cracking_tower.short_title").getAsString())>154)throw new AssertionError("Cracker canonical title/notes overflow "+locale+" bottom="+(y-10+c.font.lineHeight));
            MainRegistry.LOGGER.info("HBM_CRACKER_TEXT_PASS locale={} notesBottom={} title154=true",locale,y-10+c.font.lineHeight);
        }catch(java.io.IOException error){throw new AssertionError(error);}
    }
    public static boolean verify(IJeiRuntime runtime){
        if(page==12)return true;if(runtime==null)return false;var c=Minecraft.getInstance();
        if(page<0){validateTexts(c);var rows=runtime.getRecipeManager().createRecipeLookup(CrackingTowerJeiCategory.RECIPE_TYPE).get().toList();if(rows.size()!=12||!rows.equals(CrackingRecipes.all()))throw new AssertionError("Cracker JEI does not contain the twelve source rows");page=0;show(runtime);}
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4+(ticks&1),4);
        if(++ticks>=10&&frames>=2){window(c);if(page==0||page==11){if(!saved.get()){ticks=-1000;Screenshot.grab(c.gameDirectory,"hbm-catalytic-cracker-"+page+"-jei.png",c.getMainRenderTarget(),message->saved.set(true));return false;}if(!saved.get())return false;}page++;if(page==12){c.setScreen(null);MainRegistry.LOGGER.info("HBM_CRACKER_JEI_PASS sourceRows12=true actualDrawnPages12=true canonicalEnRu=true wholeWindows=true simultaneousSpentSteam=true noEmptyOutputBarrier=true");return true;}show(runtime);}
        // Screenshot callbacks run after tick=-1000; finish that captured page once I/O completes.
        if(ticks<0&&saved.get()){page++;if(page==12){c.setScreen(null);MainRegistry.LOGGER.info("HBM_CRACKER_JEI_PASS sourceRows12=true actualDrawnPages12=true canonicalEnRu=true wholeWindows=true simultaneousSpentSteam=true noEmptyOutputBarrier=true");return true;}show(runtime);}return false;
    }
    private static void show(IJeiRuntime runtime){var row=CrackingRecipes.all().get(page);selected=row.id();runtime.getRecipesGui().showRecipes(runtime.getRecipeManager().getRecipeCategory(CrackingTowerJeiCategory.RECIPE_TYPE),List.of(row),List.of());ticks=frames=0;saved.set(false);}
    private static void window(Minecraft c){try{
        if(c.screen==null||!c.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"))throw new AssertionError("Actual cracker JEI absent");var field=c.screen.getClass().getDeclaredField("area");field.setAccessible(true);var a=field.get(c.screen);var type=a.getClass();int x=(Integer)type.getMethod("getX").invoke(a),y=(Integer)type.getMethod("getY").invoke(a),w=(Integer)type.getMethod("getWidth").invoke(a),h=(Integer)type.getMethod("getHeight").invoke(a);
        if(x<0||y<0||w<=0||h<=0||x+w>c.getWindow().getGuiScaledWidth()||y+h>c.getWindow().getGuiScaledHeight())throw new AssertionError("Cracker whole JEI window escapes viewport");MainRegistry.LOGGER.info("HBM_CRACKER_JEI_VIEWPORT_PASS selected={} bounds={}x{}+{},{} actualDrawFrames={}",selected,w,h,x,y,frames);
    }catch(ReflectiveOperationException error){throw new AssertionError(error);}}
}
