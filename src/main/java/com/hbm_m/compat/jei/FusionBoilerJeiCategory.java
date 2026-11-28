package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBoilerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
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
/** Thermal transfer rule, not a fictitious timed Forge-Energy machine recipe. */
public final class FusionBoilerJeiCategory implements IRecipeCategory<FusionBoilerJeiCategory.Example>{
    public record Example(int amount){public long heat(){return (long)amount*MachineFusionBoilerBlockEntity.HEAT_PER_MB;}}
    public static final RecipeType<Example> RECIPE_TYPE=RecipeType.create("hbm_m","fusion_boiler",Example.class);
    public static final List<Example> RECIPES=List.of(new Example(1000));public static final int HEIGHT=110;
    public static final List<String> NOTE_KEYS=List.of("jei.hbm_m.fusion_boiler.rate","jei.hbm_m.fusion_boiler.chain","jei.hbm_m.fusion_boiler.recovery");
    private final IDrawable background,icon;
    public FusionBoilerJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(166,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.BOILER_FUSION.get()));}
    @Override public RecipeType<Example> getRecipeType(){return RECIPE_TYPE;}@Override public Component getTitle(){return ModBlocks.BOILER_FUSION.get().getName();}@Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,Example recipe,IFocusGroup focuses){builder.addSlot(RecipeIngredientRole.INPUT,26,10).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,recipe.amount));builder.addSlot(RecipeIngredientRole.OUTPUT,124,10).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new net.minecraftforge.fluids.FluidStack(ModFluids.SUPERHOTSTEAM.getSource(),recipe.amount));}
    @Override public void draw(Example recipe,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){var font=Minecraft.getInstance().font;graphics.drawString(font,"→",83,15,0x404040,false);int y=35;for(var line:font.split(Component.translatable("jei.hbm_m.fusion_boiler.cost",com.hbm_m.util.EnergyFormatter.format(recipe.heat())),160)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}for(var key:NOTE_KEYS)for(var line:font.split(Component.translatable(key),160)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("Required fusion-boiler JEI instructions escape canvas");}
}
