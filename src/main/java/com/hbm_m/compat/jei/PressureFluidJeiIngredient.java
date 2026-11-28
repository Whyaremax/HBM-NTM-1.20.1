package com.hbm_m.compat.jei;

import java.util.List;
import com.hbm_m.client.gui.FluidGuiRendering;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.ingredients.rendering.BatchRenderElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;

/** Pressure belongs to native contents; a P1 ingredient is deliberately not an ordinary Forge FluidStack. */
public record PressureFluidJeiIngredient(Fluid fluid,int pressure,int amount){
    public static final IIngredientType<PressureFluidJeiIngredient> TYPE=()->PressureFluidJeiIngredient.class;
    public Component name(){return Component.translatable("jei.hbm_m.compressor.fluid",com.hbm_m.inventory.fluid.FluidType.forFluid(fluid).getLocalizedName(),pressure);}
    public static final class Helper implements IIngredientHelper<PressureFluidJeiIngredient>{
        @Override public IIngredientType<PressureFluidJeiIngredient> getIngredientType(){return TYPE;}
        @Override public String getDisplayName(PressureFluidJeiIngredient value){return value.name().getString();}
        @Override public String getUniqueId(PressureFluidJeiIngredient value,UidContext context){return getResourceLocation(value).toString();}
        @Override public ResourceLocation getResourceLocation(PressureFluidJeiIngredient value){var fluid=BuiltInRegistries.FLUID.getKey(value.fluid);return ResourceLocation.fromNamespaceAndPath("hbm_m","pressure/"+fluid.getNamespace()+"/"+fluid.getPath()+"/"+value.pressure);}
        @Override public PressureFluidJeiIngredient copyIngredient(PressureFluidJeiIngredient value){return value;}
        @Override public long getAmount(PressureFluidJeiIngredient value){return value.amount;}
        @Override public PressureFluidJeiIngredient copyWithAmount(PressureFluidJeiIngredient value,long amount){return new PressureFluidJeiIngredient(value.fluid,value.pressure,(int)Math.min(Integer.MAX_VALUE,Math.max(1,amount)));}
        @Override public String getErrorInfo(PressureFluidJeiIngredient value){return value.toString();}
    }
    public static final class Renderer implements IIngredientRenderer<PressureFluidJeiIngredient>{
        private final HbmFluidJeiRenderer fluid=new HbmFluidJeiRenderer(16,16);
        @Override public void render(GuiGraphics graphics,PressureFluidJeiIngredient value){fluid.render(graphics,new net.minecraftforge.fluids.FluidStack(value.fluid,value.amount));}
        @Override public void renderBatch(GuiGraphics graphics, List<BatchRenderElement<PressureFluidJeiIngredient>> elements) {
            if (elements.isEmpty()) return;
            FluidGuiRendering.drawBatch(graphics, batch -> {
                for (var element : elements) {
                    var value = element.ingredient();
                    batch.add(new net.minecraftforge.fluids.FluidStack(value.fluid(), value.amount()), element.x(), element.y(), 16, 16);
                }
            });
            if (Boolean.getBoolean("hbm_m.fluidAppearanceOnly")) FluidAppearanceClientSmoke.recordOverlayBatch(elements);
        }
        @Override public List<Component> getTooltip(PressureFluidJeiIngredient value,TooltipFlag flag){return List.of(value.name(),Component.literal(value.amount+" mB"),Component.translatable("jei.hbm_m.compressor.native"));}
    }
}
