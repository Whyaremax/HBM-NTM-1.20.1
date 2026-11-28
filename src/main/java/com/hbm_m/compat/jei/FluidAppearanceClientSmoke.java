package com.hbm_m.compat.jei;

import com.hbm_m.client.gui.FluidGuiRendering;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import mezz.jei.api.ingredients.rendering.BatchRenderElement;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.ModList;
import org.lwjgl.glfw.GLFW;

/** Opt-in regression for actual Forge/JEI rendering, including the original Green Tea report. */
final class FluidAppearanceClientSmoke {
    private static final int BACKGROUND = 0xFF30283A;
    private static SwatchScreen screen;
    private static int ticks;
    private static int checkedFluids;
    private static boolean swatchesCaptured;
    private static boolean overlayFiltered;
    private static int inventoryTick;
    private static List<BatchRenderElement<PressureFluidJeiIngredient>> overlayBatch = List.of();

    private FluidAppearanceClientSmoke() {}

    static void recordOverlayBatch(List<BatchRenderElement<PressureFluidJeiIngredient>> elements) {
        if (swatchesCaptured && Minecraft.getInstance().screen instanceof AbstractContainerScreen<?>) {
            overlayBatch = List.copyOf(elements);
        }
    }

    static boolean verify(Minecraft client, IJeiRuntime jei) {
        if (++ticks > 400) throw new AssertionError("Fluid appearance smoke did not render the JEI ingredient grid");
        if (jei == null) return false;
        if (swatchesCaptured) return verifyOverlay(client, jei);
        if (screen == null) {
            if (Boolean.getBoolean("hbm_m.expectStellarityShader")
                    && (!ModList.get().isLoaded("mr_stellarity")
                    || GameRenderer.getPositionTexColorShader().getUniform("ColorModulator") != null)) {
                throw new AssertionError("Stellarity's actual vanilla shader override is not active");
            }
            var atlas = client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
            for (var entry : ModFluids.getAllEntries().values()) {
                for (Fluid fluid : List.of(entry.getSource(), entry.getFlowing())) {
                    FluidStack stack = new FluidStack(fluid, 1000);
                    var appearance = IClientFluidTypeExtensions.of(fluid);
                    if ((appearance.getTintColor(stack) >>> 24) == 0) {
                        throw new AssertionError("Transparent Forge tint: " + BuiltInRegistries.FLUID.getKey(fluid));
                    }
                    for (var sprite : List.of(appearance.getStillTexture(stack), appearance.getFlowingTexture(stack))) {
                        if (atlas.apply(sprite).contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                            throw new AssertionError("Unstitched HBM fluid texture: " + sprite);
                        }
                    }
                    checkedFluids++;
                }
            }
            if (!FluidGuiRendering.getFluidSprite(FluidStack.EMPTY).contents().name()
                    .equals(ResourceLocation.withDefaultNamespace("block/water_still"))) {
                throw new AssertionError("Missing fluid texture fallback should be a real atlas sprite");
            }
            screen = new SwatchScreen(jei.getIngredientManager());
            client.setScreen(screen);
            return false;
        }
        if (!screen.rendered || client.screen != screen) return false;
        try (NativeImage image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            double scale = client.getWindow().getGuiScale();
            for (var region : screen.regions) {
                var colors = new HashSet<Integer>();
                for (int y = region.y(); y < region.y() + region.height(); y++) {
                    for (int x = region.x(); x < region.x() + region.width(); x++) {
                        colors.add(image.getPixelRGBA((int) ((x + 0.5) * scale), (int) ((y + 0.5) * scale)));
                    }
                }
                // A blank, solid-color or missing-texture swatch isn't a successful draw.
                if (colors.size() < 3 || colors.contains(0xFFFF00FF)) {
                    throw new AssertionError("Fluid swatch did not render a texture: " + region.label() + " colors=" + colors);
                }
            }
            int nativeChecked = 0;
            for (int i = 0; i < screen.nativeStacks.size(); i++) {
                var stack = screen.nativeStacks.get(i);
                var palette = paletteFor(stack);
                if (palette.size() < 3) continue;
                verifyCell(image, scale, 12 + 128 * i, 46, stack.getDisplayName().getString(), palette);
                nativeChecked++;
            }
            if (nativeChecked < 1) throw new AssertionError("No native JEI fluid palette was checked");
            var screenshot = client.gameDirectory.toPath().resolve("screenshots/hbm-fluid-appearance.png");
            Files.createDirectories(screenshot.getParent());
            image.writeToFile(screenshot);
        } catch (IOException error) {
            throw new AssertionError("Could not save the fluid appearance screenshot", error);
        }
        MainRegistry.LOGGER.info("HBM_FLUID_APPEARANCE_SWATCHES_PASS forgeEntries={} visibleSwatches={} pressurized={}",
                checkedFluids, screen.regions.size(), screen.pressurized.stream()
                        .map(value -> BuiltInRegistries.FLUID.getKey(value.fluid())).toList());
        swatchesCaptured = true;
        inventoryTick = ticks;
        client.setScreen(new InventoryScreen(client.player));
        GLFW.glfwSetCursorPos(client.getWindow().getWindow(), client.getWindow().getScreenWidth() / 2.0,
                client.getWindow().getScreenHeight() / 2.0);
        return false;
    }

