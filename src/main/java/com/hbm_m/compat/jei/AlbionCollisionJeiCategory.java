package com.hbm_m.compat.jei;

import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Collision;
import mezz.jei.api.constants.VanillaTypes;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** One entry per live Albion collision; empty collection shells are inputs, not a hidden fee. */
final class AlbionCollisionJeiCategory implements IRecipeCategory<Collision> {
    static final RecipeType<Collision> TYPE = RecipeType.create(RefStrings.MODID, "albion_collision", Collision.class);
    private static final int WIDTH = 166, HEIGHT = 79;
    private final IDrawable background, icon, slot, arrow;

    AlbionCollisionJeiCategory(IGuiHelper helper) {
        background = helper.createBlankDrawable(WIDTH, HEIGHT);
        icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModItems.PARTICLE_SPARKTICLE.get()));
        slot = helper.getSlotDrawable();
        arrow = helper.createDrawable(ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/container/furnace.png"), 79, 35, 24, 17);
    }

    @Override public RecipeType<Collision> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.albion_collision.title"); }
    @Override @SuppressWarnings("removal") public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }
    @Override public ResourceLocation getRegistryName(Collision recipe) { return recipe.id(); }

    @Override public void setRecipe(IRecipeLayoutBuilder builder, Collision recipe, IFocusGroup focus) {
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 15).setBackground(slot, -1, -1)
                .addItemStack(stack(recipe.first()));
        var second = builder.addSlot(RecipeIngredientRole.INPUT, 31, 15).setBackground(slot, -1, -1);
        if (recipe.secondIsTag()) second.addIngredients(Ingredient.of(TagKey.create(Registries.ITEM, recipe.second())));
        else second.addItemStack(stack(recipe.second()));
        var outputs = recipe.result().orElseThrow();
        for (int i = 0; i < outputs.size(); i++) {
            var result = outputs.get(i);
            builder.addSlot(RecipeIngredientRole.OUTPUT, 110 + 23 * i, 15).setBackground(slot, -1, -1).addItemStack(result);
            var shell = result.getCraftingRemainingItem();
            if (!shell.isEmpty()) builder.addSlot(RecipeIngredientRole.INPUT, 110 + 23 * i, 38)
                    .setBackground(slot, -1, -1).addItemStack(shell);
        }
    }

    @Override public void draw(Collision recipe, IRecipeSlotsView view, GuiGraphics graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        var min = Component.translatable("jei.hbm_m.albion_collision.momentum", recipe.requiredMomentum());
        var coolant = Component.translatable("jei.hbm_m.albion_collision.coolant");
        var detector = Component.translatable("jei.hbm_m.albion_collision.detector_shells");
        arrow.draw(graphics, 66, 15);
        graphics.drawString(font, Component.translatable("jei.hbm_m.albion_collision.injector"), 7, 3, 0x333333, false);
        if (view.getSlotViews(RecipeIngredientRole.INPUT).size() > 2)
            graphics.drawString(font, detector, 7, 42, 0x333333, false);
        graphics.drawString(font, min, 7, 60, 0x333333, false);
        graphics.drawString(font, coolant, 7, 70, 0x333333, false);
        if (HbmJeiPlugin.verifyAlbionCollisionDraw && recipe.id().equals(RefStrings.resourceLocation("sparkticle"))) {
            var inputs = view.getSlotViews(RecipeIngredientRole.INPUT).stream().flatMap(value -> value.getItemStacks()).toList();
            var outputs = view.getSlotViews(RecipeIngredientRole.OUTPUT).stream().flatMap(value -> value.getItemStacks()).toList();
            if (inputs.size() != 3 || inputs.stream().noneMatch(s -> s.is(ModItems.PARTICLE_STRANGE.get()))
                    || inputs.stream().noneMatch(s -> s.is(ModItems.POWDER_MAGIC.get()))
                    || inputs.stream().noneMatch(s -> s.is(ModItems.PARTICLE_EMPTY.get())) || outputs.size() != 2
                    || outputs.stream().noneMatch(s -> s.is(ModItems.PARTICLE_SPARKTICLE.get()))
                    || outputs.stream().noneMatch(s -> s.is(ModItems.DUST.get())) || recipe.requiredMomentum() != 12_500
                    || font.width(detector) > 100 || font.width(min) > WIDTH - 7 || font.width(coolant) > WIDTH - 7) {
                throw new AssertionError("Rendered Albion recipe does not present both outputs, inputs and 12,500 minimum momentum");
            }
            HbmJeiPlugin.albionCollisionDrawn = true;
        }
    }

    private static ItemStack stack(ResourceLocation id) { return new ItemStack(BuiltInRegistries.ITEM.get(id)); }
}
