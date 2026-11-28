package com.hbm_m.compat.jei;

import com.google.gson.JsonParser;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CompressorRecipes;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Actual JEI pressure-aware focus, canonical text measurement and whole-window viewport checks. */
public final class CompressorJeiClientSmoke {
    private static int ticks;
    private static final AtomicBoolean compressionSaved=new AtomicBoolean(),coolingSaved=new AtomicBoolean();
    private CompressorJeiClientSmoke(){}
    public static boolean verify(IJeiRuntime runtime){
        if(ticks>=28&&compressionSaved.get()&&coolingSaved.get())return true;if(runtime==null)return false;var client=Minecraft.getInstance();
        if(ticks==0){
            verifyText(client);
            var all=runtime.getRecipeManager().createRecipeLookup(CompressorJeiCategory.RECIPE_TYPE).get().toList();
            if(!all.equals(CompressorJeiCategory.recipes())||all.stream().filter(row->!row.generic()).count()!=CompressorRecipes.all().size())throw new AssertionError("JEI compressor lost original rows or actual generic fluid stages");
            for(var fluid:net.minecraft.core.registries.BuiltInRegistries.FLUID)if(CompressorRecipes.validFluid(fluid))for(int pressure=0;pressure<=4;pressure++)if(!all.contains(CompressorRecipes.resolve(fluid,pressure)))throw new AssertionError("JEI hides an achievable generic compressor stage");
            showPressureFocus(runtime,0);
        }
        if(ticks>0&&ticks<27)org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4+(ticks&1),4);ticks++;
        if(ticks==10||ticks==24)verifyWindow(client);
        if(ticks==12)Screenshot.grab(client.gameDirectory,"hbm-compressor-jei.png",client.getMainRenderTarget(),message->compressionSaved.set(true));
        if(ticks==14)showPressureFocus(runtime,1);
        if(ticks==26)Screenshot.grab(client.gameDirectory,"hbm-compressor-cooling-jei.png",client.getMainRenderTarget(),message->{MainRegistry.LOGGER.info("HBM_COMPRESSOR_JEI_SMOKE_PASS sourceRows5=true allRegisteredGenericStages=true nativePressureIdentity=true actualP0P1Focus=true coolingP1toP0=true viewport=true canonicalEnRu=true {}",message.getString());coolingSaved.set(true);});
        if(ticks<28||!compressionSaved.get()||!coolingSaved.get())return false;client.setScreen(null);return true;
    }
    private static void showPressureFocus(IJeiRuntime runtime,int pressure){
        var ingredient=new PressureFluidJeiIngredient(ModFluids.PERFLUOROMETHYL.getSource(),pressure,1000);
        var focus=runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT,PressureFluidJeiIngredient.TYPE,ingredient);
        var rows=runtime.getRecipeManager().createRecipeLookup(CompressorJeiCategory.RECIPE_TYPE).limitFocus(List.of(focus)).get().toList();
        if(rows.size()!=1)throw new AssertionError("Actual JEI native-pressure focus resolved wrong compressor stage: "+pressure+" rows="+rows.size());var row=rows.get(0);
        if(row.inputPressure()!=pressure||row.inputAmount()!=1000||row.outputPressure()!=(pressure==0?1:0)||row.output()!=(pressure==0?ModFluids.PERFLUOROMETHYL.getSource():ModFluids.PERFLUOROMETHYL_COLD.getSource())||row.duration()!=50||row.energyCost()!=125000)throw new AssertionError("JEI misrepresented actual paid PFC pressure/cooling stage");
        if(pressure==0){var ordinary=runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT,mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new net.minecraftforge.fluids.FluidStack(ingredient.fluid(),1000));var ordinaryRows=runtime.getRecipeManager().createRecipeLookup(CompressorJeiCategory.RECIPE_TYPE).limitFocus(List.of(ordinary)).get().toList();if(!ordinaryRows.equals(rows))throw new AssertionError("Ordinary Forge focus must discover only the realP0 input stage");}
        var category=runtime.getRecipeManager().getRecipeCategory(CompressorJeiCategory.RECIPE_TYPE);if(category.getTitle().getString().startsWith("container."))throw new AssertionError("Compressor JEI title unresolved");runtime.getRecipesGui().showRecipes(category,rows,List.of(focus));
    }
    private static void verifyText(Minecraft client){
        for(var locale:List.of("en_us","ru_ru")){
            var resource=ResourceLocation.fromNamespaceAndPath("hbm_m","lang/"+locale+".json");
            try(var reader=client.getResourceManager().getResource(resource).orElseThrow().openAsReader()){
                var translations=JsonParser.parseReader(reader).getAsJsonObject();var title=translations.get("gui.hbm_m.compressor.short_title");if(title==null||client.font.width(title.getAsString())>124)throw new AssertionError("Compressor title exceeds original header "+locale);
                int y=65;for(var key:CompressorJeiCategory.NOTE_KEYS){var text=translations.get(key);if(text==null)throw new AssertionError("Missing required compressor instruction "+key);for(var line:client.font.split(Component.literal(text.getAsString()),160)){if(client.font.width(line)>160)throw new AssertionError("Compressor note exceeds canvas width");y+=10;}}
                int bottom=y-10+client.font.lineHeight;if(bottom>CompressorJeiCategory.HEIGHT)throw new AssertionError("Compressor required instructions exceed bounded canvas "+locale+" bottom="+bottom);
                var cost=translations.get("jei.hbm_m.compressor.cost");if(cost==null||client.font.width(String.format(java.util.Locale.ROOT,cost.getAsString(),200,2500))>160)throw new AssertionError("Compressor source cost label escapes canvas "+locale);
                MainRegistry.LOGGER.info("HBM_COMPRESSOR_JEI_TEXT_BOUNDS_PASS locale={} bottom={}/{} actualFont=true",locale,bottom,CompressorJeiCategory.HEIGHT);
            }catch(java.io.IOException error){throw new AssertionError("Cannot read canonical compressor locale",error);}
        }
    }
    private static void verifyWindow(Minecraft client){
        if(client.screen==null||!client.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"))throw new AssertionError("Compressor JEI screen not open");
        try{var field=client.screen.getClass().getDeclaredField("area");field.setAccessible(true);var area=field.get(client.screen);var type=area.getClass();int x=(Integer)type.getMethod("getX").invoke(area),y=(Integer)type.getMethod("getY").invoke(area),w=(Integer)type.getMethod("getWidth").invoke(area),h=(Integer)type.getMethod("getHeight").invoke(area);int vw=client.getWindow().getGuiScaledWidth(),vh=client.getWindow().getGuiScaledHeight();if(w<=0||h<=0||x<0||y<0||x+w>vw||y+h>vh)throw new AssertionError("Compressor actual JEI window escapes viewport: "+x+","+y+" "+w+"x"+h+" / "+vw+"x"+vh);MainRegistry.LOGGER.info("HBM_COMPRESSOR_JEI_VIEWPORT_PASS phase={} bounds={}x{}+{},{} viewport={}x{}",ticks,w,h,x,y,vw,vh);}catch(ReflectiveOperationException error){throw new AssertionError("Cannot inspect actual compressor JEI layout",error);}
    }
}
