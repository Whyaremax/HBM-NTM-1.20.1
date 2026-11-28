package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

final class DarkFusionJeiClientSmoke {
    private static final AtomicBoolean CAPTURED = new AtomicBoolean();
    private static boolean screenOpened;
    private static boolean captureRequested;

    private DarkFusionJeiClientSmoke() {}

    static boolean verify(IJeiRuntime runtime) {
        var client = Minecraft.getInstance();
        var coreId = RefStrings.resourceLocation("plasma_forge/dfccore");
        if (!screenOpened) {
            var manager = runtime.getRecipeManager();
            var type = PlasmaForgeJeiCategory.RECIPE_TYPE;
            var rows = manager.createRecipeLookup(type).get().toList();
            for (String role : List.of("core", "emitter", "injector", "receiver", "stabilizer")) {
                var id = RefStrings.resourceLocation("plasma_forge/dfc" + role);
                var recipe = rows.stream().filter(row -> row.getId().equals(id)).findFirst().orElseThrow(
                        () -> new AssertionError("Actual JEI recipe lookup omitted " + id));
                var fluid = recipe.getFluidInput();
                if (fluid == null || fluid.fluid() != ModFluids.STELLAR_FLUX.getSource()
                        || fluid.amount() != (role.equals("core") ? 12_000 : 4_000)) {
                    throw new AssertionError("Wrong DFC Stellar Flux recipe amount for " + id);
                }
            }
            var recipe = rows.stream().filter(row -> row.getId().equals(coreId)).findFirst().orElseThrow();
            if (!recipe.getOutput().is(ModBlocks.DFC_CORE.get().asItem())) throw new AssertionError("Wrong DFC JEI output");
            PlasmaForgeJeiCategory.smokeRenderedRecipe = null;
            PlasmaForgeJeiCategory.smokeRenderedFrames = 0;
            runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(type), List.of(recipe), List.of());
            screenOpened = true;
        }
        if (!captureRequested && coreId.equals(PlasmaForgeJeiCategory.smokeRenderedRecipe)
                && PlasmaForgeJeiCategory.smokeRenderedFrames >= 2) {
            Screenshot.grab(client.gameDirectory, "hbm-dfc-jei.png", client.getMainRenderTarget(),
                    message -> CAPTURED.set(true));
            captureRequested = true;
        }
        if (!CAPTURED.get()) return false;
        client.setScreen(null);
        MainRegistry.LOGGER.info("HBM_DARK_FUSION_JEI_PASS visibleRows=5 coreRendered=true");
        return true;
    }
}
