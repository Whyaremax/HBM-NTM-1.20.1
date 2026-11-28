package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.ItemBedrockOreBase;
import com.hbm_m.worldgen.BedrockOreDensity;
import java.util.List;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

/** A real source-coordinate example, explicitly not a fixed JSON recipe for arbitrary six-fraction NBT. */
public final class OreSlopperJeiCategory extends JeiGenericRecipeCategory<OreSlopperJeiCategory.Example>{
    public record Example(int sourceX,int sourceZ,double multiplier){
        public ItemStack input(){return ItemBedrockOreBase.create(sourceX,sourceZ,multiplier);}
        public List<ItemStack> wholeOutputs(){var sample=input();return java.util.Arrays.stream(BedrockOreDensity.Type.values()).map(type->new ItemStack(ItemBedrockOreBase.outputItem(type),(int)Math.floor(ItemBedrockOreBase.getOreAmount(sample,type)))).filter(stack->!stack.isEmpty()).toList();}
    }
    public static final RecipeType<Example> RECIPE_TYPE=RecipeType.create("hbm_m","ore_slopper",Example.class);
    public static final int HEIGHT=145, NOTE_LINE_HEIGHT=10;
    public static final List<String> NOTE_KEYS=List.of("jei.hbm_m.slopper.example","jei.hbm_m.slopper.source","jei.hbm_m.slopper.fractions","jei.hbm_m.slopper.power","jei.hbm_m.slopper.fluid","jei.hbm_m.slopper.upgrades");
    private final IDrawable expanded;
    public OreSlopperJeiCategory(IGuiHelper helper){super(helper,new ItemStack[]{new ItemStack(ModBlocks.ORE_SLOPPER.get())});expanded=helper.createBlankDrawable(166,HEIGHT);}
    public static List<Example> recipes(){return List.of(new Example(-3144,-3760,1));}
    @Override public RecipeType<Example> getRecipeType(){return RECIPE_TYPE;}
    @Override public Component getTitle(){return Component.translatable("container.hbm_m.ore_slopper");}
    @Override public IDrawable getBackground(){return expanded;}
    @Override public int getHeight(){return HEIGHT;}
    @Override protected int getInputCount(Example recipe){return 2;}
    @Override protected int getOutputCount(Example recipe){return recipe.wholeOutputs().size()+1;}
    @Override protected boolean hasBlueprintTemplate(Example recipe){return false;}
    @Override protected void addInputSlots(IRecipeLayoutBuilder builder,Example recipe,int offset){
        addItemSlot(builder,RecipeIngredientRole.INPUT,30,24).addItemStack(recipe.input());
        addItemSlot(builder,RecipeIngredientRole.INPUT,48,24).setCustomRenderer(ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(ForgeTypes.FLUID_STACK,new FluidStack(Fluids.WATER,1000));
    }
    @Override protected void addOutputSlots(IRecipeLayoutBuilder builder,Example recipe,int offset){
        var outputs=recipe.wholeOutputs();var positions=JeiNeiLayout.getGenericOutputSlotPositions(outputs.size()+1);int i=0;
        for(var output:outputs)addItemSlot(builder,RecipeIngredientRole.OUTPUT,positions[i][0],positions[i++][1]).addItemStack(output);
        addItemSlot(builder,RecipeIngredientRole.OUTPUT,positions[i][0],positions[i][1]).setCustomRenderer(ForgeTypes.FLUID_STACK,new HbmFluidJeiRenderer(16,16)).addIngredient(ForgeTypes.FLUID_STACK,new FluidStack(ModFluids.SLOP.getSource(),1000));
    }
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder builder,Example recipe,int offset){}
    @Override public void draw(Example recipe,IRecipeSlotsView slots,GuiGraphics graphics,double x,double y){background.draw(graphics,0,0);graphics.fill(0,65,getWidth(),getHeight(),0xffc6c6c6);super.draw(recipe,slots,graphics,x,y);}
    @Override protected void drawRecipeExtras(Example recipe,GuiGraphics graphics){var font=Minecraft.getInstance().font;int y=65;for(var key:NOTE_KEYS)for(var line:font.split(Component.translatable(key),160)){graphics.drawString(font,line,3,y,0x404040,false);y+=NOTE_LINE_HEIGHT;}if(Boolean.getBoolean("hbm_m.clientSmoke")&&y-NOTE_LINE_HEIGHT+font.lineHeight>HEIGHT)throw new AssertionError("Ore Slopper required JEI notes escape category");}
}
