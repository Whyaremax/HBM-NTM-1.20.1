package com.hbm_m.compat.jei;

import com.google.gson.JsonParser;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CombinationOvenRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Every original Combination default is selected and actually drawn, including absent outputs. */
public final class CombinationFacilityJeiClientSmoke {
    public static final int SOURCE_ROWS = 53;
    private static int page = -1, ticks, frames;
    private static List<CombinationOvenRecipe> rows;
    private static CombinationOvenRecipe selected;
    private static boolean capturing;
    private static String canvas;
    private static final AtomicBoolean saved = new AtomicBoolean();

    private CombinationFacilityJeiClientSmoke() {}

    public static void rendered(CombinationOvenRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics) {
        if (!Boolean.getBoolean("hbm_m.clientSmoke") || selected == null || !recipe.getId().equals(selected.getId())) return;
        require(recipe.isThermal() && recipe.getHeatRequired() == 20000 && recipe.getDuration() == 20000,
                "Source Combination row became a free timed recipe: " + recipe.getId());
        var inputs = slots.getSlotViews(RecipeIngredientRole.INPUT);
        var outputs = slots.getSlotViews(RecipeIngredientRole.OUTPUT);
        var items = inputs.stream().flatMap(slot -> slot.getItemStacks()).toList();
        require(inputs.size() == 1 && !items.isEmpty() && inputs.stream().allMatch(slot -> slot.getIngredients(ForgeTypes.FLUID_STACK).findAny().isEmpty())
                        && items.stream().allMatch(item -> !item.isEmpty() && !item.is(Items.BARRIER) && item.getCount() == recipe.getInputCount() && recipe.getInput().test(item)),
                "Source Combination input has an empty tag, fake fluid or wrong count: " + recipe.getId());
        var solids = outputs.stream().flatMap(slot -> slot.getItemStacks()).toList();
        var fluids = outputs.stream().flatMap(slot -> slot.getIngredients(ForgeTypes.FLUID_STACK)).toList();
        require(outputs.size() == (recipe.hasItemOutput() ? 1 : 0) + (recipe.hasFluidOutput() ? 1 : 0)
                        && solids.size() == (recipe.hasItemOutput() ? 1 : 0) && fluids.size() == (recipe.hasFluidOutput() ? 1 : 0),
                "Absent source outputs were represented by phantom slots: " + recipe.getId());
        if (recipe.hasItemOutput()) require(ItemStack.isSameItemSameTags(solids.get(0), recipe.getOutput())
                        && solids.get(0).getCount() == recipe.getOutput().getCount() && !solids.get(0).is(Items.AIR) && !solids.get(0).is(Items.BARRIER),
                "Source solid output changed in actual JEI draw: " + recipe.getId());
        if (recipe.hasFluidOutput()) require(fluids.get(0).getFluid() == recipe.getFluidOutput()
                        && fluids.get(0).getAmount() == recipe.getFluidOutputAmount() && !fluids.get(0).isEmpty()
                        && fluids.get(0).getFluid() != ModFluids.NONE.getSource(),
                "Source fluid output changed in actual JEI draw: " + recipe.getId());
        var client = Minecraft.getInstance(); var matrix = graphics.pose().last().pose();
        var first = new org.joml.Vector4f(0, 0, 0, 1).mul(matrix);
        var last = new org.joml.Vector4f(166, CombinationOvenJeiCategory.HEIGHT, 0, 1).mul(matrix);
        require(Float.isFinite(first.x()) && Float.isFinite(first.y()) && first.x() >= 0 && first.y() >= 0
                        && last.x() > first.x() && last.y() > first.y() && last.x() <= client.getWindow().getGuiScaledWidth() && last.y() <= client.getWindow().getGuiScaledHeight(),
                "Actual Combination JEI canvas escapes the minimum viewport");
        canvas = first.x() + "," + first.y() + ".." + last.x() + "," + last.y(); frames++;
    }

