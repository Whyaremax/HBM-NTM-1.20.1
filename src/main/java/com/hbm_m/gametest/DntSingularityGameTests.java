package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.DNTArmor;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import static com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity.*;

/** Cross the real tank plus original craft/remainder bills, using the dedicated line's collected output. */
final class DntSingularityGameTests {
    private DntSingularityGameTests() {}

    static void verifyChestplate(GameTestHelper h, ItemStack collected) {
        h.assertTrue(collected.is(ModItems.PARTICLE_ASCHRAB.get()) && collected.getCount() == 20, "Missing real accelerator products");
        var raw = transferAndBuildRaw(h, collected);
        var spent = ModItems.NUCLEAR_WASTE.get().getDefaultInstance();
        var counter = new ItemStack[2];
        var heated = new ItemStack[2];
        for (int i = 0; i < 2; i++) {
            counter[i] = craft(h, "accelerator/singularity_counter_resonant", "CTCTSTCTC",
                    Map.of('C', stack(ModItems.PLATE_COMBINE_STEEL.get()), 'T', stack(ModItems.getIngot(ModIngots.MAGNETIZED_TUNGSTEN).get()), 'S', raw[i]),
                    Map.of(4, spent));
            heated[i] = craft(h, "accelerator/singularity_super_heated", "CTCTSTCTC",
                    Map.of('C', stack(ModItems.PLATE_SATURNITE.get()), 'T', stack(ModItems.POWDER_POWER.get()), 'S', raw[2 + i]),
                    Map.of(4, spent));
            h.assertTrue(counter[i].is(ModItems.SINGULARITY_COUNTER_RESONANT.get())
                    && heated[i].is(ModItems.SINGULARITY_SUPER_HEATED.get()), "Singularity treatment returned the wrong item");
        }
        var hole = craft(h, "accelerator/black_hole", "XXXXSXXXX",
                Map.of('X', stack(ModItems.CRYSTAL_XEN.get()), 'S', raw[4]), Map.of(4, spent));
        h.assertTrue(hole.is(ModItems.BLACK_HOLE.get()), "Expected a contained miniature black hole");
        // Test both legacy orientations with the same stock without executing
        // the other recipe, then craft and consume only the original first bill.
        var plate = stack(ModItems.PLATE_DINEUTRONIUM.get());
        var sparkIngredients = Map.of('X', plate, 'A', counter[0], 'a', counter[1], 'B', heated[0], 'b', heated[1], 'C', hole);
        assertRecipe(h, "accelerator/singularity_spark_reversed", "XBXACaXbX", sparkIngredients,
                Map.of(1, spent, 3, spent, 4, spent, 5, spent, 7, spent));
        var spark = craft(h, "accelerator/singularity_spark", "XAXBCbXaX", sparkIngredients,
                Map.of(1, spent, 3, spent, 4, spent, 5, spent, 7, spent));
        h.assertTrue(spark.is(ModItems.SINGULARITY_SPARK.get()) && spark.getCount() == 1, "Spark was not crafted");
        var chestInputs = Map.of('P', stack(ModItems.PLATE_ARMOR_DNT.get()), 'C', spark,
                'B', stack(ModItems.BJ_PLATE_JETPACK.get()), 'S', stack(ModItems.getIngot(ModIngots.CHAINSSTEEL).get()));
        var wrongGrid = grid("PCPPBPPSP", Map.of('P', chestInputs.get('P'), 'C', spark,
                'B', stack(ModItems.BJ_PLATE.get()), 'S', chestInputs.get('S')));
        var level = h.getLevel();
        var recipe = level.getRecipeManager().byKey(RefStrings.resourceLocation("armor/dnt_chestplate")).orElseThrow();
        h.assertTrue(recipe instanceof net.minecraft.world.item.crafting.CraftingRecipe crafting && !crafting.matches(wrongGrid, level),
                "A non-winged Lunar chestplate still passed for the upgraded chassis");
        var chest = craft(h, "armor/dnt_chestplate", "PCPPBPPSP", chestInputs, Map.of(1, spent));
        h.assertTrue(chest.is(ModItems.DNT_CHESTPLATE.get()) && chest.getItem() instanceof DNTArmor armor
                && armor.getEquipmentSlot() == EquipmentSlot.CHEST && armor.getCharge(chest) == 0
                && chest.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(1000, false) == 1000,
                "The original bill did not make valid, rechargeable DNT body armor");
        var wearer = h.makeMockPlayer();
        wearer.setItemSlot(EquipmentSlot.CHEST, chest);
        h.assertTrue(wearer.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.DNT_CHESTPLATE.get()), "Crafted chestplate could not be equipped");
        MainRegistry.LOGGER.info("HBM_DNT_SINGULARITY_PASS realCapsules=20 exactASchrabTransfer=20000 originalChest=true remainders=true rechargeable=true");
    }

    private static ItemStack[] transferAndBuildRaw(GameTestHelper h, ItemStack capsules) {
        var level = h.getLevel();
        var fluid = ModFluids.ASCHRAB.getSource();
        var tankPos = new BlockPos(2, 1, 2);
        h.setBlock(tankPos, ModBlocks.FLUID_TANK.get());
        var machine = (MachineFluidTankBlockEntity) h.getBlockEntity(tankPos);
        var id = stack(ModItems.FLUID_IDENTIFIER.get());
        FluidIdentifierItem.setType(id, fluid, true);
        var singleCap = capsules.copyWithCount(1).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        h.assertTrue(singleCap.drain(999, FluidAction.EXECUTE).isEmpty()
                        && singleCap.drain(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE).isEmpty()
                        && singleCap.drain(1000, FluidAction.SIMULATE).getAmount() == 1000,
                "A fixed fluid shell allowed an incorrect or partial drain");
        var emptyCell = stack(ModItems.CELL_EMPTY.get());
        var emptyCap = emptyCell.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        h.assertTrue(emptyCap.fill(new FluidStack(fluid, 999), FluidAction.EXECUTE) == 0
                && emptyCap.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0
                && emptyCap.getContainer().is(ModItems.CELL_EMPTY.get()), "Cell altered on an invalid or partial fill");
        var inv = machine.getItemHandler();
        inv.setStackInSlot(SLOT_ID_IN, id);
        inv.setStackInSlot(SLOT_LOAD_IN, capsules);
        inv.setStackInSlot(SLOT_UNLOAD_IN, emptyCell.copyWithCount(20));
        for (int tick = 0; tick < 21; tick++) MachineFluidTankBlockEntity.tick(level, machine.getBlockPos(), machine.getBlockState(), machine);
        var output = inv.extractItem(SLOT_UNLOAD_OUT, 20, false);
        h.assertTrue(output.is(ModItems.CELL_ANTI_SCHRABIDIUM.get()) && output.getCount() == 20
                && inv.getStackInSlot(SLOT_LOAD_OUT).is(ModItems.PARTICLE_EMPTY.get())
                && inv.getStackInSlot(SLOT_LOAD_OUT).getCount() == 20
                && inv.getStackInSlot(SLOT_LOAD_IN).isEmpty() && inv.getStackInSlot(SLOT_UNLOAD_IN).isEmpty()
                && machine.getFluidTank().getFill() == 0, "Tank transfer lost fluid or duplicated a filled container");
        var raw = new ItemStack[5];
        var block = ModBlocks.getIngotBlock(ModIngots.SCHRABIDIUM).get();
        var remains = Map.of(1, emptyCell, 3, emptyCell, 5, emptyCell, 7, emptyCell);
        for (int i = 0; i < raw.length; i++) {
            h.assertTrue(output.getCount() >= 4, "Not enough charged cells for the next singularity");
            raw[i] = craft(h, "accelerator/singularity", "ESESBSESE",
                    Map.of('E', stack(ModItems.NUGGET_EUPHEMIUM.get()), 'S', output.copyWithCount(1), 'B', new ItemStack(block)), remains);
            h.assertTrue(raw[i].is(ModItems.SINGULARITY.get()), "Expected a sleeved Singularity");
            output.shrink(4);
        }
        h.assertTrue(output.isEmpty(), "Crafting witness did not use exactly twenty cells");
        return raw;
    }

    private static ItemStack stack(net.minecraft.world.item.Item item) { return item.getDefaultInstance(); }

    private static TransientCraftingContainer grid(String arrangement, Map<Character, ItemStack> ingredients) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int i = 0; i < 9; i++) grid.setItem(i, ingredients.get(arrangement.charAt(i)).copyWithCount(1));
        return grid;
    }

    private static void assertRecipe(GameTestHelper h, String id, String arrangement,
                                     Map<Character, ItemStack> inputs, Map<Integer, ItemStack> remains) {
        craft(h, id, arrangement, inputs, remains);
    }

    private static ItemStack craft(GameTestHelper h, String id, String arrangement,
                                   Map<Character, ItemStack> inputs, Map<Integer, ItemStack> remains) {
        var grid = grid(arrangement, inputs);
        var level = h.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow(
                () -> new AssertionError("Legacy pattern is missing: " + id));
        h.assertTrue(recipe.getId().equals(RefStrings.resourceLocation(id)), "Unexpected recipe selected: " + recipe.getId());
        var actual = recipe.getRemainingItems(grid);
        for (int i = 0; i < 9; i++) {
            h.assertTrue(ItemStack.matches(actual.get(i), remains.getOrDefault(i, ItemStack.EMPTY)),
                    "Incorrect crafting remainder at " + id + " slot " + i);
        }
        return recipe.assemble(grid, level.registryAccess());
    }
}