    private static boolean verifyOverlay(Minecraft client, IJeiRuntime jei) {
        var overlay = jei.getIngredientListOverlay();
        var filter = jei.getIngredientFilter();
        if (!overlayFiltered && overlay.isListDisplayed()) {
            // An exact phrase keeps unrelated items whose tooltips contain
            // "4" and words starting with "pu" off the first result page.
            filter.setFilterText("\"at 4 pu\"");
            overlayBatch = List.of();
            overlayFiltered = true;
            return false;
        }
        if (!overlay.isListDisplayed() || overlayBatch.size() < 8) {
            if (ticks - inventoryTick > 120) {
                throw new AssertionError("JEI overlay unavailable: screen=" + client.screen
                        + ", displayed=" + overlay.isListDisplayed() + ", filter=" + filter.getFilterText()
                        + ", filtered=" + filter.getFilteredIngredients(PressureFluidJeiIngredient.TYPE).size()
                        + ", visible=" + overlay.getVisibleIngredients(PressureFluidJeiIngredient.TYPE).size()
                        + ", batch=" + overlayBatch.size());
            }
            return false;
        }
        double scale = client.getWindow().getGuiScale();
        int checked = 0;
        try (NativeImage image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            for (var element : overlayBatch) {
                var value = element.ingredient();
                var id = BuiltInRegistries.FLUID.getKey(value.fluid());
                if (!id.getNamespace().equals(MainRegistry.MOD_ID) || value.pressure() != 4) continue;
                var stack = new FluidStack(value.fluid(), value.amount());
                var colors = paletteFor(stack);
                if (colors.size() < 3) continue;
                verifyCell(image, scale, element.x(), element.y(), id.toString(), colors);
                checked++;
            }
            if (checked < 6) throw new AssertionError("Not enough real 4 PU JEI grid entries checked: " + checked);
            image.writeToFile(client.gameDirectory.toPath().resolve("screenshots/hbm-fluid-jei-grid.png"));
        } catch (IOException error) {
            throw new AssertionError("Could not save the JEI grid screenshot", error);
        }
        MainRegistry.LOGGER.info("HBM_FLUID_APPEARANCE_CLIENT_PASS realJeiGrid=true cells={} forgeEntries={}", checked, checkedFluids);
        return true;
    }

    private static void verifyCell(NativeImage image, double scale, int left, int top, String label, HashSet<Integer> colors) {
        int matching = 0;
        for (int y = 2; y < 14; y++) for (int x = 2; x < 14; x++) {
            int px = (int) ((left + x + 0.5) * scale);
            int py = (int) ((top + y + 0.5) * scale);
            if (px < 0 || py < 0 || px >= image.getWidth() || py >= image.getHeight()) continue;
            if (nearRgb(image.getPixelRGBA(px, py), colors)) matching++;
        }
        // A complete stitched atlas is colorful enough to pass the old check.
        if (matching < 12 * 12 * .65) throw new AssertionError("JEI cell did not sample its sprite: "
                + label + " at " + left + "," + top + " matching=" + matching + "/144");
    }

    private static HashSet<Integer> paletteFor(FluidStack stack) {
        return opaqueSpriteColors(FluidGuiRendering.getFluidSprite(stack),
                IClientFluidTypeExtensions.of(stack.getFluid()).getTintColor(stack));
    }

