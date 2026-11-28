package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.CrackingRecipes;
import java.util.List;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

/** All twelve source rows, shown per single batch with both steam and its spent-steam coproduct. */
public final class CrackingTowerJeiCategory implements IRecipeCategory<CrackingRecipes.Entry> {
    public static final RecipeType<CrackingRecipes.Entry> RECIPE_TYPE=RecipeType.create("hbm_m","catalytic_cracking",CrackingRecipes.Entry.class);
    public static final int WIDTH=190, HEIGHT=150;
    public static final List<String> NOTES=List.of("batch","rate","spent","blocked","recover");
    private final IDrawable background,icon;
    public CrackingTowerJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(WIDTH,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.CRACKING_TOWER.get()));}
    @Override public RecipeType<CrackingRecipes.Entry> getRecipeType(){return RECIPE_TYPE;}
    @Override public Component getTitle(){return Component.translatable("gui.hbm_m.cracking_tower.short_title");}
    @Override public IDrawable getBackground(){return background;}
    @Override public IDrawable getIcon(){return icon;}
    private static void fluid(IRecipeLayoutBuilder builder,RecipeIngredientRole role,Fluid fluid,int amount,int x){
        if(amount<=0 || fluid==net.minecraft.world.level.material.Fluids.EMPTY) return;
        builder.addSlot(role,x,14).setCustomRenderer(ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(ForgeTypes.FLUID_STACK,new FluidStack(fluid,amount));
    }
    @Override public void setRecipe(IRecipeLayoutBuilder builder,CrackingRecipes.Entry r,IFocusGroup focus){
        fluid(builder,RecipeIngredientRole.INPUT,r.input(),CrackingRecipes.INPUT_AMOUNT,12);
        fluid(builder,RecipeIngredientRole.INPUT,ModFluids.STEAM.getSource(),CrackingRecipes.STEAM_AMOUNT,40);
        fluid(builder,RecipeIngredientRole.OUTPUT,r.left(),r.leftAmount(),98);
        fluid(builder,RecipeIngredientRole.OUTPUT,r.right(),r.rightAmount(),126);
        fluid(builder,RecipeIngredientRole.OUTPUT,ModFluids.SPENTSTEAM.getSource(),CrackingRecipes.SPENT_AMOUNT,154);
    }
    @Override public void draw(CrackingRecipes.Entry r,IRecipeSlotsView slots,GuiGraphics graphics,double mx,double my){
        var font=Minecraft.getInstance().font;graphics.drawString(font,"+",31,18,0x404040,false);graphics.drawString(font,"→",72,18,0x404040,false);
        int y=48;for(var key:NOTES)for(var line:font.split(Component.translatable("jei.hbm_m.cracking_tower."+key),WIDTH-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}
        if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("Cracker JEI notes exceed actual canvas "+(y-10+font.lineHeight));
        CrackingTowerJeiClientSmoke.rendered(r.id());
    }
}
