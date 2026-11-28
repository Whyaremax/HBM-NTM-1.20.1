package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.recipe.IcfPressRecipes;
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
/** Finite pellet work under an actual paid laser, not a fixed-duration vessel-HE recipe. */
public final class IcfJeiCategory implements IRecipeCategory<IcfPressRecipes.Entry>{
    public static final RecipeType<IcfPressRecipes.Entry> RECIPE_TYPE=RecipeType.create("hbm_m","icf_reactor",IcfPressRecipes.Entry.class);
    public static final int WIDTH=190,HEIGHT=145;public static final List<String> NOTES=List.of("jei.hbm_m.icf.vessel.coolant","jei.hbm_m.icf.vessel.stellar","jei.hbm_m.icf.vessel.no_fe","jei.hbm_m.icf.vessel.loss");
    private final IDrawable background,icon;
    public IcfJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(WIDTH,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.ICF.get()));}
    @Override public RecipeType<IcfPressRecipes.Entry> getRecipeType(){return RECIPE_TYPE;}@Override public Component getTitle(){return Component.translatable("container.hbm_m.icf");}@Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,IcfPressRecipes.Entry row,IFocusGroup focuses){builder.addSlot(RecipeIngredientRole.INPUT,18,10).addItemStack(row.output());builder.addSlot(RecipeIngredientRole.OUTPUT,152,10).addItemStack(new ItemStack(ModItems.ICF_PELLET_DEPLETED.get()));}
    @Override public void draw(IcfPressRecipes.Entry row,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){IcfJeiClientSmoke.rendered("2");var font=Minecraft.getInstance().font;graphics.drawString(font,"→",89,14,0x404040,false);var pellet=row.output();int y=36;y=note(graphics,Component.translatable("jei.hbm_m.icf.vessel.ignition",IcfPelletItem.ignitionEnergy(pellet)),y);y=note(graphics,Component.translatable("jei.hbm_m.icf.vessel.reactivity",IcfPelletItem.reactivity(pellet)),y);y=note(graphics,Component.translatable("jei.hbm_m.icf.vessel.depletion",IcfPelletItem.maxDepletion(pellet)),y);for(var key:NOTES)y=note(graphics,Component.translatable(key),y);if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("ICF vessel notes escape actual JEI canvas");}
    private static int note(GuiGraphics graphics,Component text,int y){var font=Minecraft.getInstance().font;for(var line:font.split(text,WIDTH-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}return y;}
}
