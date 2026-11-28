package com.hbm_m.compat.jei;
import com.google.gson.JsonParser;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.AshCaptureMath;
import java.util.concurrent.atomic.AtomicBoolean;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
/** Actual selected category draws, canonical real-font notes and whole-window bounds. */
public final class AshFacilityJeiClientSmoke{
 private static int phase,ticks,frames;private static final AtomicBoolean saved=new AtomicBoolean();
 private AshFacilityJeiClientSmoke(){}
 public static void rendered(){if(Boolean.getBoolean("hbm_m.clientSmoke"))frames++;}
 public static boolean verify(IJeiRuntime runtime){if(phase==2)return true;if(runtime==null)return false;var c=Minecraft.getInstance();if(phase==0){
  for(var locale:java.util.List.of("en_us","ru_ru"))try(var reader=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","lang/"+locale+".json")).orElseThrow().openAsReader()){var values=JsonParser.parseReader(reader).getAsJsonObject();int y=46;for(var key:AshCaptureJeiCategory.NOTES){if(!values.has(key))throw new AssertionError("Missing ash capture note "+key);for(var line:c.font.split(Component.literal(values.get(key).getAsString()),AshCaptureJeiCategory.WIDTH-6)){if(c.font.width(line)>AshCaptureJeiCategory.WIDTH-6)throw new AssertionError("Ash capture note width "+locale);y+=10;}}if(y-10+c.font.lineHeight>AshCaptureJeiCategory.HEIGHT)throw new AssertionError("Ash capture note bottom "+locale+"="+(y-10+c.font.lineHeight));MainRegistry.LOGGER.info("HBM_ASH_CAPTURE_TEXT_PASS locale={} actualBottom={} canvas={}",locale,y-10+c.font.lineHeight,AshCaptureJeiCategory.HEIGHT);}catch(java.io.IOException error){throw new AssertionError(error);}
  var rows=runtime.getRecipeManager().createRecipeLookup(AshCaptureJeiCategory.RECIPE_TYPE).get().toList();if(!rows.equals(AshCaptureJeiCategory.recipes()))throw new AssertionError("Actual three owned smoke capture rows missing");var quote=AshCaptureMath.quote(0,0,AshCaptureMath.SOOT_THRESHOLD);if(quote.accepted()!=8000||quote.flyItems()!=4||quote.sootItems()!=1)throw new AssertionError("JEI capture quote differs from actual coproduct contract");runtime.getRecipesGui().showRecipes(runtime.getRecipeManager().getRecipeCategory(AshCaptureJeiCategory.RECIPE_TYPE),java.util.List.of(rows.get(0)),java.util.List.of());phase=1;frames=ticks=0;
 }
 org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4+(ticks&1),4);if(++ticks>=10&&frames>=2&&!saved.get()){if(c.screen==null||!c.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"))throw new AssertionError("Actual ash capture JEI screen missing");try{var field=c.screen.getClass().getDeclaredField("area");field.setAccessible(true);var area=field.get(c.screen);var type=area.getClass();int x=(Integer)type.getMethod("getX").invoke(area),y=(Integer)type.getMethod("getY").invoke(area),w=(Integer)type.getMethod("getWidth").invoke(area),h=(Integer)type.getMethod("getHeight").invoke(area);if(x<0||y<0||x+w>c.getWindow().getGuiScaledWidth()||y+h>c.getWindow().getGuiScaledHeight())throw new AssertionError("Ash capture whole JEI window escapes minimum viewport");MainRegistry.LOGGER.info("HBM_ASH_CAPTURE_JEI_VIEWPORT_PASS bounds={}x{}+{},{} actualDrawFrames={}",w,h,x,y,frames);}catch(ReflectiveOperationException error){throw new AssertionError(error);}ticks=-1000;Screenshot.grab(c.gameDirectory,"hbm-ash-capture-jei.png",c.getMainRenderTarget(),message->saved.set(true));}
 if(saved.get()){phase=2;c.setScreen(null);MainRegistry.LOGGER.info("HBM_ASH_FACILITY_JEI_PASS actualThreeSmokeRows=true canonicalEnRuFont=true actualSelectedDraw=true wholeWindowBounds=true exact8000Smoke4Fly1Soot=true noInventedFireboxRecipes=true");return true;}return false;
 }
}
