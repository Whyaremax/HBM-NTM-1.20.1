package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineArcWelderBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrystallizerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.recipes.ArcWelderRecipes;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ScannerProgressionGameTests {
    @GameTest(template = "solar_facility", batch = "ppe_neutrino_survival", timeoutTicks = 400)
    public static void sourceMaterialsActuallyFeedTheScannerAndSoyuzCore(GameTestHelper h) {
        var glass = new ItemStack(Items.GLASS_PANE);
        var polymerPlate = new ItemStack(ModItems.PLATE_POLYMER.get());
        var panel = WatzProgressionGameTests.craft(h, "crafting/photovoltaic_panel", List.of(
                ItemStack.EMPTY, glass, ItemStack.EMPTY, polymerPlate, new ItemStack(ModItems.BILLET_SILICON.get()),
                polymerPlate, ItemStack.EMPTY, new ItemStack(ModItems.PCB.get()), ItemStack.EMPTY));
        h.assertTrue(panel.is(ModItems.PHOTO_PANEL.get()) && panel.getCount() == 1, "Original photovoltaic bill didn't craft");

        var at = new BlockPos(4, 1, 2);
        h.setBlock(at, ModBlocks.CRYSTALLIZER.get());
        var crystal = (MachineCrystallizerBlockEntity) h.getBlockEntity(at);
        var casing = h.getBlockEntity(at.east().above(2));
        var inspection = casing.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(inspection.getEnergyStored() == 0 && inspection.getMaxEnergyStored() == crystal.getMaxEnergyStored()
                && !casing.getCapability(ForgeCapabilities.ENERGY, Direction.EAST).isPresent()
                && !inspection.canReceive() && !inspection.canExtract()
                && inspection.receiveEnergy(1000, false) == 0, "Acidizer casing must expose read-only energy");
        var liquid = ModFluids.PEROXIDE.getSource();
        crystal.getInventory().setStackInSlot(0, new ItemStack(Items.RED_SAND, 4));
        h.assertTrue(crystal.getTank().fillMb(liquid, 2000) == 2000, "Acidizer rejected the fiberglass peroxide bill");
        var energy = h.getBlockEntity(at.east()).getCapability(ForgeCapabilities.ENERGY, Direction.EAST)
                .orElseThrow(AssertionError::new);
        for (int i = 0; i < 400; i++) {
            int cost = crystal.getPowerRequired();
            h.assertTrue(energy.receiveEnergy(cost, false) == cost, "Acidizer failed to receive paid power");
            h.assertTrue(inspection.getEnergyStored() == cost && inspection.extractEnergy(cost, false) == 0,
                    "Acidizer casing reported the wrong buffer or allowed power extraction");
            MachineCrystallizerBlockEntity.tick(h.getLevel(), crystal.getBlockPos(), crystal.getBlockState(), crystal);
        }
        var fiberglass = crystal.getInventory().extractItem(2, 64, false);
        h.assertTrue(fiberglass.is(ModItems.getIngot(ModIngots.FIBERGLASS).get()) && fiberglass.getCount() == 4
                && crystal.getTank().isEmpty() && crystal.getInventory().getStackInSlot(0).isEmpty()
                && crystal.getEnergyStored() == 0 && inspection.getEnergyStored() == 0,
                "Sand/peroxide failed to make paid fiberglass or duplicated resources");
        var lowDensity = weld(h, ModItems.LOW_DENSITY_ELEMENT.get(),
                new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get()), fiberglass, new ItemStack(ModItems.PLATE_ALUMINUM.get(), 4));
        var base = WatzProgressionGameTests.assemble(h, "satellite_base", List.of(
                new ItemStack(ModItems.PLATE_ALUMINUM.get(), 16), panel.copyWithCount(16), lowDensity.copyWithCount(8),
                new ItemStack(ModItems.CONTROLLER.get(), 2)));
        var scanner = weld(h, ModItems.SAT_DEPTH_SCANNER.get(), new ItemStack(ModItems.SAT_HEAD_SCANNER.get()), base);
        h.assertTrue(scanner.is(ModItems.SAT_DEPTH_SCANNER.get()), "Earned Satellite Base did not make the orbital scanner");

        var one = SpeedUpgradeProgressionGameTests.solder(h, ModItems.UPGRADE_POWER_1.get(), SpeedUpgradeProgressionGameTests.template(h));
        var two = SpeedUpgradeProgressionGameTests.solder(h, ModItems.UPGRADE_POWER_2.get(), one);
        var three = SpeedUpgradeProgressionGameTests.solder(h, ModItems.UPGRADE_POWER_3.get(), two);
        var core = WatzProgressionGameTests.assemble(h, "soyuzcore", List.of(new ItemStack(ModItems.PLATE_WELDED_STEEL.get(), 16),
                new ItemStack(ModItems.UPGRADE_SPEED_3.get()), three, new ItemStack(ModItems.CONTROLLER.get(), 4),
                new ItemStack(ModItems.BATTERY_LITHIUM.get())));
        h.assertTrue(core.is(ModBlocks.STRUCT_SOYUZ_CORE.get().asItem()), "Paid Power III did not make the Soyuz core");
        MainRegistry.LOGGER.info("HBM_NEUTRINO_SURVIVAL_PASS panel=true fiberglass=true lowDensity=true arcWeldedPayload=true paidPower123=true assembledCore=true");
        h.succeed();
    }

    private static ItemStack weld(GameTestHelper h, Item output, ItemStack... inputs) {
        var at = new BlockPos(1, 1, 1);
        h.setBlock(at, Blocks.AIR);
        h.setBlock(at, ModBlocks.ARC_WELDER.get());
        var welder = (MachineArcWelderBlockEntity) h.getBlockEntity(at);
        var recipe = ArcWelderRecipes.recipes.stream().filter(r -> r.output.is(output)).findFirst().orElseThrow();
        for (int slot = 0; slot < inputs.length; slot++) welder.getInventory().setStackInSlot(slot, inputs[slot]);
        var power = welder.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int i = 0; i < recipe.duration; i++) {
            h.assertTrue(power.receiveEnergy((int) recipe.consumption, false) == recipe.consumption, "Arc Welder could not accept actual payment");
            MachineArcWelderBlockEntity.tick(h.getLevel(), welder.getBlockPos(), welder.getBlockState(), welder);
        }
        h.assertTrue(welder.getEnergyStored() == 0 && welder.getInventory().getStackInSlot(0).isEmpty()
                && welder.getInventory().getStackInSlot(1).isEmpty() && welder.getInventory().getStackInSlot(2).isEmpty(),
                "Welding failed to consume its exact input bill");
        var result = welder.getInventory().extractItem(3, 64, false);
        h.assertTrue(result.is(output), "Arc Welder produced the wrong item");
        return result;
    }
}
