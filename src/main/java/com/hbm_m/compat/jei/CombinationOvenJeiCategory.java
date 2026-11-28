package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.recipe.CombinationOvenRecipe;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/** Actual pyrolysis outputs and heat work; old fluid-input datapacks remain visibly distinct. */
public final class CombinationOvenJeiCategory implements IRecipeCategory<CombinationOvenRecipe> {
    public static final RecipeType<CombinationOvenRecipe> RECIPE_TYPE=RecipeType.create("hbm_m","combination_oven",CombinationOvenRecipe.class);
    public static final int HEIGHT=112;
    public static final List<String> NOTES=List.of("jei.hbm_m.combination.source","jei.hbm_m.combination.rate","jei.hbm_m.combination.gas");
    private final IDrawable background,icon;
    public CombinationOvenJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(166,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.COMBINATION_OVEN.get()));}
    public static List<CombinationOvenRecipe> recipes(){var level=Minecraft.getInstance().level;return level==null?List.of():level.getRecipeManager().getAllRecipesFor(CombinationOvenRecipe.Type.INSTANCE);}
    @Override public RecipeType<CombinationOvenRecipe> getRecipeType(){return RECIPE_TYPE;}
    @Override public Component getTitle(){return ModBlocks.COMBINATION_OVEN.get().getName();}
    @Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,CombinationOvenRecipe recipe,IFocusGroup focuses){
        builder.addSlot(RecipeIngredientRole.INPUT,8,12).addItemStacks(java.util.Arrays.stream(recipe.getInput().getItems()).map(stack->stack.copyWithCount(recipe.getInputCount())).toList());
        if(recipe.hasItemOutput())builder.addSlot(RecipeIngredientRole.OUTPUT,112,12).addItemStack(recipe.getOutput());
        if(recipe.hasFluidOutput())builder.addSlot(RecipeIngredientRole.OUTPUT,140,12).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new FluidStack(recipe.getFluidOutput(),recipe.getFluidOutputAmount()));
        else if(recipe.getFluidAmount()>0)builder.addSlot(RecipeIngredientRole.INPUT,36,12).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new FluidStack(recipe.getFluid(),recipe.getFluidAmount()));
    }
    @Override public void draw(CombinationOvenRecipe recipe,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){var font=Minecraft.getInstance().font;graphics.drawString(font,"→",78,16,0x404040,false);int y=36;y=note(graphics,Component.translatable(recipe.isThermal()?"jei.hbm_m.combination.heat_work":"jei.hbm_m.combination.compat_ticks",recipe.isThermal()?recipe.getHeatRequired():recipe.getDuration()),y);if(recipe.isThermal())for(var key:NOTES)if(recipe.hasFluidOutput()||!key.equals("jei.hbm_m.combination.gas"))y=note(graphics,Component.translatable(key),y);if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("Combination-oven required notes escape JEI canvas");CokeFoundationJeiClientSmoke.rendered(recipe,slots,graphics);CombinationFacilityJeiClientSmoke.rendered(recipe,slots,graphics);}
    private static int note(GuiGraphics graphics,Component text,int y){var font=Minecraft.getInstance().font;for(var line:font.split(text,160)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}return y;}
}
