package com.hbm_m.compat.jei;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.recipe.MoldCastingRecipes;
import java.util.List;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;
/** Real foundry material, not a fictitious item/Forge fluid or a direct cast ingot. */
public record MoltenMaterialJeiIngredient(MaterialType material,int amount){
    public static final IIngredientType<MoltenMaterialJeiIngredient> TYPE=()->MoltenMaterialJeiIngredient.class;
    public Component name(){var icon=MoldCastingRecipes.getMaterialIcon(material);return Component.translatable("jei.hbm_m.rotary.molten",icon.isEmpty()?Component.literal(material.name):icon.getHoverName());}
    public static final class Helper implements IIngredientHelper<MoltenMaterialJeiIngredient>{
        @Override public IIngredientType<MoltenMaterialJeiIngredient> getIngredientType(){return TYPE;}
        @Override public String getDisplayName(MoltenMaterialJeiIngredient value){return value.name().getString();}
        @Override public String getUniqueId(MoltenMaterialJeiIngredient value,UidContext context){return getResourceLocation(value).toString();}
        @Override public ResourceLocation getResourceLocation(MoltenMaterialJeiIngredient value){return ResourceLocation.fromNamespaceAndPath("hbm_m","molten/"+value.material.name);}
        @Override public MoltenMaterialJeiIngredient copyIngredient(MoltenMaterialJeiIngredient value){return value;}
        @Override public long getAmount(MoltenMaterialJeiIngredient value){return value.amount;}
        @Override public MoltenMaterialJeiIngredient copyWithAmount(MoltenMaterialJeiIngredient value,long amount){return new MoltenMaterialJeiIngredient(value.material,(int)Math.min(Integer.MAX_VALUE,Math.max(1,amount)));}
        @Override public String getErrorInfo(MoltenMaterialJeiIngredient value){return String.valueOf(value);}
    }
    public static final class Renderer implements IIngredientRenderer<MoltenMaterialJeiIngredient>{
        @Override public void render(GuiGraphics graphics,MoltenMaterialJeiIngredient value){int color=value.material.color;graphics.fill(0,0,16,16,0xff000000|color);graphics.fill(1,2,15,4,0x55ffffff);graphics.fill(2,9,14,11,0x44ffffff);graphics.fill(0,15,16,16,0xff333333);}
        @Override public List<Component> getTooltip(MoltenMaterialJeiIngredient value,TooltipFlag flag){return List.of(value.name(),Component.literal(value.amount+" mB"),Component.translatable("jei.hbm_m.rotary.cast"));}
    }
}
