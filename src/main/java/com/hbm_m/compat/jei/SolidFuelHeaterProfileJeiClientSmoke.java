package com.hbm_m.compat.jei;

import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import com.hbm_m.recipe.SolidFuelHeaterProfiles;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Actual selected JEI pages after a real server-profile/S2C change, with restoration-safe render diagnostics. */
public final class SolidFuelHeaterProfileJeiClientSmoke {
    private static List<SolidFuelHeaterJeiCategory.Display> pages;
    private static SolidFuelHeaterJeiCategory.Display selected;
    private static int page,ticks,frames,captures;
    private static boolean capturing;
    private static SolidFuelHeaterProfiles.Profile expectedFirebox,expectedOven;
    private static java.util.Set<String> expectedKeys;
    private static int expectedCount;
    private static final AtomicBoolean captureDone=new AtomicBoolean();
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private SolidFuelHeaterProfileJeiClientSmoke(){}
    public static void rendered(SolidFuelHeaterJeiCategory.Display row,IRecipeSlotsView slots,GuiGraphics graphics){
        if(!Boolean.getBoolean("hbm_m.clientSmoke")||selected==null||!row.key().equals(selected.key())||!row.profile().equals(selected.profile()))return;
        try{
            var input=slots.getSlotViews(RecipeIngredientRole.INPUT).stream().flatMap(slot->slot.getItemStacks()).toList();
            var output=slots.getSlotViews(RecipeIngredientRole.OUTPUT).stream().flatMap(slot->slot.getItemStacks()).toList();
            var expected=new java.util.ArrayList<ItemStack>();com.hbm_m.recipe.SolidFuelHeaterAsh.fullOutput(row.quote()).ifPresent(expected::add);
            if(!row.quote().container().isEmpty())expected.add(row.quote().container());
            require(input.size()==1&&ItemStack.matches(input.get(0),row.input())&&output.size()==expected.size(),"Changed-profile JEI has stale input/ash/container slots");
            for(var stack:expected)require(output.stream().anyMatch(actual->ItemStack.matches(stack,actual)),"Changed-profile JEI product did not refresh");
            var matrix=graphics.pose().last().pose();var client=Minecraft.getInstance();
            for(var corner:List.of(new org.joml.Vector4f(0,0,0,1),new org.joml.Vector4f(SolidFuelHeaterJeiCategory.WIDTH,0,0,1),
                    new org.joml.Vector4f(0,SolidFuelHeaterJeiCategory.HEIGHT,0,1),new org.joml.Vector4f(SolidFuelHeaterJeiCategory.WIDTH,SolidFuelHeaterJeiCategory.HEIGHT,0,1))){
                corner.mul(matrix);require(Float.isFinite(corner.x())&&Float.isFinite(corner.y())&&corner.x()>=0&&corner.y()>=0&&corner.x()<=client.getWindow().getGuiScaledWidth()&&corner.y()<=client.getWindow().getGuiScaledHeight(),"Changed-profile JEI canvas outside actual window: "+corner);
            }
            frames++;
        }catch(Throwable error){failure.compareAndSet(null,error);}
    }
    public static boolean verify(IJeiRuntime runtime,boolean restore){
        if(runtime==null)return false;if(!restore&&failure.get()!=null)throw new AssertionError("Changed-profile selected JEI draw failed",failure.get());
        var actual=runtime.getRecipeManager().createRecipeLookup(SolidFuelHeaterJeiCategory.RECIPE_TYPE).get().toList();
        if(!coherent(actual))return false;
        if(restore){selected=null;return true;}
        if(pages==null){
            SolidFuelHeaterJeiClientSmoke.validateTexts(actual);
            var representatives=java.util.Set.of("minecraft:coal","minecraft:oak_log","minecraft:oak_planks");
            pages=actual.stream().filter(row->representatives.contains(row.key().substring(0,row.key().lastIndexOf('/')))).toList();
            require(pages.size()==6,"Changed-profile JEI lost log/wood/coal family quotes");
            for(var row:pages){
                String item=row.key().substring(0,row.key().lastIndexOf('/'));var q=row.quote();
                int base=item.endsWith("coal")?800:item.endsWith("oak_log")?(row.oven()?525:375):(row.oven()?150:225);
                int burn=item.endsWith("coal")?(row.oven()?150:30):item.endsWith("oak_log")?(row.oven()?98:14):(row.oven()?28:8);
                int heat=item.endsWith("coal")?(row.oven()?5:3):item.endsWith("oak_log")?(row.oven()?16:10):(row.oven()?2:1);
                require(q.baseTime()==base&&q.burnTicks()==burn&&q.heatPerTick()==heat&&row.profile().heatCap()==(row.oven()?23000:10000),"Live family/truncation/cap snapshot differs: "+row.key()+"/"+q);
            }
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_CATALOG_PASS quotes={} representativeFamilies=6 bothImmutableProfiles=true currentAshAndContainers=true fractionalTruncation=true sameRecipeManager=true",actual.size());
            show(runtime);
        }
        if(page>=pages.size())return true;
        if(capturing){
            if(!captureDone.get())return false;
            try{var file=Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots").resolve(name(page));require(java.nio.file.Files.isRegularFile(file)&&java.nio.file.Files.size(file)>0,"Changed-profile actual JEI capture missing: "+file);}catch(java.io.IOException error){throw new AssertionError(error);}
            capturing=false;page++;
            if(page==pages.size()){
                require(captures==6,"Expected six current-profile JEI pages");selected=null;Minecraft.getInstance().setScreen(null);
                MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_JEI_PASS actualSelectedDraws=6 captures=6 coherentProfiles=true currentCapFuelAshAndContainers=true canonicalEnRu=true canvas210x154=true");return true;
            }
            show(runtime);return false;
        }
        var c=Minecraft.getInstance();org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4,4);
        if(++ticks<6||frames<2)return false;
        window(c);capturing=true;captureDone.set(false);Screenshot.grab(c.gameDirectory,name(page),c.getMainRenderTarget(),m->{captures++;captureDone.set(true);});return false;
    }
    private static boolean coherent(List<SolidFuelHeaterJeiCategory.Display> actual){
        var firebox=SolidFuelHeaterProfiles.current(false);var oven=SolidFuelHeaterProfiles.current(true);
        if(!firebox.equals(expectedFirebox)||!oven.equals(expectedOven)){
            var expected=SolidFuelHeaterJeiCategory.recipes(firebox,oven);expectedFirebox=firebox;expectedOven=oven;expectedCount=expected.size();
            expectedKeys=expected.stream().map(SolidFuelHeaterJeiCategory.Display::key).collect(java.util.stream.Collectors.toSet());
        }
        if(actual.size()!=expectedCount||!actual.stream().map(SolidFuelHeaterJeiCategory.Display::key).collect(java.util.stream.Collectors.toSet()).equals(expectedKeys))return false;
        for(var row:actual){
            if(!row.profile().equals(row.oven()?oven:firebox))return false;var q=SolidFuelHeaterFuel.resolve(row.input(),row.profile());
            if(q==null||q.forgeTicks()!=row.quote().forgeTicks()||q.baseTime()!=row.quote().baseTime()||q.burnTicks()!=row.quote().burnTicks()||q.heatPerTick()!=row.quote().heatPerTick()||q.ashKind()!=row.quote().ashKind()||!ItemStack.matches(q.container(),row.quote().container()))return false;
        }
        return true;
    }
    private static String name(int n){return "hbm-solid-heater-profile-"+n+"-jei.png";}
    private static void show(IJeiRuntime runtime){selected=pages.get(page);ticks=frames=0;runtime.getRecipesGui().showRecipes(runtime.getRecipeManager().getRecipeCategory(SolidFuelHeaterJeiCategory.RECIPE_TYPE),List.of(selected),List.of());}
    private static void window(Minecraft c){try{
        require(c.screen!=null&&c.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"),"Actual changed-profile JEI window absent");
        var field=c.screen.getClass().getDeclaredField("area");field.setAccessible(true);var area=field.get(c.screen);var type=area.getClass();
        int x=(Integer)type.getMethod("getX").invoke(area),y=(Integer)type.getMethod("getY").invoke(area),w=(Integer)type.getMethod("getWidth").invoke(area),h=(Integer)type.getMethod("getHeight").invoke(area);
        require(x>=0&&y>=0&&w>0&&h>0&&x+w<=c.getWindow().getGuiScaledWidth()&&y+h<=c.getWindow().getGuiScaledHeight(),"Whole changed-profile JEI window escapes viewport");
    }catch(ReflectiveOperationException error){throw new AssertionError(error);}}
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
