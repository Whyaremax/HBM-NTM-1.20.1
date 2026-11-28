package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.gui.FusionGuiRendering;
import com.hbm_m.recipe.FusionRecipes;
import com.hbm_m.util.EnergyFormatter;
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
/** True ten source phases: fuel/magnets each tick, distinct KyU ignition and TU output, coproducts per cycle. */
public final class FusionJeiCategory implements IRecipeCategory<FusionRecipes.Entry>{
    public static final RecipeType<FusionRecipes.Entry> RECIPE_TYPE=RecipeType.create("hbm_m","fusion",FusionRecipes.Entry.class);
    public static final int WIDTH=166,HEIGHT=145;
    public static final List<String> NOTE_KEYS=List.of("jei.hbm_m.fusion.cooling","jei.hbm_m.fusion.thermal","jei.hbm_m.fusion.construct");
    private final IDrawable background,icon;
    public FusionJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(WIDTH,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.TORUS.get()));}
    @Override public RecipeType<FusionRecipes.Entry> getRecipeType(){return RECIPE_TYPE;}@Override public Component getTitle(){return Component.translatable("container.hbm_m.fusion_torus");}@Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,FusionRecipes.Entry recipe,IFocusGroup focuses){for(int i=0;i<recipe.inputs().size();i++){var input=recipe.inputs().get(i);builder.addSlot(RecipeIngredientRole.INPUT,8+18*i,10).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new net.minecraftforge.fluids.FluidStack(input.fluid(),input.amount()));}for(var output:recipe.itemOutputs())builder.addSlot(RecipeIngredientRole.OUTPUT,126,10).addItemStack(output);for(var output:recipe.fluidOutputs())builder.addSlot(RecipeIngredientRole.OUTPUT,126,10).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,output);}
    @Override public void draw(FusionRecipes.Entry recipe,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){var font=Minecraft.getInstance().font;graphics.drawString(font,"→",83,15,0x404040,false);graphics.drawString(font,Component.translatable("jei.hbm_m.fusion.per_tick"),3,31,0x404040,false);var cycle=Component.translatable("jei.hbm_m.fusion.per_cycle",recipe.duration());graphics.drawString(font,cycle,WIDTH-3-font.width(cycle),31,0x404040,false);int y=45;for(var text:stats(recipe))for(var line:font.split(text,WIDTH-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}y=Math.max(82,y+7);for(var key:NOTE_KEYS)for(var line:font.split(Component.translatable(key),WIDTH-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("Required fusion JEI instructions escape canvas");}
    public static List<Component> stats(FusionRecipes.Entry recipe){return List.of(Component.translatable("jei.hbm_m.fusion.magnet",EnergyFormatter.format(recipe.magnetPower())),Component.translatable("jei.hbm_m.fusion.ignition",EnergyFormatter.format(recipe.ignitionEnergy())),Component.translatable("jei.hbm_m.fusion.output",EnergyFormatter.format(recipe.thermalOutput()),EnergyFormatter.formatTooltipNumber(recipe.neutronFlux())));}
}
