package com.hbm_m.client.gui;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.recipe.FusionRecipes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
/** Original270-degree analogue needles and truthful per-tick/per-cycle recipe presentation. */
public final class FusionGuiRendering {
    private FusionGuiRendering(){}
    public static ItemStack icon(FusionRecipes.Entry recipe){if(!recipe.itemOutputs().isEmpty())return recipe.itemOutputs().get(0);var item=new ItemStack(ModItems.FLUID_IDENTIFIER.get());FluidIdentifierItem.setType(item,recipe.inputs().get(0).fluid(),true);return item;}
    public static Component name(FusionRecipes.Entry recipe){return Component.translatable("recipe.hbm_m."+recipe.id().getPath().replace('/','.'));}
    public static List<Component> tooltip(FusionRecipes.Entry recipe){var lines=new ArrayList<Component>();lines.add(name(recipe));lines.add(Component.translatable("gui.hbm_m.fusion.ignition",recipe.ignitionEnergy()));lines.add(Component.translatable("gui.hbm_m.fusion.thermal",recipe.thermalOutput()));lines.add(Component.translatable("gui.hbm_m.fusion.flux",recipe.neutronFlux()));lines.add(Component.translatable("gui.hbm_m.fusion.magnet",recipe.magnetPower()));for(var input:recipe.inputs())lines.add(Component.translatable("gui.hbm_m.fusion.fuel",input.amount(),FluidType.forFluid(input.fluid()).getLocalizedName()));lines.add(Component.translatable("gui.hbm_m.fusion.cycle",recipe.duration()));for(var item:recipe.itemOutputs())lines.add(Component.literal(item.getCount()+" × ").append(item.getHoverName()));for(var fluid:recipe.fluidOutputs())lines.add(Component.literal(fluid.getAmount()+" mB ").append(FluidType.forFluid(fluid.getFluid()).getLocalizedName()));return lines;}
    public static void gauge(GuiGraphics graphics,int x,int y,double progress){graphics.flush();double a=Math.toRadians(-Mth.clamp(progress,0,1)*270-45);triangle(graphics,x,y,a,1.5,0xff000000);triangle(graphics,x,y,a,1,0xffa00000);graphics.flush();}
    private static void triangle(GuiGraphics graphics,int x,int y,double angle,double scale,int color){var out=graphics.bufferSource().getBuffer(RenderType.gui());double[] px={0,1,-1,-1},py={5,-2,-2,-2};for(int i=0;i<4;i++){float vx=(float)(x+(px[i]*Math.cos(angle)-py[i]*Math.sin(angle))*scale),vy=(float)(y+(px[i]*Math.sin(angle)+py[i]*Math.cos(angle))*scale);out.vertex(graphics.pose().last().pose(),vx,vy,0).color(color).endVertex();}}
}
