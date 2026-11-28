package com.hbm_m.client.gui;

import com.hbm_m.inventory.fluid.ModFluids;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import java.util.function.Consumer;
import org.joml.Matrix4f;

/** Shared tank and recipe swatches, using the owning mod's Forge fluid appearance. */
public final class FluidGuiRendering {
    private static final int TILE_SIZE = 16;
    private static final ResourceLocation FALLBACK_SPRITE = ResourceLocation.withDefaultNamespace("block/water_still");

    private FluidGuiRendering() {}

    public static TextureAtlasSprite getFluidSprite(FluidStack stack) {
        // Look it up on demand so resource reloads and animated sprites work without a stale cache.
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        var extension = IClientFluidTypeExtensions.of(stack.getFluid());
        ResourceLocation still = extension.getStillTexture(stack);
        if (still != null) {
            TextureAtlasSprite sprite = atlas.apply(still);
            if (!sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) return sprite;
        }
        // Some fluids used in tanks have no client sprite at all. Show a tinted swatch
        // instead of a checkerboard without changing the actual fluid stored.
        return atlas.apply(FALLBACK_SPRITE);
    }

    /** Tiles from the bottom up, clipping partial tiles to the tank's visible fill. */
    public static void renderFluid(GuiGraphics graphics, FluidStack stack, int x, int y, int width, int height) {
        if (!canDraw(stack, width, height)) return;
        drawBatch(graphics, batch -> batch.add(stack, x, y, width, height));
    }

    private static boolean canDraw(FluidStack stack, int width, int height) {
        return !stack.isEmpty() && stack.getFluid() != ModFluids.NONE.getSource() && width > 0 && height > 0;
    }

    /** Draws a run of tank tiles or JEI entries with one isolated atlas render pass. */
    public static void drawBatch(GuiGraphics graphics, Consumer<Batch> submit) {
        graphics.flush();
        var quads = Tesselator.getInstance().getBuilder();
        quads.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        try {
            submit.accept(new Batch(quads, graphics.pose().last().pose()));
        } finally {
            var oldColor = RenderSystem.getShaderColor().clone();
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            try {
                FluidRenderLayer.TYPE.end(quads, RenderSystem.getVertexSorting());
            } finally {
                RenderSystem.setShaderColor(oldColor[0], oldColor[1], oldColor[2], oldColor[3]);
            }
        }
    }

    public record Batch(BufferBuilder quads, Matrix4f pose) {
        public void add(FluidStack stack, int x, int y, int width, int height) {
            if (!canDraw(stack, width, height)) return;

            TextureAtlasSprite sprite = getFluidSprite(stack);
            int tint = IClientFluidTypeExtensions.of(stack.getFluid()).getTintColor(stack);
            float u0 = sprite.getU0(), v1 = sprite.getV1();
            for (int tileX = 0; tileX < width; tileX += TILE_SIZE) {
                int x0 = x + tileX;
                int tileWidth = Math.min(TILE_SIZE, width - tileX);
                int x1 = x0 + tileWidth;
                float u1 = Mth.lerp(tileWidth / (float) TILE_SIZE, u0, sprite.getU1());
                for (int tileY = 0; tileY < height; tileY += TILE_SIZE) {
                    int y1 = y + height - tileY;
                    int tileHeight = Math.min(TILE_SIZE, height - tileY);
                    int y0 = y1 - tileHeight;
                    float v0 = Mth.lerp(tileHeight / (float) TILE_SIZE, v1, sprite.getV0());
                    quads.vertex(pose, x0, y0, 0).color(tint).uv(u0, v0).endVertex();
                    quads.vertex(pose, x0, y1, 0).color(tint).uv(u0, v1).endVertex();
                    quads.vertex(pose, x1, y1, 0).color(tint).uv(u1, v1).endVertex();
                    quads.vertex(pose, x1, y0, 0).color(tint).uv(u1, v0).endVertex();
                }
            }
        }
    }

    private abstract static class FluidRenderLayer extends RenderType {
        // Match vanilla's tinted GuiGraphics.blit layout. Binding the
        // atlas through the render layer prevents reliance on a previous
        // ingredient's global shader or texture state.
        private static final RenderType TYPE = create("hbm_gui_fluid", DefaultVertexFormat.POSITION_COLOR_TEX,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(POSITION_COLOR_TEX_SHADER)
                        .setTextureState(new TextureStateShard(InventoryMenu.BLOCK_ATLAS, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .createCompositeState(false));

        private FluidRenderLayer() {
            super("hbm_gui_fluid", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS,
                    1536, false, false, () -> {}, () -> {});
        }
    }
}
