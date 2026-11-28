package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.DataDrivenBombMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.ArrayList;

/** Lightweight shared component screen; server data remains authoritative. */
public final class GUIDataDrivenBomb extends AbstractContainerScreen<DataDrivenBombMenu> {
    private static final int STATUS_HEIGHT = 16;
    public enum YieldIndicator {
        NONE,
        FISSION,
        FUSION
    }

    private static final ResourceLocation GADGET_LAYOUT = layoutId("gadget");
    private static final ResourceLocation FAT_MAN_LAYOUT = layoutId("fat_man");
    private static final ResourceLocation LITTLE_BOY_LAYOUT = layoutId("little_boy");
    private static final ResourceLocation IVY_MIKE_LAYOUT = layoutId("ivy_mike");
    private static final ResourceLocation TSAR_LAYOUT = layoutId("tsar_bomba");
    private static final ResourceLocation CUSTOM_NUKE_LAYOUT = layoutId("custom_nuke");
    private static final ResourceLocation FLEIJA_LAYOUT = layoutId("fleija");
    private static final ResourceLocation SOLINIUM_LAYOUT = layoutId("solinium");
    private static final ResourceLocation BALEFIRE_LAYOUT = layoutId("balefire_bomb");
    private static final ResourceLocation N2_LAYOUT =
            layoutId("n2_mine");
    private static final ResourceLocation IVY_MIKE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            RefStrings.MODID, "textures/gui/weapon/ivy_mike_schematic.png");
    private static final int N2_CHARGE_COUNT = 12;
    private static final int N2_FILL_X = 35;
    private static final int N2_FILL_BOTTOM_Y = 120;
    private static final int N2_FILL_WIDTH = 34;
    private static final int N2_FILL_STEP = 6;
    private int renderedN2FillHeight;
    private int renderedComponentOverlayCount;
    private YieldIndicator renderedYieldIndicator = YieldIndicator.NONE;
    private float viewportScale = 1F;

    public GUIDataDrivenBomb(DataDrivenBombMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = menu.layout().width();
        imageHeight = menu.layout().height() + STATUS_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        viewportScale = Math.min(1F, Math.min(Math.max(1, width - 8) / (float) imageWidth,
                Math.max(1, height - 8) / (float) imageHeight));
        leftPos = Math.round((width - imageWidth * viewportScale) / 2);
        topPos = Math.round((height - imageHeight * viewportScale) / 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int x = (int) Math.floor(logicalX(mouseX)), y = (int) Math.floor(logicalY(mouseY));
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(leftPos, topPos, 0);
            graphics.pose().scale(viewportScale, viewportScale, 1);
            graphics.pose().translate(-leftPos, -topPos, 0);
            super.render(graphics, x, y, partialTick);
        } finally {
            graphics.pose().popPose();
        }
        renderTooltip(graphics, mouseX, mouseY);
        if (menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()
                && hoveredSlot.index < menu.componentSlots()) {
            var options = menu.requirements(hoveredSlot.index);
            if (!options.isEmpty()) {
                var lines = new ArrayList<Component>();
                lines.add(Component.translatable("gui.hbm_m.bomb.accepts"));
                for (var item : options) lines.add(item.getDescription());
                graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            }
        }
    }

    private double logicalX(double x) { return leftPos + (x - leftPos) / viewportScale; }
    private double logicalY(double y) { return topPos + (y - topPos) / viewportScale; }

    @Override public boolean mouseClicked(double x, double y, int button) {
        return super.mouseClicked(logicalX(x), logicalY(y), button);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        return super.mouseReleased(logicalX(x), logicalY(y), button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return super.mouseDragged(logicalX(x), logicalY(y), button, dx / viewportScale, dy / viewportScale);
    }
    @Override public boolean mouseScrolled(double x, double y, double amount) {
        return super.mouseScrolled(logicalX(x), logicalY(y), amount);
    }
    @Override public void mouseMoved(double x, double y) {
        super.mouseMoved(logicalX(x), logicalY(y));
    }

    public boolean fitsViewport() {
        return leftPos >= 0 && topPos >= 0 && leftPos + imageWidth * viewportScale <= width
                && topPos + imageHeight * viewportScale <= height;
    }
    public double slotCenterX(int slot) { return leftPos + (menu.getSlot(slot).x + 8) * viewportScale; }
    public double slotCenterY(int slot) { return topPos + (menu.getSlot(slot).y + 8) * viewportScale; }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(menu.layout().texture(), leftPos, topPos, 0, 0,
                imageWidth, menu.layout().height(), 256, 256);
        int footerTop = topPos + menu.layout().height();
        graphics.fill(leftPos, footerTop, leftPos + imageWidth, footerTop + STATUS_HEIGHT, 0xFF292B2F);
        renderedN2FillHeight = 0;
        renderedComponentOverlayCount = 0;
        renderedYieldIndicator = YieldIndicator.NONE;
        renderLegacyComponentOverlays(graphics);
        if (menu.layout().id().equals(N2_LAYOUT)) {
            int charges = Math.min(N2_CHARGE_COUNT, menu.countComponents(ModItems.N2_CHARGE.get()));
            renderedN2FillHeight = charges * N2_FILL_STEP;
            if (renderedN2FillHeight > 0) {
                // Legacy GUINukeN2: the extra strip is stored at U=176,V=0
                // and grows upward by six pixels for every installed charge.
                graphics.blit(menu.layout().texture(),
                        leftPos + N2_FILL_X, topPos + N2_FILL_BOTTOM_Y - renderedN2FillHeight,
                        176, 0, N2_FILL_WIDTH, renderedN2FillHeight, 256, 256);
            }
        }
    }

    /** Restores the component cutaways and yield badges from the published bomb schematics. */
    private void renderLegacyComponentOverlays(GuiGraphics graphics) {
        ResourceLocation layout = menu.layout().id();
        ResourceLocation texture = menu.layout().texture();

        if (layout.equals(GADGET_LAYOUT)) {
            renderImplosionLenses(graphics, texture, 1, 82, 19);
            if (hasSlots(0, 1, 2, 3, 4, 5)) {
                renderYieldIndicator(graphics, texture, YieldIndicator.FISSION, 134, 35, 176, 48);
            }
            return;
        }
        if (layout.equals(FAT_MAN_LAYOUT)) {
            renderImplosionLenses(graphics, texture, 0, 82, 19);
            if (hasSlots(0, 1, 2, 3, 4, 5)) {
                renderYieldIndicator(graphics, texture, YieldIndicator.FISSION, 134, 35, 176, 48);
            }
            return;
        }
        if (layout.equals(LITTLE_BOY_LAYOUT)) {
            renderSlotSprite(graphics, texture, 0, 27, 87, 176, 16, 21, 22);
            renderSlotSprite(graphics, texture, 1, 27, 89, 176, 38, 21, 18);
            renderSlotSprite(graphics, texture, 2, 74, 94, 176, 57, 19, 8);
            renderSlotSprite(graphics, texture, 3, 92, 95, 176, 66, 12, 6);
            renderSlotSprite(graphics, texture, 4, 107, 91, 176, 75, 16, 14);
            if (hasSlots(0, 1, 2, 3, 4)) {
                renderYieldIndicator(graphics, texture, YieldIndicator.FISSION, 142, 90, 176, 0);
            }
            return;
        }
        if (layout.equals(IVY_MIKE_LAYOUT)) {
            renderIvyMikeComponents(graphics, texture, 0, 0);
            if (hasSlots(0, 1, 2, 3, 4)) {
                if (hasSlots(5, 6, 7)) {
                    renderYieldIndicator(graphics, texture, YieldIndicator.FUSION, 5, 35, 177, 19);
                } else {
                    renderYieldIndicator(graphics, texture, YieldIndicator.FISSION, 5, 35, 177, 1);
                }
            }
            return;
        }
        if (layout.equals(TSAR_LAYOUT)) {
            // The Tsar schematic deliberately reuses the Ivy Mike component atlas.
            renderIvyMikeLenses(graphics, IVY_MIKE_TEXTURE, 16, 16);
            renderSlotSprite(graphics, IVY_MIKE_TEXTURE, 5, 91, 41, 176, 220, 80, 36);
            if (hasSlots(0, 1, 2, 3, 4)) {
                if (hasSlots(5)) {
                    renderYieldIndicator(graphics, IVY_MIKE_TEXTURE,
                            YieldIndicator.FUSION, 18, 50, 176, 18);
                } else {
                    renderYieldIndicator(graphics, IVY_MIKE_TEXTURE,
                            YieldIndicator.FISSION, 18, 50, 176, 0);
                }
            }
            return;
        }
        if (layout.equals(CUSTOM_NUKE_LAYOUT)) {
            renderCustomNukeIndicator(graphics, texture);
            return;
        }
        if (layout.equals(FLEIJA_LAYOUT)) {
            renderSlotSprite(graphics, texture, 0, 7, 88, 176, 0, 30, 20);
            renderSlotSprite(graphics, texture, 1, 139, 88, 206, 0, 30, 20);
            renderSlotSprite(graphics, texture, 2, 57, 77, 176, 62, 18, 14);
            renderSlotSprite(graphics, texture, 3, 57, 91, 176, 76, 18, 14);
            renderSlotSprite(graphics, texture, 4, 57, 105, 176, 90, 18, 14);
            renderSlotSprite(graphics, texture, 5, 85, 77, 176, 20, 18, 15);
            renderSlotSprite(graphics, texture, 6, 103, 77, 194, 20, 18, 15);
            renderSlotSprite(graphics, texture, 7, 85, 92, 176, 35, 18, 12);
            renderSlotSprite(graphics, texture, 8, 103, 92, 194, 35, 18, 12);
            renderSlotSprite(graphics, texture, 9, 85, 104, 176, 47, 18, 15);
            renderSlotSprite(graphics, texture, 10, 103, 104, 194, 47, 18, 15);
            return;
        }
        if (layout.equals(SOLINIUM_LAYOUT)) {
            renderSlotSprite(graphics, texture, 0, 24, 84, 0, 222, 22, 14);
            renderSlotSprite(graphics, texture, 1, 46, 84, 22, 222, 18, 14);
            renderSlotSprite(graphics, texture, 2, 76, 84, 52, 222, 18, 14);
            renderSlotSprite(graphics, texture, 3, 94, 84, 70, 222, 22, 14);
            renderSlotSprite(graphics, texture, 4, 64, 84, 40, 222, 12, 28);
            renderSlotSprite(graphics, texture, 5, 24, 98, 0, 236, 22, 14);
            renderSlotSprite(graphics, texture, 6, 46, 98, 22, 236, 18, 14);
            renderSlotSprite(graphics, texture, 7, 76, 98, 52, 236, 18, 14);
            renderSlotSprite(graphics, texture, 8, 94, 98, 70, 236, 22, 14);
            if (hasSlots(0, 1, 2, 3, 4, 5, 6, 7, 8)) {
                renderYieldIndicator(graphics, texture, YieldIndicator.FISSION, 134, 90, 176, 0);
            }
            return;
        }
        if (layout.equals(BALEFIRE_LAYOUT)) {
            renderSlotSprite(graphics, texture, 0, 19, 90, 176, 0, 30, 16);
            if (hasItemInSlot(1, ModItems.BATTERY_SPARK.get())) {
                renderSprite(graphics, texture, 88, 93, 176, 16, 18, 10);
            } else if (hasItemInSlot(1, ModItems.BATTERY_TRIXITE.get())) {
                renderSprite(graphics, texture, 88, 93, 194, 16, 18, 10);
            }
        }
    }

    private void renderImplosionLenses(GuiGraphics graphics, ResourceLocation texture,
                                       int firstSlot, int x, int y) {
        renderSlotSprite(graphics, texture, firstSlot, x, y, 176, 0, 24, 24);
        renderSlotSprite(graphics, texture, firstSlot + 1, x + 24, y, 200, 0, 24, 24);
        renderSlotSprite(graphics, texture, firstSlot + 2, x, y + 24, 176, 24, 24, 24);
        renderSlotSprite(graphics, texture, firstSlot + 3, x + 24, y + 24, 200, 24, 24, 24);
    }

    private void renderIvyMikeComponents(GuiGraphics graphics, ResourceLocation texture,
                                         int xOffset, int yOffset) {
        renderIvyMikeLenses(graphics, texture, xOffset, yOffset);
        renderSlotSprite(graphics, texture, 5, 75 + xOffset, 25 + yOffset, 176, 49, 80, 36);
        renderSlotSprite(graphics, texture, 6, 79 + xOffset, 30 + yOffset, 180, 88, 58, 26);
        renderSlotSprite(graphics, texture, 7, 140 + xOffset, 30 + yOffset, 240, 88, 12, 26);
    }

    private void renderIvyMikeLenses(GuiGraphics graphics, ResourceLocation texture,
                                     int xOffset, int yOffset) {
        renderSlotSprite(graphics, texture, 0, 24 + xOffset, 20 + yOffset, 209, 1, 23, 23);
        renderSlotSprite(graphics, texture, 2, 47 + xOffset, 20 + yOffset, 232, 1, 23, 23);
        renderSlotSprite(graphics, texture, 1, 24 + xOffset, 43 + yOffset, 209, 24, 23, 23);
        renderSlotSprite(graphics, texture, 3, 47 + xOffset, 43 + yOffset, 232, 24, 23, 23);
    }

    private void renderCustomNukeIndicator(GuiGraphics graphics, ResourceLocation texture) {
        boolean schrab = hasComponent(ModItems.CUSTOM_SCHRAB.get());
        boolean antimatter = hasComponent(ModItems.CUSTOM_AMAT.get());
        boolean fusion = hasComponent(ModItems.CUSTOM_HYDRO.get());
        boolean fission = hasComponent(ModItems.CUSTOM_NUKE.get());
        boolean conventional = hasComponent(ModItems.CUSTOM_TNT.get())
                || hasComponent(Items.TNT) || hasComponent(Items.GUNPOWDER);
        if (schrab) {
            renderSprite(graphics, texture, 106, 89, 176, 90, 18, 18);
        } else if (antimatter) {
            renderSprite(graphics, texture, 70, 89, 176, 54, 18, 18);
        } else if (fusion) {
            renderSprite(graphics, texture, 52, 89, 176, 36, 18, 18);
            renderedYieldIndicator = YieldIndicator.FUSION;
        } else if (fission) {
            renderSprite(graphics, texture, 34, 89, 176, 18, 18, 18);
            renderedYieldIndicator = YieldIndicator.FISSION;
        } else if (conventional) {
            renderSprite(graphics, texture, 16, 89, 176, 0, 18, 18);
        }
        if ((hasComponent(ModItems.CUSTOM_DIRTY.get()) || hasComponent(ModItems.CUSTOM_FALL.get()))
                && fission && !antimatter && !schrab) {
            renderSprite(graphics, texture, 88, 89, 176, 72, 18, 18);
        }
    }

    private void renderSlotSprite(GuiGraphics graphics, ResourceLocation texture, int slot,
                                  int x, int y, int u, int v, int width, int height) {
        if (hasSlot(slot)) renderSprite(graphics, texture, x, y, u, v, width, height);
    }

    private void renderYieldIndicator(GuiGraphics graphics, ResourceLocation texture,
                                      YieldIndicator indicator, int x, int y, int u, int v) {
        renderSprite(graphics, texture, x, y, u, v, 16, 16);
        renderedYieldIndicator = indicator;
    }

    private void renderSprite(GuiGraphics graphics, ResourceLocation texture,
                              int x, int y, int u, int v, int width, int height) {
        graphics.blit(texture, leftPos + x, topPos + y, u, v, width, height, 256, 256);
        renderedComponentOverlayCount++;
    }

    private boolean hasSlots(int... slots) {
        for (int slot : slots) if (!hasSlot(slot)) return false;
        return true;
    }

    private boolean hasSlot(int slot) {
        return slot >= 0 && slot < menu.componentSlots() && menu.getSlot(slot).hasItem();
    }

    private boolean hasItemInSlot(int slot, Item item) {
        return hasSlot(slot) && menu.getSlot(slot).getItem().is(item);
    }

    private boolean hasComponent(Item item) {
        return menu.countComponents(item) > 0;
    }

    private static ResourceLocation layoutId(String path) {
        return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, path);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        var titleText = Language.getInstance().getVisualOrder(font.substrByWidth(title, imageWidth - 12));
        graphics.drawString(font, titleText, imageWidth / 2 - font.width(titleText) / 2, 6, 0x404040, false);
        Component state = menu.isArmed()
                ? Component.translatable("gui.hbm_m.bomb.fuse_seconds", (menu.fuseRemaining() + 19L) / 20)
                : Component.translatable(menu.isReady() ? "gui.hbm_m.bomb.ready" : "gui.hbm_m.bomb.incomplete");
        var stateText = Language.getInstance().getVisualOrder(font.substrByWidth(state, imageWidth - 12));
        graphics.drawString(font, stateText, imageWidth / 2 - font.width(stateText) / 2, menu.layout().height() + 4,
                menu.isArmed() ? 0xFFFF9696 : menu.isReady() ? 0xFFAEEDA8 : 0xFFFFDB8D, false);
        graphics.drawString(font, playerInventoryTitle, menu.layout().inventoryX(),
                menu.layout().inventoryY() - 10, 0x404040, false);
    }

    /** Client-smoke probe proving the legacy N2 overlay ran for the current frame. */
    public int renderedN2FillHeight() {
        return renderedN2FillHeight;
    }

    /** Number of legacy schematic sprites rendered in the current frame. */
    public int renderedComponentOverlayCount() {
        return renderedComponentOverlayCount;
    }

    /** Client-smoke probe for the atom/H2 badge selected in the current frame. */
    public YieldIndicator renderedYieldIndicator() {
        return renderedYieldIndicator;
    }
}