    private static HashSet<Integer> opaqueSpriteColors(TextureAtlasSprite sprite, int tint) {
        var colors = new HashSet<Integer>();
        if ((tint >>> 24) != 255) return colors;
        var contents = sprite.contents();
        var image = contents.getOriginalImage();
        int width = contents.width(), height = contents.height();
        // Translucent fluids and animated mixtures are covered by the standalone
        // swatches. The grid oracle uses only stable, predominantly opaque art.
        if (image.getWidth() != width || image.getHeight() != height) return colors;
        int opaque = 0;
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            int rgba = image.getPixelRGBA(x, y);
            if ((rgba >>> 24) != 255) continue;
            opaque++;
            int r = Math.round((rgba & 255) * (tint >>> 16 & 255) / 255F);
            int g = Math.round((rgba >>> 8 & 255) * (tint >>> 8 & 255) / 255F);
            int b = Math.round((rgba >>> 16 & 255) * (tint & 255) / 255F);
            colors.add(b << 16 | g << 8 | r);
        }
        if (opaque < width * height * .95) colors.clear();
        return colors;
    }

    private static boolean nearRgb(int actual, HashSet<Integer> expected) {
        if (expected.contains(actual & 0xFFFFFF)) return true;
        for (int color : expected) {
            if (Math.abs((actual & 255) - (color & 255)) <= 3
                    && Math.abs((actual >>> 8 & 255) - (color >>> 8 & 255)) <= 3
                    && Math.abs((actual >>> 16 & 255) - (color >>> 16 & 255)) <= 3) return true;
        }
        return false;
    }

    private record Region(String label, int x, int y, int width, int height) {}

    private static final class SwatchScreen extends Screen {
        private final IIngredientManager ingredients;
        private final List<FluidStack> nativeStacks = List.of(new FluidStack(ModFluids.KEROSENE.getSource(), 1000),
                new FluidStack(ModFluids.WATZ.getSource(), 1000), new FluidStack(ModFluids.BROMIDE.getSource(), 1000));
        private final List<PressureFluidJeiIngredient> pressurized = new ArrayList<>();
        private final List<FluidTank> tanks = new ArrayList<>();
        private final List<Region> regions = new ArrayList<>();
        private boolean rendered;

        SwatchScreen(IIngredientManager ingredients) {
            super(Component.literal("HBM fluid appearance"));
            this.ingredients = ingredients;
            addPressurized(Fluids.WATER);
            for (String namespace : List.of("farmersrespite", "youkaishomecoming")) {
                var id = ResourceLocation.fromNamespaceAndPath(namespace, "green_tea");
                if (BuiltInRegistries.FLUID.containsKey(id)) {
                    addPressurized(BuiltInRegistries.FLUID.get(id));
                } else if (Boolean.getBoolean("hbm_m.expectTeaFluids")) {
                    throw new AssertionError("Missing Green Tea fixture: " + id);
                }
            }
        }

        private void addPressurized(Fluid fluid) {
            var value = ingredients.getAllIngredients(PressureFluidJeiIngredient.TYPE).stream()
                    .filter(ingredient -> ingredient.fluid() == fluid && ingredient.pressure() == 4)
                    .findFirst().orElseThrow(() -> new AssertionError("Missing 4 PU ingredient: " + BuiltInRegistries.FLUID.getKey(fluid)));
            var stack = new FluidStack(fluid, value.amount());
            var extension = IClientFluidTypeExtensions.of(fluid);
            if (!FluidGuiRendering.getFluidSprite(stack).contents().name().equals(extension.getStillTexture(stack))) {
                throw new AssertionError("Not using the fluid's own sprite: " + BuiltInRegistries.FLUID.getKey(fluid));
            }
            pressurized.add(value);
            var tank = new FluidTank(1000).withPressure(4);
            if (tank.fillNativeMb(fluid, 4, 700) != 700) throw new AssertionError("Could not fill pressurized smoke tank");
            tanks.add(tank);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, BACKGROUND);
            graphics.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
            graphics.drawString(font, "JEI default Forge fluids", 12, 34, 0xFFFFFF);
            graphics.drawString(font, "JEI 4 PU ingredients", 12, 73, 0xFFFFFF);
            graphics.drawString(font, "HBM tanks at 4 PU", 12, 112, 0xFFFFFF);
            regions.clear();
            for (int i = 0; i < nativeStacks.size(); i++) {
                var stack = nativeStacks.get(i);
                int x = 12 + 128 * i;
                graphics.pose().pushPose();
                graphics.pose().translate(x, 46, 0);
                ingredients.getIngredientRenderer(ForgeTypes.FLUID_STACK).render(graphics, stack);
                graphics.pose().popPose();
                graphics.drawString(font, stack.getDisplayName(), x + 20, 50, 0xFFFFFF);
                regions.add(new Region(stack.getDisplayName().getString(), x, 46, 16, 16));
            }
            for (int i = 0; i < pressurized.size(); i++) {
                var ingredient = pressurized.get(i);
                int x = 12 + 128 * i;
                graphics.pose().pushPose();
                graphics.pose().translate(x, 85, 0);
                ingredients.getIngredientRenderer(PressureFluidJeiIngredient.TYPE).render(graphics, ingredient);
                graphics.pose().popPose();
                graphics.drawString(font, ingredient.name(), x + 20, 89, 0xFFFFFF);
                regions.add(new Region(ingredient.name().getString(), x, 85, 16, 16));
                tanks.get(i).renderTank(graphics, x, 124, 17, 30);
                var id = BuiltInRegistries.FLUID.getKey(ingredient.fluid());
                graphics.drawString(font, id.getNamespace(), x + 20, 135, 0xFFFFFF);
                regions.add(new Region(id + " tank", x, 133, 17, 21));
            }
            rendered = true;
        }
    }
}
