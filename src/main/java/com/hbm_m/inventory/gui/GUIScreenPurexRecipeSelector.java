package com.hbm_m.inventory.gui;

import com.hbm_m.network.SetPurexRecipeC2SPacket;
import com.hbm_m.recipe.PurexRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Original 8×5 icon selector, cached recipe entries and resource-ID server selection. */
public final class GUIScreenPurexRecipeSelector extends Screen {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/processing/gui_recipe_selector.png");
    private final GUIMachinePurex parent;
    private final List<Entry> all = new ArrayList<>(), filtered = new ArrayList<>();
    private int left, top, page;
    private EditBox search;
    private record Entry(PurexRecipe recipe, ItemStack icon, String searchText) {}
    public GUIScreenPurexRecipeSelector(GUIMachinePurex parent) { super(Component.translatable("gui.hbm_m.purex.recipe_selector")); this.parent = parent; }
    @Override protected void init() {
        super.init(); left = (width - 176) / 2; top = (height - 132) / 2;
        String query = search == null ? "" : search.getValue();
        all.clear();
        if (minecraft != null && minecraft.level != null) for (var recipe : parent.getMenu().getBlockEntity().getAvailableRecipes()) {
            var icon = recipe.getResultItem(minecraft.level.registryAccess());
            all.add(new Entry(recipe, icon, (recipe.getId() + " " + icon.getHoverName().getString()).toLowerCase(Locale.ROOT)));
        }
        all.sort(java.util.Comparator.comparing(entry -> entry.recipe.getId().toString()));
        search = addRenderableWidget(new EditBox(font, left + 28, top + 111, 102, 12, Component.translatable("gui.hbm_m.purex.search")));
        search.setMaxLength(64); search.setBordered(false); search.setTextColor(0xffffff); search.setResponder(this::filter);
        search.setValue(query); filter(query); setInitialFocus(search);
    }
    private void filter(String query) {
        filtered.clear(); String lower = query.toLowerCase(Locale.ROOT);
        for (var entry : all) if (lower.isEmpty() || entry.searchText.contains(lower)) filtered.add(entry);
        page = 0;
    }
    private int maxPage() { return Math.max(0, (filtered.size() - 33) / 8); }
    private boolean hover(double x, double y, int rx, int ry, int w, int h) { return x >= left + rx && x < left + rx + w && y >= top + ry && y < top + ry + h; }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics); graphics.blit(TEXTURE, left, top, 0, 0, 176, 132);
        graphics.drawString(font, title, left + 8, top + 5, 0x404040, false);
        graphics.drawCenteredString(font, Component.literal("×"), left + 160, top + 57, 0xffaaaa);
        var selected = parent.getMenu().getBlockEntity().getSelectedRecipeId();
        Entry hovered = null;
        // A fixed maximum of 40 visible entries; never scan the full recipe set per frame.
        for (int visible = 0; visible < 40 && page * 8 + visible < filtered.size(); visible++) {
            var entry = filtered.get(page * 8 + visible); int x = 8 + visible % 8 * 18, y = 18 + visible / 8 * 18;
            if (entry.recipe.getId().equals(selected)) graphics.blit(TEXTURE, left + x - 1, top + y - 1, 192, 0, 18, 18);
            graphics.renderItem(entry.icon, left + x, top + y);
            if (hover(mouseX, mouseY, x - 1, y - 1, 18, 18)) hovered = entry;
        }
        var current = parent.getMenu().getBlockEntity().getCurrentRecipe();
        if (current != null && minecraft != null && minecraft.level != null) graphics.renderItem(current.getResultItem(minecraft.level.registryAccess()), left + 152, top + 72);
        super.render(graphics, mouseX, mouseY, partial);
        if (hovered != null) graphics.renderTooltip(font, GUIMachinePurex.recipeTooltip(hovered.recipe), Optional.empty(), mouseX, mouseY);
        else if (hover(mouseX, mouseY, 152, 54, 16, 16)) graphics.renderTooltip(font, Component.translatable("gui.hbm_m.purex.clear_selection"), mouseX, mouseY);
        else if (hover(mouseX, mouseY, 152, 90, 16, 16)) graphics.renderTooltip(font, Component.translatable("gui.done"), mouseX, mouseY);
    }
    private void select(ResourceLocation recipe) { SetPurexRecipeC2SPacket.send(parent.getMenu().getBlockEntity().getBlockPos(), recipe); }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return super.mouseClicked(x, y, button);
        if (hover(x, y, 152, 18, 16, 16)) { page = Math.max(0, page - 1); return true; }
        if (hover(x, y, 152, 36, 16, 16)) { page = Math.min(maxPage(), page + 1); return true; }
        if (hover(x, y, 152, 54, 16, 16)) { select(null); return true; }
        if (hover(x, y, 152, 90, 16, 16)) { onClose(); return true; }
        if (hover(x, y, 134, 108, 16, 16)) { search.setValue(""); return true; }
        for (int visible = 0; visible < 40 && page * 8 + visible < filtered.size(); visible++) {
            if (!hover(x, y, 7 + visible % 8 * 18, 17 + visible / 8 * 18, 18, 18)) continue;
            var id = filtered.get(page * 8 + visible).recipe.getId(); select(id); return true;
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseScrolled(double x, double y, double amount) { page = Math.max(0, Math.min(maxPage(), page + (amount < 0 ? 1 : -1))); return true; }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 257 || key == 335) { search.setFocused(!search.isFocused()); return true; }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public void tick() {
        search.tick();
        if (minecraft != null && minecraft.player != null && minecraft.player.containerMenu != parent.getMenu()) minecraft.setScreen(null);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    public int getGuiLeft() { return left; }
    public int getGuiTop() { return top; }
    public int getRecipeCount() { return filtered.size(); }
}
