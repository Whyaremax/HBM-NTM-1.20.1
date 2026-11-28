package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.MachineCatalyticReformerMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.network.CatalyticReformerControlC2SPacket;
import com.hbm_m.recipe.ReformingRecipes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Bounded original-style icon grid showing only real reformer feed recipes. */
public final class GUIScreenCatalyticReformerFluidSelector extends Screen {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/processing/gui_recipe_selector.png");
    private final GUIMachineCatalyticReformer parent;
    private final List<Entry> all = new ArrayList<>(), filtered = new ArrayList<>();
    private int left, top, page;
    private EditBox search;
    private record Entry(ResourceLocation fluid, ItemStack icon, String query) {}
    public GUIScreenCatalyticReformerFluidSelector(GUIMachineCatalyticReformer parent) { super(Component.translatable("gui.hbm_m.catalytic_reformer.select")); this.parent = parent; }
    @Override protected void init() {
        super.init(); left = (width - 176) / 2; top = (height - 132) / 2;
        String previous = search == null ? "" : search.getValue(); all.clear();
        for (var recipe : ReformingRecipes.all()) {
            var icon = new ItemStack(ModItems.FLUID_IDENTIFIER.get()); FluidIdentifierItem.setType(icon, recipe.input(), true);
            var id = BuiltInRegistries.FLUID.getKey(recipe.input());
            all.add(new Entry(id, icon, (id + " " + icon.getHoverName().getString()).toLowerCase(Locale.ROOT)));
        }
        all.sort(java.util.Comparator.comparing(entry -> entry.fluid.toString()));
        search = addRenderableWidget(new EditBox(font, left + 28, top + 111, 102, 12, Component.translatable("gui.hbm_m.catalytic_reformer.search")));
        search.setMaxLength(64); search.setBordered(false); search.setTextColor(0xffffff); search.setResponder(this::filter);
        search.setValue(previous); filter(previous); setInitialFocus(search);
    }
    private void filter(String query) { filtered.clear(); String lower = query.toLowerCase(Locale.ROOT); for (var entry : all) if (entry.query.contains(lower)) filtered.add(entry); page = 0; }
    private int maxPage() { return Math.max(0, (filtered.size() - 33) / 8); }
    private boolean hover(double x, double y, int rx, int ry, int w, int h) { return x >= left + rx && x < left + rx + w && y >= top + ry && y < top + ry + h; }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics); graphics.blit(TEXTURE, left, top, 0, 0, 176, 132);
        graphics.drawString(font, title, left + 8, top + 5, 0x404040, false);
        var selected = BuiltInRegistries.FLUID.getKey(parent.getMenu().getBlockEntity().getSelectedFluid());
        ItemStack hovered = ItemStack.EMPTY;
        for (int visible = 0; visible < 40 && page * 8 + visible < filtered.size(); visible++) {
            var entry = filtered.get(page * 8 + visible); int x = 8 + visible % 8 * 18, y = 18 + visible / 8 * 18;
            if (entry.fluid.equals(selected)) graphics.blit(TEXTURE, left + x - 1, top + y - 1, 192, 0, 18, 18);
            graphics.renderItem(entry.icon, left + x, top + y);
            if (hover(mouseX, mouseY, x - 1, y - 1, 18, 18)) hovered = entry.icon;
        }
        super.render(graphics, mouseX, mouseY, partial);
        if (!hovered.isEmpty()) graphics.renderTooltip(font, hovered, mouseX, mouseY);
        else if (hover(mouseX, mouseY, 152, 90, 16, 16)) graphics.renderTooltip(font, Component.translatable("gui.done"), mouseX, mouseY);
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return super.mouseClicked(x, y, button);
        if (hover(x, y, 152, 18, 16, 16)) { page = Math.max(0, page - 1); return true; }
        if (hover(x, y, 152, 36, 16, 16)) { page = Math.min(maxPage(), page + 1); return true; }
        if (hover(x, y, 152, 90, 16, 16)) { onClose(); return true; }
        if (hover(x, y, 134, 108, 16, 16)) { search.setValue(""); return true; }
        for (int visible = 0; visible < 40 && page * 8 + visible < filtered.size(); visible++) if (hover(x, y, 7 + visible % 8 * 18, 17 + visible / 8 * 18, 18, 18)) {
            CatalyticReformerControlC2SPacket.sendFluid(parent.getMenu().getBlockEntity().getBlockPos(), filtered.get(page * 8 + visible).fluid); return true;
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseScrolled(double x, double y, double amount) { page = Math.max(0, Math.min(maxPage(), page + (amount < 0 ? 1 : -1))); return true; }
    @Override public void tick() { search.tick(); if (minecraft != null && minecraft.player != null && minecraft.player.containerMenu != parent.getMenu()) minecraft.setScreen(null); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    public int getGuiLeft() { return left; }
    public int getGuiTop() { return top; }
    public int getRecipeCount() { return filtered.size(); }
    /** Resource identity of the actual visible cell; useful for accessibility and exact interaction checks. */
    public ResourceLocation getVisibleFluidId(int index) {
        int absolute = page * 8 + index;
        if (index < 0 || index >= 40 || absolute >= filtered.size()) throw new IndexOutOfBoundsException(index);
        return filtered.get(absolute).fluid;
    }
}
