package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.FusionMhdtPower;
import com.hbm_m.blockentity.machines.fusion.MachineFusionMhdtBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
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
import net.minecraftforge.fluids.FluidStack;
/** A live-plasma conversion explanation; no invented plasma-fluid or FE-input recipe. */
public final class FusionMhdtJeiCategory implements IRecipeCategory<FusionMhdtJeiCategory.Information>{
    public record Information(){}
    public static final List<Information> RECIPES=List.of(new Information());
    public static final RecipeType<Information> RECIPE_TYPE=RecipeType.create("hbm_m","fusion_mhdt",Information.class);
    public static final int HEIGHT=145;
    public static final List<String> NOTE_KEYS=List.of("jei.hbm_m.fusion_mhdt.info","jei.hbm_m.fusion_mhdt.enabled","jei.hbm_m.fusion_mhdt.storage","jei.hbm_m.fusion_mhdt.recovery");
    private final IDrawable background,icon;
    public FusionMhdtJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(166,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.MHDT.get()));}
    @Override public RecipeType<Information> getRecipeType(){return RECIPE_TYPE;}@Override public Component getTitle(){return ModBlocks.MHDT.get().getName();}@Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,Information row,IFocusGroup focuses){builder.addSlot(RecipeIngredientRole.INPUT,26,12).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),MachineFusionMhdtBlockEntity.COOLANT_USE));builder.addSlot(RecipeIngredientRole.OUTPUT,124,12).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new FluidStack(ModFluids.PERFLUOROMETHYL.getSource(),MachineFusionMhdtBlockEntity.COOLANT_USE));}
    public static List<Component> notes(){return List.of(Component.translatable("jei.hbm_m.fusion_mhdt.ratio",EnergyFormatter.format(FusionMhdtPower.MAX_OUTPUT)),Component.translatable("jei.hbm_m.fusion_mhdt.coolant",MachineFusionMhdtBlockEntity.COOLANT_USE));}
    @Override public void draw(Information row,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){var font=Minecraft.getInstance().font;graphics.drawString(font,"→",82,16,0x404040,false);int y=36;for(var text:notes())y=note(graphics,text,y);for(var key:NOTE_KEYS)y=note(graphics,Component.translatable(key),y);if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-10+font.lineHeight>HEIGHT)throw new AssertionError("MHD required information escapes JEI canvas");}
    private static int note(GuiGraphics graphics,Component value,int y){var font=Minecraft.getInstance().font;for(var line:font.split(value,160)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}return y;}
}
