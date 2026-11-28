package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.index.ModRecipeIndex;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Same-output alternatives must work in modpacks without transferring paid progress. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class AssemblerAlternativeGameTests {
    private static final BlockPos POS = new BlockPos(3, 1, 3);
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "test/assembler_alternative_" + path); }
    private static AssemblerRecipe recipe(String path, Item ingredient, int count, int duration, int power, ItemStack output) {
        var first = Ingredient.of(ingredient);
        var copper = Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", "ingots/copper")));
        var ingredients = NonNullList.withSize(count + 1, Ingredient.EMPTY);
        for (int i = 0; i < count; i++) ingredients.set(i, first);
        ingredients.set(count, copper);
        return new AssemblerRecipe(id(path), output, ingredients,
                List.of(new AssemblerRecipe.AssemblerInputSlot(first, count), new AssemblerRecipe.AssemblerInputSlot(copper, 1)), duration, power, null);
    }
    private static MachineAssemblerBlockEntity place(GameTestHelper h, ItemStack output) {
        h.setBlock(POS, Blocks.AIR); h.setBlock(POS, ModBlocks.MACHINE_ASSEMBLER.get());
        var be = (MachineAssemblerBlockEntity) h.getBlockEntity(POS);
        var template = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get()); ItemAssemblyTemplate.writeRecipeOutput(template, output);
        be.getInventory().setStackInSlot(4, template); return be;
    }
    private static void feed(GameTestHelper h, MachineAssemblerBlockEntity be, int ticks, int perTick) {
        var energy = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int i = 0; i < ticks; i++) {
            h.assertTrue(energy.receiveEnergy(perTick, false) == perTick, "Assembler rejected exact test power");
            MachineAssemblerBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
        }
    }
    private static void inputs(MachineAssemblerBlockEntity be, Item first, int count) {
        for (int slot = 6; slot < 18; slot++) be.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
        // Deliberately reverse logical ingredient order and spread the slots.
        be.getInventory().setStackInSlot(6, new ItemStack(Items.COPPER_INGOT));
        be.getInventory().setStackInSlot(17, new ItemStack(first, count));
    }
    private static List<Recipe<?>> with(List<Recipe<?>> original, AssemblerRecipe first, AssemblerRecipe second) {
        var recipes = new ArrayList<Recipe<?>>(original); recipes.add(first); recipes.add(second); return recipes;
    }
    private static ItemStack output() {
        var output = new ItemStack(Items.DIAMOND); output.getOrCreateTag().putString("assembler_alternative_test", UUID.randomUUID().toString()); return output;
    }

    @GameTest(template = "pwr_vessel", batch = "assembler_alternatives")
    public static void matchingInputsChooseAnAlternativeRegardlessOfRecipeManagerOrder(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager(); var original = new ArrayList<Recipe<?>>(manager.getRecipes());
        var output = output();
        var a = recipe("a", Items.DIRT, 2, 10, 10, output);
        var b = recipe("z", Items.COBBLESTONE, 2, 20, 50, output);
        try {
            manager.replaceRecipes(with(original, a, b)); ModRecipeIndex.invalidateAll();
            var be = place(h, output);
            h.assertTrue(be.getGhostItems().stream().anyMatch(stack -> stack.is(Items.DIRT)), "Empty-template fallback is not deterministic by recipe ID");
            inputs(be, Items.COBBLESTONE, 2);
            h.assertTrue(be.getGhostItems().stream().anyMatch(stack -> stack.is(Items.COBBLESTONE)), "Ghost requirements ignore the input-matching alternative");
            feed(h, be, 20, 50);
            h.assertTrue(ItemStack.matches(be.getInventory().getStackInSlot(5), output) && be.getEnergyStored() == 0
                    && b.getId().equals(be.getCurrentRecipeId()) && be.getInventory().getStackInSlot(6).isEmpty()
                    && be.getInventory().getStackInSlot(17).isEmpty(), "Complete alternative inputs did not craft their requested output at the correct power");
            be.getInventory().setStackInSlot(5, ItemStack.EMPTY); inputs(be, Items.COBBLESTONE, 2);
            var reversed = with(original, a, b); Collections.reverse(reversed); manager.replaceRecipes(reversed);
            feed(h, be, 20, 50);
            h.assertTrue(ItemStack.matches(be.getInventory().getStackInSlot(5), output) && be.getEnergyStored() == 0, "RecipeManager iteration order changed a valid same-output craft");
            be.getInventory().setStackInSlot(5, ItemStack.EMPTY); inputs(be, Items.DIRT, 2);
            be.getInventory().setStackInSlot(16, new ItemStack(Items.COBBLESTONE, 2));
            feed(h, be, 10, 10);
            h.assertTrue(a.getId().equals(be.getCurrentRecipeId()) && ItemStack.matches(be.getInventory().getStackInSlot(5), output)
                    && be.getInventory().getStackInSlot(16).getCount() == 2, "Two matching alternatives were selected nondeterministically or consumed both bills");
        } finally { manager.replaceRecipes(original); ModRecipeIndex.invalidateAll(); }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "assembler_alternatives")
    public static void alternativesAndRecipeEditsCannotInheritPaidWorkButEquivalentReloadAndRestartCan(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager(); var original = new ArrayList<Recipe<?>>(manager.getRecipes());
        var output = output();
        var a = recipe("a", Items.DIRT, 2, 40, 10, output);
        var b = recipe("z", Items.COBBLESTONE, 2, 60, 20, output);
        try {
            manager.replaceRecipes(with(original, a, b)); ModRecipeIndex.invalidateAll();
            var be = place(h, output); inputs(be, Items.DIRT, 2); feed(h, be, 39, 10);
            h.assertTrue(be.saveWithoutMetadata().getInt("progress") == 39 && be.getInventory().getStackInSlot(5).isEmpty(), "Initial paid work was not accumulated");
            inputs(be, Items.COBBLESTONE, 2); feed(h, be, 1, 20);
            h.assertTrue(be.saveWithoutMetadata().getInt("progress") == 1 && be.getInventory().getStackInSlot(5).isEmpty()
                    && be.getEnergyStored() == 0 && b.getId().equals(be.getCurrentRecipeId()), "Switching bills inherited old work or refunded already-spent power");
            feed(h, be, 19, 20); var saved = be.saveWithoutMetadata();
            h.assertTrue(saved.getInt("progress") == 20 && saved.getString("AssemblerRecipeFingerprint").length() == 64, "Paid operation did not save its recipe fingerprint");
            var restored = new MachineAssemblerBlockEntity(be.getBlockPos(), be.getBlockState()); restored.setLevel(h.getLevel()); restored.load(saved);
            feed(h, restored, 1, 20);
            h.assertTrue(restored.saveWithoutMetadata().getInt("progress") == 21, "Equivalent recipe did not resume after saved-state reload");
            var equivalent = recipe("z", Items.COBBLESTONE, 2, 60, 20, output);
            manager.replaceRecipes(with(original, a, equivalent)); // deliberately skip cache listener
            feed(h, restored, 1, 20);
            h.assertTrue(restored.saveWithoutMetadata().getInt("progress") == 22, "Equivalent same-ID recipe replacement erased valid paid work");
            var changed = recipe("z", Items.COBBLESTONE, 3, 80, 30, output);
            manager.replaceRecipes(with(original, a, changed)); // same recipe count and manager identity
            restored.getInventory().setStackInSlot(17, new ItemStack(Items.COBBLESTONE, 3)); feed(h, restored, 1, 30);
            h.assertTrue(restored.saveWithoutMetadata().getInt("progress") == 1 && restored.saveWithoutMetadata().getInt("maxProgress") == 80
                    && restored.getInventory().getStackInSlot(5).isEmpty() && restored.getInventory().getStackInSlot(6).getCount() == 1,
                    "Changed input/duration/power inherited work despite its new recipe fingerprint");
            feed(h, restored, 79, 30);
            h.assertTrue(ItemStack.matches(restored.getInventory().getStackInSlot(5), output) && restored.getEnergyStored() == 0
                    && restored.getInventory().getStackInSlot(6).isEmpty() && restored.getInventory().getStackInSlot(17).isEmpty(),
                    "Edited operation failed exact new ingredient/power consumption");
        } finally { manager.replaceRecipes(original); ModRecipeIndex.invalidateAll(); }
        h.succeed();
    }
}
