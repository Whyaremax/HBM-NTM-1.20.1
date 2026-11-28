package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.ReformingRecipes;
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

/** Genuine nine source reactions, with simultaneous outputs and reusable required catalyst. */
public final class CatalyticReformerJeiCategory implements IRecipeCategory<ReformingRecipes.Entry>{
    public static final RecipeType<ReformingRecipes.Entry> RECIPE_TYPE=RecipeType.create("hbm_m","catalytic_reforming",ReformingRecipes.Entry.class);
    public static final int WIDTH=190,HEIGHT=140;public static final List<String> NOTES=List.of("batch","rate","catalyst","outputs","blocked");
    private final IDrawable background,icon;
    public CatalyticReformerJeiCategory(IGuiHelper h){background=h.createBlankDrawable(WIDTH,HEIGHT);icon=h.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.CATALYTIC_REFORMER.get()));}
    @Override public RecipeType<ReformingRecipes.Entry> getRecipeType(){return RECIPE_TYPE;}@Override public Component getTitle(){return Component.translatable("gui.hbm_m.catalytic_reformer.short_title");}@Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    private static void fluid(IRecipeLayoutBuilder b,RecipeIngredientRole role,Fluid fluid,int amount,int x){b.addSlot(role,x,12).setCustomRenderer(ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(ForgeTypes.FLUID_STACK,new FluidStack(fluid,amount));}
    @Override public void setRecipe(IRecipeLayoutBuilder b,ReformingRecipes.Entry r,IFocusGroup f){fluid(b,RecipeIngredientRole.INPUT,r.input(),100,12);b.addSlot(RecipeIngredientRole.CATALYST,40,12).addItemStack(new ItemStack(ModItems.CATALYTIC_CONVERTER.get()));fluid(b,RecipeIngredientRole.OUTPUT,r.first(),r.firstAmount(),98);fluid(b,RecipeIngredientRole.OUTPUT,r.second(),r.secondAmount(),126);fluid(b,RecipeIngredientRole.OUTPUT,r.third(),r.thirdAmount(),154);}
    @Override public void draw(ReformingRecipes.Entry r,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){var c=Minecraft.getInstance();g.drawString(c.font,"+",31,16,0x404040,false);g.drawString(c.font,"→",72,16,0x404040,false);int y=44;for(var key:NOTES)for(var line:c.font.split(Component.translatable("jei.hbm_m.catalytic_reformer."+key),WIDTH-6)){g.drawString(c.font,line,3,y,0x404040,false);y+=10;}if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+c.font.lineHeight>HEIGHT)throw new AssertionError("Reformer notes exceed canvas bottom="+(y-10+c.font.lineHeight));CatalyticReformerJeiClientSmoke.rendered(r.id(),g);}
}
