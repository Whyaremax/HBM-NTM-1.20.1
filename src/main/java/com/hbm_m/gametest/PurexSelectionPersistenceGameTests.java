package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** A cleared resource ID must remain null, not Minecraft's valid empty-path resource minecraft:. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class PurexSelectionPersistenceGameTests {
    private static final BlockPos POS = new BlockPos(3, 1, 3);
    private static final ResourceLocation RECIPE = ResourceLocation.fromNamespaceAndPath("hbm_m", "purex/pwr_heu235");
    private static MachinePurexBlockEntity place(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.MACHINE_PUREX.get());
        return (MachinePurexBlockEntity) helper.getBlockEntity(POS);
    }
    private static MachinePurexBlockEntity roundTrip(GameTestHelper helper, MachinePurexBlockEntity source, CompoundTag state) {
        var loaded = new MachinePurexBlockEntity(source.getBlockPos(), source.getBlockState());
        loaded.setLevel(helper.getLevel()); loaded.load(state); return loaded;
    }
    @GameTest(template = "empty", batch = "purex_selection_persistence", timeoutTicks = 50)
    public static void realSelectionAndClearRemainExactThroughSaveAndClientUpdateTags(GameTestHelper helper) {
        var source = place(helper);
        helper.assertTrue(source.getSelectedRecipeId() == null && !source.isRecoveryPaused(), "Fresh PUREX should have no selected recipe and permit automatic selection");
        var initial = roundTrip(helper, source, source.saveWithoutMetadata());
        helper.assertTrue(initial.getSelectedRecipeId() == null && !initial.isRecoveryPaused(), "Loading a fresh PUREX invented a nonnull empty recipe ID");
        helper.assertTrue(source.setSelectedRecipeId(RECIPE), "Actual HEU235 PUREX recipe cannot be selected");
        for (var state : java.util.List.of(source.saveWithoutMetadata(), source.getUpdateTag())) {
            var selected = roundTrip(helper, source, state);
            helper.assertTrue(RECIPE.equals(selected.getSelectedRecipeId()) && !selected.isRecoveryPaused()
                    && selected.getCurrentRecipe() != null && RECIPE.equals(selected.getCurrentRecipe().getId()), "Valid selected resource ID did not survive save/client synchronization");
        }
        helper.assertTrue(source.setSelectedRecipeId(null), "User clear selection did not pause the real server machine");
        for (var state : java.util.List.of(source.saveWithoutMetadata(), source.getUpdateTag())) {
            helper.assertTrue(!state.getCompound("module").contains("SelectedRecipe"), "Cleared recipe key was not removed from serialized state");
            var cleared = roundTrip(helper, source, state);
            helper.assertTrue(cleared.getSelectedRecipeId() == null && cleared.getCurrentRecipe() == null && cleared.isRecoveryPaused(),
                    "Cleared selection became minecraft: or lost its deliberate recovery pause after save/client update");
            helper.assertTrue(cleared.setSelectedRecipeId(RECIPE) && RECIPE.equals(cleared.getSelectedRecipeId()) && !cleared.isRecoveryPaused(),
                    "Reloaded deliberately paused machine cannot resume a valid recipe");
        }
        helper.succeed();
    }
    @GameTest(template = "empty", batch = "purex_selection_persistence", timeoutTicks = 50)
    public static void blankMalformedAndLegacyEmptyPathSelectionsLoadAsNullWithoutResumingRecovery(GameTestHelper helper) {
        var source = place(helper); source.setSelectedRecipeId(null);
        for (String oldSelection : java.util.List.of("", " ", "minecraft:", "hbm_m:", "INVALID RECIPE")) {
            var state = source.saveWithoutMetadata(); state.getCompound("module").putString("SelectedRecipe", oldSelection);
            var loaded = roundTrip(helper, source, state);
            helper.assertTrue(loaded.getSelectedRecipeId() == null && loaded.isRecoveryPaused()
                    && !loaded.saveWithoutMetadata().getCompound("module").contains("SelectedRecipe"),
                    "Blank/malformed/legacy empty-path PUREX selection did not recover safely: " + oldSelection);
        }
        helper.succeed();
    }
}
