package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.gui.PlasmaForgeGuiRendering;
import com.hbm_m.recipe.PlasmaForgeRecipe;
import com.hbm_m.recipe.PlasmaForgeRecipes;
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
/** Actual positional item/fluid bills, per-tick paid FE and independently delivered live plasma. */
public final class PlasmaForgeJeiCategory implements IRecipeCategory<PlasmaForgeRecipe>{
    public static final RecipeType<PlasmaForgeRecipe> RECIPE_TYPE=RecipeType.create("hbm_m","plasma_forge",PlasmaForgeRecipe.class);
    public static final int WIDTH=190,HEIGHT=145;
    public static net.minecraft.resources.ResourceLocation smokeRenderedRecipe;public static int smokeRenderedFrames;
    public static final List<String> NOTE_KEYS=List.of("jei.hbm_m.plasma_forge.live","jei.hbm_m.plasma_forge.booster");
    private final IDrawable background,icon;
    public PlasmaForgeJeiCategory(IGuiHelper helper){background=helper.createBlankDrawable(WIDTH,HEIGHT);icon=helper.createDrawableIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,new ItemStack(ModBlocks.PLASMA_FORGE.get()));}
    public static List<PlasmaForgeRecipe> recipes(){return PlasmaForgeRecipes.all().stream().filter(row->row.getItemInputs().stream().allMatch(input->!PlasmaForgeGuiRendering.bound(input.ingredient()).isEmpty())).toList();}
    @Override public RecipeType<PlasmaForgeRecipe> getRecipeType(){return RECIPE_TYPE;}@Override public Component getTitle(){return ModBlocks.PLASMA_FORGE.get().getName();}@Override public IDrawable getBackground(){return background;}@Override public IDrawable getIcon(){return icon;}
    @Override public void setRecipe(IRecipeLayoutBuilder builder,PlasmaForgeRecipe recipe,IFocusGroup focuses){for(int i=0;i<recipe.getItemInputs().size();i++){var input=recipe.getItemInputs().get(i);var stacks=PlasmaForgeGuiRendering.bound(input.ingredient()).stream().map(stack->{stack.setCount(input.count());return stack;}).toList();builder.addSlot(RecipeIngredientRole.INPUT,6+i%3*18,10+i/3*18).addItemStacks(stacks);}builder.addSlot(RecipeIngredientRole.OUTPUT,152,28).addItemStack(recipe.getOutput());var fluid=recipe.getFluidInput();if(fluid!=null)builder.addSlot(RecipeIngredientRole.INPUT,88,10).setCustomRenderer(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,52)).addIngredient(mezz.jei.api.forge.ForgeTypes.FLUID_STACK,new FluidStack(fluid.fluid(),fluid.amount()));}
    @Override public void draw(PlasmaForgeRecipe recipe,IRecipeSlotsView slots,GuiGraphics graphics,double mouseX,double mouseY){var font=Minecraft.getInstance().font;graphics.drawString(font,"→",125,32,0x404040,false);int y=84;y=note(graphics,Component.translatable("jei.hbm_m.plasma_forge.cost",recipe.getDuration(),recipe.getPowerConsumption()),y);y=note(graphics,Component.translatable("jei.hbm_m.plasma_forge.ignition",recipe.getIgnitionPlasma()),y);for(var key:NOTE_KEYS)y=note(graphics,Component.translatable(key),y);y=note(graphics,Component.translatable(recipe.getBlueprintPool()==null?"jei.hbm_m.plasma_forge.unpooled":"jei.hbm_m.plasma_forge.pooled",recipe.getBlueprintPool()),y);if(Boolean.getBoolean("hbm_m.clientSmoke")){if(y-10+font.lineHeight>HEIGHT)throw new AssertionError("Required Plasma Forge notes escape actual JEI canvas");if(!recipe.getId().equals(smokeRenderedRecipe)){smokeRenderedRecipe=recipe.getId();smokeRenderedFrames=0;}smokeRenderedFrames++;}}
    private static int note(GuiGraphics graphics,Component value,int y){var font=Minecraft.getInstance().font;for(var line:font.split(value,WIDTH-6)){graphics.drawString(font,line,3,y,0x404040,false);y+=10;}return y;}
}
