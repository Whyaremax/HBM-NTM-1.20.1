package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.ParticleAcceleratorProcess;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Beam;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Coil;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Status;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class AcceleratorFoundationGameTests {
    private static final BlockPos CRUCIBLE = new BlockPos(3, 1, 2), BASIN = CRUCIBLE.west(2);
    private AcceleratorFoundationGameTests() {}

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "accelerator_feedstock")
    public static void originalXenPowderAndCapsuleBillsRunWithPaidMaterials(GameTestHelper h) {
        var level = h.getLevel();
        var empty = ItemStack.EMPTY;
        var energizer = new ItemStack(ModItems.getPowder(ModIngots.MAGNETIZED_TUNGSTEN).get());
        var powder = WatzProgressionGameTests.craft(h, "accelerator/energy_powder",
                List.of(new ItemStack(Items.GLOWSTONE_DUST), new ItemStack(ModItems.DIAMOND_POWDER.get()), energizer));
        h.assertTrue(powder.is(ModItems.POWDER_POWER.get()) && powder.getCount() == 3, "Energy Powder did not make exactly three");
        var xen = WatzProgressionGameTests.craft(h, "accelerator/crystal_xen",
                List.of(powder, powder, powder, powder, new ItemStack(ModItems.getIngot(ModIngots.EUPHEMIUM).get()),
                        powder, powder, powder, powder));
        h.assertTrue(xen.is(ModItems.CRYSTAL_XEN.get()) && xen.getCount() == 1, "Original Xen Crystal crafting bill is missing");

        h.setBlock(CRUCIBLE, ModBlocks.CRUCIBLE.get());
        var crucible = (MachineCrucibleBlockEntity) h.getBlockEntity(CRUCIBLE);
        var inputs = crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var power = crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(inputs.insertItem(0, new ItemStack(ModItems.getIngot(ModIngots.LEAD).get(), 8), false).isEmpty(),
                "The real crucible did not take eight lead ingots");
        for (int tick = 0; tick < MachineCrucibleBlockEntity.PROCESS_TIME * 8; tick++) {
            h.assertTrue(power.receiveEnergy(3, false) == 3, "Lead crucible refused finite heat");
            MachineCrucibleBlockEntity.serverTick(level, crucible.getBlockPos(), crucible.getBlockState(), crucible);
        }
        h.assertTrue(crucible.getMaterialNinths(MaterialType.LEAD) == 72_000, "Eight ingots did not yield 8,000 mB of paid lead");
        h.setBlock(BASIN, ModBlocks.FOUNDRY_BASIN.get());
        var basin = (MachineFoundryBasinBlockEntity) h.getBlockEntity(BASIN);
        h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_PLATE_CAST.get())), "Casting basin rejected its cast-plate mold");
        var plate = ItemStack.EMPTY;
        for (int i = 0; i < 4; i++) {
            for (int pulse = 0; pulse < 7; pulse++)
                MachineCrucibleBlockEntity.serverTick(level, crucible.getBlockPos(), crucible.getBlockState(), crucible);
            for (int tick = 0; tick < MachineFoundryBasinBlockEntity.COOLOFF_TIME; tick++)
                MachineFoundryBasinBlockEntity.tick(level, basin.getBlockPos(), basin.getBlockState(), basin);
            plate = basin.takeOutput();
            h.assertTrue(plate.is(ModItems.PLATE_CAST_LEAD.get()) && plate.getCount() == 1
                            && crucible.getMaterialNinths(MaterialType.LEAD) == (3L - i) * 18_000,
                    "A cast lead plate must consume exactly 2,000 mB, at result " + i);
        }
        var coil = new ItemStack(ModItems.COIL_GOLD.get());
        var caps = WatzProgressionGameTests.craft(h, "accelerator/particle_empty",
                List.of(plate, coil, plate, new ItemStack(Items.GLASS_PANE), empty, new ItemStack(Items.BLUE_STAINED_GLASS_PANE), plate, coil, plate));
        h.assertTrue(caps.is(ModItems.PARTICLE_EMPTY.get()) && caps.getCount() == 2, "The cast-lead capsule bill or pane tag is wrong");

        var pellet = new ItemStack(ModItems.PELLET_CHARGED.get());
        var copper = WatzProgressionGameTests.craft(h, "accelerator/particle_copper",
                List.of(caps, pellet, new ItemStack(ModItems.COPPER_POWDER.get())));
        var lead = WatzProgressionGameTests.craft(h, "accelerator/particle_lead",
                List.of(caps, pellet, new ItemStack(ModItems.getPowder(ModIngots.LEAD).get())));
        h.assertTrue(copper.is(ModItems.PARTICLE_COPPER.get()) && lead.is(ModItems.PARTICLE_LEAD.get())
                        && returnsShell(copper) && returnsShell(lead),
                "Metal capsules do not consume the original feedstock or return a shell when used");
        h.setBlock(CRUCIBLE, Blocks.AIR);
        h.setBlock(CRUCIBLE, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(CRUCIBLE);
        verifyFluidFill(h, plant, caps, "hydrogen", ModFluids.HYDROGEN.getSource(), ModItems.PARTICLE_HYDROGEN.get().getDefaultInstance());
        verifyFluidFill(h, plant, caps, "antimatter", ModFluids.AMAT.getSource(), ModItems.PARTICLE_AMAT.get().getDefaultInstance());
        MainRegistry.LOGGER.info("HBM_ACCELERATOR_FEEDSTOCK_PASS leadMass=true twoShells=true xen=true paidHydrogen=true paidAntimatter=true");
        h.succeed();
    }

    private static void verifyFluidFill(GameTestHelper h, MachineChemicalPlantBlockEntity plant, ItemStack capsule, String name,
                                       Fluid fluid, ItemStack expected) {
        var level = h.getLevel();
        var recipe = (ChemicalPlantRecipe) level.getRecipeManager()
                .byKey(RefStrings.resourceLocation("accelerator/fill_" + name + "_capsule")).orElseThrow();
        plant.setSelectedRecipe(recipe.getId());
        var inv = plant.getInventory();
        inv.setStackInSlot(4, capsule.copyWithCount(1));
        var tank = plant.getInputTanks()[0];
        var power = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(tank.fillMb(fluid, 999) == 999, "Couldn't put a partial charge of " + name + " in the fill tank");
        for (int tick = 0; tick < recipe.getDuration(); tick++) MachineChemicalPlantBlockEntity.tick(level,
                plant.getBlockPos(), plant.getBlockState(), plant);
        h.assertTrue(inv.getStackInSlot(7).isEmpty() && tank.getFill() == 999 && inv.getStackInSlot(4).getCount() == 1,
                "Partial input created or consumed a " + name + " capsule");
        h.assertTrue(tank.fillMb(fluid, 1) == 1, "Couldn't complete the charge for " + name);
        for (int tick = 0; tick < recipe.getDuration(); tick++) {
            int debit = recipe.getPowerConsumption();
            h.assertTrue(power.receiveEnergy(debit, false) == debit, "Refused FE while filling " + name);
            MachineChemicalPlantBlockEntity.tick(level, plant.getBlockPos(), plant.getBlockState(), plant);
        }
        var output = inv.getStackInSlot(7);
        h.assertTrue(ItemStack.matches(output, expected) && returnsShell(output) && tank.getFill() == 0
                        && inv.getStackInSlot(4).isEmpty() && plant.getEnergyStored() == 0,
                "Capsule did not pay one shell, 1,000 mB, and exact work for " + name);
        inv.setStackInSlot(7, ItemStack.EMPTY);
    }

    private static boolean returnsShell(ItemStack stack) {
        var shell = stack.getCraftingRemainingItem();
        return shell.is(ModItems.PARTICLE_EMPTY.get()) && shell.getCount() == 1;
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "accelerator_collision")
    public static void nativeBeamRulesAndDetectorInvoices(GameTestHelper h) {
        var beam = Beam.injected(Direction.EAST);
        long detector = ParticleAcceleratorProcess.DETECTOR_POWER;
        long rf = ParticleAcceleratorProcess.RF_POWER;
        long magnet = ParticleAcceleratorProcess.MAGNET_POWER;
        h.assertTrue(ParticleAcceleratorProcess.rf(beam, false, rf).status() == Status.NO_COOLING
                        && ParticleAcceleratorProcess.rf(beam, true, rf - 1).paidEnergy() == 0,
                "An RF cavity accelerates without cooling or finite energy");
        for (int cycle = 0; cycle < 4; cycle++) {
            var accel = ParticleAcceleratorProcess.rf(beam, true, rf);
            var focus = ParticleAcceleratorProcess.quadrupole(accel.beam(), Coil.GOLD, true, magnet);
            h.assertTrue(accel.paidEnergy() == rf && accel.beam().defocus() == 100
                            && focus.paidEnergy() == magnet && focus.beam().defocus() == 0
                            && focus.beam().momentum() == (cycle + 1) * 100,
                    "Native RF or refocusing changed speed/heat costs");
            beam = focus.beam();
        }
        var amat = new ItemStack(ModItems.PARTICLE_AMAT.get());
        var h2 = new ItemStack(ModItems.PARTICLE_HYDROGEN.get());
        var cu = new ItemStack(ModItems.PARTICLE_COPPER.get());
        var shell = new ItemStack(ModItems.PARTICLE_EMPTY.get(), 2);
        var empty = ItemStack.EMPTY;
        var collision = ParticleAcceleratorProcess.detect(beam, amat, amat, true, detector);
        var charged = ParticleAcceleratorProcess.planCollection(collision, shell, empty, empty, empty);
        h.assertTrue(charged.status() == Status.OK && charged.shellsA() == 1 && charged.shellsB() == 0
                        && charged.outputA().is(ModItems.PARTICLE_ASCHRAB.get()) && charged.outputB().isEmpty()
                        && shell.getCount() == 2 && collision.paidEnergy() == detector,
                "Native anti-Schrab collision or detector's preflight bill is incorrect");
        h.assertTrue(ParticleAcceleratorProcess.detect(new Beam(Direction.EAST, 399, 0, 48), amat, amat, true, detector).status() == Status.UNDERSPEED
                        && ParticleAcceleratorProcess.detect(beam, cu, h2, true, detector).status() == Status.OK,
                "Detector skipped the 400-momentum threshold or rejected swapped feedstock");
        h.assertTrue(ParticleAcceleratorProcess.planCollection(collision, empty, empty, empty, empty).status() == Status.NO_CONTAINER
                        && ParticleAcceleratorProcess.planCollection(collision, shell, empty, new ItemStack(Items.STONE), empty).status() == Status.OUTPUT_BLOCKED,
                "Detector bypassed its required capsule or overwrote a solid output");
        var spark = ParticleAcceleratorProcess.detect(new Beam(Direction.EAST, 12_500, 0, 40),
                new ItemStack(ModItems.PARTICLE_STRANGE.get()), new ItemStack(ModItems.POWDER_MAGIC.get()), true, detector);
        var sparkResult = ParticleAcceleratorProcess.planCollection(spark, shell, empty, empty, empty);
        h.assertTrue(sparkResult.status() == Status.OK && sparkResult.outputA().is(ModItems.PARTICLE_SPARKTICLE.get())
                        && sparkResult.outputB().is(ModItems.DUST.get()) && sparkResult.shellsB() == 0,
                "Original high-field Sparkticle collision lost its dust coproduct");
        var blocked = ParticleAcceleratorProcess.planCollection(spark, shell, empty, empty, new ItemStack(Items.STONE));
        h.assertTrue(blocked.status() == Status.OUTPUT_BLOCKED && blocked.outputA().isEmpty() && blocked.shellsA() == 0,
                "A blocked coproduct allowed a partial result");

        var route = ParticleAcceleratorProcess.dipole(beam, Coil.GOLD, Direction.NORTH, Direction.EAST,
                Direction.SOUTH, 400, true, true, magnet);
        h.assertTrue(route.status() == Status.OK && route.beam().direction() == Direction.SOUTH && route.beam().distance() == 0,
                "Redstone route at the threshold failed to take the alternate turn");
        var cold = 4_000;
        var warm = 0;
        var temperature = ParticleAcceleratorProcess.ROOM_KELVIN;
        for (int tick = 0; tick < 80; tick++) {
            var next = ParticleAcceleratorProcess.cool(temperature, cold, 4_000 - warm);
            temperature = next.kelvin();
            cold -= next.consumedColdMb();
            warm += next.producedWarmMb();
        }
        h.assertTrue(temperature == ParticleAcceleratorProcess.OPERATING_KELVIN && warm > 340 && cold + warm == 4_000
                        && !ParticleAcceleratorProcess.cool(temperature, cold, 0).ready(),
                "Cold PFM must turn into exactly the same warm mass, and a backed-up warm tank stops cooling");
        h.assertTrue(ParticleAcceleratorProcess.collisions().size() == 11, "Legacy collision catalog has changed");
        MainRegistry.LOGGER.info("HBM_ACCELERATOR_RULES_PASS exactHeat=true paidFocus=true antiSchrab400=true spark12500=true containers=true");
        h.succeed();
    }
}
