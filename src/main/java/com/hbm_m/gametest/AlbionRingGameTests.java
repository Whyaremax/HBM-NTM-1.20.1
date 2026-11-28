package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity.State;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ParticleAcceleratorProcess;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Status;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity.*;

/** Full throw, recirculation, extraction and counted DNT use on actual multiblocks in a dedicated world. */
@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class AlbionRingGameTests {
    private static final int LEG_PAIRS = 3;
    private static final int BOOTSTRAP_POWER_PER_TICK = 250_000;
    private AlbionRingGameTests() {}

    @GameTest(template = "empty", batch = "albion_sparkticle_ring", timeoutTicks = 220)
    public static void cooledSuperconductingRingMakesAndSpendsOriginalSparkticle(GameTestHelper h) {
        h.assertTrue(h.getLevel().getRecipeManager().byKey(RefStrings.resourceLocation("bomb_ionized_particle")).isEmpty(),
                "A stale assembler shortcut bypasses the only tested Sparkticle source");
        var root = h.absolutePos(new BlockPos(3, 1, 3)).atY(309);
        var ring = new Ring(h, root);
        // A regular tick of the actual machines. No charged beam or inventory output is inserted.
        for (int tick = 0; tick < 40; tick++) ring.tickNodes();
        h.assertTrue(ring.nodes.stream().allMatch(node -> node.machine.temperature() == 123F),
                "Real cooled parts did not reach the operating temperature");
        var antimatter = new ArrayList<ItemStack>();
        for (int i = 0; i < 5; i++) antimatter.add(ring.shoot(300, stack(ModItems.PARTICLE_HYDROGEN.get()),
                stack(ModItems.PARTICLE_COPPER.get()), ModItems.PARTICLE_AMAT.get(), false));
        var antiA = ring.shoot(400, antimatter.get(0), antimatter.get(1), ModItems.PARTICLE_ASCHRAB.get(), false);
        var antiB = ring.shoot(400, antimatter.get(2), antimatter.get(3), ModItems.PARTICLE_ASCHRAB.get(), false);
        var muon = ring.shoot(2_500, stack(ModItems.PARTICLE_HYDROGEN.get()), antimatter.get(4), ModItems.PARTICLE_MUON.get(), false);
        var dark = ring.shoot(10_000, antiA, antiB, ModItems.PARTICLE_DARK.get(), false);
        var strange = ring.shoot(12_500, muon, dark, ModItems.PARTICLE_STRANGE.get(), false);
        var magic = WatzProgressionGameTests.craft(h, "crafting/magic_powder", List.of(new ItemStack(Items.ENCHANTED_BOOK)));
        h.assertTrue(magic.is(ModItems.POWDER_MAGIC.get()) && magic.getCount() == 4, "Survival enchanted-book powder source missing");
        var spark = ring.shoot(12_500, strange, magic.copyWithCount(1), ModItems.PARTICLE_SPARKTICLE.get(), true);

        var localAnvil = new BlockPos(2, 1, 3);
        h.setBlock(localAnvil, ModBlocks.ANVIL_DNT.get());
        var anvil = (AnvilBlockEntity) h.getBlockEntity(localAnvil);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(localAnvil.above()));
        try {
            var inventory = player.getInventory();
            inventory.setItem(0, spark);
            inventory.setItem(1, new ItemStack(ModItems.PLATE_DINEUTRONIUM.get(), 4));
            inventory.setItem(2, new ItemStack(ModItems.PLATE_ARMOR_FAU.get(), 6));
            anvil.setSelectedRecipeId(RefStrings.resourceLocation("anvil/particle/craft_plate_armor_dnt"));
            h.assertTrue(anvil.craft(player, false)
                            && inventory.items.stream().mapToInt(s -> s.is(ModItems.PLATE_ARMOR_DNT.get()) ? s.getCount() : 0).sum() == 1
                            && inventory.items.stream().noneMatch(s -> s.is(ModItems.PARTICLE_SPARKTICLE.get())
                                || s.is(ModItems.PLATE_DINEUTRONIUM.get()) || s.is(ModItems.PLATE_ARMOR_FAU.get())),
                    "The genuinely captured Sparkticle did not pay the exact tier-seven DNT bill");
        } finally {
            h.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        MainRegistry.LOGGER.info("HBM_ALBION_SPARKTICLE_PASS realMultiblocks=30 paidShots=11 exactFE={} outputRoute=13200 realAnvilPlate=true blockedSavedNoDup=true", ring.spent);
        h.succeed();
    }

    private static ItemStack stack(Item item) { return new ItemStack(item); }

    @GameTest(template = "albion_high_momentum", batch = "albion_digamma", timeoutTicks = 420)
    public static void paidChlorophyteRingCollectsDigammaAtSeventyThousand(GameTestHelper h) {
        var root = h.absolutePos(new BlockPos(10, 7, 10));
        var ring = new Ring(h, root, 5, ParticleAcceleratorProcess.Coil.CHLOROPHYTE, ModItems.PA_COIL_CHLOROPHYTE.get());
        for (int tick = 0; tick < 40; tick++) ring.tickNodes();
        var spark = stack(ModItems.PARTICLE_SPARKTICLE.get());
        var higgs = stack(ModItems.PARTICLE_HIGGS.get());
        var below = ParticleAcceleratorProcess.detect(new ParticleAcceleratorProcess.Beam(Direction.NORTH, 69_999, 0, 0),
                spark, higgs, true, ParticleAcceleratorProcess.DETECTOR_POWER);
        h.assertTrue(below.status() == Status.UNDERSPEED, "Detector waived the original 70,000-momentum entry gate");
        var captured = ring.shoot(70_000, spark, higgs, ModItems.PARTICLE_DIGAMMA.get(), Hold.NO_SHELL);
        h.assertTrue(captured.is(ModItems.PARTICLE_DIGAMMA.get()) && captured.getCount() == 1
                        && captured.getCraftingRemainingItem().is(ModItems.PARTICLE_EMPTY.get()) && ring.nodes.size() == 46,
                "The powered Chlorophyte loop did not collect one real Digamma capsule");
        MainRegistry.LOGGER.info("HBM_ALBION_DIGAMMA_PASS realMultiblocks=46 momentum=70000 exactFE={} blankRequired=true reloadNoDup=true", ring.spent);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "albion_exposure_higgs", timeoutTicks = 220)
    public static void realHiggsCapsuleEnrichesTwoSubstratesInExposureChamber(GameTestHelper h) {
        var root = h.absolutePos(new BlockPos(3, 1, 3)).atY(296);
        var ring = new Ring(h, root);
        for (int tick = 0; tick < 40; tick++) ring.tickNodes();
        var higgs = ring.shoot(6_500, stack(ModItems.PARTICLE_HYDROGEN.get()), stack(ModItems.PARTICLE_LEAD.get()),
                ModItems.PARTICLE_HIGGS.get(), false);
        var chamber = ExposureChamberGameTests.place(h, root.north(20).below(8), Direction.NORTH);
        ExposureChamberGameTests.verifyProduct(h, chamber, higgs, ModIngots.URANIUM, ModIngots.SCHRARANIUM);
        ExposureChamberGameTests.verifyProduct(h, chamber, ItemStack.EMPTY, ModIngots.URANIUM238, ModIngots.SCHRABIDIUM);
        MainRegistry.LOGGER.info("HBM_EXPOSURE_HIGGS_PASS momentum=7200 realCapsule=true twoPaidProducts=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe_transplant", template = "empty", batch = "ppe_wings_tachyon", timeoutTicks = 220)
    public static void paidTachyonCapsuleCompletesMurkyWings(GameTestHelper h) {
        var ring = new Ring(h, h.absolutePos(new BlockPos(3, 1, 3)).atY(282));
        for (int tick = 0; tick < 40; tick++) ring.tickNodes();
        var antimatter = ring.shoot(300, stack(ModItems.PARTICLE_HYDROGEN.get()), stack(ModItems.PARTICLE_COPPER.get()),
                ModItems.PARTICLE_AMAT.get(), false);
        var muon = ring.shoot(2_500, stack(ModItems.PARTICLE_HYDROGEN.get()), antimatter, ModItems.PARTICLE_MUON.get(), false);
        var higgs = ring.shoot(6_500, stack(ModItems.PARTICLE_HYDROGEN.get()), stack(ModItems.PARTICLE_LEAD.get()),
                ModItems.PARTICLE_HIGGS.get(), false);
        var tachyon = ring.shoot(5_000, muon, higgs, ModItems.PARTICLE_TACHYON.get(), false);
        var spot = new BlockPos(1, 1, 1);
        h.setBlock(spot, ModBlocks.ANVIL_MURKY.get());
        var anvil = (AnvilBlockEntity) h.getBlockEntity(spot);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(spot.above()));
        try {
            anvil.getItemHandler().setStackInSlot(0, stack(ModItems.WINGS_LIMP.get()));
            anvil.getItemHandler().setStackInSlot(1, tachyon);
            var menu = new com.hbm_m.inventory.menu.AnvilMenu(1, player.getInventory(), anvil);
            menu.clicked(38, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
            h.assertTrue(menu.getCarried().is(ModItems.WINGS_MURK.get()) && anvil.getItemHandler().getStackInSlot(1).isEmpty(),
                    "Real paid Tachyon failed to produce one Murky Wings");
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_ALBION_TACHYON_PASS realMultiblocks=30 paidShots=4 momentum=6000 exactFE={} murkyWings=true", ring.spent);
        h.succeed();
    }

    private enum Hold { NONE, COPRODUCT, NO_SHELL }

    private static final class Node {
        final ParticleAcceleratorBlockEntity machine;
        final IEnergyStorage energy;
        final IFluidHandler coolant;
        long unpaid;

        Node(GameTestHelper h, ParticleAcceleratorBlockEntity machine) {
            this.machine = machine;
            var port = ParticleAcceleratorGameTests.port(h, machine);
            energy = port.block().getCapability(ForgeCapabilities.ENERGY, port.side()).orElseThrow(AssertionError::new);
            coolant = port.block().getCapability(ForgeCapabilities.FLUID_HANDLER, port.side()).orElseThrow(AssertionError::new);
            h.assertTrue(coolant.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 4000), IFluidHandler.FluidAction.EXECUTE) == 4000,
                    "A real cold-PFM port was missing on " + machine.kind());
        }
        void supply() { unpaid -= energy.receiveEnergy((int) Math.min(unpaid, BOOTSTRAP_POWER_PER_TICK), false); }
    }

    private static final class Ring {
        final GameTestHelper h;
        final List<Node> nodes = new ArrayList<>(), rf = new ArrayList<>(), focus = new ArrayList<>(), bends = new ArrayList<>();
        final Node source, junction, detector;
        final net.minecraftforge.items.IItemHandler input, collection;
        final int legPairs, perLap, cornerDistance;
        final ParticleAcceleratorProcess.Coil coil;
        final Item coilItem;
        int threshold;
        long spent;

        Ring(GameTestHelper h, BlockPos root) {
            this(h, root, LEG_PAIRS, ParticleAcceleratorProcess.Coil.BSCCO, ModItems.PA_COIL_BSCCO.get());
        }

        Ring(GameTestHelper h, BlockPos root, int legPairs, ParticleAcceleratorProcess.Coil coil, Item coilItem) {
            this.h = h;
            this.legPairs = legPairs;
            this.cornerDistance = 12 * legPairs + 3;
            this.perLap = 400 * legPairs;
            this.coil = coil;
            this.coilItem = coilItem;
            source = place(root.west(6), ModBlocks.SOURCE.get(), Direction.EAST);
            h.assertTrue(source.machine.control(0), "Could not turn off the injector for commissioning");
            junction = place(root, ModBlocks.DIPOLE.get(), Direction.NORTH);
            detector = place(root.north(6), ModBlocks.DETECTOR.get(), Direction.NORTH);
            input = items(source);
            collection = items(detector);
            configure(junction, 1, Direction.EAST);
            configure(junction, 2, Direction.NORTH);
            configure(junction, 3, Direction.NORTH);
            startCoil(junction);

            BlockPos start = root;
            for (var direction : List.of(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH)) {
                for (int pair = 0; pair < legPairs; pair++) {
                    rf.add(place(start.relative(direction, 6 + pair * 12), ModBlocks.RFC.get(), direction));
                    var lens = place(start.relative(direction, 12 + pair * 12), ModBlocks.QUADRUPOLE.get(), direction);
                    focus.add(lens);
                    startCoil(lens);
                }
                start = start.relative(direction, cornerDistance);
                if (!start.equals(root)) {
                    var magnet = place(start, ModBlocks.DIPOLE.get(), direction);
                    bends.add(magnet);
                    configure(magnet, 2, direction.getClockWise());
                    configure(magnet, 3, direction.getClockWise());
                    startCoil(magnet);
                }
            }
            h.assertTrue(start.equals(root) && nodes.size() == 8 * legPairs + 6, "Commissioned loop did not close");
        }

        private Node place(BlockPos pos, net.minecraft.world.level.block.Block block, Direction facing) {
            var node = new Node(h, ParticleAcceleratorGameTests.place(h, pos, block, facing));
            nodes.add(node);
            return node;
        }
        private net.minecraftforge.items.IItemHandler items(Node node) {
            var port = ParticleAcceleratorGameTests.port(h, node.machine);
            return port.block().getCapability(ForgeCapabilities.ITEM_HANDLER, port.side()).orElseThrow(AssertionError::new);
        }
        private void startCoil(Node node) {
            h.assertTrue(items(node).insertItem(A, stack(coilItem), false).isEmpty(), "Part did not take its superconducting coil");
        }
        private void configure(Node node, int channel, Direction direction) {
            for (int attempts = 0; attempts < 4 && node.machine.data.get(10 + channel) != direction.get2DDataValue(); attempts++)
                h.assertTrue(node.machine.control(channel), "The live dipole rejected its direction selector");
        }
        private void threshold(int goal) {
            while (threshold + 1000 <= goal) { h.assertTrue(junction.machine.control(7), "Bad +1000 control"); threshold += 1000; }
            while (threshold - 1000 >= goal) { h.assertTrue(junction.machine.control(6), "Bad -1000 control"); threshold -= 1000; }
            while (threshold < goal) { h.assertTrue(junction.machine.control(5), "Bad +100 control"); threshold += 100; }
            while (threshold > goal) { h.assertTrue(junction.machine.control(4), "Bad -100 control"); threshold -= 100; }
            assertThreshold(goal);
        }

        private void assertThreshold(int goal) {
            int synced = junction.machine.data.get(14) | (junction.machine.data.get(15) << 16);
            h.assertTrue(synced == goal, "Synced route " + synced + " doesn't match commissioned threshold " + goal);
        }

        void tickNodes() {
            // Clock in the world thread, exactly once per module per round, so finite power can be metered independently of chunk scheduling.
            for (var node : nodes) { node.supply(); if (node != source) ParticleAcceleratorGameTests.tick(h, node.machine); }
            ParticleAcceleratorGameTests.tick(h, source.machine);
        }

        private void bill(int laps) {
            source.unpaid = detector.unpaid = 100_000;
            junction.unpaid = 200_000; // Entry and final straight-through extraction.
            for (int lap = 0; lap < laps; lap++) {
                int base = lap * perLap;
                for (int point = 0; point < rf.size(); point++) {
                    rf.get(point).unpaid += 250_000;
                    focus.get(point).unpaid += base + 100 * (point + 1) < coil.minMomentum ? 1_000_000 : 100_000;
                }
                for (int point = 0; point < bends.size(); point++)
                    bends.get(point).unpaid += base + legPairs * 100 * (point + 1) < coil.minMomentum ? 1_000_000 : 100_000;
                if (lap + 1 < laps) junction.unpaid += base + perLap < coil.minMomentum ? 1_000_000 : 100_000;
            }
            spent += nodes.stream().mapToLong(node -> node.unpaid).sum();
        }

        ItemStack shoot(int desired, ItemStack a, ItemStack b, Item output, boolean obstructDust) {
            return shoot(desired, a, b, output, obstructDust ? Hold.COPRODUCT : Hold.NONE);
        }

        ItemStack shoot(int desired, ItemStack a, ItemStack b, Item output, Hold hold) {
            threshold(desired);
            int laps = (desired + perLap - 1) / perLap;
            bill(laps);
            // Prefill a real buffer at the port's rate; remaining bills are delivered during the flight.
            for (int tick = 0; tick < 4; tick++) tickNodes();
            var detectorShell = stack(output).getCraftingRemainingItem();
            if (hold != Hold.NO_SHELL && !detectorShell.isEmpty())
                h.assertTrue(collection.insertItem(A, detectorShell, false).isEmpty(), "Detector refused its required shell");
            if (hold == Hold.COPRODUCT) detector.machine.getInventory().setStackInSlot(OUT_B, new ItemStack(Items.COBBLESTONE));
            h.assertTrue(input.insertItem(A, a, false).isEmpty() && input.insertItem(B, b, false).isEmpty(), "Injector refused paid collision inputs");
            h.assertTrue(source.machine.control(0), "Could not enable the next shot");
            for (int tick = 0; tick < 145 + laps * 5; tick++) {
                tickNodes();
                if (source.machine.operation() == State.SUCCESS || source.machine.operation() == State.WAITING_OUTPUT) break;
                h.assertTrue(source.machine.operation() == State.IN_FLIGHT,
                        "Shot " + desired + " failed at " + source.machine.momentum() + ": " + source.machine.operation() + "/" + source.machine.result());
            }
            h.assertTrue(source.machine.momentum() == laps * perLap, "The extraction dipole didn't honor the momentum threshold");
            if (hold != Hold.NONE) {
                var blocked = hold == Hold.COPRODUCT ? Status.OUTPUT_BLOCKED : Status.NO_CONTAINER;
                h.assertTrue(source.machine.hasShot() && source.machine.result() == blocked
                                && collection.getStackInSlot(OUT_A).isEmpty() && detector.energy.getEnergyStored() == 100_000,
                        "An obstructed output partially committed the high-energy collision");
                source.machine.load(source.machine.saveWithoutMetadata().copy());
                detector.machine.load(detector.machine.saveWithoutMetadata().copy());
                junction.machine.load(junction.machine.saveWithoutMetadata().copy());
                h.assertTrue(source.machine.hasShot(), "In-flight shot lost on the save round trip");
                assertThreshold(desired);
                if (hold == Hold.COPRODUCT) {
                    h.assertTrue(collection.getStackInSlot(A).is(ModItems.PARTICLE_EMPTY.get())
                                    && collection.extractItem(OUT_B, 1, false).is(Items.COBBLESTONE),
                            "Blocked coproduct consumed its shell or couldn't be cleared");
                } else {
                    h.assertTrue(detectorShell.is(ModItems.PARTICLE_EMPTY.get()) && collection.getStackInSlot(A).isEmpty()
                                    && collection.insertItem(A, detectorShell, false).isEmpty(), "Could not provide the saved detector's empty shell");
                }
                tickNodes();
            }
            h.assertTrue(!source.machine.hasShot() && source.machine.operation() == State.SUCCESS && detector.machine.momentum() == laps * perLap,
                    "Detector did not complete the configured collision " + desired + " (" + source.machine.result() + ")");
            for (var node : nodes) {
                h.assertTrue(node.unpaid == 0 && node.energy.getEnergyStored() == 0,
                        "Power invoice mismatch at " + node.machine.getBlockPos() + " " + node.machine.kind() + " remaining=" + node.unpaid + " stored=" + node.energy.getEnergyStored());
                h.assertTrue(node.coolant.getFluidInTank(0).getAmount() + node.coolant.getFluidInTank(1).getAmount() == 4000,
                        "The physically cooled loop lost or duplicated PFM");
            }
            var result = collection.extractItem(OUT_A, 64, false);
            h.assertTrue(result.is(output) && result.getCount() == 1 && collection.getStackInSlot(A).isEmpty(), "Did not collect exactly one output capsule");
            var dust = collection.extractItem(OUT_B, 64, false);
            h.assertTrue(hold == Hold.COPRODUCT ? dust.is(ModItems.DUST.get()) && dust.getCount() == 1 : dust.isEmpty(), "Unexpected or missing collision coproduct");
            h.assertTrue(ItemStack.matches(input.extractItem(OUT_A, 64, false), a.getCraftingRemainingItem())
                            && ItemStack.matches(input.extractItem(OUT_B, 64, false), b.getCraftingRemainingItem()), "Injector didn't return the bill's input shells");
            for (int tick = 0; tick < 4; tick++) tickNodes();
            h.assertTrue(collection.getStackInSlot(OUT_A).isEmpty(), "A paid collision was repeated after extraction");
            h.assertTrue(source.machine.control(0), "Could not disable the completed injector");
            return result;
        }
    }
}