    public static boolean verify(IJeiRuntime runtime) {
        if (page == SOURCE_ROWS) return true;
        if (runtime == null) return false;
        var client = Minecraft.getInstance();
        if (page < 0) {
            rows = runtime.getRecipeManager().createRecipeLookup(CombinationOvenJeiCategory.RECIPE_TYPE).get()
                    .sorted(Comparator.comparing(recipe -> recipe.getId().toString())).toList();
            require(rows.size() == SOURCE_ROWS, "Default Combination JEI catalog is not the complete 53 source rows: " + rows.size());
            require(rows.stream().allMatch(recipe -> recipe.getId().getNamespace().equals("hbm_m") && recipe.isThermal()
                            && recipe.getHeatRequired() == 20000 && recipe.getInputCount() == 1 && (recipe.hasItemOutput() || recipe.hasFluidOutput())),
                    "Source catalog contains incompatible/free/empty definitions");
            long paired = rows.stream().filter(recipe -> recipe.hasItemOutput() && recipe.hasFluidOutput()).count();
            long solidOnly = rows.stream().filter(recipe -> recipe.hasItemOutput() && !recipe.hasFluidOutput()).count();
            long fluidOnly = rows.stream().filter(recipe -> !recipe.hasItemOutput() && recipe.hasFluidOutput()).count();
            require(paired == 47 && solidOnly == 5 && fluidOnly == 1, "Source optional-output partition changed: " + paired + "/" + solidOnly + "/" + fluidOnly);
            textBounds(client); page = 0; show(runtime);
        }
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(), 4 + (ticks & 1), 4);
        if (capturing) {
            if (!saved.get()) return false;
            if (++page == SOURCE_ROWS) {
                selected = null; client.setScreen(null);
                MainRegistry.LOGGER.info("HBM_COMBINATION_SOURCE_JEI_PASS selectedPages53=true paired47ItemOnly5FluidOnly1=true allPaid20kTU=true noAirOrPhantomFluidSlots=true actualCanonicalEnRuFonts=true wholeWindowsAndDrawCanvases=true captures53=true");
                return true;
            }
            show(runtime);
        }
        if (++ticks >= 10 && frames >= 2) {
            window(client); capturing = true;
            Screenshot.grab(client.gameDirectory, "hbm-combination-source-" + page + "-jei.png", client.getMainRenderTarget(), message -> saved.set(true));
        }
        return false;
    }

    private static void show(IJeiRuntime runtime) {
        selected = rows.get(page);
        runtime.getRecipesGui().showRecipes(runtime.getRecipeManager().getRecipeCategory(CombinationOvenJeiCategory.RECIPE_TYPE), List.of(selected), List.of());
        ticks = frames = 0; canvas = null; capturing = false; saved.set(false);
    }

    private static void textBounds(Minecraft client) {
        for (String locale : List.of("en_us", "ru_ru")) try (var reader = client.getResourceManager()
                .getResource(ResourceLocation.fromNamespaceAndPath("hbm_m", "lang/" + locale + ".json")).orElseThrow().openAsReader()) {
            var values = JsonParser.parseReader(reader).getAsJsonObject(); int maximum = 0;
            for (var recipe : rows) {
                int y = 36; var notes = new ArrayList<Component>();
                notes.add(Component.translatable("jei.hbm_m.combination.heat_work", recipe.getHeatRequired()));
                for (var key : CombinationOvenJeiCategory.NOTES) if (recipe.hasFluidOutput() || !key.equals("jei.hbm_m.combination.gas")) notes.add(Component.translatable(key));
                for (var note : notes) {
                    var translation = (TranslatableContents) note.getContents();
                    require(values.has(translation.getKey()), "Missing canonical Combination note: " + translation.getKey());
                    String text = String.format(Locale.ROOT, values.get(translation.getKey()).getAsString(), translation.getArgs());
                    for (var line : client.font.split(Component.literal(text), 160)) { require(client.font.width(line) <= 160, "Combination note width overflow"); y += 10; }
                }
                maximum = Math.max(maximum, y - 10 + client.font.lineHeight);
            }
            require(maximum <= CombinationOvenJeiCategory.HEIGHT, "Canonical Combination notes escape their canvas: " + locale);
            MainRegistry.LOGGER.info("HBM_COMBINATION_JEI_TEXT_PASS locale={} actualRows53=true optionalOutputNotes=true bottom={}", locale, maximum);
        } catch (java.io.IOException error) { throw new AssertionError(error); }
    }

    private static void window(Minecraft client) {
        try {
            require(client.screen != null && client.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"), "Actual Combination JEI screen is absent");
            var field = client.screen.getClass().getDeclaredField("area"); field.setAccessible(true);
            var area = field.get(client.screen); var type = area.getClass();
            int x = (Integer) type.getMethod("getX").invoke(area), y = (Integer) type.getMethod("getY").invoke(area);
            int width = (Integer) type.getMethod("getWidth").invoke(area), height = (Integer) type.getMethod("getHeight").invoke(area);
            require(x >= 0 && y >= 0 && width > 0 && height > 0 && x + width <= client.getWindow().getGuiScaledWidth() && y + height <= client.getWindow().getGuiScaledHeight(), "Whole Combination JEI window escapes the viewport");
            MainRegistry.LOGGER.info("HBM_COMBINATION_JEI_VIEWPORT_PASS selected={} shape={} bounds={}x{}+{},{} actualDrawFrames={} actualDrawCanvas={}", selected.getId(), selected.hasItemOutput() ? selected.hasFluidOutput() ? "paired" : "item_only" : "fluid_only", width, height, x, y, frames, canvas);
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
