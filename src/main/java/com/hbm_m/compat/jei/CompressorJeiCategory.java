package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.CompressorRecipes;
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

/** Real source rows and explicit generic examples; pressure is part of JEI ingredient identity. */
public final class CompressorJeiCategory implements IRecipeCategory<CompressorRecipes.Entry>{
    public static final RecipeType<CompressorRecipes.Entry> RECIPE_TYPE=RecipeType.create("hbm_m","compressor",CompressorRecipes.Entry.class);
    public static final int WIDTH=166,HEIGHT=140;
    public static final List<String> NOTE_KEYS=List.of("jei.hbm_m.compressor.generic","jei.hbm_m.compressor.native","jei.hbm_m.compressor.upgrades");
    private final IDrawable background,icon;
    public CompressorJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(WIDTH,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.COMPRESSOR.get()));}
    private static final class Rows{private static final List<CompressorRecipes.Entry> ALL=enumerate();}
    private static List<CompressorRecipes.Entry> enumerate(){var rows=new java.util.ArrayList<>(CompressorRecipes.all());for(var fluid:net.minecraft.core.registries.BuiltInRegistries.FLUID)if(CompressorRecipes.validFluid(fluid))for(int pressure=0;pressure<=4;pressure++){var row=CompressorRecipes.resolve(fluid,pressure);if(row!=null&&row.generic())rows.add(row);}return List.copyOf(rows);}
    public static List<CompressorRecipes.Entry> recipes(){return Rows.ALL;}
    public static List<PressureFluidJeiIngredient> ingredients(){return recipes().stream().flatMap(row->java.util.stream.Stream.of(new PressureFluidJeiIngredient(row.input(),row.inputPressure(),1000),new PressureFluidJeiIngredient(row.output(),row.outputPressure(),1000))).distinct().toList();}
    @Override public RecipeType<CompressorRecipes.Entry> getRecipeType(){return RECIPE_TYPE;}
    @Override public Component getTitle(){return Component.translatable("container.hbm_m.compressor");}
    @Override public IDrawable getBackground(){return background;}
    @Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,CompressorRecipes.Entry recipe,IFocusGroup focuses){
        builder.addSlot(RecipeIngredientRole.INPUT,25,12).addIngredient(PressureFluidJeiIngredient.TYPE,new PressureFluidJeiIngredient(recipe.input(),recipe.inputPressure(),recipe.inputAmount()));
        builder.addSlot(RecipeIngredientRole.OUTPUT,125,12).addIngredient(PressureFluidJeiIngredient.TYPE,new PressureFluidJeiIngredient(recipe.output(),recipe.outputPressure(),recipe.outputAmount()));
        if(recipe.inputPressure()==0)builder.addInvisibleIngredients(RecipeIngredientRole.INPUT).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new net.minecraftforge.fluids.FluidStack(recipe.input(),recipe.inputAmount()));
        if(recipe.outputPressure()==0)builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new net.minecraftforge.fluids.FluidStack(recipe.output(),recipe.outputAmount()));
    }
    @Override public void draw(CompressorRecipes.Entry recipe,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){
        var font=Minecraft.getInstance().font;graphics.drawString(font,"→",80,16,0x404040,false);graphics.drawString(font,recipe.inputAmount()+" mB / "+recipe.inputPressure()+" PU",3,35,0x404040,false);String output=recipe.outputAmount()+" mB / "+recipe.outputPressure()+" PU";graphics.drawString(font,output,WIDTH-3-font.width(output),35,0x404040,false);
        graphics.drawString(font,Component.translatable("jei.hbm_m.compressor.cost",recipe.duration(),CompressorRecipes.POWER_PER_TICK),3,51,0x404040,false);
        int y=65;for(var key:NOTE_KEYS)for(var line:font.split(Component.translatable(key),WIDTH-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}
        if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("Compressor required JEI notes exceed viewport-safe category");
    }
}
