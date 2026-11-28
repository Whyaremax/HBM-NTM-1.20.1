package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.ExposureChamberBlock;
import com.hbm_m.blockentity.machines.ExposureChamberBlockEntity;
import com.hbm_m.blockentity.machines.ExposureChamberBlockEntity.Status;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ExposureChamberProcess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

import static com.hbm_m.blockentity.machines.ExposureChamberBlockEntity.*;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ExposureChamberGameTests {
    @GameTest(template = "empty", batch = "exposure_chamber")
    public static void exposureChamberUsesPaidPersistentBatchesAndOwnedPorts(GameTestHelper h) {
        var at = h.absolutePos(new BlockPos(4, 1, 4)).atY(252).south(51);
        var fixture = place(h, at, Direction.WEST);
        var machine = fixture.machine;
        var io = fixture.items;
        var store = machine.getInventory();
        fixture.addEnergy(250_000);
        var wrong = new ItemStack(Items.IRON_INGOT);
        var plutonium = new ItemStack(ModItems.getIngot(ModIngots.PLUTONIUM).get());
        var feed = new ItemStack(ModItems.getIngot(ModIngots.SCHRABIDATE).get(), 9);
        var capsule = ExposureChamberProcess.Particle.SPARKTICLE.capsule();
        h.assertTrue(io.insertItem(CAPSULE, wrong, false).is(Items.IRON_INGOT)
                        && io.insertItem(FEED, wrong, false).is(Items.IRON_INGOT)
                        && io.insertItem(CAPSULE, capsule, true).isEmpty() && io.getStackInSlot(CAPSULE).isEmpty(),
                "The chamber accepted foreign feed or simulation changed the inventory");
        h.assertTrue(io.insertItem(CAPSULE, capsule, false).isEmpty() && io.insertItem(FEED, plutonium, false).is(plutonium.getItem())
                        && io.insertItem(FEED, feed, false).isEmpty() && io.extractItem(FEED, 1, false).isEmpty(),
                "The chamber accepted a mismatched reaction or leaked its working inventory");

        store.setStackInSlot(SHELL, new ItemStack(Items.COBBLESTONE));
        fixture.tick();
        h.assertTrue(fixture.state() == Status.SHELL_BLOCKED && machine.data.get(4) == 0 && io.getStackInSlot(CAPSULE).getCount() == 1
                        && fixture.energy.getEnergyStored() == 250_000, "A blocked empty-shell slot consumed a capsule or power");
        io.extractItem(SHELL, 64, false);
        store.setStackInSlot(PRODUCT, new ItemStack(Items.COBBLESTONE));
        fixture.tick();
        h.assertTrue(fixture.state() == Status.PRODUCT_BLOCKED && machine.data.get(4) == 0 && io.getStackInSlot(CAPSULE).getCount() == 1,
                "Blocked product storage spent a fresh capsule");
        io.extractItem(PRODUCT, 64, false);
        for (int i = 0; i < 25; i++) fixture.tick();
        h.assertTrue(machine.data.get(2) == 25 && machine.data.get(4) == 8 && fixture.energy.getEnergyStored() == 0,
                "First 25 exposure ticks did not pay their exact energy bill");
        fixture.tick();
        h.assertTrue(fixture.state() == Status.NO_POWER && machine.data.get(2) == 0 && machine.data.get(4) == 8
                        && io.getStackInSlot(FEED).getCount() == 9, "Power loss should reset progress, not consume a dose or ingot");
        h.assertTrue(io.insertItem(CAPSULE, ExposureChamberProcess.Particle.DARK.capsule(), false).is(ModItems.PARTICLE_DARK.get()),
                "A second capsule replaced the stored Sparkticle batch");

        for (int i = 0; i < 1600; i++) {
            fixture.addEnergy(10_000);
            fixture.tick();
            if (i == 72) {
                var saved = machine.saveWithoutMetadata().copy();
                machine.load(saved);
                h.assertTrue(machine.data.get(2) == 73 && machine.data.get(4) == 8 && io.getStackInSlot(SHELL).getCount() == 1,
                        "Save/reload lost paid progress, particle identity or the returned shell");
            }
        }
        var products = io.extractItem(PRODUCT, 64, false);
        h.assertTrue(products.is(ModItems.getIngot(ModIngots.DINEUTRONIUM).get()) && products.getCount() == 8
                        && machine.data.get(4) == 0 && io.getStackInSlot(FEED).getCount() == 1 && fixture.energy.getEnergyStored() == 0,
                "The exact sixteen-million-energy batch did not yield exactly eight Dineutronium ingots");
        var shell = io.extractItem(SHELL, 64, false);
        h.assertTrue(shell.is(ModItems.PARTICLE_EMPTY.get()) && shell.getCount() == 1, "One capsule did not return exactly one shell");
        fixture.addEnergy(10_000);
        fixture.tick();
        h.assertTrue(fixture.state() == Status.NO_PARTICLE && io.getStackInSlot(PRODUCT).isEmpty() && fixture.energy.getEnergyStored() == 10_000,
                "The chamber processed a ninth ingot without a new capsule");
        h.getLevel().removeBlock(at, false);
        h.assertTrue(!fixture.port.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST).isPresent()
                        && fixture.items.getStackInSlot(FEED).isEmpty() && fixture.port.isRemoved(),
                "Dismantling did not invalidate the advertised item port and cached inventory view");
        MainRegistry.LOGGER.info("HBM_EXPOSURE_BATCH_PASS doses=8 energy=16000000 powerLossResets=true paidProgressSaved=true ownedPort=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exposure_chamber")
    public static void exposureChamberProducesFourLegacyProducts(GameTestHelper h) {
        var at = h.absolutePos(new BlockPos(4, 1, 4)).atY(211).south(51);
        var fixture = place(h, at, Direction.SOUTH);
        // The Higgs batch legitimately switches substrates after finishing the first job.
        verifyProduct(h, fixture, ExposureChamberProcess.Particle.HIGGS.capsule(), ModIngots.URANIUM, ModIngots.SCHRARANIUM);
        verifyProduct(h, fixture, ItemStack.EMPTY, ModIngots.URANIUM238, ModIngots.SCHRABIDIUM);
        h.assertTrue(fixture.items.extractItem(SHELL, 64, false).getCount() == 1 && fixture.machine.data.get(4) == 6,
                "Two different Higgs reactions spent more than one shell or two doses");
        var dark = place(h, at.above(10), Direction.EAST);
        verifyProduct(h, dark, ExposureChamberProcess.Particle.DARK.capsule(), ModIngots.PLUTONIUM, ModIngots.EUPHEMIUM);
        var spark = place(h, at.above(20), Direction.NORTH);
        verifyProduct(h, spark, ExposureChamberProcess.Particle.SPARKTICLE.capsule(), ModIngots.SCHRABIDATE, ModIngots.DINEUTRONIUM);
        h.assertTrue(spark.machine.getInventory().insertItem(UPGRADE_A, new ItemStack(ModItems.UPGRADE_OVERDRIVE_3.get()), false).isEmpty(),
                "Menu inventory refused the original overdrive upgrade");
        spark.tick();
        h.assertTrue(spark.machine.data.get(3) == 50 && com.hbm_m.inventory.menu.ContainerDataCodec.readInt(spark.machine.data, 6) == 70_000,
                "Overdrive did not synchronize the legacy duration and full power draw");
        h.assertTrue(spark.items.insertItem(FEED, new ItemStack(ModItems.getIngot(ModIngots.SCHRABIDATE).get()), false).isEmpty(),
                "An upgraded chamber refused a cached particle dose");
        for (int i = 0; i < 50; i++) { spark.addEnergy(70_000); spark.tick(); }
        h.assertTrue(spark.energy.getEnergyStored() == 0 && spark.items.extractItem(PRODUCT, 1, false)
                        .is(ModItems.getIngot(ModIngots.DINEUTRONIUM).get()) && spark.machine.data.get(4) == 6,
                "A real overdrive process did not pay for one more exposure");
        h.assertTrue(ExposureChamberProcess.work(3, 3, 3).equals(new ExposureChamberProcess.Work(25, 35_000))
                        && ExposureChamberProcess.work(0, 0, 3).equals(new ExposureChamberProcess.Work(50, 70_000)),
                "The original upgrade formulas changed");
        MainRegistry.LOGGER.info("HBM_EXPOSURE_PRODUCTS_PASS recipes=4 rotations=4 upgradeSchedule=true");
        h.succeed();
    }

    static ItemStack verifyProduct(GameTestHelper h, Fixture fixture, ItemStack capsule, ModIngots material, ModIngots product) {
        if (!capsule.isEmpty()) h.assertTrue(fixture.items.insertItem(CAPSULE, capsule, false).isEmpty(), "Capsule refused: " + capsule);
        h.assertTrue(fixture.items.insertItem(FEED, new ItemStack(ModItems.getIngot(material).get()), false).isEmpty(), "Feedstock refused: " + material);
        for (int i = 0; i < 200; i++) { fixture.addEnergy(10_000); fixture.tick(); }
        var made = fixture.items.extractItem(PRODUCT, 1, false);
        h.assertTrue(made.is(ModItems.getIngot(product).get()) && made.getCount() == 1 && fixture.energy.getEnergyStored() == 0,
                "Paid exposure did not yield " + product);
        return made;
    }

    static Fixture place(GameTestHelper h, BlockPos at, Direction facing) {
        var level = h.getLevel();
        var block = (ExposureChamberBlock) ModBlocks.EXPOSURE_CHAMBER.get();
        var state = block.defaultBlockState().setValue(ExposureChamberBlock.FACING, facing);
        var tail = at.relative(facing, 8);
        var footprint = block.getStructureHelper().getAllPartPositions(at, facing);
        for (var cell : footprint) {
            level.getChunk(cell);
            // Fixtures may be beyond the GameTest template; keep unrelated terrain out of the test.
            if (!level.getBlockState(cell).canBeReplaced()) level.removeBlock(cell, false);
        }
        h.assertTrue(level.setBlock(tail, Blocks.OBSIDIAN.defaultBlockState(), 3), "Could not place fixture obstruction at " + tail);
        h.assertFalse(block.canSurvive(state, level, at), "Placement would overwrite a blocked beam enclosure");
        h.assertTrue(level.removeBlock(tail, false), "Could not clear fixture obstruction at " + tail);
        for (var cell : footprint) h.assertTrue(level.hasChunkAt(cell) && level.getBlockState(cell).canBeReplaced(),
                "Missing or obstructed fixture cell " + cell + " facing " + facing + " (" + level.getBlockState(cell) + ")");
        h.assertTrue(block.canSurvive(state, level, at), "Clear chamber footprint rejected");
        level.setBlock(at, state, 3);
        var machine = (ExposureChamberBlockEntity) level.getBlockEntity(at);
        var port = (UniversalMachinePartBlockEntity) level.getBlockEntity(tail);
        var casing = level.getBlockEntity(at.above());
        h.assertTrue(!port.getCapability(ForgeCapabilities.ENERGY, facing.getOpposite()).isPresent()
                        && !port.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent()
                        && !casing.getCapability(ForgeCapabilities.ENERGY, Direction.UP).isPresent(),
                "An internal face or ordinary casing exposed an external port");
        return new Fixture(h, machine, port, port.getCapability(ForgeCapabilities.ENERGY, facing).orElseThrow(AssertionError::new),
                port.getCapability(ForgeCapabilities.ITEM_HANDLER, facing).orElseThrow(AssertionError::new));
    }

    record Fixture(GameTestHelper h, ExposureChamberBlockEntity machine, UniversalMachinePartBlockEntity port,
                   IEnergyStorage energy, IItemHandler items) {
        void tick() { ExposureChamberBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine); }
        void addEnergy(int amount) { h.assertTrue(energy.receiveEnergy(amount, false) == amount, "A real FE port did not accept its metered input"); }
        Status state() { return Status.values()[machine.data.get(5)]; }
    }
}
